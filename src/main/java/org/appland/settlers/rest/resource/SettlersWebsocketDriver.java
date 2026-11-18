package org.appland.settlers.rest.resource;

import jakarta.websocket.EndpointConfig;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.appland.settlers.assets.Nation;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.maps.MapLoader;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.buildings.Building;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.rest.GameTicker;
import org.appland.settlers.utils.JsonUtils;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.appland.settlers.rest.resource.GameResources.GAME_RESOURCES;

/** Drives the WebSocket command API from AFL/Kelinci input bytes. */
public final class SettlersWebsocketDriver {

    private static final String MAP_FILENAME = System.getenv().getOrDefault(
            "SETTLERS_MODEL_MAP",
            "maps/WORLDS/UNTITLED.SWD"
    );
    private static final int SETUP_MAGIC_1 = 0xff;
    private static final int SETUP_MAGIC_2 = 0x57;
    private static final int SETUP_MAGIC_3 = 0x53;
    private static final int[] GAME_STEP_COUNTS = {0, 1, 2, 4, 8, 16};
    private static final int MALFORMED_SHAPE_MODE_COUNT = 10;
    private static final int LIFECYCLE_MODE_COUNT = 12;
    private static final Command[] FUZZABLE_COMMANDS = Arrays.stream(Command.values())
            .filter(command -> command != Command.CLEAR_GAME
                    && command != Command.SET_GAME
                    && command != Command.SET_SELF_PLAYER)
            .toArray(Command[]::new);
    private static final List<String> BUILDING_TYPES = List.of(
            "Armory", "Bakery", "Barracks", "Brewery", "Catapult", "CoalMine", "DonkeyFarm", "Farm",
            "Fishery", "ForesterHut", "Fortress", "GoldMine", "GraniteMine", "GuardHouse", "Headquarter",
            "HunterHut", "IronMine", "IronSmelter", "Metalworks", "Mill", "Mint", "PigFarm", "Quarry",
            "Sawmill", "SlaughterHouse", "Storehouse", "WatchTower", "Well", "Woodcutter"
    );
    private static final MapLoader MAP_LOADER = new MapLoader();

    private static WebsocketApi previousApi;
    private static List<Session> previousSessions = new ArrayList<>();

    private SettlersWebsocketDriver() { }

    public static void main(String[] args) throws Exception {
        var originalOut = System.out;
        try (var quiet = new PrintStream(OutputStream.nullOutputStream())) {
            System.setOut(quiet);
            resetPreviousInput();
            IdManager.idManager.clear();

            try (var input = new FileInputStream(args[0])) {
                run(input);
            }
        } finally {
            System.setOut(originalOut);
        }
    }

    private static void run(InputStream input) throws Exception {
        var cursor = new InputCursor(input.readAllBytes());
        if (!cursor.hasRemaining()) {
            return;
        }

        int firstByte = cursor.read();
        int secondByte = cursor.read();
        int thirdByte = firstByte == SETUP_MAGIC_1 ? cursor.read() : -1;
        int headquartersSelector;
        int pointMode;
        int commandByte;

        if (firstByte == SETUP_MAGIC_1 && secondByte == SETUP_MAGIC_2 && thirdByte == SETUP_MAGIC_3) {
            headquartersSelector = cursor.readOrZero();
            pointMode = cursor.readOrZero() % 3;
            commandByte = cursor.read();
            if (commandByte < 0) {
                return;
            }
        } else {
            cursor.rewind();
            commandByte = cursor.read();
            headquartersSelector = commandByte;
            pointMode = 0;
        }

        var mapFile = MAP_LOADER.loadMapFromFile(MAP_FILENAME);
        var jsonUtils = new JsonUtils(IdManager.idManager);
        var game = new GameResource(jsonUtils);
        game.setName("Fuzz game");
        game.setMap(mapFile);

        var players = new ArrayList<Player>();
        for (int i = 0; i < mapFile.getStartingPoints().size(); i++) {
            players.add(new Player(
                    "Player " + i,
                    PlayerColor.values()[i % PlayerColor.values().length],
                    Nation.ROMANS,
                    PlayerType.HUMAN
            ));
        }

        game.setPlayers(players);
        game.createGameMap();
        GAME_RESOURCES.addGame(game);
        var gameId = IdManager.idManager.getId(game);

        var map = game.getGameMap();
        boolean placeStartingHeadquarters = (headquartersSelector & 1) == 0;
        if (placeStartingHeadquarters) {
            placeStartingHeadquarters(map, players);
        }

        var api = new WebsocketApi();
        var sessions = new SessionPool(api);
        previousApi = api;
        previousSessions = sessions.sessions();
        try {
            while (true) {
                var currentMap = game.getGameMap();
                var command = FUZZABLE_COMMANDS[commandByte % FUZZABLE_COMMANDS.length];
                var message = createMessage(command, cursor, game, currentMap, players, mapFile, api, pointMode);
                int scenario = cursor.readOrZero();
                int gameStepSelector = cursor.readOrZero();

                if (message != null) {
                    applyMalformedShape(command, message,
                            (scenario & 0x0f) % MALFORMED_SHAPE_MODE_COUNT, api, cursor);
                    sessions.dispatch(command, message, (scenario >>> 3) % LIFECYCLE_MODE_COUNT, game);
                }
                api.stepGameForward(GAME_STEP_COUNTS[gameStepSelector % GAME_STEP_COUNTS.length], gameId);

                commandByte = cursor.read();
                if (commandByte < 0) {
                    break;
                }
            }
        } finally {
            sessions.closeAll();
            previousApi = null;
            previousSessions = new ArrayList<>();
        }
    }

    private static void placeStartingHeadquarters(GameMap map, List<Player> players) throws InvalidUserActionException {
        for (int i = 0; i < Math.min(map.getStartingPoints().size(), players.size()); i++) {
            var headquarters = map.placeBuilding(new Headquarter(players.get(i)), map.getStartingPoints().get(i));
            headquarters.setInitialResources(ResourceLevel.MEDIUM);
        }
    }

    private static List<Point> getLegalActionPoints(
            Command command,
            GameMap map,
            Player player,
            String buildingType,
            List<org.appland.settlers.model.Flag> flags
    ) {
        if (command == Command.PLACE_FLAG || command == Command.PLACE_FLAG_AND_ROAD) {
            return sorted(map.getAvailableFlagPoints(player));
        }
        if (command == Command.PLACE_BUILDING) {
            if (buildingType != null && buildingType.endsWith("Mine")) {
                return sorted(map.getAvailableMinePoints(player));
            }
            var building = new JsonUtils(IdManager.idManager).buildingFactory(buildingType, player);
            var housePoints = map.getAvailableHousePoints(player).entrySet().stream()
                    .filter(entry -> entry.getValue().contains(building.getSize()))
                    .map(java.util.Map.Entry::getKey)
                    .toList();
            if (housePoints.isEmpty() && "Headquarter".equals(buildingType)) {
                int playerIndex = map.getPlayers().indexOf(player);
                if (playerIndex >= 0 && playerIndex < map.getStartingPoints().size()) {
                    return List.of(map.getStartingPoints().get(playerIndex));
                }
            }
            return sorted(housePoints);
        }
        if (command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST) {
            var ownedFlags = flags.stream().filter(flag -> flag.getPlayer().equals(player))
                    .map(org.appland.settlers.model.Flag::getPosition).toList();
            return ownedFlags.isEmpty()
                    ? flags.stream().map(org.appland.settlers.model.Flag::getPosition).toList()
                    : ownedFlags;
        }
        if (command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION || command == Command.FIND_NEW_ROAD) {
            var ownedFlags = flags.stream().filter(flag -> flag.getPlayer().equals(player))
                    .map(org.appland.settlers.model.Flag::getPosition).toList();
            if (ownedFlags.size() >= 2) {
                return ownedFlags;
            }
            if (!ownedFlags.isEmpty()) {
                try {
                    var points = new ArrayList<Point>(ownedFlags);
                    points.addAll(map.getPossibleAdjacentRoadConnectionsIncludingEndpoints(player, ownedFlags.getFirst()));
                    return sorted(points);
                } catch (InvalidUserActionException ignored) {
                    return ownedFlags;
                }
            }
            return ownedFlags;
        }
        return List.of();
    }

    private static List<Point> sorted(Collection<Point> points) {
        return points.stream().sorted(Comparator.comparingInt((Point point) -> point.y)
                .thenComparingInt(point -> point.x)).toList();
    }

    private static Point chooseActionPoint(
            InputCursor cursor,
            List<Point> arbitraryPoints,
            List<Point> legalPoints,
            int pointMode
    ) {
        if (pointMode == 0 || legalPoints.isEmpty() || (pointMode == 2 && cursor.readOrZero() % 2 == 0)) {
            return choosePoint(cursor, arbitraryPoints);
        }
        return legalPoints.get(cursor.choose(legalPoints.size()));
    }

    private static boolean requiresLegalCandidates(Command command) {
        return command == Command.PLACE_BUILDING || command == Command.PLACE_FLAG
                || command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION
                || command == Command.PLACE_FLAG_AND_ROAD || command == Command.FIND_NEW_ROAD
                || command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST;
    }

    private static List<Point> findLegalRoad(GameMap map, Player player, Point from, Point to, Command command) {
        if (from.equals(to)) {
            return List.of();
        }
        try {
            return map.findAutoSelectedRoad(player, from, to, null);
        } catch (Exception ignored) {
            if (command == Command.PLACE_FLAG_AND_ROAD) {
                return List.of();
            }
            return List.of();
        }
    }

    private static JSONObject createMessage(
            Command command,
            InputCursor cursor,
            GameResource game,
            GameMap map,
            List<Player> players,
            MapFile mapFile,
            WebsocketApi api,
            int pointMode
    ) {
        var buildings = map.getBuildings();
        var flags = map.getFlags();
        var roads = map.getRoads();
        var availablePoints = new ArrayList<>(map.getPointsInMap());
        var player = players.get(cursor.choose(players.size()));
        if ((command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST) && flags.isEmpty()) {
            return null;
        }
        var buildingType = command == Command.PLACE_BUILDING
                ? BUILDING_TYPES.get(cursor.choose(BUILDING_TYPES.size()))
                : null;
        var legalPoints = getLegalActionPoints(command, map, player, buildingType, flags);
        if (pointMode == 1 && requiresLegalCandidates(command) && legalPoints.isEmpty()) {
            return null;
        }
        var point = chooseActionPoint(cursor, availablePoints, legalPoints, pointMode);
        var gameId = chooseValidId(api, GameResource.class, cursor, IdManager.idManager.getId(game));
        var playerId = chooseValidId(api, Player.class, cursor, IdManager.idManager.getId(player));

        if (needsBuilding(command) && buildings.isEmpty()) {
            return null;
        }
        if (command == Command.FLAG_DEBUG_INFORMATION && flags.isEmpty()) {
            return null;
        }
        if (command == Command.REMOVE_ROAD && roads.isEmpty()) {
            return null;
        }
        if (command == Command.REMOVE_FLAG && flags.isEmpty()) {
            return null;
        }
        if (command == Command.REMOVE_BUILDING && buildings.isEmpty()) {
            return null;
        }
        if (command == Command.REMOVE_MESSAGE && player.getMessages().isEmpty()) {
            return null;
        }
        if (needsStorehouse(command) && buildings.stream().noneMatch(Storehouse.class::isInstance)) {
            return null;
        }

        var json = new JSONObject();
        json.put("command", command.name());
        json.put("requestId", (long) cursor.readOrZero());
        var mapId = chooseValidId(api, MapFile.class, cursor, IdManager.idManager.getId(mapFile));
        var selectedBuilding = needsStorehouse(command)
                ? buildings.stream().filter(Storehouse.class::isInstance).map(Storehouse.class::cast).toList()
                        .get(cursor.choose((int) buildings.stream().filter(Storehouse.class::isInstance).count()))
                : buildings.isEmpty() ? null : buildings.get(cursor.choose(buildings.size()));
        var houseType = needsStorehouse(command) ? Storehouse.class : Building.class;
        var houseId = chooseValidId(api, houseType, cursor,
                selectedBuilding == null ? playerId : IdManager.idManager.getId(selectedBuilding));
        var id = objectIdForCommand(command, cursor, buildings, flags, roads, api, playerId);
        var flagId = chooseValidId(api, org.appland.settlers.model.Flag.class, cursor,
                flags.isEmpty() ? playerId : IdManager.idManager.getId(flags.get(cursor.choose(flags.size()))));
        var destination = chooseActionPoint(cursor, availablePoints, legalPoints, pointMode);
        if (command == Command.PLACE_FLAG_AND_ROAD && pointMode != 0) {
            destination = flags.stream().filter(flag -> flag.getPlayer().equals(player))
                    .map(org.appland.settlers.model.Flag::getPosition).findFirst().orElse(destination);
        }
        var points = command == Command.PLACE_FLAG_AND_ROAD && pointMode != 0
                ? pointsJson(destination, point)
                : pointsJson(point, destination);
        if (pointMode != 0 && (command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION
                || command == Command.PLACE_FLAG_AND_ROAD)) {
            var legalRoad = findLegalRoad(map, player, destination, point, command);
            if (!legalRoad.isEmpty()) {
                points = pointsJson(legalRoad);
            }
        }
        var roomId = "game-" + gameId;
        var roomIds = new JSONArray();
        roomIds.add(roomId);

        switch (command) {
            case BLOCK_MATERIAL, ALLOW_MATERIAL, SEND_OUT_MATERIAL, STOP_SENDING_OUT_MATERIAL -> {
                json.put("houseId", houseId);
                json.put("material", org.appland.settlers.model.Material.values()[cursor.choose(org.appland.settlers.model.Material.values().length)].name());
            }
            case LISTEN_TO_PLAYER, STOP_LISTENING_TO_PLAYER, GET_TRANSPORT_PRIORITY,
                    LISTEN_TO_STATISTICS, STOP_LISTENING_TO_STATISTICS, GET_TOOL_PRODUCTION_PRIORITIES,
                    GET_SOLDIERS_AVAILABLE_FOR_ATTACK, GET_POPULATE_MILITARY_FAR_FROM_BORDER,
                    GET_POPULATE_MILITARY_CLOSER_TO_BORDER, GET_POPULATE_MILITARY_CLOSE_TO_BORDER,
                    GET_MILITARY_SETTINGS, GET_DEFENSE_FROM_SURROUNDING_BUILDINGS, GET_DEFENSE_STRENGTH,
                    GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING, GET_IRON_BAR_QUOTAS,
                    GET_WATER_QUOTAS, GET_WHEAT_QUOTAS, GET_FOOD_QUOTAS, GET_COAL_QUOTAS ->
                    json.put("playerId", playerId);
            case GET_STATISTICS -> {
                json.put("gameId", gameId);
                json.put("playerId", playerId);
            }
            case GET_TERRAIN, GET_MAP, GET_MAP_WITH_TERRAIN -> json.put("mapId", mapId);
            case SET_TRANSPORT_PRIORITY -> {
                json.put("playerId", playerId);
                json.put("category", org.appland.settlers.model.TransportCategory.values()[cursor.choose(org.appland.settlers.model.TransportCategory.values().length)].name());
                json.put("priority", (long) cursor.readOrZero());
            }
            case CANCEL_EVACUATION, DISABLE_PROMOTIONS, ENABLE_PROMOTIONS, PAUSE_PRODUCTION,
                    RESUME_PRODUCTION, EVACUATE_HOUSE, UPGRADE -> json.put("houseId", houseId);
            case DELETE_GAME, START_GAME, LISTEN_TO_GAME_INFO, STOP_LISTENING_TO_GAME_INFO,
                    PAUSE_GAME, RESUME_GAME, GET_GAME_INFORMATION -> json.put("gameId", gameId);
            case FIND_NEW_ROAD -> {
                json.put("playerId", playerId);
                json.put("from", pointJson(point));
                json.put("to", pointJson(destination));
                json.put("avoid", points);
            }
            case ATTACK_HOUSE -> {
                json.put("playerId", playerId);
                json.put("houseId", houseId);
                json.put("attackers", (long) cursor.readOrZero());
                json.put("attackType", org.appland.settlers.model.AttackStrength.values()[cursor.choose(org.appland.settlers.model.AttackStrength.values().length)].name());
            }
            case SET_TOOL_PRODUCTION_PRIORITY -> {
                json.put("playerId", playerId);
                json.put("tool", org.appland.settlers.model.Material.values()[cursor.choose(org.appland.settlers.model.Material.values().length)].name());
                json.put("priority", (long) cursor.readOrZero());
            }
            case GET_CHAT_HISTORY_FOR_ROOMS -> json.put("roomIds", roomIds);
            case GET_CHAT_HISTORY_FOR_ROOM -> json.put("roomId", roomId);
            case LISTEN_TO_CHAT_MESSAGES -> {
                json.put("playerId", playerId);
                json.put("roomIds", roomIds);
            }
            case SEND_CHAT_MESSAGE_TO_ROOM -> {
                json.put("roomId", roomId);
                json.put("text", "fuzz");
                json.put("from", playerId);
            }
            case SET_CHEATING_ON_OFF -> {
                json.put("gameId", gameId);
                json.put("cheatingEnabled", cursor.readOrZero() % 2 == 0);
            }
            case LISTEN_TO_GAME_LIST, STOP_LISTENING_TO_GAME_LIST, GET_MAPS,
                    GET_MAPS_WITH_TERRAIN, GET_GAMES -> { }
            case START_MONITORING_GAME -> {
                json.put("gameId", gameId);
                json.put("playerId", playerId);
            }
            case CREATE_GAME -> {
                json.put("name", "Fuzz game");
                json.put("players", playerIds(players));
            }
            case UPDATE_PLAYER -> {
                json.put("playerId", playerId);
                json.put("name", "Fuzz player");
                json.put("color", PlayerColor.values()[cursor.choose(PlayerColor.values().length)].name());
                json.put("nation", Nation.ROMANS.name());
            }
            case REMOVE_PLAYER -> {
                json.put("gameId", gameId);
                json.put("playerId", playerId);
            }
            case CREATE_PLAYER -> {
                json.put("name", "Fuzz player");
                json.put("color", PlayerColor.values()[cursor.choose(PlayerColor.values().length)].name());
                json.put("nation", Nation.ROMANS.name());
                json.put("type", PlayerType.values()[cursor.choose(PlayerType.values().length)].name());
            }
            case ADD_PLAYER_TO_GAME -> {
                json.put("playerId", playerId);
                json.put("gameId", gameId);
            }
            case SET_OTHERS_CAN_JOIN -> {
                json.put("gameId", gameId);
                json.put("othersCanJoin", cursor.readOrZero() % 2 == 0);
            }
            case SET_MAP -> {
                json.put("gameId", gameId);
                json.put("mapId", mapId);
            }
            case SET_INITIAL_RESOURCES -> {
                json.put("gameId", gameId);
                json.put("resources", ResourceLevel.MEDIUM.name());
            }
            case SET_GAME_NAME -> {
                json.put("gameId", gameId);
                json.put("name", "Fuzz game");
            }
            case FLAG_DEBUG_INFORMATION -> {
                json.put("gameId", gameId);
                json.put("flagId", flagId);
            }
            case SET_SOLDIERS_AVAILABLE_FOR_ATTACK -> {
                json.put("playerId", playerId);
                json.put("amount", (long) cursor.readOrZero());
            }
            case SET_MILITARY_POPULATION_CLOSE_TO_BORDER, SET_MILITARY_POPULATION_CLOSER_TO_BORDER,
                    SET_MILITARY_POPULATION_FAR_FROM_BORDER -> {
                json.put("playerId", playerId);
                json.put("population", (long) cursor.readOrZero());
            }
            case SET_GAME_SPEED -> {
                json.put("gameId", gameId);
                json.put("speed", "NORMAL");
            }
            case SET_DEFENSE_FROM_SURROUNDING_BUILDINGS, SET_DEFENSE_STRENGTH,
                    SET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING -> {
                json.put("playerId", playerId);
                json.put("strength", (long) cursor.readOrZero());
            }
            case SET_IRON_BAR_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("armory", (long) cursor.readOrZero());
                json.put("metalworks", (long) cursor.readOrZero());
            }
            case SET_PLANK_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("construction", (long) cursor.readOrZero());
                json.put("shipyard", (long) cursor.readOrZero());
                json.put("metalworks", (long) cursor.readOrZero());
            }
            case SET_WATER_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("donkeyFarm", (long) cursor.readOrZero());
                json.put("pigFarm", (long) cursor.readOrZero());
                json.put("bakery", (long) cursor.readOrZero());
                json.put("brewery", (long) cursor.readOrZero());
            }
            case SET_WHEAT_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("donkeyFarm", (long) cursor.readOrZero());
                json.put("pigFarm", (long) cursor.readOrZero());
                json.put("mill", (long) cursor.readOrZero());
                json.put("brewery", (long) cursor.readOrZero());
            }
            case SET_FOOD_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("ironMine", (long) cursor.readOrZero());
                json.put("coalMine", (long) cursor.readOrZero());
                json.put("goldMine", (long) cursor.readOrZero());
                json.put("graniteMine", (long) cursor.readOrZero());
            }
            case SET_COAL_QUOTAS -> {
                json.put("playerId", playerId);
                json.put("mint", (long) cursor.readOrZero());
                json.put("armory", (long) cursor.readOrZero());
                json.put("ironSmelter", (long) cursor.readOrZero());
            }
            case REMOVE_MESSAGES -> {
                json.put("playerId", playerId);
                json.put("messageIds", messageIds(cursor, player));
            }
            case REMOVE_MESSAGE -> {
                json.put("playerId", playerId);
                json.put("messageId", messageId(cursor, player, playerId));
            }
            case START_DETAILED_MONITORING, STOP_DETAILED_MONITORING -> {
                json.put("playerId", playerId);
                json.put("id", id);
            }
            case SET_RESERVED_IN_HEADQUARTERS -> {
                json.put("playerId", playerId);
                for (var rank : org.appland.settlers.model.actors.Rank.values()) {
                    json.put(rank.name().toUpperCase(), (long) cursor.readOrZero());
                }
            }
            case INFORMATION_ON_POINTS -> {
                json.put("playerId", playerId);
                json.put("points", points);
            }
            case FULL_SYNC -> {
                json.put("gameId", gameId);
                json.put("playerId", playerId);
            }
            case CALL_SCOUT, CALL_GEOLOGIST -> {
                json.put("playerId", playerId);
                json.put("point", pointJson(point));
            }
            case PLACE_BUILDING -> {
                json.put("playerId", playerId);
                json.put("x", (long) point.x);
                json.put("y", (long) point.y);
                json.put("type", buildingType);
            }
            case PLACE_ROAD -> {
                json.put("playerId", playerId);
                json.put("road", points);
            }
            case PLACE_CONNECTION -> {
                json.put("playerId", playerId);
                json.put("points", points);
            }
            case PLACE_FLAG -> {
                json.put("playerId", playerId);
                json.put("flag", pointJson(point));
            }
            case PLACE_FLAG_AND_ROAD -> {
                json.put("playerId", playerId);
                json.put("flag", pointJson(point));
                json.put("road", points);
            }
            case REMOVE_ROAD, REMOVE_FLAG, REMOVE_BUILDING -> json.put("id", id);
            case MARK_GAME_MESSAGES_READ -> {
                json.put("playerId", playerId);
                json.put("messageIds", messageIds(cursor, player));
            }
            case CHEAT -> {
                json.put("playerId", playerId);
                json.put("cheatCode", cursor.readOrZero() % 2 == 0 ? "GIVE_ME_SOME_MORE" : "SHOW_ME_THE_WORLD");
            }
            case CLEAR_GAME, SET_GAME, SET_SELF_PLAYER -> throw new IllegalArgumentException("Unsupported fuzz command: " + command);
        }

        return json;
    }

    private static void applyMalformedShape(
            Command command,
            JSONObject message,
            int mode,
            WebsocketApi api,
            InputCursor cursor
    ) {
        if (mode == 0) {
            return;
        }

        var definition = Commands.COMMANDS.get(command);
        var parameters = definition == null ? List.<WebsocketApi.Parameter>of()
                : definition.parameters().stream().sorted(Comparator.comparing(WebsocketApi.Parameter::name)).toList();

        switch (mode) {
            case 1 -> {
                var parameter = chooseParameter(cursor, parameters, candidate -> !candidate.name().equals("requestId"));
                if (parameter == null && !parameters.isEmpty()) {
                    parameter = parameters.get(cursor.choose(parameters.size()));
                }
                if (parameter != null) {
                    message.remove(parameter.name());
                }
            }
            case 2 -> {
                var parameter = chooseParameter(cursor, parameters, candidate -> !candidate.name().equals("requestId"));
                if (parameter != null) {
                    message.put(parameter.name(), null);
                }
            }
            case 3 -> {
                var parameter = chooseParameter(cursor, parameters,
                        candidate -> candidate.validationType() != WebsocketApi.ValidationType.BY_ID);
                if (parameter == null && !parameters.isEmpty()) {
                    parameter = parameters.get(cursor.choose(parameters.size()));
                }
                if (parameter != null) {
                    message.put(parameter.name(), wrongPrimitive(parameter.type()));
                }
            }
            case 4 -> {
                var parameter = chooseParameter(cursor, parameters,
                        candidate -> candidate.type().isEnum() || candidate.type() == String.class);
                if (parameter != null) {
                    message.put(parameter.name(), unknownEnum(parameter.type()));
                }
            }
            case 5 -> {
                var parameter = chooseParameter(cursor, parameters,
                        candidate -> candidate.type() == Point.class
                                || List.class.isAssignableFrom(candidate.type())
                                || JSONArray.class.isAssignableFrom(candidate.type()));
                if (parameter != null) {
                    message.put(parameter.name(), malformedNestedValue(parameter.type()));
                }
            }
            case 6 -> message.put("unexpectedField", List.of("fuzz", 1L));
            case 7 -> message.remove("requestId");
            case 8 -> {
                var parameter = chooseParameter(cursor, parameters,
                        candidate -> candidate.validationType() == WebsocketApi.ValidationType.BY_ID);
                if (parameter != null) {
                    var wrongTypeIds = api.getValidIds(Object.class).stream()
                            .filter(id -> {
                                var referencedObject = IdManager.idManager.getObject(id);
                                return referencedObject != null && !parameter.type().isInstance(referencedObject);
                            })
                            .toList();
                    if (!wrongTypeIds.isEmpty()) {
                        message.put(parameter.name(), wrongTypeIds.get(cursor.choose(wrongTypeIds.size())));
                    }
                }
            }
            case 9 -> {
                var parameter = chooseParameter(cursor, parameters,
                        candidate -> candidate.validationType() == WebsocketApi.ValidationType.BY_ID);
                if (parameter != null) {
                    var missingId = Long.toString((long) Integer.MAX_VALUE + 1 + cursor.readOrZero());
                    message.put(parameter.name(), missingId);
                }
            }
            default -> { }
        }
    }

    private static WebsocketApi.Parameter chooseParameter(
            InputCursor cursor,
            List<WebsocketApi.Parameter> parameters,
            java.util.function.Predicate<WebsocketApi.Parameter> condition
    ) {
        var candidates = parameters.stream().filter(condition).toList();
        return candidates.isEmpty() ? null : candidates.get(cursor.choose(candidates.size()));
    }

    private static Object wrongPrimitive(Class<?> type) {
        if (Number.class.isAssignableFrom(type) || type == Long.class || type == Integer.class) {
            return "not-a-number";
        }
        if (type == Boolean.class) {
            return "not-a-boolean";
        }
        if (type.isEnum() || type == String.class || type == Point.class) {
            return 17L;
        }
        if (List.class.isAssignableFrom(type) || JSONArray.class.isAssignableFrom(type)) {
            return "not-an-array";
        }
        return new JSONObject();
    }

    private static Object unknownEnum(Class<?> type) {
        return type.isEnum() || type == String.class ? "NO_SUCH_ENUM_VALUE" : wrongPrimitive(type);
    }

    private static Object malformedNestedValue(Class<?> type) {
        if (type == Point.class) {
            var point = new JSONObject();
            point.put("x", "bad-coordinate");
            point.put("y", new JSONArray());
            return point;
        }
        if (List.class.isAssignableFrom(type) || JSONArray.class.isAssignableFrom(type)) {
            var values = new JSONArray();
            values.add("not-a-point");
            values.add(new JSONObject());
            return values;
        }
        return wrongPrimitive(type);
    }

    private static String objectIdForCommand(
            Command command,
            InputCursor cursor,
            List<Building> buildings,
            List<org.appland.settlers.model.Flag> flags,
            List<org.appland.settlers.model.Road> roads,
            WebsocketApi api,
            String fallbackPlayerId
    ) {
        return switch (command) {
            case REMOVE_ROAD -> chooseValidId(api, org.appland.settlers.model.Road.class, cursor,
                    IdManager.idManager.getId(roads.get(cursor.choose(roads.size()))));
            case REMOVE_FLAG, FLAG_DEBUG_INFORMATION -> chooseValidId(api, org.appland.settlers.model.Flag.class, cursor,
                    IdManager.idManager.getId(flags.get(cursor.choose(flags.size()))));
            case REMOVE_BUILDING, START_DETAILED_MONITORING, STOP_DETAILED_MONITORING -> chooseValidId(api, Building.class, cursor,
                    buildings.isEmpty() ? fallbackPlayerId
                            : IdManager.idManager.getId(buildings.get(cursor.choose(buildings.size()))));
            default -> chooseValidId(api, Player.class, cursor, fallbackPlayerId);
        };
    }

    private static String chooseValidId(WebsocketApi api, Class<?> type, InputCursor cursor, String fallback) {
        var ids = api.getValidIds(type);

        return ids.isEmpty() ? fallback : ids.get(cursor.choose(ids.size()));
    }

    private static boolean needsBuilding(Command command) {
        return switch (command) {
            case BLOCK_MATERIAL, ALLOW_MATERIAL, SEND_OUT_MATERIAL, STOP_SENDING_OUT_MATERIAL,
                    CANCEL_EVACUATION, DISABLE_PROMOTIONS, ENABLE_PROMOTIONS, PAUSE_PRODUCTION,
                    RESUME_PRODUCTION, EVACUATE_HOUSE, ATTACK_HOUSE, UPGRADE, REMOVE_BUILDING -> true;
            default -> false;
        };
    }

    private static boolean needsStorehouse(Command command) {
        return command == Command.BLOCK_MATERIAL
                || command == Command.ALLOW_MATERIAL
                || command == Command.SEND_OUT_MATERIAL
                || command == Command.STOP_SENDING_OUT_MATERIAL;
    }

    private static boolean needsPlayerSession(Command command) {
        return command == Command.GET_SOLDIERS_AVAILABLE_FOR_ATTACK
                || command == Command.GET_POPULATE_MILITARY_FAR_FROM_BORDER
                || command == Command.GET_POPULATE_MILITARY_CLOSER_TO_BORDER
                || command == Command.GET_POPULATE_MILITARY_CLOSE_TO_BORDER
                || command == Command.GET_DEFENSE_FROM_SURROUNDING_BUILDINGS
                || command == Command.GET_DEFENSE_STRENGTH
                || command == Command.GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING;
    }

    private static JSONArray messageIds(InputCursor cursor, Player player) {
        var ids = new JSONArray();
        var messages = player.getMessages();
        if (!messages.isEmpty() && cursor.readOrZero() % 2 == 0) {
            ids.add(IdManager.idManager.getId(messages.get(cursor.choose(messages.size()))));
        }
        return ids;
    }

    private static JSONArray playerIds(List<Player> players) {
        var ids = new JSONArray();
        players.forEach(player -> ids.add(IdManager.idManager.getId(player)));
        return ids;
    }

    private static String messageId(InputCursor cursor, Player player, String fallback) {
        var messages = player.getMessages();
        if (messages.isEmpty()) {
            return fallback;
        }
        return IdManager.idManager.getId(messages.get(cursor.choose(messages.size())));
    }

    private static Point choosePoint(InputCursor cursor, List<Point> points) {
        if (points.isEmpty()) {
            return new Point(0, 0);
        }
        return points.get(cursor.choose(points.size()));
    }

    private static JSONObject pointJson(Point point) {
        var json = new JSONObject();
        json.put("x", (long) point.x);
        json.put("y", (long) point.y);
        return json;
    }

    private static JSONArray pointsJson(Point first, Point second) {
        var points = new JSONArray();
        points.add(pointJson(first));
        points.add(pointJson(second));
        return points;
    }

    private static JSONArray pointsJson(List<Point> road) {
        var points = new JSONArray();
        road.forEach(point -> points.add(pointJson(point)));
        return points;
    }

    private static Session createSession() {
        var remote = (RemoteEndpoint.Async) Proxy.newProxyInstance(
                RemoteEndpoint.Async.class.getClassLoader(),
                new Class<?>[]{RemoteEndpoint.Async.class},
                (proxy, method, args) -> null
        );

        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getName().equals("getAsyncRemote")) {
                return remote;
            }
            if (method.getName().equals("hashCode")) {
                return System.identityHashCode(proxy);
            }
            if (method.getName().equals("equals")) {
                return proxy == args[0];
            }
            if (method.getName().equals("toString")) {
                return "FuzzWebSocketSession";
            }
            return null;
        };

        return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class<?>[]{Session.class},
                handler
        );
    }

    private static final class SessionPool {
        private final WebsocketApi api;
        private final List<Session> sessions = new ArrayList<>();
        private final Set<Session> openSessions = new HashSet<>();

        private SessionPool(WebsocketApi api) {
            this.api = api;
            addSession();
        }

        private List<Session> sessions() {
            return sessions.stream().filter(openSessions::contains).toList();
        }

        private void dispatch(Command command, JSONObject message, int lifecycleMode, GameResource game) throws Exception {
            int index = lifecycleMode % sessions.size();

            switch (lifecycleMode) {
                case 0 -> {
                    ensureOpen(index);
                    send(sessions.get(index), command, message, game);
                }
                case 1 -> {
                    ensureSecondSession();
                    ensureOpen(1);
                    send(sessions.get(1), command, message, game);
                }
                case 2 -> {
                    reopen(index);
                    send(sessions.get(index), command, message, game);
                }
                case 3 -> {
                    ensureOpen(index);
                    send(sessions.get(index), command, message, game);
                    close(index);
                }
                case 4 -> {
                    ensureOpen(index);
                    var session = sessions.get(index);
                    signalErrorUnlessAlreadyReported(session, send(session, command, message, game));
                    close(index);
                }
                case 5 -> {
                    ensureSecondSession();
                    ensureOpen(0);
                    ensureOpen(1);
                    send(sessions.get(0), command, message, game);
                    send(sessions.get(1), command, message, game);
                }
                case 6 -> {
                    ensureOpen(index);
                    send(sessions.get(index), command, message, game);
                    send(sessions.get(index), command, message, game);
                }
                case 7 -> {
                    ensureOpen(index);
                    send(sessions.get(index), command, message, game);
                    var pairedCommand = pairedSubscription(command);
                    if (pairedCommand != null) {
                        var pairedMessage = new JSONObject(message);
                        pairedMessage.put("command", pairedCommand.name());
                        send(sessions.get(index), pairedCommand, pairedMessage, game);
                    } else {
                        close(index);
                        reopen(index);
                        send(sessions.get(index), command, message, game);
                    }
                }
                case 8 -> {
                    reopen(index);
                    send(sessions.get(index), command, message, game);
                    close(index);
                }
                case 9 -> {
                    reopen(index);
                    api.onError(sessions.get(index), new IllegalStateException("fuzzed websocket error"));
                    close(index);
                }
                case 10 -> {
                    ensureOpen(index);
                    var session = sessions.get(index);
                    signalErrorUnlessAlreadyReported(session, send(session, command, message, game));
                    close(index);
                    reopen(index);
                    send(sessions.get(index), command, message, game);
                }
                case 11 -> {
                    ensureOpen(index);
                    close(index);
                    reopen(index);
                    var session = sessions.get(index);
                    signalErrorUnlessAlreadyReported(session, send(session, command, message, game));
                    close(index);
                }
                default -> throw new IllegalStateException("Unexpected lifecycle mode");
            }
        }

        private boolean send(Session session, Command command, JSONObject message, GameResource game) throws Exception {
            try {
                if (needsPlayerSession(command)) {
                    var monitorMessage = new JSONObject();
                    monitorMessage.put("command", Command.START_MONITORING_GAME.name());
                    monitorMessage.put("requestId", 0L);
                    monitorMessage.put("gameId", IdManager.idManager.getId(game));
                    monitorMessage.put("playerId", message.get("playerId"));
                    api.onMessage(session, monitorMessage.toJSONString());
                }
                api.onMessage(session, message.toJSONString());
                return false;
            } catch (Exception exception) {
                api.onError(session, exception);
                if (!(exception instanceof InvalidUserActionException)
                        && !(exception.getCause() instanceof InvalidUserActionException)) {
                    throw exception;
                }
                return true;
            }
        }

        private void signalErrorUnlessAlreadyReported(Session session, boolean alreadyReported) {
            if (!alreadyReported) {
                api.onError(session, new IllegalStateException("fuzzed websocket error"));
            }
        }

        private void addSession() {
            var session = createSession();
            sessions.add(session);
            openSessions.add(session);
            api.onOpen(session, (EndpointConfig) null);
        }

        private void ensureSecondSession() {
            if (sessions.size() < 2) {
                addSession();
            }
        }

        private void ensureOpen(int index) {
            if (!openSessions.contains(sessions.get(index))) {
                reopen(index);
            }
        }

        private void close(int index) {
            var session = sessions.get(index);
            if (openSessions.remove(session)) {
                api.onClose(session);
            }
        }

        private void reopen(int index) {
            close(index);
            var session = createSession();
            sessions.set(index, session);
            openSessions.add(session);
            api.onOpen(session, (EndpointConfig) null);
        }

        private void closeAll() {
            new ArrayList<>(openSessions).forEach(api::onClose);
            openSessions.clear();
        }
    }

    private static Command pairedSubscription(Command command) {
        return switch (command) {
            case LISTEN_TO_PLAYER -> Command.STOP_LISTENING_TO_PLAYER;
            case STOP_LISTENING_TO_PLAYER -> Command.LISTEN_TO_PLAYER;
            case LISTEN_TO_STATISTICS -> Command.STOP_LISTENING_TO_STATISTICS;
            case STOP_LISTENING_TO_STATISTICS -> Command.LISTEN_TO_STATISTICS;
            case LISTEN_TO_GAME_LIST -> Command.STOP_LISTENING_TO_GAME_LIST;
            case STOP_LISTENING_TO_GAME_LIST -> Command.LISTEN_TO_GAME_LIST;
            case LISTEN_TO_GAME_INFO -> Command.STOP_LISTENING_TO_GAME_INFO;
            case STOP_LISTENING_TO_GAME_INFO -> Command.LISTEN_TO_GAME_INFO;
            default -> null;
        };
    }

    private static void resetPreviousInput() {
        if (previousApi != null) {
            previousSessions.forEach(previousApi::onClose);
        }
        for (var game : new ArrayList<>(GAME_RESOURCES.getGames())) {
            GameTicker.GAME_TICKER.stopGame(game);
            GAME_RESOURCES.removeGame(game);
            for (var player : new ArrayList<>(game.getPlayers())) {
                game.removePlayer(player);
            }
        }
        previousApi = null;
        previousSessions = new ArrayList<>();
    }

    private static final class InputCursor {
        private final byte[] bytes;
        private int position;

        private InputCursor(byte[] bytes) {
            this.bytes = bytes;
        }

        private int read() {
            return position < bytes.length ? Byte.toUnsignedInt(bytes[position++]) : -1;
        }

        private boolean hasRemaining() {
            return position < bytes.length;
        }

        private void rewind() {
            position = 0;
        }

        private int readOrZero() {
            var value = read();
            return value < 0 ? 0 : value;
        }

        private int choose(int count) {
            return readOrZero() % count;
        }
    }
}

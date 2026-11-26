package org.appland.settlers.rest.resource;

import jakarta.websocket.EndpointConfig;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.appland.settlers.assets.CompassDirection;
import org.appland.settlers.assets.Nation;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.maps.MapLoader;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.TransportCategory;
import org.appland.settlers.model.actors.Rank;
import org.appland.settlers.model.actors.Ship;
import org.appland.settlers.model.buildings.Building;
import org.appland.settlers.model.buildings.Harbor;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Shipyard;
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
import java.util.function.Predicate;

import static org.appland.settlers.rest.resource.GameResources.GAME_RESOURCES;

/** Drives the WebSocket command API from AFL/Kelinci input bytes. */
public final class SettlersWebsocketDriver {

    private static final String MAP_FILE_PATH = System.getenv().getOrDefault(
            "SETTLERS_MODEL_MAP",
            "maps/WORLDS/UNTITLED.SWD"
    );
    private static final int[] FUZZ_INPUT_HEADER_MAGIC = {0xff, 0x57, 0x53};
    private static final int[] GAME_TICKS_PER_STEP_SELECTOR = {0, 1, 2, 4, 8, 16};
    private static final int MESSAGE_MUTATION_MODE_COUNT = 10;
    private static final int SESSION_LIFECYCLE_MODE_COUNT = 12;
    private static final Command[] FUZZABLE_COMMANDS = Arrays.stream(Command.values())
            .filter(command -> command != Command.CLEAR_GAME
                    && command != Command.SET_GAME
                    && command != Command.SET_SELF_PLAYER)
            .toArray(Command[]::new);
    private static final List<String> BUILDING_TYPE_NAMES = List.of(
            "Armory", "Bakery", "Barracks", "Brewery", "Catapult", "CoalMine", "DonkeyFarm", "Farm",
            "Fishery", "ForesterHut", "Fortress", "GoldMine", "GraniteMine", "GuardHouse", "Headquarter",
            "HunterHut", "IronMine", "IronSmelter", "Metalworks", "Mill", "Mint", "PigFarm", "Quarry",
            "Sawmill", "SlaughterHouse", "Storehouse", "WatchTower", "Well", "Woodcutter"
    );
    private static final MapLoader MAP_LOADER = new MapLoader();

    private static WebsocketApi previousWebsocketApi;
    private static List<Session> previousOpenSessions = List.of();

    private SettlersWebsocketDriver() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Expected one fuzz input file path.");
        }

        var originalOut = System.out;
        try (var quiet = new PrintStream(OutputStream.nullOutputStream())) {
            System.setOut(quiet);
            cleanUpPreviousInput();
            IdManager.idManager.clear();

            try (var input = new FileInputStream(args[0])) {
                runInput(input);
            }
        } finally {
            System.setOut(originalOut);
        }
    }

    private static void runInput(InputStream inputStream) throws Exception {
        var input = new FuzzingInput(inputStream.readAllBytes());
        var inputHeader = InputHeader.read(input);
        if (inputHeader == null) {
            return;
        }

        var mapFile = MAP_LOADER.loadMapFromFile(MAP_FILE_PATH);
        var gameScenario = createGameScenario(mapFile, inputHeader.placeHeadquarters());
        var websocketApi = new WebsocketApi();
        var sessionPool = new WebSocketSessionPool(websocketApi);
        previousWebsocketApi = websocketApi;
        previousOpenSessions = sessionPool.activeSessions();

        try {
            runCommands(input, inputHeader, gameScenario, websocketApi, sessionPool);
        } finally {
            sessionPool.closeAllOpenSessions();
            previousWebsocketApi = null;
            previousOpenSessions = List.of();
        }
    }

    private static GameScenario createGameScenario(MapFile mapFile, boolean placeHeadquarters)
            throws Exception {
        var jsonUtils = new JsonUtils(IdManager.idManager);
        var gameResource = new GameResource(jsonUtils);
        gameResource.setName("Fuzz game");
        gameResource.setMap(mapFile);

        var players = new ArrayList<Player>();
        for (int playerIndex = 0; playerIndex < mapFile.getStartingPoints().size(); playerIndex++) {
            players.add(new Player(
                    "Player " + playerIndex,
                    PlayerColor.values()[playerIndex % PlayerColor.values().length],
                    Nation.ROMANS,
                    PlayerType.HUMAN
            ));
        }

        gameResource.setPlayers(players);
        gameResource.createGameMap();
        GAME_RESOURCES.addGame(gameResource);
        var gameId = IdManager.idManager.getId(gameResource);

        if (placeHeadquarters) {
            placeStartingHeadquarters(gameResource.getGameMap(), players);
        }

        return new GameScenario(gameResource, List.copyOf(players), mapFile, gameId);
    }

    private static void runCommands(
            FuzzingInput input,
            InputHeader inputHeader,
            GameScenario gameScenario,
            WebsocketApi websocketApi,
            WebSocketSessionPool sessionPool
    ) throws Exception {
        var messageContext = new CommandMessageContext(
                gameScenario.gameResource(),
                gameScenario.players(),
                gameScenario.mapFile(),
                websocketApi,
                inputHeader.actionPointMode()
        );
        int commandSelector = inputHeader.firstCommandSelector();

        while (commandSelector >= 0) {
            var command = FUZZABLE_COMMANDS[commandSelector % FUZZABLE_COMMANDS.length];
            var map = gameScenario.gameResource().getGameMap();
            var message = createCommandMessage(command, input, map, messageContext);
            int scenarioByte = input.readOrZero();
            int gameStepSelector = input.readOrZero();

            if (message != null) {
                int messageMutationMode = (scenarioByte & 0x0f) % MESSAGE_MUTATION_MODE_COUNT;
                int sessionLifecycleMode = (scenarioByte >>> 3) % SESSION_LIFECYCLE_MODE_COUNT;
                mutateMessage(command, message, messageMutationMode, websocketApi, input);
                sessionPool.applyLifecycle(command, message, sessionLifecycleMode, gameScenario.gameResource());
            }

            websocketApi.stepGameForward(
                    GAME_TICKS_PER_STEP_SELECTOR[gameStepSelector % GAME_TICKS_PER_STEP_SELECTOR.length],
                    gameScenario.gameId()
            );
            commandSelector = input.read();
        }
    }

    private static void placeStartingHeadquarters(GameMap map, List<Player> players) throws InvalidUserActionException {
        for (int i = 0; i < Math.min(map.getStartingPoints().size(), players.size()); i++) {
            var headquarters = map.placeBuilding(new Headquarter(players.get(i)), map.getStartingPoints().get(i));
            headquarters.setInitialResources(ResourceLevel.MEDIUM);
        }
    }

    private static List<Point> legalActionPoints(
            Command command,
            GameMap map,
            Player player,
            String buildingType,
            List<Flag> flags
    ) {
        if (command == Command.PLACE_FLAG || command == Command.PLACE_FLAG_AND_ROAD) {
            return sortPoints(map.getAvailableFlagPoints(player));
        }
        if (command == Command.PLACE_BUILDING) {
            if (buildingType != null && buildingType.endsWith("Mine")) {
                return sortPoints(map.getAvailableMinePoints(player));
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
            return sortPoints(housePoints);
        }
        if (command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST) {
            var ownedFlags = flags.stream().filter(flag -> flag.getPlayer().equals(player))
                    .map(Flag::getPosition).toList();
            return ownedFlags.isEmpty()
                    ? flags.stream().map(Flag::getPosition).toList()
                    : ownedFlags;
        }
        if (command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION || command == Command.FIND_NEW_ROAD) {
            var ownedFlags = flags.stream().filter(flag -> flag.getPlayer().equals(player))
                    .map(Flag::getPosition).toList();
            if (ownedFlags.size() >= 2) {
                return ownedFlags;
            }
            if (!ownedFlags.isEmpty()) {
                try {
                    var points = new ArrayList<Point>(ownedFlags);
                    points.addAll(map.getPossibleAdjacentRoadConnectionsIncludingEndpoints(player, ownedFlags.getFirst()));
                    return sortPoints(points);
                } catch (InvalidUserActionException ignored) {
                    return ownedFlags;
                }
            }
            return ownedFlags;
        }
        return List.of();
    }

    private static List<Point> sortPoints(Collection<Point> points) {
        return points.stream().sorted(Comparator.comparingInt((Point point) -> point.y)
                .thenComparingInt(point -> point.x)).toList();
    }

    private static Point chooseActionPoint(
            FuzzingInput input,
            List<Point> arbitraryPoints,
            List<Point> legalPoints,
            int actionPointMode
    ) {
        if (actionPointMode == 0 || legalPoints.isEmpty()
                || (actionPointMode == 2 && input.readOrZero() % 2 == 0)) {
            return choosePoint(input, arbitraryPoints);
        }
        return legalPoints.get(input.choose(legalPoints.size()));
    }

    private static boolean requiresLegalActionPoints(Command command) {
        return command == Command.PLACE_BUILDING || command == Command.PLACE_FLAG
                || command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION
                || command == Command.PLACE_FLAG_AND_ROAD || command == Command.FIND_NEW_ROAD
                || command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST;
    }

    private static List<Point> findLegalRoadPoints(GameMap map, Player player, Point from, Point to) {
        if (from.equals(to)) {
            return List.of();
        }
        try {
            return map.findAutoSelectedRoad(player, from, to, null);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static JSONObject createCommandMessage(
            Command command,
            FuzzingInput input,
            GameMap map,
            CommandMessageContext context
    ) {
        var values = selectCommandMessageValues(command, input, map, context);
        if (values == null) {
            return null;
        }

        var player = values.player();
        var buildingType = values.buildingType();
        var actionPoint = values.actionPoint();
        var gameId = values.gameId();
        var playerId = values.playerId();
        var mapId = values.mapId();
        var houseId = values.houseId();
        var objectId = values.objectId();
        var flagId = values.flagId();
        var destinationPoint = values.destinationPoint();
        var pointsJson = values.pointsJson();
        var chatRoomId = values.chatRoomId();
        var chatRoomIds = values.chatRoomIds();

        var requestMessage = new JSONObject();
        requestMessage.put("command", command.name());
        requestMessage.put("requestId", values.requestId());

        switch (command) {
            case BLOCK_MATERIAL, ALLOW_MATERIAL, SEND_OUT_MATERIAL, STOP_SENDING_OUT_MATERIAL -> {
                requestMessage.put("houseId", houseId);
                requestMessage.put("material", Material.values()[input.choose(Material.values().length)].name());
            }
            case LISTEN_TO_PLAYER, STOP_LISTENING_TO_PLAYER, GET_TRANSPORT_PRIORITY,
                    LISTEN_TO_STATISTICS, STOP_LISTENING_TO_STATISTICS, GET_TOOL_PRODUCTION_PRIORITIES,
                    GET_SOLDIERS_AVAILABLE_FOR_ATTACK, GET_POPULATE_MILITARY_FAR_FROM_BORDER,
                    GET_POPULATE_MILITARY_CLOSER_TO_BORDER, GET_POPULATE_MILITARY_CLOSE_TO_BORDER,
                    GET_MILITARY_SETTINGS, GET_DEFENSE_FROM_SURROUNDING_BUILDINGS, GET_DEFENSE_STRENGTH,
                    GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING, GET_IRON_BAR_QUOTAS,
                    GET_WATER_QUOTAS, GET_WHEAT_QUOTAS, GET_FOOD_QUOTAS, GET_COAL_QUOTAS ->
                    requestMessage.put("playerId", playerId);
            case GET_STATISTICS -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("playerId", playerId);
            }
            case GET_TERRAIN, GET_MAP, GET_MAP_WITH_TERRAIN -> requestMessage.put("mapId", mapId);
            case SET_TRANSPORT_PRIORITY -> {
                requestMessage.put("playerId", playerId);
                var category = TransportCategory.values()[input.choose(TransportCategory.values().length)];
                requestMessage.put("category", category.name());
                requestMessage.put("priority", (long) input.readOrZero());
            }
            case CANCEL_EVACUATION, DISABLE_PROMOTIONS, ENABLE_PROMOTIONS, PAUSE_PRODUCTION,
                    RESUME_PRODUCTION, EVACUATE_HOUSE, UPGRADE -> requestMessage.put("houseId", houseId);
            case DELETE_GAME, START_GAME, LISTEN_TO_GAME_INFO, STOP_LISTENING_TO_GAME_INFO,
                    PAUSE_GAME, RESUME_GAME, GET_GAME_INFORMATION -> requestMessage.put("gameId", gameId);
            case FIND_NEW_ROAD -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("from", toPointJson(actionPoint));
                requestMessage.put("to", toPointJson(destinationPoint));
                requestMessage.put("avoid", pointsJson);
            }
            case ATTACK_HOUSE -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("houseId", houseId);
                requestMessage.put("attackers", (long) input.readOrZero());
                requestMessage.put("attackType", AttackStrength.values()[input.choose(AttackStrength.values().length)].name());
            }
            case SET_TOOL_PRODUCTION_PRIORITY -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("tool", Material.values()[input.choose(Material.values().length)].name());
                requestMessage.put("priority", (long) input.readOrZero());
            }
            case GET_CHAT_HISTORY_FOR_ROOMS -> requestMessage.put("roomIds", chatRoomIds);
            case GET_CHAT_HISTORY_FOR_ROOM -> requestMessage.put("roomId", chatRoomId);
            case LISTEN_TO_CHAT_MESSAGES -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("roomIds", chatRoomIds);
            }
            case SEND_CHAT_MESSAGE_TO_ROOM -> {
                requestMessage.put("roomId", chatRoomId);
                requestMessage.put("text", "fuzz");
                requestMessage.put("from", playerId);
            }
            case SET_CHEATING_ON_OFF -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("cheatingEnabled", input.readOrZero() % 2 == 0);
            }
            case LISTEN_TO_GAME_LIST, STOP_LISTENING_TO_GAME_LIST, GET_MAPS,
                    GET_MAPS_WITH_TERRAIN, GET_GAMES -> { }
            case START_MONITORING_GAME -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("playerId", playerId);
            }
            case CREATE_GAME -> {
                requestMessage.put("name", "Fuzz game");
                requestMessage.put("players", allPlayerIds(context.players()));
            }
            case UPDATE_PLAYER -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("name", "Fuzz player");
                requestMessage.put("color", PlayerColor.values()[input.choose(PlayerColor.values().length)].name());
                requestMessage.put("nation", Nation.ROMANS.name());
            }
            case REMOVE_PLAYER -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("playerId", playerId);
            }
            case CREATE_PLAYER -> {
                requestMessage.put("name", "Fuzz player");
                requestMessage.put("color", PlayerColor.values()[input.choose(PlayerColor.values().length)].name());
                requestMessage.put("nation", Nation.ROMANS.name());
                requestMessage.put("type", PlayerType.values()[input.choose(PlayerType.values().length)].name());
            }
            case ADD_PLAYER_TO_GAME -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("gameId", gameId);
            }
            case SET_OTHERS_CAN_JOIN -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("othersCanJoin", input.readOrZero() % 2 == 0);
            }
            case SET_MAP -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("mapId", mapId);
            }
            case SET_INITIAL_RESOURCES -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("resources", ResourceLevel.MEDIUM.name());
            }
            case SET_GAME_NAME -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("name", "Fuzz game");
            }
            case FLAG_DEBUG_INFORMATION -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("flagId", flagId);
            }
            case SET_SOLDIERS_AVAILABLE_FOR_ATTACK -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("amount", (long) input.readOrZero());
            }
            case SET_MILITARY_POPULATION_CLOSE_TO_BORDER, SET_MILITARY_POPULATION_CLOSER_TO_BORDER,
                    SET_MILITARY_POPULATION_FAR_FROM_BORDER -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("population", (long) input.readOrZero());
            }
            case SET_GAME_SPEED -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("speed", "NORMAL");
            }
            case SET_DEFENSE_FROM_SURROUNDING_BUILDINGS, SET_DEFENSE_STRENGTH,
                    SET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("strength", (long) input.readOrZero());
            }
            case SET_IRON_BAR_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("armory", (long) input.readOrZero());
                requestMessage.put("metalworks", (long) input.readOrZero());
            }
            case SET_PLANK_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("construction", (long) input.readOrZero());
                requestMessage.put("shipyard", (long) input.readOrZero());
                requestMessage.put("metalworks", (long) input.readOrZero());
            }
            case SET_WATER_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("donkeyFarm", (long) input.readOrZero());
                requestMessage.put("pigFarm", (long) input.readOrZero());
                requestMessage.put("bakery", (long) input.readOrZero());
                requestMessage.put("brewery", (long) input.readOrZero());
            }
            case SET_WHEAT_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("donkeyFarm", (long) input.readOrZero());
                requestMessage.put("pigFarm", (long) input.readOrZero());
                requestMessage.put("mill", (long) input.readOrZero());
                requestMessage.put("brewery", (long) input.readOrZero());
            }
            case SET_FOOD_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("ironMine", (long) input.readOrZero());
                requestMessage.put("coalMine", (long) input.readOrZero());
                requestMessage.put("goldMine", (long) input.readOrZero());
                requestMessage.put("graniteMine", (long) input.readOrZero());
            }
            case SET_COAL_QUOTAS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("mint", (long) input.readOrZero());
                requestMessage.put("armory", (long) input.readOrZero());
                requestMessage.put("ironSmelter", (long) input.readOrZero());
            }
            case REMOVE_MESSAGES -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("messageIds", selectMessageIds(input, player));
            }
            case REMOVE_MESSAGE -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("messageId", selectMessageId(input, player, playerId));
            }
            case START_DETAILED_MONITORING, STOP_DETAILED_MONITORING -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("id", objectId);
            }
            case SET_RESERVED_IN_HEADQUARTERS -> {
                requestMessage.put("playerId", playerId);
                for (var rank : Rank.values()) {
                    requestMessage.put(rank.name().toUpperCase(), (long) input.readOrZero());
                }
            }
            case INFORMATION_ON_POINTS -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("points", pointsJson);
            }
            case FULL_SYNC -> {
                requestMessage.put("gameId", gameId);
                requestMessage.put("playerId", playerId);
            }
            case CALL_SCOUT, CALL_GEOLOGIST -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("point", toPointJson(actionPoint));
            }
            case PLACE_BUILDING -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("x", (long) actionPoint.x);
                requestMessage.put("y", (long) actionPoint.y);
                requestMessage.put("type", buildingType);
            }
            case PLACE_ROAD -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("road", pointsJson);
            }
            case PLACE_CONNECTION -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("points", pointsJson);
            }
            case PLACE_FLAG -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("flag", toPointJson(actionPoint));
            }
            case PLACE_FLAG_AND_ROAD -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("flag", toPointJson(actionPoint));
                requestMessage.put("road", pointsJson);
            }
            case REMOVE_ROAD, REMOVE_FLAG, REMOVE_BUILDING -> requestMessage.put("id", objectId);
            case MARK_GAME_MESSAGES_READ -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("messageIds", selectMessageIds(input, player));
            }
            case CHEAT -> {
                requestMessage.put("playerId", playerId);
                requestMessage.put("cheatCode", input.readOrZero() % 2 == 0 ? "GIVE_ME_SOME_MORE" : "SHOW_ME_THE_WORLD");
            }
            case PREPARE_FOR_EXPEDITION -> requestMessage.put("houseId", houseId);
            case START_EXPEDITION -> {
                requestMessage.put("shipId", objectId);
                requestMessage.put("direction", CompassDirection.values()[input.choose(CompassDirection.values().length)].name());
            }
            case PRODUCE_SHIPS -> {
                requestMessage.put("shipyardId", houseId);
                requestMessage.put("shouldProduceShips", input.readOrZero() % 2 == 0);
            }
            case CLEAR_GAME, SET_GAME, SET_SELF_PLAYER ->
                    throw new IllegalArgumentException("Unsupported fuzz command: " + command);
        }

        return requestMessage;
    }

    private static CommandMessageValues selectCommandMessageValues(
            Command command,
            FuzzingInput input,
            GameMap map,
            CommandMessageContext context
    ) {
        var gameResource = context.gameResource();
        var players = context.players();
        var mapFile = context.mapFile();
        var websocketApi = context.websocketApi();
        int actionPointMode = context.actionPointMode();
        var buildings = map.getBuildings();
        var flags = map.getFlags();
        var roads = map.getRoads();
        var mapPoints = new ArrayList<>(map.getPointsInMap());
        var player = players.get(input.choose(players.size()));

        if ((command == Command.CALL_SCOUT || command == Command.CALL_GEOLOGIST) && flags.isEmpty()) {
            return null;
        }

        var buildingType = command == Command.PLACE_BUILDING
                ? BUILDING_TYPE_NAMES.get(input.choose(BUILDING_TYPE_NAMES.size()))
                : null;
        var legalPoints = legalActionPoints(command, map, player, buildingType, flags);
        if (actionPointMode == 1 && requiresLegalActionPoints(command) && legalPoints.isEmpty()) {
            return null;
        }

        var actionPoint = chooseActionPoint(input, mapPoints, legalPoints, actionPointMode);
        var gameId = chooseRegisteredId(websocketApi, GameResource.class, input,
                IdManager.idManager.getId(gameResource));
        var playerId = chooseRegisteredId(websocketApi, Player.class, input, IdManager.idManager.getId(player));

        var buildingIdType = buildingIdType(command);
        var commandBuildings = buildings.stream().filter(buildingIdType::isInstance).toList();

        if ((requiresBuilding(command) && commandBuildings.isEmpty())
                || (command == Command.FLAG_DEBUG_INFORMATION && flags.isEmpty())
                || (command == Command.REMOVE_ROAD && roads.isEmpty())
                || (command == Command.REMOVE_FLAG && flags.isEmpty())
                || (command == Command.REMOVE_BUILDING && buildings.isEmpty())
                || (command == Command.REMOVE_MESSAGE && player.getMessages().isEmpty())
                || (command == Command.START_EXPEDITION && map.getShips().isEmpty())) {
            return null;
        }

        long requestId = input.readOrZero();
        var mapId = chooseRegisteredId(websocketApi, MapFile.class, input, IdManager.idManager.getId(mapFile));
        var selectedBuilding = commandBuildings.isEmpty()
                ? null
                : commandBuildings.get(input.choose(commandBuildings.size()));
        var fallbackHouseId = selectedBuilding == null ? playerId : IdManager.idManager.getId(selectedBuilding);
        var houseId = chooseRegisteredId(websocketApi, buildingIdType, input, fallbackHouseId);
        var objectId = selectObjectIdForCommand(command, input, map, buildings, flags, roads, websocketApi, playerId);
        var fallbackFlagId = flags.isEmpty()
                ? playerId
                : IdManager.idManager.getId(flags.get(input.choose(flags.size())));
        var flagId = chooseRegisteredId(websocketApi, Flag.class, input, fallbackFlagId);
        var destinationPoint = chooseActionPoint(input, mapPoints, legalPoints, actionPointMode);

        if (command == Command.PLACE_FLAG_AND_ROAD && actionPointMode != 0) {
            destinationPoint = flags.stream()
                    .filter(flag -> flag.getPlayer().equals(player))
                    .map(Flag::getPosition)
                    .findFirst()
                    .orElse(destinationPoint);
        }

        var pointsJson = command == Command.PLACE_FLAG_AND_ROAD && actionPointMode != 0
                ? toPointsJson(destinationPoint, actionPoint)
                : toPointsJson(actionPoint, destinationPoint);
        if (actionPointMode != 0 && (command == Command.PLACE_ROAD || command == Command.PLACE_CONNECTION
                || command == Command.PLACE_FLAG_AND_ROAD)) {
            var legalRoadPoints = findLegalRoadPoints(map, player, destinationPoint, actionPoint);
            if (!legalRoadPoints.isEmpty()) {
                pointsJson = toPointsJson(legalRoadPoints);
            }
        }

        var chatRoomId = "game-" + gameId;
        var chatRoomIds = new JSONArray();
        chatRoomIds.add(chatRoomId);

        return new CommandMessageValues(
                player, buildingType, actionPoint, gameId, playerId, mapId, houseId, objectId,
                flagId, destinationPoint, pointsJson, chatRoomId, chatRoomIds, requestId
        );
    }

    private static void mutateMessage(
            Command command,
            JSONObject message,
            int mutationMode,
            WebsocketApi websocketApi,
            FuzzingInput input
    ) {
        if (mutationMode == 0) {
            return;
        }

        var definition = Commands.COMMANDS.get(command);
        var parameters = definition == null ? List.<WebsocketApi.Parameter>of()
                : definition.parameters().stream().sorted(Comparator.comparing(WebsocketApi.Parameter::name)).toList();

        switch (mutationMode) {
            case 1 -> {
                var parameter = chooseParameter(input, parameters, candidate -> !candidate.name().equals("requestId"));
                if (parameter == null && !parameters.isEmpty()) {
                    parameter = parameters.get(input.choose(parameters.size()));
                }
                if (parameter != null) {
                    message.remove(parameter.name());
                }
            }
            case 2 -> {
                var parameter = chooseParameter(input, parameters, candidate -> !candidate.name().equals("requestId"));
                if (parameter != null) {
                    message.put(parameter.name(), null);
                }
            }
            case 3 -> {
                var parameter = chooseParameter(input, parameters,
                        candidate -> candidate.validationType() != WebsocketApi.ValidationType.BY_ID);
                if (parameter == null && !parameters.isEmpty()) {
                    parameter = parameters.get(input.choose(parameters.size()));
                }
                if (parameter != null) {
                    message.put(parameter.name(), wrongTypeValue(parameter.type()));
                }
            }
            case 4 -> {
                var parameter = chooseParameter(input, parameters,
                        candidate -> candidate.type().isEnum() || candidate.type() == String.class);
                if (parameter != null) {
                    message.put(parameter.name(), invalidEnumValue(parameter.type()));
                }
            }
            case 5 -> {
                var parameter = chooseParameter(input, parameters,
                        candidate -> candidate.type() == Point.class
                                || List.class.isAssignableFrom(candidate.type())
                                || JSONArray.class.isAssignableFrom(candidate.type()));
                if (parameter != null) {
                    message.put(parameter.name(), malformedStructuredValue(parameter.type()));
                }
            }
            case 6 -> message.put("unexpectedField", List.of("fuzz", 1L));
            case 7 -> message.remove("requestId");
            case 8 -> {
                var parameter = chooseParameter(input, parameters,
                        candidate -> candidate.validationType() == WebsocketApi.ValidationType.BY_ID);
                if (parameter != null) {
                    var wrongTypeIds = websocketApi.getValidIds(Object.class).stream()
                            .filter(id -> {
                                var referencedObject = IdManager.idManager.getObject(id);
                                return referencedObject != null && !parameter.type().isInstance(referencedObject);
                            })
                            .toList();
                    if (!wrongTypeIds.isEmpty()) {
                        message.put(parameter.name(), wrongTypeIds.get(input.choose(wrongTypeIds.size())));
                    }
                }
            }
            case 9 -> {
                var parameter = chooseParameter(input, parameters,
                        candidate -> candidate.validationType() == WebsocketApi.ValidationType.BY_ID);
                if (parameter != null) {
                    var missingId = Long.toString((long) Integer.MAX_VALUE + 1 + input.readOrZero());
                    message.put(parameter.name(), missingId);
                }
            }
            default -> { }
        }
    }

    private static WebsocketApi.Parameter chooseParameter(
            FuzzingInput input,
            List<WebsocketApi.Parameter> parameters,
            Predicate<WebsocketApi.Parameter> condition
    ) {
        var candidates = parameters.stream().filter(condition).toList();
        return candidates.isEmpty() ? null : candidates.get(input.choose(candidates.size()));
    }

    private static Object wrongTypeValue(Class<?> type) {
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

    private static Object invalidEnumValue(Class<?> type) {
        return type.isEnum() || type == String.class ? "NO_SUCH_ENUM_VALUE" : wrongTypeValue(type);
    }

    private static Object malformedStructuredValue(Class<?> type) {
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
        return wrongTypeValue(type);
    }

    private static String selectObjectIdForCommand(
            Command command,
            FuzzingInput input,
            GameMap map,
            List<Building> buildings,
            List<Flag> flags,
            List<Road> roads,
            WebsocketApi websocketApi,
            String fallbackPlayerId
    ) {
        return switch (command) {
            case REMOVE_ROAD -> chooseRegisteredId(websocketApi, Road.class, input,
                    IdManager.idManager.getId(roads.get(input.choose(roads.size()))));
            case REMOVE_FLAG, FLAG_DEBUG_INFORMATION -> chooseRegisteredId(websocketApi, Flag.class, input,
                    IdManager.idManager.getId(flags.get(input.choose(flags.size()))));
            case REMOVE_BUILDING, START_DETAILED_MONITORING, STOP_DETAILED_MONITORING ->
                    chooseRegisteredId(
                            websocketApi,
                            Building.class,
                            input,
                            buildings.isEmpty()
                                    ? fallbackPlayerId
                                    : IdManager.idManager.getId(buildings.get(input.choose(buildings.size())))
                    );
            case START_EXPEDITION -> chooseRegisteredId(
                    websocketApi,
                    Ship.class,
                    input,
                    IdManager.idManager.getId(map.getShips().get(input.choose(map.getShips().size())))
            );
            default -> chooseRegisteredId(websocketApi, Player.class, input, fallbackPlayerId);
        };
    }

    private static String chooseRegisteredId(
            WebsocketApi websocketApi,
            Class<?> type,
            FuzzingInput input,
            String fallback
    ) {
        var ids = websocketApi.getValidIds(type);

        return ids.isEmpty() ? fallback : ids.get(input.choose(ids.size()));
    }

    private static boolean requiresBuilding(Command command) {
        return switch (command) {
            case BLOCK_MATERIAL, ALLOW_MATERIAL, SEND_OUT_MATERIAL, STOP_SENDING_OUT_MATERIAL,
                    CANCEL_EVACUATION, DISABLE_PROMOTIONS, ENABLE_PROMOTIONS, PAUSE_PRODUCTION,
                    RESUME_PRODUCTION, EVACUATE_HOUSE, ATTACK_HOUSE, UPGRADE, REMOVE_BUILDING,
                    PREPARE_FOR_EXPEDITION, PRODUCE_SHIPS -> true;
            default -> false;
        };
    }

    private static Class<? extends Building> buildingIdType(Command command) {
        return switch (command) {
            case BLOCK_MATERIAL, ALLOW_MATERIAL, SEND_OUT_MATERIAL, STOP_SENDING_OUT_MATERIAL -> Storehouse.class;
            case PREPARE_FOR_EXPEDITION -> Harbor.class;
            case PRODUCE_SHIPS -> Shipyard.class;
            default -> Building.class;
        };
    }

    private static boolean requiresPlayerMonitoringSession(Command command) {
        return command == Command.GET_SOLDIERS_AVAILABLE_FOR_ATTACK
                || command == Command.GET_POPULATE_MILITARY_FAR_FROM_BORDER
                || command == Command.GET_POPULATE_MILITARY_CLOSER_TO_BORDER
                || command == Command.GET_POPULATE_MILITARY_CLOSE_TO_BORDER
                || command == Command.GET_DEFENSE_FROM_SURROUNDING_BUILDINGS
                || command == Command.GET_DEFENSE_STRENGTH
                || command == Command.GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING;
    }

    private static JSONArray selectMessageIds(FuzzingInput input, Player player) {
        var ids = new JSONArray();
        var messages = player.getMessages();
        if (!messages.isEmpty() && input.readOrZero() % 2 == 0) {
            ids.add(IdManager.idManager.getId(messages.get(input.choose(messages.size()))));
        }
        return ids;
    }

    private static JSONArray allPlayerIds(List<Player> players) {
        var ids = new JSONArray();
        players.forEach(player -> ids.add(IdManager.idManager.getId(player)));
        return ids;
    }

    private static String selectMessageId(FuzzingInput input, Player player, String fallback) {
        var messages = player.getMessages();
        if (messages.isEmpty()) {
            return fallback;
        }
        return IdManager.idManager.getId(messages.get(input.choose(messages.size())));
    }

    private static Point choosePoint(FuzzingInput input, List<Point> points) {
        if (points.isEmpty()) {
            return new Point(0, 0);
        }
        return points.get(input.choose(points.size()));
    }

    private static JSONObject toPointJson(Point point) {
        var json = new JSONObject();
        json.put("x", (long) point.x);
        json.put("y", (long) point.y);
        return json;
    }

    private static JSONArray toPointsJson(Point first, Point second) {
        var points = new JSONArray();
        points.add(toPointJson(first));
        points.add(toPointJson(second));
        return points;
    }

    private static JSONArray toPointsJson(List<Point> road) {
        var points = new JSONArray();
        road.forEach(point -> points.add(toPointJson(point)));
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

    private static final class WebSocketSessionPool {
        private final WebsocketApi websocketApi;
        private final List<Session> sessionSlots = new ArrayList<>();
        private final Set<Session> openSessions = new HashSet<>();

        private WebSocketSessionPool(WebsocketApi websocketApi) {
            this.websocketApi = websocketApi;
            connectNewSession();
        }

        private List<Session> activeSessions() {
            return sessionSlots.stream().filter(openSessions::contains).toList();
        }

        private void applyLifecycle(
                Command command,
                JSONObject message,
                int sessionLifecycleMode,
                GameResource gameResource
        ) throws Exception {
            int sessionIndex = sessionLifecycleMode % sessionSlots.size();

            switch (sessionLifecycleMode) {
                case 0 -> {
                    ensureOpen(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                }
                case 1 -> {
                    ensureSecondConnection();
                    ensureOpen(1);
                    sendCommand(sessionSlots.get(1), command, message, gameResource);
                }
                case 2 -> {
                    connectReplacement(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                }
                case 3 -> {
                    ensureOpen(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                    closeSession(sessionIndex);
                }
                case 4 -> {
                    ensureOpen(sessionIndex);
                    var session = sessionSlots.get(sessionIndex);
                    reportErrorIfNotReported(session, sendCommand(session, command, message, gameResource));
                    closeSession(sessionIndex);
                }
                case 5 -> {
                    ensureSecondConnection();
                    ensureOpen(0);
                    ensureOpen(1);
                    sendCommand(sessionSlots.get(0), command, message, gameResource);
                    sendCommand(sessionSlots.get(1), command, message, gameResource);
                }
                case 6 -> {
                    ensureOpen(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                }
                case 7 -> {
                    ensureOpen(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                    var pairedCommand = pairedSubscriptionCommand(command);
                    if (pairedCommand != null) {
                        var pairedMessage = new JSONObject(message);
                        pairedMessage.put("command", pairedCommand.name());
                        sendCommand(sessionSlots.get(sessionIndex), pairedCommand, pairedMessage, gameResource);
                    } else {
                        closeSession(sessionIndex);
                        connectReplacement(sessionIndex);
                        sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                    }
                }
                case 8 -> {
                    connectReplacement(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                    closeSession(sessionIndex);
                }
                case 9 -> {
                    connectReplacement(sessionIndex);
                    websocketApi.onError(
                            sessionSlots.get(sessionIndex),
                            new IllegalStateException("fuzzed websocket error")
                    );
                    closeSession(sessionIndex);
                }
                case 10 -> {
                    ensureOpen(sessionIndex);
                    var session = sessionSlots.get(sessionIndex);
                    reportErrorIfNotReported(session, sendCommand(session, command, message, gameResource));
                    closeSession(sessionIndex);
                    connectReplacement(sessionIndex);
                    sendCommand(sessionSlots.get(sessionIndex), command, message, gameResource);
                }
                case 11 -> {
                    ensureOpen(sessionIndex);
                    closeSession(sessionIndex);
                    connectReplacement(sessionIndex);
                    var session = sessionSlots.get(sessionIndex);
                    reportErrorIfNotReported(session, sendCommand(session, command, message, gameResource));
                    closeSession(sessionIndex);
                }
                default -> throw new IllegalStateException("Unexpected lifecycle mode");
            }
        }

        private boolean sendCommand(Session session, Command command, JSONObject message, GameResource game) throws Exception {
            try {
                if (requiresPlayerMonitoringSession(command)) {
                    var monitorMessage = new JSONObject();
                    monitorMessage.put("command", Command.START_MONITORING_GAME.name());
                    monitorMessage.put("requestId", 0L);
                    monitorMessage.put("gameId", IdManager.idManager.getId(game));
                    monitorMessage.put("playerId", message.get("playerId"));
                    websocketApi.onMessage(session, monitorMessage.toJSONString());
                }
                websocketApi.onMessage(session, message.toJSONString());
                return false;
            } catch (Exception exception) {
                websocketApi.onError(session, exception);
                if (!(exception instanceof InvalidUserActionException)
                        && !(exception.getCause() instanceof InvalidUserActionException)) {
                    throw exception;
                }
                return true;
            }
        }

        private void reportErrorIfNotReported(Session session, boolean alreadyReported) {
            if (!alreadyReported) {
                websocketApi.onError(session, new IllegalStateException("fuzzed websocket error"));
            }
        }

        private void connectNewSession() {
            var session = createSession();
            sessionSlots.add(session);
            openSessions.add(session);
            websocketApi.onOpen(session, (EndpointConfig) null);
        }

        private void ensureSecondConnection() {
            if (sessionSlots.size() < 2) {
                connectNewSession();
            }
        }

        private void ensureOpen(int index) {
            if (!openSessions.contains(sessionSlots.get(index))) {
                connectReplacement(index);
            }
        }

        private void closeSession(int index) {
            var session = sessionSlots.get(index);
            if (openSessions.remove(session)) {
                websocketApi.onClose(session);
            }
        }

        private void connectReplacement(int index) {
            closeSession(index);
            var session = createSession();
            sessionSlots.set(index, session);
            openSessions.add(session);
            websocketApi.onOpen(session, (EndpointConfig) null);
        }

        private void closeAllOpenSessions() {
            new ArrayList<>(openSessions).forEach(websocketApi::onClose);
            openSessions.clear();
        }
    }

    private static Command pairedSubscriptionCommand(Command command) {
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

    private static void cleanUpPreviousInput() {
        if (previousWebsocketApi != null) {
            previousOpenSessions.forEach(previousWebsocketApi::onClose);
        }
        for (var game : new ArrayList<>(GAME_RESOURCES.getGames())) {
            GameTicker.GAME_TICKER.stopGame(game);
            GAME_RESOURCES.removeGame(game);
            for (var player : new ArrayList<>(game.getPlayers())) {
                game.removePlayer(player);
            }
        }
        previousWebsocketApi = null;
        previousOpenSessions = List.of();
    }

    private record CommandMessageValues(
            Player player,
            String buildingType,
            Point actionPoint,
            String gameId,
            String playerId,
            String mapId,
            String houseId,
            String objectId,
            String flagId,
            Point destinationPoint,
            JSONArray pointsJson,
            String chatRoomId,
            JSONArray chatRoomIds,
            long requestId
    ) { }

    private record GameScenario(GameResource gameResource, List<Player> players, MapFile mapFile, String gameId) { }

    private record CommandMessageContext(
            GameResource gameResource,
            List<Player> players,
            MapFile mapFile,
            WebsocketApi websocketApi,
            int actionPointMode
    ) { }

    private record InputHeader(boolean placeHeadquarters, int actionPointMode, int firstCommandSelector) {

        private static InputHeader read(FuzzingInput input) {
            int firstByte = input.read();
            if (firstByte < 0) {
                return null;
            }

            int secondByte = input.read();
            int thirdByte = firstByte == FUZZ_INPUT_HEADER_MAGIC[0] ? input.read() : -1;
            boolean hasHeader = firstByte == FUZZ_INPUT_HEADER_MAGIC[0]
                    && secondByte == FUZZ_INPUT_HEADER_MAGIC[1]
                    && thirdByte == FUZZ_INPUT_HEADER_MAGIC[2];

            if (hasHeader) {
                boolean placeHeadquarters = input.readOrZero() % 2 == 0;
                int actionPointMode = input.readOrZero() % 3;
                int firstCommandSelector = input.read();
                return firstCommandSelector < 0
                        ? null
                        : new InputHeader(placeHeadquarters, actionPointMode, firstCommandSelector);
            }

            input.rewind();
            int firstCommandSelector = input.read();
            return firstCommandSelector < 0
                    ? null
                    : new InputHeader(firstCommandSelector % 2 == 0, 0, firstCommandSelector);
        }
    }

    private static final class FuzzingInput {
        private final byte[] bytes;
        private int position;

        private FuzzingInput(byte[] bytes) {
            this.bytes = bytes;
        }

        private int read() {
            return position < bytes.length ? Byte.toUnsignedInt(bytes[position++]) : -1;
        }

        private void rewind() {
            position = 0;
        }

        private int readOrZero() {
            var value = read();
            return value < 0 ? 0 : value;
        }

        private int choose(int count) {
            if (count <= 0) {
                throw new IllegalArgumentException("Cannot choose from an empty collection.");
            }
            return readOrZero() % count;
        }
    }
}

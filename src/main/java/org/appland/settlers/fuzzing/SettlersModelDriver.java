package org.appland.settlers.fuzzing;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.chat.ChatManager;
import org.appland.settlers.computer.util.GamePlay;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.maps.MapLoader;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerChangeListener;
import org.appland.settlers.model.PlayerGameViewMonitor;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.TransportCategory;
import org.appland.settlers.model.Vegetation;
import org.appland.settlers.model.buildings.Armory;
import org.appland.settlers.model.buildings.Bakery;
import org.appland.settlers.model.buildings.Barracks;
import org.appland.settlers.model.buildings.Brewery;
import org.appland.settlers.model.buildings.Building;
import org.appland.settlers.model.buildings.Catapult;
import org.appland.settlers.model.buildings.CoalMine;
import org.appland.settlers.model.buildings.DonkeyFarm;
import org.appland.settlers.model.buildings.Farm;
import org.appland.settlers.model.buildings.Fishery;
import org.appland.settlers.model.buildings.ForesterHut;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.GoldMine;
import org.appland.settlers.model.buildings.GraniteMine;
import org.appland.settlers.model.buildings.GuardHouse;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.HunterHut;
import org.appland.settlers.model.buildings.IronMine;
import org.appland.settlers.model.buildings.IronSmelter;
import org.appland.settlers.model.buildings.Metalworks;
import org.appland.settlers.model.buildings.Mill;
import org.appland.settlers.model.buildings.Mint;
import org.appland.settlers.model.buildings.PigFarm;
import org.appland.settlers.model.buildings.Quarry;
import org.appland.settlers.model.buildings.Sawmill;
import org.appland.settlers.model.buildings.SlaughterHouse;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.model.buildings.WatchTower;
import org.appland.settlers.model.buildings.Well;
import org.appland.settlers.model.buildings.Woodcutter;
import org.appland.settlers.model.actors.Rank;
import org.appland.settlers.model.messages.Message;
import org.appland.settlers.model.statistics.StatisticsListener;
import org.appland.settlers.utils.TestCaseGenerator;

import java.io.EOFException;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hello world!
 *
 */
public class SettlersModelDriver {

    private static final String MAP_FILENAME = System.getenv().getOrDefault(
            "SETTLERS_MODEL_MAP",
            "maps/WORLDS/UNTITLED.SWD"
    );
    private static final int SETUP_MAGIC_1 = 0xff;
    private static final int SETUP_MAGIC_2 = 0x53;
    private static final int SETUP_MAGIC_3 = 0x4d;
    private static final int MAX_PLAYERS = 7;
    private static final int[] FAST_FORWARD_BUDGETS = {1, 16, 64, 256, 512, 1024, 2000};
    private static final MapLoader mapLoader = new MapLoader();
    private static final List<MapFile> MAP_FILES = loadMapFiles();
    private record Setup(int mapSelector, int playerCountSelector, int[] nationSelectors,
                         int[] playerTypeSelectors, int resourceSelector, int headquartersPattern,
                         int firstCommandByte) { }
    private record GameProgress(int readyBuildings, int occupiedBuildings, int workers,
                                int inventory, int messages) { }

    private static final Map<Integer, Class<? extends Building>> buildingClassMap = new HashMap<>();
    private static final Map<Integer, Vegetation> vegetationMap = new HashMap<>();
    private static final TestCaseGenerator testCaseGenerator = new TestCaseGenerator();
    private static final int NUMBER_COMMANDS = 85;
    private record BuildingPlacement(Building building, List<Point> availablePoints) { }
    private static final PlayerChangeListener playerChangeListener = player -> {};
    private static final PlayerGameViewMonitor playerGameViewMonitor = (player, changes) -> {};
    private static final StatisticsListener statisticsListener = new StatisticsListener() {
        @Override
        public void buildingStatisticsChanged(Building building) { }

        @Override
        public void generalStatisticsChanged(Player player) { }
    };
    private static final Set<Player> playersWithChatListener = new HashSet<>();
    private static final Set<String> roomsWithChatListener = new HashSet<>();
    private static boolean listeningToGameChat;
    private static final ChatManager.ChatListener chatListener = new ChatManager.ChatListener() {
        @Override
        public void newMessageForPlayer(ChatManager.ChatMessage message, Player player) { }

        @Override
        public void newMessageForRoom(ChatManager.ChatMessage message, String roomId) { }

        @Override
        public void newMessageForGame(ChatManager.ChatMessage message, GameMap game) { }
    };

    private static List<MapFile> loadMapFiles() {
        var filenames = new ArrayList<String>();
        var configuredMaps = System.getenv("SETTLERS_MODEL_MAPS");

        if (configuredMaps != null && !configuredMaps.isBlank()) {
            Arrays.stream(configuredMaps.split(","))
                    .map(String::trim)
                    .filter(filename -> !filename.isEmpty())
                    .forEach(filenames::add);
        } else {
            filenames.add(MAP_FILENAME);

            var configuredPath = Path.of(MAP_FILENAME).toAbsolutePath().normalize();
            var defaultPath = Path.of("maps/WORLDS/UNTITLED.SWD").toAbsolutePath().normalize();

            if (configuredPath.equals(defaultPath)) {
                filenames.addAll(List.of(
                        "maps/WORLDS/MAP01.WLD",
                        "maps/WORLDS/MAP04.WLD",
                        "maps/WORLDS/EUROPE.WLD",
                        "maps/WORLDS/JAPAN.WLD",
                        "maps/WORLDS/AFRICA.WLD"
                ));
            }
        }

        var mapFiles = new ArrayList<MapFile>();

        for (var filename : filenames) {
            try {
                mapFiles.add(mapLoader.loadMapFromFile(filename));
            } catch (Exception exception) {
                System.err.println("Skipping fuzz map " + filename + ": " + exception.getMessage());
            }
        }

        if (mapFiles.isEmpty()) {
            throw new ExceptionInInitializerError("No maps could be loaded for the model fuzz harness");
        }

        return List.copyOf(mapFiles);
    }

    private static Setup readSetup(PushbackInputStream input) throws java.io.IOException {
        int firstByte = input.read();
        if (firstByte < 0) {
            return null;
        }

        int secondByte = input.read();
        int thirdByte = firstByte == SETUP_MAGIC_1 ? input.read() : -1;

        if (firstByte == SETUP_MAGIC_1 && secondByte == SETUP_MAGIC_2 && thirdByte == SETUP_MAGIC_3) {
            int mapSelector = readByteOrZero(input);
            int playerCountSelector = readByteOrZero(input);
            int[] nationSelectors = readSetupValues(input, MAX_PLAYERS);
            int[] playerTypeSelectors = readSetupValues(input, MAX_PLAYERS);
            int resourceSelector = readByteOrZero(input);
            int headquartersPattern = readByteOrZero(input);
            int firstCommandByte = input.read();

            return new Setup(mapSelector, playerCountSelector, nationSelectors, playerTypeSelectors,
                    resourceSelector, headquartersPattern, firstCommandByte);
        }

        if (thirdByte >= 0) {
            input.unread(thirdByte);
        }

        var nationSelectors = new int[MAX_PLAYERS];
        var playerTypeSelectors = new int[MAX_PLAYERS];
        Arrays.fill(nationSelectors, Nation.ROMANS.ordinal());
        Arrays.fill(playerTypeSelectors, PlayerType.HUMAN.ordinal());

        return new Setup(0, -1, nationSelectors, playerTypeSelectors, ResourceLevel.MEDIUM.ordinal(),
                (firstByte & 1) == 0 ? 1 : 0, secondByte);
    }

    private static int[] readSetupValues(InputStream input, int count) throws java.io.IOException {
        var values = new int[count];

        for (int i = 0; i < count; i++) {
            values[i] = readByteOrZero(input);
        }

        return values;
    }

    private static int readByteOrZero(InputStream input) throws java.io.IOException {
        int value = input.read();

        return value < 0 ? 0 : value;
    }

    private static boolean shouldPlaceHeadquarters(int pattern, int playerIndex) {
        return switch (pattern % 4) {
            case 0 -> false;
            case 1 -> true;
            case 2 -> playerIndex == 0;
            case 3 -> playerIndex % 2 == 0;
            default -> throw new IllegalStateException("Unexpected headquarters pattern");
        };
    }

    public static void main(String[] args) throws Exception {
        final var filename = args[0];

        System.out.println("Reading: " + filename);

        try (var inputStream = new FileInputStream(filename)) {
            run(inputStream);
        }
    }

    private static void run(InputStream inputStream) throws Exception {
        SettlersModelFuzzMetrics.inputStarted();
        var input = new PushbackInputStream(inputStream, 1);
        var setup = readSetup(input);
        if (setup == null) {
            return;
        }

        var mapFile = MAP_FILES.get(setup.mapSelector() % MAP_FILES.size());
        playersWithChatListener.clear();
        roomsWithChatListener.clear();
        listeningToGameChat = false;

        // Set up the building class map
        buildingClassMap.put(0, Armory.class);
        buildingClassMap.put(1, Bakery.class);
        buildingClassMap.put(2, Barracks.class);
        buildingClassMap.put(3, Brewery.class);
        buildingClassMap.put(4, Catapult.class);
        buildingClassMap.put(5, CoalMine.class);
        buildingClassMap.put(6, DonkeyFarm.class);
        buildingClassMap.put(7, Farm.class);
        buildingClassMap.put(8, Fishery.class);
        buildingClassMap.put(9, ForesterHut.class);
        buildingClassMap.put(10, Fortress.class);
        buildingClassMap.put(11, GoldMine.class);
        buildingClassMap.put(12, GraniteMine.class);
        buildingClassMap.put(13, GuardHouse.class);
        buildingClassMap.put(14, Headquarter.class);
        buildingClassMap.put(15, HunterHut.class);
        buildingClassMap.put(16, IronMine.class);
        buildingClassMap.put(17, Mill.class);
        buildingClassMap.put(18, Mint.class);
        buildingClassMap.put(19, PigFarm.class);
        buildingClassMap.put(20, Quarry.class);
        buildingClassMap.put(21, Sawmill.class);
        buildingClassMap.put(22, SlaughterHouse.class);
        buildingClassMap.put(23, Storehouse.class);
        buildingClassMap.put(24, WatchTower.class);
        buildingClassMap.put(25, Well.class);
        buildingClassMap.put(26, Woodcutter.class);

        // Set up the vegetation map
        for (int i = 0; i < Vegetation.values().length; i++) {
            vegetationMap.put(i, Vegetation.values()[i]);
        }

        // Create game map
        var players = new ArrayList<Player>();
        int maxPlayers = Math.min(mapFile.getStartingPoints().size(), mapFile.getMaxNumberOfPlayers());
        if (maxPlayers < 1) {
            throw new IllegalStateException("Selected map has no starting positions");
        }
        int playerCount = setup.playerCountSelector() < 0
                ? maxPlayers
                : 1 + setup.playerCountSelector() % maxPlayers;

        for (int i = 0; i < playerCount; i++) {
            var color = PlayerColor.values()[i % PlayerColor.values().length];
            var nation = Nation.values()[setup.nationSelectors()[i] % Nation.values().length];
            var playerType = PlayerType.values()[setup.playerTypeSelectors()[i] % PlayerType.values().length];
            players.add(new Player("Player " + i, color, nation, playerType));
        }

        var map = mapLoader.convertMapFileToGameMap(mapFile);

        map.setPlayers(players);

        var startingResources = ResourceLevel.values()[setup.resourceSelector() % ResourceLevel.values().length];
        for (int i = 0; i < players.size(); i++) {
            if (shouldPlaceHeadquarters(setup.headquartersPattern(), i)) {
                var headquarters = map.placeBuilding(new Headquarter(players.get(i)), map.getStartingPoints().get(i));
                headquarters.setInitialResources(startingResources);
            }
        }

        // Execute the commands from the input file
        var arguments = new ArgumentsHandler(input);

        while (true) {

            try {
                int commandByte;

                if (setup.firstCommandByte() >= 0) {
                    commandByte = setup.firstCommandByte();
                    setup = new Setup(setup.mapSelector(), setup.playerCountSelector(), setup.nationSelectors(),
                            setup.playerTypeSelectors(), setup.resourceSelector(), setup.headquartersPattern(), -1);
                } else {
                    commandByte = arguments.getUnsignedIntFor1Chars();
                }

                int commandIndex = commandByte % NUMBER_COMMANDS;
                SettlersModelFuzzMetrics.commandStarted();
                long gameTimeBeforeCommand = map.getTime();

                switch (commandIndex) {
                    case 0: // BUILD_ROAD_AUTO PLAYER_ID START.X START.Y END.X END.Y
                        buildRoadAutomatic(map, arguments);
                        break;
                    case 1: // DELETE_ROAD POINT.X POINT.Y
                        deleteRoadAtPoint(map, arguments);
                        break;
                    case 2: // DELETE ROAD BY INDEX
                        deleteRoadByIndex(map, arguments);
                        break;
                    case 3: // RAISE_FLAG PLAYER_ID POINT.X POINT.Y
                        raiseFlag(map, arguments);
                        break;
                    case 4: // DELETE_FLAG
                        deleteFlagAtPoint(map, arguments);
                        break;
                    case 5: // DELETE FLAG BY INDEX
                        deleteFlagByIndex(map, arguments);
                        break;
                    case 6: // FAST_FORWARD
                        fastForward(map, arguments);
                        break;
                    case 7: // RAISE_BUILDING PLAYER_ID TYPE POINT.X POINT.Y
                        raiseBuilding(map, arguments);
                        break;
                    case 8: // DELETE_BUILDING_AT_POINT POINT.X POINT.Y
                        deleteBuilding(map, arguments);
                        break;
                    case 9: // DELETE BUILDING BY INDEX
                        tearDownBuildingByIndex(map, arguments);
                        break;
                    case 10: // SET_VEGETATION_BELOW TYPE POINT.X POINT.Y
                        setVegetationBelow(map, arguments);
                        break;
                    case 11: // SET_VEGETATION_DOWN_RIGHT TYPE POINT.X POINT.Y
                        setVegetationDownRight(map, arguments);
                        break;
                    case 12: // START_PRODUCTION IN HOUSE BY INDEX
                        startProductionInHouseByIndex(map, arguments);
                        break;
                    case 13: // STOP_PRODUCTION HOUSE_INDEX
                        stopProduction(map, arguments);
                        break;
                    case 14: // CALL_SCOUT POINT.X POINT.Y
                        callScout(map, arguments);
                        break;
                    case 15: // CALL SCOUT IN FLAG BY INDEX
                        callScoutAtFlagByIndex(map, arguments);
                        break;
                    case 16: // CALL_GEOLOGIST POINT.X POINT.Y
                        callGeologist(map, arguments);
                        break;
                    case 17: // CALL GEOLOGIST AT FLAG BY INDEX
                        callGeologistAtFlagByIndex(map, arguments);
                        break;
                    case 18: // CHANGE_TRANSPORTATION_PRIORITY
                        changeTransportationPriority(map, arguments);
                        break;
                    case 19: // CHANGE_COAL_ALLOCATION
                        changeCoalAllocation(map, arguments);
                        break;
                    case 20: // CHANGE_FOOD_ALLOCATION
                        changeFoodAllocation(map, arguments);
                        break;
                    case 21: // ATTACK BUILDING BY INDEX
                        attackByIndex(map, arguments);
                        break;
                    case 22: // ATTACK
                        attack(map, arguments);
                        break;
                    case 23: // GET AVAILABLE BUILDINGS
                        getAvailableBuildings(map, arguments);
                        break;
                    case 24: // PLACE MANUAL ROAD
                        placeManualRoad(map, arguments);
                        break;
                    case 25: // GET POSSIBLE ADJACENT ROAD POINTS
                        getPossibleAdjacentRoadPoints(map, arguments);
                        break;
                    case 26: // GET AVAILABLE FLAGS
                        getAvailableFlags(map, arguments);
                        break;
                    case 27: // GET AVAILABLE MINES
                        getAvailableMines(map, arguments);
                        break;
                    case 28: // EVACUATE BUILDING
                        evacuateBuilding(map, arguments);
                        break;
                    case 29: // EVACUATE BUILDING BY INDEX
                        evacuateBuildingByIndex(map, arguments);
                        break;
                    case 30: // CANCEL EVACUATION
                        cancelEvacuation(map, arguments);
                        break;
                    case 31: // CANCEL EVACUATION BY INDEX
                        cancelEvacuationByIndex(map, arguments);
                        break;
                    case 32: // STOP RECEIVING COINS
                        stopReceivingCoins(map, arguments);
                        break;
                    case 33: // STOP RECEIVING COINS IN HOUSE BY INDEX
                        stopReceivingCoinsByIndex(map, arguments);
                        break;
                    case 34: // START RECEIVING COINS
                        startReceivingCoins(map, arguments);
                        break;
                    case 35: // START RECEIVING COINS IN HOUSE BY INDEX
                        startReceivingCoinsByIndex(map, arguments);
                        break;
                    case 36: // UPGRADE BUILDING
                        upgradeBuilding(map, arguments);
                        break;
                    case 37: // UPGRADE BUILDING BY INDEX
                        upgradeBuildingByIndex(map, arguments);
                        break;
                    case 38: // PUSH OUT MATERIAL BY INDEX
                        pushOutMaterialByIndex(map, arguments);
                        break;
                    case 39: // PUSH OUT MATERIAL
                        pushOutMaterial(map, arguments);
                        break;
                    case 40: // STOP STORAGE OF MATERIAL BY INDEX
                        stopStorageOfMaterialByIndex(map, arguments);
                        break;
                    case 41: // STOP STORAGE OF MATERIAL
                        stopStorageOfMaterial(map, arguments);
                        break;
                    case 42: // BUILD ROAD AUTOMATIC BY INDEX
                        buildRoadAutomaticByIndex(map, arguments);
                        break;
                    case 43: // ALLOW DELIVERY OF MATERIAL
                        allowMaterial(map, arguments, false);
                        break;
                    case 44: // STOP SENDING OUT MATERIAL
                        allowMaterial(map, arguments, true);
                        break;
                    case 45: // SET TOOL PRODUCTION PRIORITY
                        setToolProductionPriority(map, arguments);
                        break;
                    case 46: // LISTEN TO PLAYER
                        listenToPlayer(map, arguments, true);
                        break;
                    case 47: // STOP LISTENING TO PLAYER
                        listenToPlayer(map, arguments, false);
                        break;
                    case 48: // LISTEN TO STATISTICS
                        listenToStatistics(map, arguments, true);
                        break;
                    case 49: // STOP LISTENING TO STATISTICS
                        listenToStatistics(map, arguments, false);
                        break;
                    case 50: // LISTEN TO PLAYER CHAT MESSAGES
                        listenToChatMessages(map, arguments, true);
                        break;
                    case 51: // STOP LISTENING TO PLAYER CHAT MESSAGES
                        listenToChatMessages(map, arguments, false);
                        break;
                    case 52: // START MONITORING GAME VIEW
                        monitorGameView(map, arguments, true);
                        break;
                    case 53: // STOP MONITORING GAME VIEW
                        monitorGameView(map, arguments, false);
                        break;
                    case 54: // START DETAILED MONITORING
                        detailedMonitoring(map, arguments, true);
                        break;
                    case 55: // STOP DETAILED MONITORING
                        detailedMonitoring(map, arguments, false);
                        break;
                    case 56: // SET SOLDIERS AVAILABLE FOR ATTACK
                        setMilitarySetting(map, arguments, 0);
                        break;
                    case 57: // SET MILITARY POPULATION CLOSE TO BORDER
                        setMilitarySetting(map, arguments, 1);
                        break;
                    case 58: // SET MILITARY POPULATION CLOSER TO BORDER
                        setMilitarySetting(map, arguments, 2);
                        break;
                    case 59: // SET MILITARY POPULATION FAR FROM BORDER
                        setMilitarySetting(map, arguments, 3);
                        break;
                    case 60: // SET DEFENSE FROM SURROUNDING BUILDINGS
                        setMilitarySetting(map, arguments, 4);
                        break;
                    case 61: // SET DEFENSE STRENGTH
                        setMilitarySetting(map, arguments, 5);
                        break;
                    case 62: // SET STRENGTH WHEN POPULATING MILITARY BUILDINGS
                        setMilitarySetting(map, arguments, 6);
                        break;
                    case 63: // SET RESERVED SOLDIERS IN HEADQUARTERS
                        setReservedSoldiers(map, arguments);
                        break;
                    case 64: // SET IRON BAR QUOTAS
                        setQuotaFamily(map, arguments, 0);
                        break;
                    case 65: // SET PLANK QUOTAS
                        setQuotaFamily(map, arguments, 1);
                        break;
                    case 66: // SET WATER QUOTAS
                        setQuotaFamily(map, arguments, 2);
                        break;
                    case 67: // SET WHEAT QUOTAS
                        setQuotaFamily(map, arguments, 3);
                        break;
                    case 68: // REMOVE ALL MESSAGES
                        removeMessages(map, arguments, false);
                        break;
                    case 69: // REMOVE A MESSAGE
                        removeMessages(map, arguments, true);
                        break;
                    case 70: // MARK A MESSAGE READ
                        markMessageRead(map, arguments);
                        break;
                    case 71: // PLACE CONNECTION
                        placeConnection(map, arguments);
                        break;
                    case 72: // PLACE FLAG AND ROAD
                        placeFlagAndRoad(map, arguments);
                        break;
                    case 73: // GET TRANSPORT PRIORITY
                        getTransportPriority(map, arguments);
                        break;
                    case 74: // GET STATISTICS
                        getStatistics(map, arguments);
                        break;
                    case 75: // GET TOOL PRODUCTION PRIORITIES
                        getToolProductionPriorities(map, arguments);
                        break;
                    case 76: // GET MILITARY SETTINGS
                        getMilitarySettings(map, arguments);
                        break;
                    case 77: // GET PRODUCTION QUOTAS
                        getProductionQuotas(map, arguments);
                        break;
                    case 78: // FIND NEW ROAD
                        findNewRoad(map, arguments);
                        break;
                    case 79: // INFORMATION ON POINTS
                        getPointInformation(map, arguments);
                        break;
                    case 80: // FLAG DEBUG INFORMATION
                        getFlagDebugInformation(map, arguments);
                        break;
                    case 81: // BUILD AND CONNECT A FLAG
                        buildAndConnectFlag(map, arguments);
                        break;
                    case 82: // CONSTRUCT AND OCCUPY A BUILDING
                        constructAndOccupyBuilding(map, arguments);
                        break;
                    case 83: // PRODUCE GOODS
                        produceGoods(map, arguments);
                        break;
                    case 84: // USE GOODS FROM A STOREHOUSE
                        useStoredGoods(map, arguments);
                        break;
                    default:
                        System.out.println("CAN'T HANDLE: '" + commandIndex + "'");
                        SettlersModelFuzzMetrics.observeSituation(map);
                        return;
                }
                SettlersModelFuzzMetrics.commandAccepted(map.getTime() - gameTimeBeforeCommand);
            } catch (SettlersModelDriverException | InvalidUserActionException e) {
                SettlersModelFuzzMetrics.commandRejected();
                System.out.println(e);
            } catch (EOFException e) {
                SettlersModelFuzzMetrics.observeSituation(map);
                return;
            }
        }
    }

    private static void buildRoadAutomaticByIndex(GameMap map, ArgumentsHandler arguments) throws InvalidUserActionException, SettlersModelDriverException {
        Player player;
        Point start;
        Point end;

        try {
            player = arguments.getPlayerFromChar(map);

            start = arguments.getPointByIndex(map);
            end = arguments.getPointByIndex(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        map.placeAutoSelectedRoad(player, start, end);
    }

    private static void stopStorageOfMaterial(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings().stream()
                .filter(Storehouse.class::isInstance).toList(), arguments);
        Material material;

        try {
            material = arguments.getMaterialFromChar();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        if (building == null) {
            return;
        }

        testCaseGenerator.recordStopStorageOfMaterial(building, material);

        ((Storehouse) building).blockDeliveryOfMaterial(material);
    }

    private static void allowMaterial(GameMap map, ArgumentsHandler arguments, boolean stopSendingOut) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings().stream()
                .filter(Storehouse.class::isInstance).toList(), arguments);
        Material material;

        try {
            material = arguments.getMaterialFromChar();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        if (building == null) {
            return;
        }

        var storehouse = (Storehouse) building;
        if (stopSendingOut) {
            storehouse.stopPushingOut(material);
        } else {
            storehouse.allowDeliveryOfMaterial(material);
        }
    }

    private static void setToolProductionPriority(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        Material tool;
        int priority;

        try {
            player = arguments.getPlayerFromChar(map);
            tool = Material.TOOLS.get(arguments.getUnsignedIntFor1Chars() % Material.TOOLS.size());
            priority = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        player.setProductionQuotaForTool(tool, priority);
    }

    private static Player getPlayer(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        try {
            return arguments.getPlayerFromChar(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void listenToPlayer(GameMap map, ArgumentsHandler arguments, boolean listen) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);

        if (listen) {
            player.addPlayerChangeListener(playerChangeListener);
        } else {
            player.removePlayerChangeListener(playerChangeListener);
        }
    }

    private static void listenToStatistics(GameMap map, ArgumentsHandler arguments, boolean listen) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);
        var manager = map.getStatisticsManager();

        if (listen) {
            manager.addListener(statisticsListener);
        } else {
            manager.removeListener(statisticsListener);
        }
    }

    private static void listenToChatMessages(GameMap map, ArgumentsHandler arguments, boolean listen) throws SettlersModelDriverException {
        try {
            int target = arguments.getUnsignedIntFor1Chars() % 3;

            synchronized (ChatManager.class) {
                if (target == 0) {
                    var player = arguments.getPlayerFromChar(map);

                    if (listen && playersWithChatListener.add(player)) {
                        ChatManager.addMessageListenerForPlayer(player, chatListener);
                    } else if (!listen && playersWithChatListener.remove(player)) {
                        ChatManager.removeMessageListenerForPlayer(player, chatListener);
                    }
                } else if (target == 1) {
                    var roomId = "fuzz-room-" + arguments.getUnsignedIntFor1Chars();

                    if (listen && roomsWithChatListener.add(roomId)) {
                        ChatManager.addMessageListenerForRoom(roomId, chatListener);
                    } else if (!listen && roomsWithChatListener.remove(roomId)) {
                        ChatManager.removeMessageListenerForRoom(roomId, chatListener);
                    }
                } else if (listen != listeningToGameChat) {
                    if (listen) {
                        ChatManager.addMessageListenerForGame(map, chatListener);
                    } else {
                        ChatManager.removeMessageListenerForGame(map, chatListener);
                    }

                    listeningToGameChat = listen;
                }
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void monitorGameView(GameMap map, ArgumentsHandler arguments, boolean listen) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);

        if (listen) {
            player.monitorGameView(playerGameViewMonitor);
        } else {
            player.stopMonitoringGameView(playerGameViewMonitor);
        }
    }

    private static void detailedMonitoring(GameMap map, ArgumentsHandler arguments, boolean listen) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);

        try {
            if (arguments.getUnsignedIntFor1Chars() % 2 == 0) {
                var building = chooseLiveCandidate(map.getBuildings(), arguments);

                if (building == null) {

                    return;

                }

                if (listen) {
                    player.addDetailedMonitoring(building);
                } else {
                    player.removeDetailedMonitoring(building);
                }
            } else {
                var flag = chooseLiveCandidate(map.getFlags(), arguments);

                if (flag == null) {

                    return;

                }

                if (listen) {
                    player.addDetailedMonitoring(flag);
                } else {
                    player.removeDetailedMonitoring(flag);
                }
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static int getBoundedValue(ArgumentsHandler arguments) throws Exception {
        return arguments.getUnsignedIntFor1Chars() % 11;
    }

    private static <T> T chooseLiveCandidate(List<T> candidates, ArgumentsHandler arguments) throws java.io.IOException {
        int selector = arguments.getUnsignedIntFor1Chars();

        return candidates.isEmpty() ? null : candidates.get(selector % candidates.size());
    }

    private static <T> T chooseLiveCandidateUnchecked(List<T> candidates, ArgumentsHandler arguments)
            throws SettlersModelDriverException {
        try {
            return chooseLiveCandidate(candidates, arguments);
        } catch (java.io.IOException exception) {
            throw new SettlersModelDriverException();
        }
    }

    private static void setMilitarySetting(GameMap map, ArgumentsHandler arguments, int setting) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        int value;

        try {
            player = arguments.getPlayerFromChar(map);
            value = getBoundedValue(arguments);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        switch (setting) {
            case 0 -> player.setAmountOfSoldiersAvailableForAttack(value);
            case 1 -> player.setAmountOfSoldiersWhenPopulatingCloseToBorder(value);
            case 2 -> player.setAmountOfSoldiersWhenPopulatingAwayFromBorder(value);
            case 3 -> player.setAmountOfSoldiersWhenPopulatingFarFromBorder(value);
            case 4 -> player.setDefenseFromSurroundingBuildings(value);
            case 5 -> player.setDefenseStrength(value);
            case 6 -> player.setStrengthOfSoldiersPopulatingBuildings(value);
            default -> throw new IllegalArgumentException("Unknown military setting: " + setting);
        }
    }

    private static void setReservedSoldiers(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Player player;
        Rank rank;
        int amount;

        try {
            player = arguments.getPlayerFromChar(map);
            rank = Rank.values()[arguments.getUnsignedIntFor1Chars() % Rank.values().length];
            amount = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        player.getHeadquarter()
                .filter(Headquarter.class::isInstance)
                .map(Headquarter.class::cast)
                .ifPresent(headquarter -> headquarter.setReservedSoldiers(rank, amount));
    }

    private static void setQuotaFamily(GameMap map, ArgumentsHandler arguments, int family) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        int[] quotas = new int[4];

        try {
            player = arguments.getPlayerFromChar(map);

            for (int i = 0; i < quotas.length; i++) {
                quotas[i] = getBoundedValue(arguments);
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        switch (family) {
            case 0 -> {
                player.setIronBarQuota(Armory.class, quotas[0]);
                player.setIronBarQuota(Metalworks.class, quotas[1]);
            }
            case 1 -> {
                player.setConstructionPlankQuota(quotas[0]);
                player.setShipyardPlankQuota(quotas[1]);
                player.setMetalworksPlankQuota(quotas[2]);
            }
            case 2 -> {
                player.setWaterQuota(DonkeyFarm.class, quotas[0]);
                player.setWaterQuota(PigFarm.class, quotas[1]);
                player.setWaterQuota(Bakery.class, quotas[2]);
                player.setWaterQuota(Brewery.class, quotas[3]);
            }
            case 3 -> {
                player.setWheatQuota(DonkeyFarm.class, quotas[0]);
                player.setWheatQuota(PigFarm.class, quotas[1]);
                player.setWheatQuota(Mill.class, quotas[2]);
                player.setWheatQuota(Brewery.class, quotas[3]);
            }
            default -> throw new IllegalArgumentException("Unknown quota family: " + family);
        }
    }

    private static void removeMessages(GameMap map, ArgumentsHandler arguments, boolean oneMessage) throws SettlersModelDriverException {
        Player player;

        try {
            player = arguments.getPlayerFromChar(map);

            if (oneMessage) {
                var messages = player.getMessages();

                if (messages.isEmpty()) {
                    return;
                }

                player.removeMessage(messages.get(arguments.getUnsignedIntFor1Chars() % messages.size()));
            } else {
                player.getMessages().stream().toList().forEach(player::removeMessage);
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void markMessageRead(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        try {
            var player = arguments.getPlayerFromChar(map);
            var messages = player.getMessages();

            if (!messages.isEmpty()) {
                Message message = messages.get(arguments.getUnsignedIntFor1Chars() % messages.size());
                player.markMessageAsRead(message);
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void placeConnection(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        try {
            var player = arguments.getPlayerFromChar(map);
            var from = arguments.getPointByIndex(map);
            var to = arguments.getPointByIndex(map);
            GamePlay.connectToPointByRoad(from, to, player, 0.5);
        } catch (InvalidUserActionException e) {
            throw e;
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void placeFlagAndRoad(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        try {
            var player = arguments.getPlayerFromChar(map);
            var flagPoint = arguments.getPointByIndex(map);
            int numberOfPoints = arguments.getUnsignedIntFor1Chars();
            var roadPoints = new ArrayList<Point>();

            for (int i = 0; i < numberOfPoints; i++) {
                roadPoints.add(arguments.getPointByIndex(map));
            }

            map.placeFlag(player, flagPoint);
            map.placeRoad(player, roadPoints);
        } catch (InvalidUserActionException e) {
            throw e;
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void getTransportPriority(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);
        player.getTransportPriorities();
    }

    private static void getStatistics(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        map.getStatisticsManager().getPlayerStatistics(getPlayer(map, arguments));
    }

    private static void getToolProductionPriorities(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);
        Material.TOOLS.forEach(player::getProductionQuotaForTool);
    }

    private static void getMilitarySettings(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);
        player.getAmountOfSoldiersAvailableForAttack();
        player.getAmountOfSoldiersWhenPopulatingCloseToBorder();
        player.getAmountOfSoldiersWhenPopulatingAwayFromBorder();
        player.getAmountOfSoldiersWhenPopulatingFarFromBorder();
        player.getDefenseFromSurroundingBuildings();
        player.getDefenseStrength();
        player.getStrengthOfSoldiersPopulatingBuildings();
    }

    private static void getProductionQuotas(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        var player = getPlayer(map, arguments);
        player.getIronBarQuota(Armory.class);
        player.getIronBarQuota(Metalworks.class);
        player.getConstructionPlankQuota();
        player.getShipyardPlankQuota();
        player.getMetalworksPlankQuota();
        player.getWaterQuota(DonkeyFarm.class);
        player.getWaterQuota(PigFarm.class);
        player.getWaterQuota(Bakery.class);
        player.getWaterQuota(Brewery.class);
        player.getWheatQuota(DonkeyFarm.class);
        player.getWheatQuota(PigFarm.class);
        player.getWheatQuota(Mill.class);
        player.getWheatQuota(Brewery.class);
        player.getFoodQuota(IronMine.class);
        player.getFoodQuota(CoalMine.class);
        player.getFoodQuota(GoldMine.class);
        player.getFoodQuota(GraniteMine.class);
        player.getCoalQuota(Mint.class);
        player.getCoalQuota(Armory.class);
        player.getCoalQuota(IronSmelter.class);
    }

    private static void findNewRoad(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        try {
            var player = arguments.getPlayerFromChar(map);
            var from = arguments.getPointByIndex(map);
            var to = arguments.getPointByIndex(map);
            map.findAutoSelectedRoad(player, from, to, null);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void getPointInformation(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        try {
            arguments.getPlayerFromChar(map);
            int numberOfPoints = arguments.getUnsignedIntFor1Chars();

            for (int i = 0; i < numberOfPoints; i++) {
                map.getMapPoint(arguments.getPointByIndex(map));
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }
    }

    private static void getFlagDebugInformation(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        getPlayer(map, arguments);
        var flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);
        if (flag != null) {
            flag.getPosition();
        }
    }

    private static void buildAndConnectFlag(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = arguments.getPlayerFromChar(map);
        int selector = arguments.getUnsignedIntFor1Chars();
        var availablePoints = new ArrayList<>(map.getAvailableFlagPoints(player));
        var existingFlags = map.getFlags().stream().filter(flag -> flag.getPlayer().equals(player)).toList();

        if (availablePoints.isEmpty()) {
            return;
        }

        availablePoints.sort(Comparator.comparingInt((Point point) -> point.y).thenComparingInt(point -> point.x));
        var point = availablePoints.get(selector % availablePoints.size());
        var flag = map.placeFlag(player, point);

        if (!existingFlags.isEmpty()) {
            var nearest = existingFlags.stream()
                    .min(Comparator.comparingInt(existing -> distanceToPlayerFlags(point, List.of(existing.getPosition()))))
                    .orElseThrow();
            GamePlay.connectToPointByRoad(nearest.getPosition(), flag.getPosition(), player, 0.5);
        }
    }

    private static void constructAndOccupyBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = arguments.getPlayerFromChar(map);
        int buildingSelector = arguments.getUnsignedIntFor1Chars();
        int pointSelector = arguments.getUnsignedIntFor1Chars();
        var placements = getAvailableBuildingPlacements(map, player);

        if (placements.isEmpty()) {
            return;
        }

        var placement = chooseBuildingPlacement(player, placements, buildingSelector);
        var building = placement.building();
        var point = chooseBuildingPoint(map, player, placement.availablePoints(), pointSelector);
        map.placeBuilding(building, point);

        for (int tick = 0; tick < 2000 && !building.isOccupied(); tick++) {
            map.stepTime();
        }
    }

    private static void produceGoods(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = arguments.getPlayerFromChar(map);
        int selector = arguments.getUnsignedIntFor1Chars();
        var producers = player.getBuildings().stream()
                .filter(Building::isOccupied)
                .filter(building -> building.getProducedMaterial().length > 0)
                .toList();

        if (producers.isEmpty()) {
            return;
        }

        var producer = producers.get(selector % producers.size());
        producer.resumeProduction();
        var materials = List.of(producer.getProducedMaterial());

        for (int tick = 0; tick < 2000; tick++) {
            if (materials.stream().anyMatch(material -> producer.getInventory().getOrDefault(material, 0) > 0)) {
                return;
            }
            map.stepTime();
        }
    }

    private static void useStoredGoods(GameMap map, ArgumentsHandler arguments) throws Exception {
        int selector = arguments.getUnsignedIntFor1Chars();
        var stockedStorehouses = map.getBuildings().stream()
                .filter(Storehouse.class::isInstance)
                .map(Storehouse.class::cast)
                .filter(storehouse -> storehouse.getInventory().values().stream().anyMatch(amount -> amount > 0))
                .toList();

        if (stockedStorehouses.isEmpty()) {
            return;
        }

        var storehouse = stockedStorehouses.get(selector % stockedStorehouses.size());
        var materials = storehouse.getInventory().entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .map(Map.Entry::getKey)
                .toList();

        if (!materials.isEmpty()) {
            storehouse.pushOutAll(materials.get(selector % materials.size()));
        }
    }

    private static void stopStorageOfMaterialByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings().stream()
                .filter(Storehouse.class::isInstance).toList(), arguments);
        Material material;

        try {
            material = arguments.getMaterialFromChar();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        if (building == null) {
            return;
        }

        testCaseGenerator.recordStopStorageOfMaterial(building, material);

        ((Storehouse) building).blockDeliveryOfMaterial(material);
    }

    private static void pushOutMaterial(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings().stream()
                .filter(Storehouse.class::isInstance).toList(), arguments);
        Material material;

        try {
            material = arguments.getMaterialFromChar();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        if (building == null) {
            return;
        }

        testCaseGenerator.recordPushOutMaterial(building, material);

        ((Storehouse) building).pushOutAll(material);
    }

    private static void pushOutMaterialByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings().stream()
                .filter(Storehouse.class::isInstance).toList(), arguments);
        Material material;

        try {
            material = arguments.getMaterialFromChar();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        if (building == null) {
            return;
        }

        testCaseGenerator.recordPushOutMaterial(building, material);

        ((Storehouse) building).pushOutAll(material);
    }

    private static void upgradeBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordUpgradeBuilding(building);

        building.upgrade();
    }

    private static void startReceivingCoinsByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordEnablePromotions(building);

        building.enablePromotions();
    }

    private static void stopReceivingCoinsByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordDisablePromotions(building);

        building.disablePromotions();
    }

    private static void cancelEvacuationByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordCancelEvacuation(building);

        building.cancelEvacuation();
    }

    private static void evacuateBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordEvacuate(building);

        building.evacuate();
    }

    private static void attackByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        Player player;
        int attackers;

        try {
            player = arguments.getPlayerFromChar(map);
            attackers = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordAttack(player, building, attackers);

        player.attack(building, attackers, AttackStrength.STRONG);
    }

    private static void callGeologistAtFlagByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Flag flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);

        if (flag == null) {
            return;
        }

        testCaseGenerator.recordCallGeologist(flag);

        flag.callGeologist();
    }

    private static void callScoutAtFlagByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Flag flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);

        if (flag == null) {
            return;
        }

        testCaseGenerator.recordCallScout(flag);

        flag.callScout();
    }

    private static void tearDownBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordTearDownBuilding(building);

        building.tearDown();
    }

    private static void deleteFlagByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Flag flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);

        if (flag == null) {
            return;
        }

        testCaseGenerator.recordRemoveFlag(flag);

        map.removeFlag(flag);
    }

    private static void deleteRoadByIndex(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Road road = chooseLiveCandidateUnchecked(map.getRoads(), arguments);

        if (road == null) {
            return;
        }

        testCaseGenerator.recordRemoveRoad(road);

        map.removeRoad(road);
    }

    private static void upgradeBuilding(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordUpgradeBuilding(building);

        building.upgrade();
    }

    private static void startReceivingCoins(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordEnablePromotions(building);

        building.enablePromotions();
    }

    private static void stopReceivingCoins(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordDisablePromotions(building);

        building.disablePromotions();
    }

    private static void cancelEvacuation(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordCancelEvacuation(building);

        building.cancelEvacuation();
    }

    private static void evacuateBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        testCaseGenerator.recordEvacuate(building);

        building.evacuate();
    }

    private static void getAvailableMines(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Player player;

        try {
            player = arguments.getPlayerFromChar(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordGetAvailableMines(player);

        map.getAvailableMinePoints(player);
    }

    private static void getAvailableFlags(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Player player;

        try {
            player = arguments.getPlayerFromChar(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordGetAvailableFlags(player);

        map.getAvailableFlagPoints(player);
    }

    private static void getPossibleAdjacentRoadPoints(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        Point point;

        try {
            player = arguments.getPlayerFromChar(map);

            point = arguments.getPointByIndex(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordGetPossibleAdjacentRoadPoints(point, player);

        map.getPossibleAdjacentRoadConnectionsIncludingEndpoints(player, point);
    }

    private static void placeManualRoad(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        var points = new ArrayList<Point>();

        try {
            player = arguments.getPlayerFromChar(map);

            int numberOfPoints = arguments.getUnsignedIntFor1Chars();

            for (int i = 0; i < numberOfPoints; i++) {
                points.add(arguments.getPointByIndex(map));
            }

        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordPlaceRoad(player, points);

        map.placeRoad(player, points);
    }

    private static void getAvailableBuildings(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Player player;

        try {
            player = arguments.getPlayerFromChar(map);

            if (player == null) {
                throw new SettlersModelDriverException();
            }
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        testCaseGenerator.recordGetAvailableHousePoints(player);

        map.getAvailableHousePoints(player);
    }

    private static void attack(GameMap map, ArgumentsHandler arguments) throws Exception {
        Player attacker;

        try {
            attacker = arguments.getPlayerFromChar(map);
        } catch (Throwable t) {
            throw new SettlersModelDriverException();
        }

        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);
        if (building == null) {
            return;
        }
        int attackers = arguments.getUnsignedIntFor1Chars();

        testCaseGenerator.recordAttack(attacker, building, attackers);

        attacker.attack(building, attackers, AttackStrength.STRONG);
    }

    private static void changeFoodAllocation(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        Class<? extends Building> buildingClass;
        int quota = 0;

        try {
            player = arguments.getPlayerFromChar(map);

            int type = arguments.getUnsignedIntFor1Chars();

            type = type % 4;

            if (type == 0) {
                buildingClass = CoalMine.class;
            } else if (type == 1) {
                buildingClass = GraniteMine.class;
            } else if (type == 2) {
                buildingClass = IronMine.class;
            } else if (type == 3) {
                buildingClass = GoldMine.class;
            } else {
                throw new SettlersModelDriverException();
            }

            quota = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            System.out.println("CHANGE FOOD ALLOCATION - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("CHANGE FOOD ALLOCATION");
        System.out.println(" - Building: " + buildingClass);
        System.out.println(" - Quota: " + quota);

        testCaseGenerator.recordSetFoodQuota(player, buildingClass, quota);

        player.setFoodQuota(buildingClass, quota);
    }

    private static void changeCoalAllocation(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        Class<? extends Building> buildingClass;
        int quota = 0;

        try {
            player = arguments.getPlayerFromChar(map);
            buildingClass = buildingClassMap.get(arguments.getUnsignedIntFor1Chars() % buildingClassMap.size());
            quota = arguments.getUnsignedIntFor1Chars();

            if (player == null || buildingClass == null) {
                throw new SettlersModelDriverException();
            }
        } catch (Throwable t) {
            System.out.println("CHANGE COAL ALLOCATION - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("CHANGE COAL ALLOCATION");
        System.out.println(" - Building: " + buildingClass);
        System.out.println(" - Quota: "  + quota);

        testCaseGenerator.recordSetCoalQuota(player, buildingClass, quota);

        player.setCoalQuota(buildingClass, quota);
    }

    private static void changeTransportationPriority(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException, InvalidUserActionException {
        Player player;
        int priority = 0;
        TransportCategory transportCategory;

        try {
            player = arguments.getPlayerFromChar(map);

            transportCategory = TransportCategory.values()[arguments.getUnsignedIntFor1Chars() % TransportCategory.values().length];

            priority = arguments.getUnsignedIntFor1Chars();

            if (player == null) {
                throw new SettlersModelDriverException();
            }
        } catch (Throwable t) {
            System.out.println("CHANGE TRANSPORTATION PRIORITY - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("CHANGE TRANSPORTATION PRIORITY");
        System.out.println(" - Priority: " + priority);
        System.out.println(" - Material: " + transportCategory);

        testCaseGenerator.recordSetTransportPriority(player, priority, transportCategory);

        player.setTransportPriority(priority, transportCategory);
    }

    private static void callScout(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Flag flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);

        if (flag == null) {
            return;
        }

        System.out.println("CALL SCOUT");
        System.out.println(" - Flag: " + flag);

        testCaseGenerator.recordCallScout(flag);

        flag.callScout();
    }

    private static void callGeologist(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Flag flag;

        try {
            var point = arguments.getPointByIndex(map);

            flag = map.getFlagAtPoint(point);

            if (flag == null) {
                throw new Exception();
            }
        } catch (Throwable t) {
            System.out.println("CALL GEOLOGIST - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("CALL GEOLOGIST");
        System.out.println(" - Flag: " + flag);

        testCaseGenerator.recordCallGeologist(flag);

        flag.callGeologist();
    }

    private static void stopProduction(GameMap map, ArgumentsHandler arguments) throws Exception {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {
            return;
        }

        System.out.println("STOP PRODUCTION");
        System.out.println(" - Building: " + building);

        testCaseGenerator.recordStopProduction(building);

        building.stopProduction();
    }

    private static void startProductionInHouseByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {
            return;
        }

        System.out.println("START PRODUCTION");
        System.out.println(" - Building: " + building);

        testCaseGenerator.recordResumeProduction(building);

        building.resumeProduction();
    }

    private static void setVegetationDownRight(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Vegetation vegetation;
        Point point;

        try {

            int vegetationInt = arguments.getUnsignedIntFor1Chars();

            if (!vegetationMap.containsKey(vegetationInt)) {
                throw new SettlersModelDriverException();
            }

            vegetation = vegetationMap.get(vegetationInt);

            point = new Point(
                    arguments.getBoundedInt(map.getWidth()),
                    arguments.getBoundedInt(map.getHeight())
            );
        } catch (Throwable t) {
            System.out.println("SET VEGETATION DOWN RIGHT - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("SET VEGETATION DOWN RIGHT");
        System.out.println(" - Point: " + point);
        System.out.println(" - Vegetation: " + vegetation);

        testCaseGenerator.recordSetVegetationDownRight(point, vegetation);

        map.setVegetationDownRight(point, vegetation);
    }

    private static void setVegetationBelow(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        Vegetation vegetation;
        Point point;

        try {
            int vegetationInt = arguments.getUnsignedIntFor1Chars();

            if (!vegetationMap.containsKey(vegetationInt)) {
                throw new SettlersModelDriverException();
            }

            vegetation = Vegetation.values()[vegetationInt];

            point = arguments.getPointByIndex(map);
        } catch (Throwable t) {
            System.out.println("SET VEGETATION BELOW - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("SET VEGETATION BELOW");
        System.out.println(" - Point: " + point);
        System.out.println(" - Vegetation: " + vegetation);

        testCaseGenerator.recordSetVegetationBelow(point, vegetation);

        map.setVegetationBelow(point, vegetation);
    }

    /**
     *
     * DELETE_BUILDING_AT_POINT POINT.X POINT.Y
     *
     */
    private static void deleteBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        Building building = chooseLiveCandidateUnchecked(map.getBuildings(), arguments);

        if (building == null) {

            return;

        }

        System.out.println("DELETE_BUILDING_AT_POINT");
        System.out.println(" - Building: " + building);

        testCaseGenerator.recordTearDownBuilding(building);

        building.tearDown();
    }

    /**
     *
     * RAISE_BUILDING PLAYER_ID TYPE POINT.X POINT.Y
     *                    1      2     3       3
     */
    private static void raiseBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        Player player;
        int buildingSelector;
        int pointSelector;

        try {
            player = arguments.getPlayerFromChar(map);
            buildingSelector = arguments.getUnsignedIntFor1Chars();
            pointSelector = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            System.out.println("RAISE BUILDING - FAILED");

            throw new SettlersModelDriverException();
        }

        var placements = getAvailableBuildingPlacements(map, player);

        if (placements.isEmpty()) {
            return;
        }

        var placement = chooseBuildingPlacement(player, placements, buildingSelector);
        var building = placement.building();
        var point = chooseBuildingPoint(map, player, placement.availablePoints(), pointSelector);

        System.out.println("RAISE BUILDING");
        System.out.println(" - Building: " + building);
        System.out.println(" - Point: " + point);

        testCaseGenerator.recordPlaceBuilding(building, point);

        map.placeBuilding(building, point);
    }

    private static BuildingPlacement chooseBuildingPlacement(
            Player player,
            List<BuildingPlacement> placements,
            int selector
    ) {
        if (player.getBuildings().isEmpty()) {
            return placements.stream()
                    .filter(placement -> placement.building().isHeadquarter())
                    .findFirst()
                    .orElseGet(() -> placements.get(selector % placements.size()));
        }

        var missingProductiveBuildings = placements.stream()
                .filter(placement -> placement.building().getProducedMaterial().length > 0)
                .filter(placement -> player.getBuildings().stream()
                        .noneMatch(existing -> existing.getClass() == placement.building().getClass()))
                .toList();
        var candidates = missingProductiveBuildings.isEmpty() ? placements : missingProductiveBuildings;

        return candidates.get(selector % candidates.size());
    }

    private static Point chooseBuildingPoint(GameMap map, Player player, List<Point> availablePoints, int selector) {
        var playerFlags = map.getFlags().stream()
                .filter(flag -> flag.getPlayer().equals(player))
                .map(Flag::getPosition)
                .toList();
        var sortedPoints = availablePoints.stream()
                .sorted(Comparator.comparingInt(point -> distanceToPlayerFlags(point.downRight(), playerFlags)))
                .toList();
        int connectedAreaSize = Math.min(8, sortedPoints.size());

        return sortedPoints.get(selector % connectedAreaSize);
    }

    private static int distanceToPlayerFlags(Point point, List<Point> playerFlags) {
        return playerFlags.stream()
                .mapToInt(flag -> Math.abs(point.x - flag.x) + Math.abs(point.y - flag.y))
                .min()
                .orElse(0);
    }

    private static List<BuildingPlacement> getAvailableBuildingPlacements(GameMap map, Player player) throws Exception {
        var housePoints = map.getAvailableHousePoints(player);
        var minePoints = map.getAvailableMinePoints(player);
        var placements = new ArrayList<BuildingPlacement>();

        for (int buildingType = 0; buildingType < buildingClassMap.size(); buildingType++) {
            var building = createBuilding(player, buildingType);
            var availablePoints = new ArrayList<Point>();

            if (building.isHeadquarter()) {
                if (player.getBuildings().isEmpty()) {
                    int playerIndex = map.getPlayers().indexOf(player);

                    if (playerIndex >= 0 && playerIndex < map.getStartingPoints().size()) {
                        var startingPoint = map.getStartingPoints().get(playerIndex);

                        if (map.getBuildingAtPoint(startingPoint) == null) {
                            availablePoints.add(startingPoint);
                        }
                    }
                }
            } else if (building.isMine()) {
                availablePoints.addAll(minePoints);
            } else {
                housePoints.forEach((point, availableSize) -> {
                    if (availableSize.contains(building.getSize())) {
                        availablePoints.add(point);
                    }
                });
            }

            availablePoints.sort(Comparator.comparingInt((Point point) -> point.y).thenComparingInt(point -> point.x));

            if (!availablePoints.isEmpty()) {
                placements.add(new BuildingPlacement(building, availablePoints));
            }
        }

        return placements;
    }

    private static Building createBuilding(Player player, int parseInt) throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, InstantiationException {
        var buildingClass = buildingClassMap.get(parseInt);

        var constructor = buildingClass.getConstructor(Player.class);

        var building = (Building)constructor.newInstance(player);

        return building;
    }

    private static void fastForward(GameMap map, ArgumentsHandler arguments) throws Exception {
        int tickBudget = FAST_FORWARD_BUDGETS[
                arguments.getUnsignedIntFor1Chars() % FAST_FORWARD_BUDGETS.length
        ];
        var progressBefore = getGameProgress(map);
        int minimumTicksBeforeMilestone = Math.min(16, tickBudget);
        int iterations = 0;

        System.out.println("FAST FORWARD");
        System.out.println(" - Tick budget: " + tickBudget);

        for (; iterations < tickBudget; iterations++) {
            map.stepTime();

            if (iterations + 1 >= minimumTicksBeforeMilestone && !progressBefore.equals(getGameProgress(map))) {
                iterations++;
                break;
            }
        }

        testCaseGenerator.recordFastForward(iterations, map);
        System.out.println(" - Iterations: " + iterations);
    }

    private static GameProgress getGameProgress(GameMap map) {
        var buildings = map.getBuildings();
        int readyBuildings = (int) buildings.stream().filter(Building::isReady).count();
        int occupiedBuildings = (int) buildings.stream().filter(Building::isOccupied).count();
        int inventory = buildings.stream()
                .flatMap(building -> building.getInventory().values().stream())
                .mapToInt(Integer::intValue)
                .sum();
        int messages = map.getPlayers().stream().mapToInt(player -> player.getMessages().size()).sum();

        return new GameProgress(readyBuildings, occupiedBuildings, map.getWorkers().size(), inventory, messages);
    }

    private static void deleteFlagAtPoint(GameMap map, ArgumentsHandler arguments) throws Exception {
        Flag flag = chooseLiveCandidateUnchecked(map.getFlags(), arguments);

        if (flag == null) {
            return;
        }

        System.out.println("DELETE FLAG AT POINT");
        System.out.println(" - Flag: " + flag);

        testCaseGenerator.recordRemoveFlag(flag);

        map.removeFlag(flag);
    }

    /**
     *
     * RAISE_FLAG PLAYER_ID POINT.X POINT.Y
     *
     */
    private static void raiseFlag(GameMap map, ArgumentsHandler arguments) throws Exception {
        Player player;
        int pointSelector;

        try {
            player = arguments.getPlayerFromChar(map);
            pointSelector = arguments.getUnsignedIntFor1Chars();
        } catch (Throwable t) {
            System.out.println("RAISE FLAG - FAILED");

            throw new SettlersModelDriverException();
        }

        var availablePoints = new ArrayList<>(map.getAvailableFlagPoints(player));
        availablePoints.sort(Comparator.comparingInt((Point point) -> point.y).thenComparingInt(point -> point.x));

        if (availablePoints.isEmpty()) {
            return;
        }

        var point = availablePoints.get(pointSelector % availablePoints.size());

        System.out.println("RAISE FLAG");
        System.out.println(" - Point: " + point);

        testCaseGenerator.recordPlaceFlag(player, point);

        map.placeFlag(player, point);
    }

    /**
     *
     * DELETE_ROAD ROAD_ID
     */
    private static void deleteRoadAtPoint(GameMap map, ArgumentsHandler arguments) throws Exception {
        Road road = chooseLiveCandidateUnchecked(map.getRoads(), arguments);

        if (road == null) {
            return;
        }

        System.out.println("DELETE ROAD AT POINT");
        System.out.println(" - Road: " + road);

        testCaseGenerator.recordRemoveRoad(road);

        map.removeRoad(road);
    }

    /**
     *
     * BUILD_ROAD_AUTO PLAYER_ID START.X START.Y END.X END.Y
     *                      ^      ^       ^       ^    ^
     *                      |      |       |       |    |
     *                      |      |       |       |    --- 3 char int
     *                      |      |       |        --- 3 char int
     *                      |      |        --- 3 char int
     *                      |       --- 3 char int
     *                       -- 1 char int
     *
     */
    private static void buildRoadAutomatic(GameMap map, ArgumentsHandler arguments) throws InvalidUserActionException, SettlersModelDriverException {

        Point start;
        Point end;
        Player player;

        try {
            player = arguments.getPlayerFromChar(map);

            start = arguments.getPointByIndex(map);
            end = arguments.getPointByIndex(map);

        } catch (Throwable t) {
            System.out.println("PLACE ROAD AUTOMATICALLY - FAILED");

            throw new SettlersModelDriverException();
        }

        System.out.println("PLACE ROAD AUTOMATICALLY");
        System.out.println(" - Start: " + start);
        System.out.println(" - End: " + end);
        System.out.println(" - Player: " + player);

        testCaseGenerator.recordPlaceRoadAutomatically(player, start, end);

        map.placeAutoSelectedRoad(player, start, end);
    }
}

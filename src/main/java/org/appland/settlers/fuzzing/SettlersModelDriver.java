package org.appland.settlers.fuzzing;

import org.appland.settlers.assets.CompassDirection;
import org.appland.settlers.assets.Nation;
import org.appland.settlers.chat.ChatManager;
import org.appland.settlers.computer.util.GamePlay;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.maps.MapLoader;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.GameUtils;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerChangeListener;
import org.appland.settlers.model.PlayerGameViewMonitor;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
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
import org.appland.settlers.model.buildings.Harbor;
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
import org.appland.settlers.model.buildings.Shipyard;
import org.appland.settlers.model.buildings.SlaughterHouse;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.model.buildings.WatchTower;
import org.appland.settlers.model.buildings.Well;
import org.appland.settlers.model.buildings.Woodcutter;
import org.appland.settlers.model.actors.Rank;
import org.appland.settlers.model.messages.Message;
import org.appland.settlers.model.statistics.StatisticsListener;
import org.appland.settlers.utils.TestCaseGenerator;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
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
    private static final boolean USE_TEST_CASE_GENERATOR = false;
    private static final TestCaseGenerator testCaseGenerator = new TestCaseGenerator();
    private static final int NUMBER_COMMANDS = 93;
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
    private static final Set<String> roomsWithChatHistory = new HashSet<>();
    private static boolean listeningToGameChat;
    private static GameMap chatStateMap;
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

    static void run(byte[] input) throws Exception {
        run(new ByteArrayInputStream(input));
    }

    private static void run(InputStream inputStream) throws Exception {
        SettlersModelFuzzMetrics.inputStarted();
        var input = new PushbackInputStream(inputStream, 1);
        var setup = readSetup(input);
        if (setup == null) {
            return;
        }

        var mapFile = MAP_FILES.get(setup.mapSelector() % MAP_FILES.size());
        clearPreviousChatState();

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
        chatStateMap = map;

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
            int commandByte;

            try {
                if (setup.firstCommandByte() >= 0) {
                    commandByte = setup.firstCommandByte();
                    setup = new Setup(setup.mapSelector(), setup.playerCountSelector(), setup.nationSelectors(),
                            setup.playerTypeSelectors(), setup.resourceSelector(), setup.headquartersPattern(), -1);
                } else {
                    commandByte = arguments.getUnsignedIntFor1Chars();
                }
            } catch (EOFException e) {
                SettlersModelFuzzMetrics.observeSituation(map);
                return;
            } catch (Exception e) {
                rejectCommand(e);
                SettlersModelFuzzMetrics.observeSituation(map);
                return;
            }

            int commandIndex = commandByte % NUMBER_COMMANDS;
            long gameTimeBeforeCommand;
            try {
                gameTimeBeforeCommand = map.getTime();
            } catch (Exception exception) {
                rejectCommand(exception);
                continue;
            }
            SettlersModelFuzzMetrics.commandStarted();

            boolean commandCallCompleted = false;
            try {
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
                    case 85: // SET INITIAL RESOURCES FOR A HEADQUARTERS
                        setInitialResources(map, arguments);
                        break;
                    case 86: // CHEAT
                        cheat(map, arguments);
                        break;
                    case 87: // PREPARE FOR EXPEDITION
                        prepareForExpedition(map, arguments);
                        break;
                    case 88: // START EXPEDITION
                        startExpedition(map, arguments);
                        break;
                    case 89: // SEND CHAT MESSAGE TO ROOM OR GAME
                        sendChatMessage(map, arguments);
                        break;
                    case 90: // GET CHAT HISTORY FOR ROOM OR GAME
                        getChatHistory(map, arguments);
                        break;
                    case 91: // GET CHAT HISTORY FOR ROOMS
                        getChatHistories(map, arguments);
                        break;
                    case 92: // PRODUCE SHIPS
                        produceShips(map, arguments);
                        break;
                    default:
                        System.out.println("CAN'T HANDLE: '" + commandIndex + "'");
                        SettlersModelFuzzMetrics.observeSituation(map);
                        return;
                }
                commandCallCompleted = true;
            } catch (SettlersModelDriverException | InvalidUserActionException e) {
                rejectCommand(e);
            } catch (Exception e) {
                var invalidAction = findInvalidUserActionCause(e);
                if (invalidAction == null) {
                    throw e;
                }

                rejectCommand(invalidAction);
            }

            if (!commandCallCompleted) {
                continue;
            }

            long elapsedGameTime = 0;
            try {
                elapsedGameTime = map.getTime() - gameTimeBeforeCommand;
            } catch (Exception exception) {
                System.err.println("Could not measure game time after command: " + exception);
            }
            SettlersModelFuzzMetrics.commandAccepted(elapsedGameTime);
        }
    }

    private static void rejectCommand(Exception exception) {
        SettlersModelFuzzMetrics.commandRejected();
        System.out.println(exception);
    }

    private static InvalidUserActionException findInvalidUserActionCause(Throwable throwable) {
        var current = throwable;
        while (current != null) {
            if (current instanceof InvalidUserActionException invalidAction) {
                return invalidAction;
            }
            current = current.getCause();
        }
        return null;
    }

    @FunctionalInterface
    private interface CommandSetup<T> {
        T prepare() throws Exception;
    }

    @FunctionalInterface
    private interface ModelCommandCall {
        void execute() throws Exception;
    }

    @FunctionalInterface
    private interface ModelCommand<T> {
        void execute(T selectedObject) throws Exception;
    }

    private static <T> T prepareCommandSetup(CommandSetup<T> setup) throws SettlersModelDriverException {
        try {
            return setup.prepare();
        } catch (Exception exception) {
            throw new SettlersModelDriverException();
        }
    }

    private static ModelCommandCall prepareModelCommand(CommandSetup<ModelCommandCall> setup)
            throws SettlersModelDriverException {
        return prepareCommandSetup(setup);
    }

    private static void recordTestCase(java.util.function.Consumer<TestCaseGenerator> recording) {
        if (USE_TEST_CASE_GENERATOR) {
            recording.accept(testCaseGenerator);
        }
    }

    private static void executeSelectedBuildingCommand(
            GameMap map,
            ArgumentsHandler arguments,
            java.util.function.Consumer<Building> recordCommand,
            ModelCommand<Building> command
    ) throws Exception {
        prepareModelCommand(() -> {
            var building = chooseLiveCandidate(map.getBuildings(), arguments);
            if (building == null) {
                return () -> { };
            }

            if (USE_TEST_CASE_GENERATOR) {
                recordCommand.accept(building);
            }
            return () -> command.execute(building);
        }).execute();
    }

    private static void buildRoadAutomaticByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var start = arguments.getPointByIndex(map);
            var end = arguments.getPointByIndex(map);
            return () -> map.placeAutoSelectedRoad(player, start, end);
        }).execute();
    }

    private static void stopStorageOfMaterial(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var storehouses = map.getBuildings().stream().filter(Storehouse.class::isInstance).toList();
            var building = chooseLiveCandidate(storehouses, arguments);
            var material = arguments.getMaterialFromChar();
            if (building == null) {
                return () -> { };
            }

            recordTestCase(generator -> generator.recordStopStorageOfMaterial(building, material));
            return () -> ((Storehouse) building).blockDeliveryOfMaterial(material);
        }).execute();
    }

    private static void allowMaterial(GameMap map, ArgumentsHandler arguments, boolean stopSendingOut) throws Exception {
        prepareModelCommand(() -> {
            var storehouses = map.getBuildings().stream().filter(Storehouse.class::isInstance).toList();
            var building = chooseLiveCandidate(storehouses, arguments);
            var material = arguments.getMaterialFromChar();
            if (building == null) {
                return () -> { };
            }

            var storehouse = (Storehouse) building;
            return () -> {
                if (stopSendingOut) {
                    storehouse.stopPushingOut(material);
                } else {
                    storehouse.allowDeliveryOfMaterial(material);
                }
            };
        }).execute();
    }

    private static void setToolProductionPriority(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var tool = Material.TOOLS.get(arguments.getUnsignedIntFor1Chars() % Material.TOOLS.size());
            var priority = arguments.getUnsignedIntFor1Chars();
            return () -> player.setProductionQuotaForTool(tool, priority);
        }).execute();
    }

    private static Player getPlayer(GameMap map, ArgumentsHandler arguments) throws SettlersModelDriverException {
        return prepareCommandSetup(() -> arguments.getPlayerFromChar(map));
    }

    private static void listenToPlayer(GameMap map, ArgumentsHandler arguments, boolean listen) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> () -> {
            if (listen) {
                player.addPlayerChangeListener(playerChangeListener);
            } else {
                player.removePlayerChangeListener(playerChangeListener);
            }
        }).execute();
    }

    private static void listenToStatistics(GameMap map, ArgumentsHandler arguments, boolean listen) throws Exception {
        prepareModelCommand(() -> {
            arguments.getPlayerFromChar(map);
            var manager = map.getStatisticsManager();
            return () -> {
                if (listen) {
                    manager.addListener(statisticsListener);
                } else {
                    manager.removeListener(statisticsListener);
                }
            };
        }).execute();
    }

    private static void listenToChatMessages(GameMap map, ArgumentsHandler arguments, boolean listen) throws Exception {
        prepareModelCommand(() -> {
            int target = arguments.getUnsignedIntFor1Chars() % 3;
            Player player = target == 0 ? arguments.getPlayerFromChar(map) : null;
            String roomId = target == 1 ? "fuzz-room-" + arguments.getUnsignedIntFor1Chars() : null;

            return () -> {
                synchronized (ChatManager.class) {
                    if (target == 0) {
                        if (listen && !playersWithChatListener.contains(player)) {
                            ChatManager.addMessageListenerForPlayer(player, chatListener);
                            playersWithChatListener.add(player);
                        } else if (!listen && playersWithChatListener.contains(player)) {
                            ChatManager.removeMessageListenerForPlayer(player, chatListener);
                            playersWithChatListener.remove(player);
                        }
                    } else if (target == 1) {
                        if (listen && !roomsWithChatListener.contains(roomId)) {
                            ChatManager.addMessageListenerForRoom(roomId, chatListener);
                            roomsWithChatListener.add(roomId);
                        } else if (!listen && roomsWithChatListener.contains(roomId)) {
                            ChatManager.removeMessageListenerForRoom(roomId, chatListener);
                            roomsWithChatListener.remove(roomId);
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
            };
        }).execute();
    }

    private static void clearPreviousChatState() {
        synchronized (ChatManager.class) {
            playersWithChatListener.forEach(player -> ChatManager.removeMessageListenerForPlayer(player, chatListener));
            roomsWithChatListener.forEach(room -> ChatManager.removeMessageListenerForRoom(room, chatListener));

            if (listeningToGameChat && chatStateMap != null) {
                ChatManager.removeMessageListenerForGame(chatStateMap, chatListener);
            }

            roomsWithChatHistory.forEach(ChatManager::clearChatHistoryForRoom);
            if (chatStateMap != null) {
                ChatManager.clearChatHistoryForGame(chatStateMap);
            }
        }

        playersWithChatListener.clear();
        roomsWithChatListener.clear();
        roomsWithChatHistory.clear();
        listeningToGameChat = false;
        chatStateMap = null;
    }

    private static void sendChatMessage(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            boolean sendToGame = arguments.getUnsignedIntFor1Chars() % 2 == 0;
            var roomId = sendToGame ? null : getFuzzRoomId(arguments);
            var message = readChatMessage(arguments);

            return () -> {
                synchronized (ChatManager.class) {
                    if (sendToGame) {
                        ChatManager.sendChatToGame(message, player, map);
                    } else {
                        ChatManager.sendChatToRoom(roomId, message, player);
                        roomsWithChatHistory.add(roomId);
                    }
                }
            };
        }).execute();
    }

    private static void getChatHistory(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            boolean gameHistory = arguments.getUnsignedIntFor1Chars() % 2 == 0;
            var roomId = gameHistory ? null : getFuzzRoomId(arguments);

            return () -> {
                synchronized (ChatManager.class) {
                    if (gameHistory) {
                        ChatManager.getChatHistoryForGame(map);
                    } else {
                        ChatManager.getChatHistoryForRoom(roomId);
                    }
                }
            };
        }).execute();
    }

    private static void getChatHistories(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            int roomCount = arguments.getUnsignedIntFor1Chars() % 5;
            var roomIds = new ArrayList<String>();

            for (int index = 0; index < roomCount; index++) {
                boolean gameHistory = arguments.getUnsignedIntFor1Chars() % 2 == 0;
                roomIds.add(gameHistory ? "game-fuzz" : getFuzzRoomId(arguments));
            }

            return () -> {
                synchronized (ChatManager.class) {
                    for (var roomId : roomIds) {
                        if (roomId.startsWith("game-")) {
                            ChatManager.getChatHistoryForGame(map);
                        } else {
                            ChatManager.getChatHistoryForRoom(roomId);
                        }
                    }
                }
            };
        }).execute();
    }

    private static String getFuzzRoomId(ArgumentsHandler arguments) throws java.io.IOException {
        return "fuzz-room-" + arguments.getUnsignedIntFor1Chars() % 16;
    }

    private static String readChatMessage(ArgumentsHandler arguments) throws java.io.IOException {
        int length = arguments.getUnsignedIntFor1Chars() % 64;
        var message = new byte[length];

        for (int index = 0; index < length; index++) {
            message[index] = (byte) arguments.getUnsignedIntFor1Chars();
        }

        return new String(message, StandardCharsets.ISO_8859_1);
    }

    private static void monitorGameView(GameMap map, ArgumentsHandler arguments, boolean listen) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> () -> {
            if (listen) {
                player.monitorGameView(playerGameViewMonitor);
            } else {
                player.stopMonitoringGameView(playerGameViewMonitor);
            }
        }).execute();
    }

    private static void detailedMonitoring(GameMap map, ArgumentsHandler arguments, boolean listen) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            if (arguments.getUnsignedIntFor1Chars() % 2 == 0) {
                var building = chooseLiveCandidate(map.getBuildings(), arguments);
                if (building == null) {
                    return () -> { };
                }
                return () -> {
                    if (listen) {
                        player.addDetailedMonitoring(building);
                    } else {
                        player.removeDetailedMonitoring(building);
                    }
                };
            } else {
                var flag = chooseLiveCandidate(map.getFlags(), arguments);
                if (flag == null) {
                    return () -> { };
                }
                return () -> {
                    if (listen) {
                        player.addDetailedMonitoring(flag);
                    } else {
                        player.removeDetailedMonitoring(flag);
                    }
                };
            }
        }).execute();
    }

    private static int getBoundedValue(ArgumentsHandler arguments) throws Exception {
        return arguments.getUnsignedIntFor1Chars() % 11;
    }

    private static <T> T chooseLiveCandidate(List<T> candidates, ArgumentsHandler arguments) throws java.io.IOException {
        int selector = arguments.getUnsignedIntFor1Chars();

        return candidates.isEmpty() ? null : candidates.get(selector % candidates.size());
    }

    private static void setMilitarySetting(GameMap map, ArgumentsHandler arguments, int setting) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int value = getBoundedValue(arguments);
            return () -> {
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
            };
        }).execute();
    }

    private static void setReservedSoldiers(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var rank = Rank.values()[arguments.getUnsignedIntFor1Chars() % Rank.values().length];
            int amount = arguments.getUnsignedIntFor1Chars();
            var headquarters = player.getHeadquarter()
                    .filter(Headquarter.class::isInstance)
                    .map(Headquarter.class::cast)
                    .orElse(null);
            return () -> {
                if (headquarters != null) {
                    headquarters.setReservedSoldiers(rank, amount);
                }
            };
        }).execute();
    }

    private static void setQuotaFamily(GameMap map, ArgumentsHandler arguments, int family) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int[] quotas = new int[4];
            for (int index = 0; index < quotas.length; index++) {
                quotas[index] = getBoundedValue(arguments);
            }

            return () -> {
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
            };
        }).execute();
    }

    private static void removeMessages(GameMap map, ArgumentsHandler arguments, boolean oneMessage) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var messages = player.getMessages();
            if (oneMessage) {
                if (messages.isEmpty()) {
                    return () -> { };
                }
                var message = messages.get(arguments.getUnsignedIntFor1Chars() % messages.size());
                return () -> player.removeMessage(message);
            }

            var messagesToRemove = List.copyOf(messages);
            return () -> messagesToRemove.forEach(player::removeMessage);
        }).execute();
    }

    private static void markMessageRead(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var messages = player.getMessages();
            if (messages.isEmpty()) {
                return () -> { };
            }
            Message message = messages.get(arguments.getUnsignedIntFor1Chars() % messages.size());
            return () -> player.markMessageAsRead(message);
        }).execute();
    }

    private static void placeConnection(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var from = arguments.getPointByIndex(map);
            var to = arguments.getPointByIndex(map);
            return () -> GamePlay.connectToPointByRoad(from, to, player, 0.5);
        }).execute();
    }

    private static void placeFlagAndRoad(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var flagPoint = arguments.getPointByIndex(map);
            int numberOfPoints = arguments.getUnsignedIntFor1Chars();
            var roadPoints = new ArrayList<Point>();

            for (int i = 0; i < numberOfPoints; i++) {
                roadPoints.add(arguments.getPointByIndex(map));
            }

            return () -> {
                map.placeFlag(player, flagPoint);
                map.placeRoad(player, roadPoints);
            };
        }).execute();
    }

    private static void getTransportPriority(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> player::getTransportPriorities).execute();
    }

    private static void getStatistics(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var statisticsManager = map.getStatisticsManager();
            return () -> statisticsManager.getPlayerStatistics(player);
        }).execute();
    }

    private static void getToolProductionPriorities(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> () -> Material.TOOLS.forEach(player::getProductionQuotaForTool)).execute();
    }

    private static void getMilitarySettings(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> () -> {
            player.getAmountOfSoldiersAvailableForAttack();
            player.getAmountOfSoldiersWhenPopulatingCloseToBorder();
            player.getAmountOfSoldiersWhenPopulatingAwayFromBorder();
            player.getAmountOfSoldiersWhenPopulatingFarFromBorder();
            player.getDefenseFromSurroundingBuildings();
            player.getDefenseStrength();
            player.getStrengthOfSoldiersPopulatingBuildings();
        }).execute();
    }

    private static void getProductionQuotas(GameMap map, ArgumentsHandler arguments) throws Exception {
        var player = getPlayer(map, arguments);
        prepareModelCommand(() -> () -> {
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
        }).execute();
    }

    private static void findNewRoad(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var from = arguments.getPointByIndex(map);
            var to = arguments.getPointByIndex(map);
            return () -> map.findAutoSelectedRoad(player, from, to, null);
        }).execute();
    }

    private static void getPointInformation(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            arguments.getPlayerFromChar(map);
            int numberOfPoints = arguments.getUnsignedIntFor1Chars();
            var points = new ArrayList<Point>();

            for (int i = 0; i < numberOfPoints; i++) {
                points.add(arguments.getPointByIndex(map));
            }
            return () -> points.forEach(map::getMapPoint);
        }).execute();
    }

    private static void getFlagDebugInformation(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            arguments.getPlayerFromChar(map);
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            return flag == null ? () -> { } : flag::getPosition;
        }).execute();
    }

    private static void buildAndConnectFlag(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int selector = arguments.getUnsignedIntFor1Chars();
            var availablePoints = new ArrayList<>(map.getAvailableFlagPoints(player));
            var existingFlags = map.getFlags().stream().filter(flag -> flag.getPlayer().equals(player)).toList();

            if (availablePoints.isEmpty()) {
                return () -> { };
            }

            availablePoints.sort(Comparator.comparingInt((Point point) -> point.y).thenComparingInt(point -> point.x));
            var point = availablePoints.get(selector % availablePoints.size());
            var nearestExistingFlag = existingFlags.stream()
                    .min(Comparator.comparingInt(existing -> distanceToPlayerFlags(point, List.of(existing.getPosition()))))
                    .orElse(null);

            return () -> {
                var flag = map.placeFlag(player, point);
                if (nearestExistingFlag != null) {
                    GamePlay.connectToPointByRoad(
                            nearestExistingFlag.getPosition(), flag.getPosition(), player, 0.5
                    );
                }
            };
        }).execute();
    }

    private static void constructAndOccupyBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int buildingSelector = arguments.getUnsignedIntFor1Chars();
            int pointSelector = arguments.getUnsignedIntFor1Chars();
            var placements = getAvailableBuildingPlacements(map, player);

            if (placements.isEmpty()) {
                return () -> { };
            }

            var placement = chooseBuildingPlacement(player, placements, buildingSelector);
            var building = placement.building();
            var point = chooseBuildingPoint(map, player, placement.availablePoints(), pointSelector);
            return () -> {
                map.placeBuilding(building, point);
                for (int tick = 0; tick < 2000 && !building.isOccupied(); tick++) {
                    map.stepTime();
                }
            };
        }).execute();
    }

    private static void produceGoods(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int selector = arguments.getUnsignedIntFor1Chars();
            var producers = player.getBuildings().stream()
                    .filter(Building::isOccupied)
                    .filter(building -> building.getProducedMaterial().length > 0)
                    .toList();

            if (producers.isEmpty()) {
                return () -> { };
            }

            var producer = producers.get(selector % producers.size());
            var materials = List.of(producer.getProducedMaterial());
            return () -> {
                producer.resumeProduction();
                for (int tick = 0; tick < 2000; tick++) {
                    if (materials.stream().anyMatch(material -> producer.getInventory().getOrDefault(material, 0) > 0)) {
                        return;
                    }
                    map.stepTime();
                }
            };
        }).execute();
    }

    private static void setInitialResources(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var houseIndex = arguments.getIntFor2Chars();
            var headquartersList = map.getBuildings().stream()
                    .filter(Building::isHeadquarter)
                    .map(Headquarter.class::cast)
                    .toList();

            if (headquartersList.isEmpty()) {
                return () -> { };
            }

            var resourceLevel = arguments.getResourceLevel();
            var headquarters = headquartersList.get(houseIndex % headquartersList.size());
            return () -> headquarters.setInitialResources(resourceLevel);
        }).execute();
    }

    private static void useStoredGoods(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            int selector = arguments.getUnsignedIntFor1Chars();
            var stockedStorehouses = map.getBuildings().stream()
                    .filter(Storehouse.class::isInstance)
                    .map(Storehouse.class::cast)
                    .filter(storehouse -> storehouse.getInventory().values().stream().anyMatch(amount -> amount > 0))
                    .toList();

            if (stockedStorehouses.isEmpty()) {
                return () -> { };
            }

            var storehouse = stockedStorehouses.get(selector % stockedStorehouses.size());
            var materials = storehouse.getInventory().entrySet().stream()
                    .filter(entry -> entry.getValue() > 0)
                    .map(Map.Entry::getKey)
                    .toList();

            if (materials.isEmpty()) {
                return () -> { };
            }
            var material = materials.get(selector % materials.size());
            return () -> storehouse.pushOutAll(material);
        }).execute();
    }

    private static void stopStorageOfMaterialByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var storehouses = map.getBuildings().stream().filter(Storehouse.class::isInstance).toList();
            var building = chooseLiveCandidate(storehouses, arguments);
            var material = arguments.getMaterialFromChar();
            if (building == null) {
                return () -> { };
            }

            recordTestCase(generator -> generator.recordStopStorageOfMaterial(building, material));
            return () -> ((Storehouse) building).blockDeliveryOfMaterial(material);
        }).execute();
    }

    private static void pushOutMaterial(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var storehouses = map.getBuildings().stream().filter(Storehouse.class::isInstance).toList();
            var building = chooseLiveCandidate(storehouses, arguments);
            var material = arguments.getMaterialFromChar();
            if (building == null) {
                return () -> { };
            }

            recordTestCase(generator -> generator.recordPushOutMaterial(building, material));
            return () -> ((Storehouse) building).pushOutAll(material);
        }).execute();
    }

    private static void pushOutMaterialByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        pushOutMaterial(map, arguments);
    }

    private static void upgradeBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordUpgradeBuilding,
                Building::upgrade
        );
    }

    private static void startReceivingCoinsByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordEnablePromotions,
                Building::enablePromotions
        );
    }

    private static void stopReceivingCoinsByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordDisablePromotions,
                Building::disablePromotions
        );
    }

    private static void cancelEvacuationByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordCancelEvacuation,
                Building::cancelEvacuation
        );
    }

    private static void evacuateBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordEvacuate,
                Building::evacuate
        );
    }

    private static void attackByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var building = chooseLiveCandidate(map.getBuildings(), arguments);
            if (building == null) {
                return () -> { };
            }

            var player = arguments.getPlayerFromChar(map);
            int attackers = arguments.getUnsignedIntFor1Chars();
            recordTestCase(generator -> generator.recordAttack(player, building, attackers));
            return () -> player.attack(building, attackers, AttackStrength.STRONG);
        }).execute();
    }

    private static void callGeologistAtFlagByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            if (flag == null) {
                return () -> { };
            }
            recordTestCase(generator -> generator.recordCallGeologist(flag));
            return flag::callGeologist;
        }).execute();
    }

    private static void callScoutAtFlagByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            if (flag == null) {
                return () -> { };
            }
            recordTestCase(generator -> generator.recordCallScout(flag));
            return flag::callScout;
        }).execute();
    }

    private static void tearDownBuildingByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                testCaseGenerator::recordTearDownBuilding,
                Building::tearDown
        );
    }

    private static void deleteFlagByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            if (flag == null) {
                return () -> { };
            }
            recordTestCase(generator -> generator.recordRemoveFlag(flag));
            return () -> map.removeFlag(flag);
        }).execute();
    }

    private static void deleteRoadByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var road = chooseLiveCandidate(map.getRoads(), arguments);
            if (road == null) {
                return () -> { };
            }
            recordTestCase(generator -> generator.recordRemoveRoad(road));
            return () -> map.removeRoad(road);
        }).execute();
    }

    private static void upgradeBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        upgradeBuildingByIndex(map, arguments);
    }

    private static void startReceivingCoins(GameMap map, ArgumentsHandler arguments) throws Exception {
        startReceivingCoinsByIndex(map, arguments);
    }

    private static void stopReceivingCoins(GameMap map, ArgumentsHandler arguments) throws Exception {
        stopReceivingCoinsByIndex(map, arguments);
    }

    private static void cancelEvacuation(GameMap map, ArgumentsHandler arguments) throws Exception {
        cancelEvacuationByIndex(map, arguments);
    }

    private static void evacuateBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        evacuateBuildingByIndex(map, arguments);
    }

    private static void getAvailableMines(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            recordTestCase(generator -> generator.recordGetAvailableMines(player));
            return () -> map.getAvailableMinePoints(player);
        }).execute();
    }

    private static void getAvailableFlags(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            recordTestCase(generator -> generator.recordGetAvailableFlags(player));
            return () -> map.getAvailableFlagPoints(player);
        }).execute();
    }

    private static void getPossibleAdjacentRoadPoints(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var point = arguments.getPointByIndex(map);
            recordTestCase(generator -> generator.recordGetPossibleAdjacentRoadPoints(point, player));
            return () -> map.getPossibleAdjacentRoadConnectionsIncludingEndpoints(player, point);
        }).execute();
    }

    private static void placeManualRoad(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int numberOfPoints = arguments.getUnsignedIntFor1Chars();
            var points = new ArrayList<Point>();
            for (int index = 0; index < numberOfPoints; index++) {
                points.add(arguments.getPointByIndex(map));
            }
            recordTestCase(generator -> generator.recordPlaceRoad(player, points));
            return () -> map.placeRoad(player, points);
        }).execute();
    }

    private static void getAvailableBuildings(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            if (player == null) {
                throw new SettlersModelDriverException();
            }
            recordTestCase(generator -> generator.recordGetAvailableHousePoints(player));
            return () -> map.getAvailableHousePoints(player);
        }).execute();
    }

    private static void attack(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var attacker = arguments.getPlayerFromChar(map);
            var building = chooseLiveCandidate(map.getBuildings(), arguments);
            if (building == null) {
                return () -> { };
            }
            int attackers = arguments.getUnsignedIntFor1Chars();
            recordTestCase(generator -> generator.recordAttack(attacker, building, attackers));
            return () -> attacker.attack(building, attackers, AttackStrength.STRONG);
        }).execute();
    }

    private static void changeFoodAllocation(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            try {
                var player = arguments.getPlayerFromChar(map);
                var buildingTypes = List.<Class<? extends Building>>of(
                        CoalMine.class, GraniteMine.class, IronMine.class, GoldMine.class
                );
                var buildingClass = buildingTypes.get(arguments.getUnsignedIntFor1Chars() % buildingTypes.size());
                int quota = arguments.getUnsignedIntFor1Chars();
                System.out.println("CHANGE FOOD ALLOCATION");
                System.out.println(" - Building: " + buildingClass);
                System.out.println(" - Quota: " + quota);
                recordTestCase(generator -> generator.recordSetFoodQuota(player, buildingClass, quota));
                return () -> player.setFoodQuota(buildingClass, quota);
            } catch (Exception exception) {
                System.out.println("CHANGE FOOD ALLOCATION - FAILED");
                throw exception;
            }
        }).execute();
    }

    private static void changeCoalAllocation(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            try {
                var player = arguments.getPlayerFromChar(map);
                var buildingClass = buildingClassMap.get(arguments.getUnsignedIntFor1Chars() % buildingClassMap.size());
                int quota = arguments.getUnsignedIntFor1Chars();
                if (player == null || buildingClass == null) {
                    throw new SettlersModelDriverException();
                }
                System.out.println("CHANGE COAL ALLOCATION");
                System.out.println(" - Building: " + buildingClass);
                System.out.println(" - Quota: "  + quota);
                recordTestCase(generator -> generator.recordSetCoalQuota(player, buildingClass, quota));
                return () -> player.setCoalQuota(buildingClass, quota);
            } catch (Exception exception) {
                System.out.println("CHANGE COAL ALLOCATION - FAILED");
                throw exception;
            }
        }).execute();
    }

    private static void changeTransportationPriority(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            try {
                var player = arguments.getPlayerFromChar(map);
                var transportCategory = TransportCategory.values()[
                        arguments.getUnsignedIntFor1Chars() % TransportCategory.values().length
                ];
                int priority = arguments.getUnsignedIntFor1Chars();
                if (player == null) {
                    throw new SettlersModelDriverException();
                }
                System.out.println("CHANGE TRANSPORTATION PRIORITY");
                System.out.println(" - Priority: " + priority);
                System.out.println(" - Material: " + transportCategory);
                recordTestCase(generator -> generator.recordSetTransportPriority(player, priority, transportCategory));
                return () -> player.setTransportPriority(priority, transportCategory);
            } catch (Exception exception) {
                System.out.println("CHANGE TRANSPORTATION PRIORITY - FAILED");
                throw exception;
            }
        }).execute();
    }

    private static void callScout(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            if (flag == null) {
                return () -> { };
            }
            System.out.println("CALL SCOUT");
            System.out.println(" - Flag: " + flag);
            recordTestCase(generator -> generator.recordCallScout(flag));
            return flag::callScout;
        }).execute();
    }

    private static void callGeologist(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            try {
                var point = arguments.getPointByIndex(map);
                var flag = map.getFlagAtPoint(point);
                if (flag == null) {
                    throw new Exception("No flag at selected point");
                }
                System.out.println("CALL GEOLOGIST");
                System.out.println(" - Flag: " + flag);
                recordTestCase(generator -> generator.recordCallGeologist(flag));
                return flag::callGeologist;
            } catch (Exception exception) {
                System.out.println("CALL GEOLOGIST - FAILED");
                throw exception;
            }
        }).execute();
    }

    private static void stopProduction(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var building = chooseLiveCandidate(map.getBuildings(), arguments);
            if (building == null) {
                return () -> { };
            }
            System.out.println("STOP PRODUCTION");
            System.out.println(" - Building: " + building);
            recordTestCase(generator -> generator.recordStopProduction(building));
            return building::stopProduction;
        }).execute();
    }

    private static void startProductionInHouseByIndex(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var building = chooseLiveCandidate(map.getBuildings(), arguments);
            if (building == null) {
                return () -> { };
            }
            System.out.println("START PRODUCTION");
            System.out.println(" - Building: " + building);
            recordTestCase(generator -> generator.recordResumeProduction(building));
            return building::resumeProduction;
        }).execute();
    }

    private static void setVegetationDownRight(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            int vegetationIndex = arguments.getUnsignedIntFor1Chars();
            var vegetation = vegetationMap.get(vegetationIndex);
            if (vegetation == null) {
                throw new SettlersModelDriverException();
            }

            var point = new Point(
                    arguments.getBoundedInt(map.getWidth()),
                    arguments.getBoundedInt(map.getHeight())
            );
            System.out.println("SET VEGETATION DOWN RIGHT");
            System.out.println(" - Point: " + point);
            System.out.println(" - Vegetation: " + vegetation);
            recordTestCase(generator -> generator.recordSetVegetationDownRight(point, vegetation));
            return () -> map.setVegetationDownRight(point, vegetation);
        }).execute();
    }

    private static void setVegetationBelow(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            int vegetationIndex = arguments.getUnsignedIntFor1Chars();
            var vegetation = vegetationMap.get(vegetationIndex);
            if (vegetation == null) {
                throw new SettlersModelDriverException();
            }

            var point = arguments.getPointByIndex(map);
            System.out.println("SET VEGETATION BELOW");
            System.out.println(" - Point: " + point);
            System.out.println(" - Vegetation: " + vegetation);
            recordTestCase(generator -> generator.recordSetVegetationBelow(point, vegetation));
            return () -> map.setVegetationBelow(point, vegetation);
        }).execute();
    }

    /**
     *
     * DELETE_BUILDING_AT_POINT POINT.X POINT.Y
     *
     */
    private static void deleteBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        executeSelectedBuildingCommand(
                map,
                arguments,
                building -> {
                    System.out.println("DELETE_BUILDING_AT_POINT");
                    System.out.println(" - Building: " + building);
                    recordTestCase(generator -> generator.recordTearDownBuilding(building));
                },
                Building::tearDown
        );
    }

    /**
     *
     * RAISE_BUILDING PLAYER_ID TYPE POINT.X POINT.Y
     *                    1      2     3       3
     */
    private static void raiseBuilding(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int buildingSelector = arguments.getUnsignedIntFor1Chars();
            int pointSelector = arguments.getUnsignedIntFor1Chars();
            var placements = getAvailableBuildingPlacements(map, player);

            if (placements.isEmpty()) {
                return () -> { };
            }

            var placement = chooseBuildingPlacement(player, placements, buildingSelector);
            var building = placement.building();
            var point = chooseBuildingPoint(map, player, placement.availablePoints(), pointSelector);
            System.out.println("RAISE BUILDING");
            System.out.println(" - Building: " + building);
            System.out.println(" - Point: " + point);
            recordTestCase(generator -> generator.recordPlaceBuilding(building, point));
            return () -> map.placeBuilding(building, point);
        }).execute();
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
        prepareModelCommand(() -> {
            int tickBudget = FAST_FORWARD_BUDGETS[
                    arguments.getUnsignedIntFor1Chars() % FAST_FORWARD_BUDGETS.length
            ];
            var progressBefore = getGameProgress(map);
            return () -> {
                int minimumTicksBeforeMilestone = Math.min(16, tickBudget);
                int iterations = 0;
                System.out.println("FAST FORWARD");
                System.out.println(" - Tick budget: " + tickBudget);

                for (; iterations < tickBudget; iterations++) {
                    map.stepTime();

                    if (iterations + 1 >= minimumTicksBeforeMilestone
                            && !progressBefore.equals(prepareCommandSetup(() -> getGameProgress(map)))) {
                        iterations++;
                        break;
                    }
                }

                int completedIterations = iterations;
                prepareCommandSetup(() -> {
                    recordTestCase(generator -> generator.recordFastForward(completedIterations, map));
                    return null;
                });
                System.out.println(" - Iterations: " + iterations);
            };
        }).execute();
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
        prepareModelCommand(() -> {
            var flag = chooseLiveCandidate(map.getFlags(), arguments);
            if (flag == null) {
                return () -> { };
            }

            System.out.println("DELETE FLAG AT POINT");
            System.out.println(" - Flag: " + flag);
            recordTestCase(generator -> generator.recordRemoveFlag(flag));
            return () -> map.removeFlag(flag);
        }).execute();
    }

    /**
     *
     * RAISE_FLAG PLAYER_ID POINT.X POINT.Y
     *
     */
    private static void raiseFlag(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int pointSelector = arguments.getUnsignedIntFor1Chars();
            var availablePoints = new ArrayList<>(map.getAvailableFlagPoints(player));
            availablePoints.sort(Comparator.comparingInt((Point point) -> point.y).thenComparingInt(point -> point.x));

            if (availablePoints.isEmpty()) {
                return () -> { };
            }

            var point = availablePoints.get(pointSelector % availablePoints.size());
            System.out.println("RAISE FLAG");
            System.out.println(" - Point: " + point);
            recordTestCase(generator -> generator.recordPlaceFlag(player, point));
            return () -> map.placeFlag(player, point);
        }).execute();
    }

    /**
     *
     * DELETE_ROAD ROAD_ID
     */
    private static void deleteRoadAtPoint(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var road = chooseLiveCandidate(map.getRoads(), arguments);
            if (road == null) {
                return () -> { };
            }

            System.out.println("DELETE ROAD AT POINT");
            System.out.println(" - Road: " + road);
            recordTestCase(generator -> generator.recordRemoveRoad(road));
            return () -> map.removeRoad(road);
        }).execute();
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
    private static void buildRoadAutomatic(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            var start = arguments.getPointByIndex(map);
            var end = arguments.getPointByIndex(map);
            System.out.println("PLACE ROAD AUTOMATICALLY");
            System.out.println(" - Start: " + start);
            System.out.println(" - End: " + end);
            System.out.println(" - Player: " + player);
            recordTestCase(generator -> generator.recordPlaceRoadAutomatically(player, start, end));
            return () -> map.placeAutoSelectedRoad(player, start, end);
        }).execute();
    }

    private static void cheat(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var player = arguments.getPlayerFromChar(map);
            int cheatSelector = arguments.getUnsignedIntFor1Chars() % 3;
            var headquarters = map.getBuildings().stream()
                    .filter(Headquarter.class::isInstance)
                    .map(Headquarter.class::cast)
                    .filter(building -> building.getPlayer() == player)
                    .findFirst()
                    .orElse(null);

            return () -> {
                if (cheatSelector == 0 && headquarters != null) {
                    for (var material : Material.values()) {
                        for (int amount = 0; amount < 10; amount++) {
                            headquarters.promiseDelivery(material);
                            headquarters.putCargo(new Cargo(material, map));
                        }
                    }
                } else if (cheatSelector == 1) {
                    GameUtils.discoverFullMap(player);
                }
            };
        }).execute();
    }

    private static void prepareForExpedition(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var harbors = map.getBuildings().stream()
                    .filter(Harbor.class::isInstance)
                    .map(Harbor.class::cast)
                    .toList();
            var harbor = chooseLiveCandidate(harbors, arguments);
            if (harbor == null) {
                return () -> { };
            }

            return harbor::prepareForExpedition;
        }).execute();
    }

    private static void startExpedition(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var ship = chooseLiveCandidate(map.getShips(), arguments);
            int directionIndex = arguments.getUnsignedIntFor1Chars() % CompassDirection.values().length;
            var direction = CompassDirection.values()[directionIndex].toSimpleDirection();
            if (ship == null) {
                return () -> { };
            }

            return () -> ship.startExpedition(direction);
        }).execute();
    }

    private static void produceShips(GameMap map, ArgumentsHandler arguments) throws Exception {
        prepareModelCommand(() -> {
            var shipyards = map.getBuildings().stream()
                    .filter(Shipyard.class::isInstance)
                    .map(Shipyard.class::cast)
                    .toList();
            var shipyard = chooseLiveCandidate(shipyards, arguments);
            boolean shouldProduceShips = arguments.getUnsignedIntFor1Chars() % 2 == 0;

            if (shipyard == null) {
                return () -> { };
            }

            return () -> {
                if (shouldProduceShips) {
                    shipyard.produceShips();
                } else {
                    shipyard.produceBoats();
                }
            };
        }).execute();
    }
}

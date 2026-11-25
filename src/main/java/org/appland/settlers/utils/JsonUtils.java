package org.appland.settlers.utils;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.chat.ChatManager;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.maps.utils.GeometryMapping;
import org.appland.settlers.model.BorderChange;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.Crop;
import org.appland.settlers.model.DecorationType;
import org.appland.settlers.model.Direction;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameChangesList;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.Sign;
import org.appland.settlers.model.Stone;
import org.appland.settlers.model.TransportCategory;
import org.appland.settlers.model.Tree;
import org.appland.settlers.model.WorkerAction;
import org.appland.settlers.model.actors.Courier;
import org.appland.settlers.model.actors.Pig;
import org.appland.settlers.model.actors.Rank;
import org.appland.settlers.model.actors.Ship;
import org.appland.settlers.model.actors.Soldier;
import org.appland.settlers.model.actors.WildAnimal;
import org.appland.settlers.model.actors.Worker;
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
import org.appland.settlers.model.buildings.LookoutTower;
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
import org.appland.settlers.model.messages.BombardedByCatapultMessage;
import org.appland.settlers.model.messages.BuildingCapturedMessage;
import org.appland.settlers.model.messages.BuildingLostMessage;
import org.appland.settlers.model.messages.GameEndedMessage;
import org.appland.settlers.model.messages.GeologistFindMessage;
import org.appland.settlers.model.messages.HarborIsFinishedMessage;
import org.appland.settlers.model.messages.Message;
import org.appland.settlers.model.messages.MilitaryBuildingCausedLostLandMessage;
import org.appland.settlers.model.messages.MilitaryBuildingOccupiedMessage;
import org.appland.settlers.model.messages.MilitaryBuildingReadyMessage;
import org.appland.settlers.model.messages.NoMoreResourcesMessage;
import org.appland.settlers.model.messages.ShipHasReachedDestinationMessage;
import org.appland.settlers.model.messages.ShipReadyForExpeditionMessage;
import org.appland.settlers.model.messages.StoreHouseIsReadyMessage;
import org.appland.settlers.model.messages.TreeConservationProgramActivatedMessage;
import org.appland.settlers.model.messages.TreeConservationProgramDeactivatedMessage;
import org.appland.settlers.model.messages.UnderAttackMessage;
import org.appland.settlers.model.statistics.Measurement;
import org.appland.settlers.model.statistics.StatisticsManager;
import org.appland.settlers.rest.resource.GameResource;
import org.appland.settlers.rest.resource.IdManager;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import static java.util.Map.entry;
import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.messages.Message.MessageType.*;

public class JsonUtils {
    private final IdManager idManager;

    public JsonUtils(IdManager idManager) {
        this.idManager = idManager;
    }

    public static JSONObject decorationToJson(DecorationType decorationType, Point point) {
        return new JSONObject(Map.of(
                "x", point.x,
                "y", point.y,
                "decoration", decorationType.name().toUpperCase()
        ));
    }

    public JSONArray gamesToJson(Collection<GameResource> games) {
        return toJsonArray(games, this::gameToJson);
    }

    public JSONArray chatMessagesToRoomToJson(Collection<ChatManager.ChatMessage> chatMessages, String roomId) {
        return toJsonArray(chatMessages, chatMessage -> new JSONObject(Map.of(
                "id", idManager.getId(chatMessage),
                "fromName", chatMessage.from().getName(),
                "fromPlayerId", idManager.getId(chatMessage.from()),
                "toRoomId", roomId,
                "text", chatMessage.text(),
                "time", simpleTimeToJson(chatMessage.time())
        )));
    }

    JSONObject simpleTimeToJson(ChatManager.SimpleTime time) {
        return new JSONObject(Map.of(
                "hours", time.hours(),
                "minutes", time.minutes(),
                "seconds", time.seconds()
        ));
    }

    public JSONObject gameToJson(GameResource gameResource) {
        var jsonGame = new JSONObject(Map.of(
                "id", idManager.getId(gameResource),
                "name", gameResource.getName(),
                "players", playersToJson(gameResource.getPlayers(), gameResource),
                "status", gameResource.status.name().toUpperCase(),
                "initialResources", gameResource.getResources().name().toUpperCase(),
                "othersCanJoin", gameResource.getOthersCanJoin(),
                "cheatingEnabled", gameResource.getCheatingEnabled()
        ));

        var mapFile = gameResource.getMapFile();
        if (mapFile != null) {
            jsonGame.put("mapId", idManager.getId(mapFile));
            jsonGame.put("map", mapFileToJson(mapFile));
        }

        if (gameResource.isStarted()) {
            var gameSpeed = gameResource.getGameSpeed();

            int tick = switch (gameSpeed) {
                case VERY_FAST -> 50;
                case FAST -> 100;
                case NORMAL -> 200;
                case SLOW -> 400;
            };

            jsonGame.put("gameSpeed", gameSpeed.name().toUpperCase());
            jsonGame.put("tick", tick);
        }

        return jsonGame;
    }

    JSONArray playersToJson(Collection<Player> players, GameResource gameResource) {
        return toJsonArray(players, player -> playerToJson(player, gameResource));
    }

    JSONObject playerToJson(Player player, GameResource gameResource) {
        var jsonPlayer = playerToJson(player);

        jsonPlayer.put("type", gameResource.isComputerPlayer(player) ? "COMPUTER" : "HUMAN");

        // Get the player's "center spot"
        player.getBuildings().stream()
                .filter(building -> building instanceof Headquarter)
                .findFirst()
                .ifPresent(building -> jsonPlayer.put("centerPoint", pointToJson(building.getPosition())));

        return jsonPlayer;
    }

    public JSONArray pointsToJson(Collection<Point> points) {
        return toJsonArray(points, this::pointToJson);
    }

    public JSONObject pointToJson(Point point) {
        return new JSONObject(Map.of(
                "x", point.x,
                "y", point.y
        ));
    }

    public List<Player> jsonToPlayers(JSONArray jsonPlayers) {
        if (jsonPlayers == null) {
            return new ArrayList<>();
        }

        return jsonToList(jsonPlayers, this::jsonToPlayer);
    }

    Player jsonToPlayer(JSONObject jsonPlayer) {
        if (jsonPlayer.containsKey("id")) {
            return (Player) idManager.getObject((String) jsonPlayer.get("id"));
        }

        var name = (String) jsonPlayer.get("name");
        var color = jsonToPlayerColor((String) jsonPlayer.get("color"));
        var nation = (Nation) jsonToEnum((String) jsonPlayer.get("nation"), Nation.class);

        if (jsonPlayer.containsKey("type")) {
            var playerType = (PlayerType) jsonToEnum((String) jsonPlayer.get("type"), PlayerType.class);
            return new Player(name, color, nation, playerType);
        } else {
            return new Player(name, color, nation, PlayerType.HUMAN);
        }
    }

    private PlayerColor jsonToPlayerColor(String colorName) {
        return (PlayerColor) jsonToEnum(colorName, PlayerColor.class);
    }

    public JSONObject pointToDetailedJson(Point point, Player player, GameMap map) throws InvalidUserActionException {
        var jsonPointInfo = pointToJson(point);

        if (player.getDiscoveredLand().contains(point)) {
            if (map.isBuildingAtPoint(point)) {
                var building = map.getBuildingAtPoint(point);
                jsonPointInfo.put("building", houseToJson(building, player));
                jsonPointInfo.put("is", "BUILDING");
                jsonPointInfo.put("buildingId", idManager.getId(building));
            } else if (map.isFlagAtPoint(point)) {
                jsonPointInfo.put("is", "FLAG");
                jsonPointInfo.put("flagId", idManager.getId(map.getFlagAtPoint(point)));
            } else if (map.isRoadAtPoint(point)) {
                jsonPointInfo.put("is", "ROAD");
                jsonPointInfo.put("roadId", idManager.getId(map.getRoadAtPoint(point)));
            }

            var canBuild = new JSONArray();
            jsonPointInfo.put("canBuild", canBuild);

            try {
                if (map.isAvailableFlagPoint(player, point)) {
                    canBuild.add("FLAG");
                }

                if (map.isAvailableMinePoint(player, point)) {
                    canBuild.add("MINE");
                }

                var size = map.isAvailableHousePoint(player, point);
                if (size != null) {
                    switch (size) {
                        case LARGE -> canBuild.addAll(List.of("LARGE", "MEDIUM", "SMALL"));
                        case MEDIUM -> canBuild.addAll(List.of("MEDIUM", "SMALL"));
                        case SMALL -> canBuild.add("SMALL");
                    }
                }

                // Fill in available connections for a new road
                jsonPointInfo.put("possibleRoadConnections", pointsToJson(
                        map.getPossibleAdjacentRoadConnectionsIncludingEndpoints(player, point))
                );
            } catch (Exception ex) {
                Logger.getLogger(JsonUtils.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        return jsonPointInfo;
    }

    private String buildingStateToString(Building building) {
        if (building.isPlanned()) {
            return "PLANNED";
        } else if (building.isUnderConstruction()) {
            return "UNFINISHED";
        } else if (building.isReady() && !building.isOccupied()) {
            return "UNOCCUPIED";
        } else if (building.isReady() && building.isOccupied()) {
            return "OCCUPIED";
        } else if (building.isBurningDown()) {
            return "BURNING";
        } else if (building.isDestroyed()) {
            return "DESTROYED";
        }

        System.out.printf("Can't translate state to string for building: %s", building);

        System.exit(1);

        return "";
    }

    public JSONObject houseToJson(Building building, Player player) throws InvalidUserActionException {
        var jsonResources = new JSONObject();

        for (var material : Material.values()) {
            int amountCanHold = building.getCanHoldAmount(material);
            int amountAvailable = building.getAmount(material);

            if (amountAvailable > 0 || amountCanHold > 0) {
                var jsonResource = new JSONObject();

                jsonResource.put("has", amountAvailable);

                if (amountCanHold > 0) {
                    jsonResource.put("canHold", amountCanHold);
                }

                jsonResources.put(material.name().toUpperCase(), jsonResource);
            }
        }

        var jsonHouse = new JSONObject(Map.of(
                "id", idManager.getId(building),
                "x", building.getPosition().x,
                "y", building.getPosition().y,
                "playerId", idManager.getId(building.getPlayer()),
                "type", building.getClass().getSimpleName(),
                "nation", building.getPlayer().getNation().name().toUpperCase(),
                "resources", jsonResources,
                "state", buildingStateToString(building)
        ));

        if (building.canProduce()) {
            var jsonProduces = new JSONArray();

            jsonHouse.put("productivity", building.getProductivity());
            jsonHouse.put("produces", jsonProduces);

            for (var material : building.getProducedMaterial()) {
                jsonProduces.add(material.name().toUpperCase());
            }

            jsonHouse.put("isWorking", building.isWorking());
            jsonHouse.put("productionEnabled", building.isProductionEnabled());
        }

        if (building.isUnderConstruction()) {
            jsonHouse.put("constructionProgress", building.getConstructionProgress());
        } else if (building.isReady()) {
            jsonHouse.put("door", building.isDoorClosed() ? "CLOSED" : "OPEN");
        }

        // Add amount of hosted soldiers for military buildings
        if (building.isMilitaryBuilding() && building.isReady()) {
            var jsonSoldiers = toJsonArray(building.getHostedSoldiers(), soldier -> soldier.getRank().name().toUpperCase());

            jsonHouse.put("soldiers", jsonSoldiers);
            jsonHouse.put("maxSoldiers", building.getMaxHostedSoldiers());
            jsonHouse.put("evacuated", building.isEvacuated());
            jsonHouse.put("promotionsEnabled", building.isPromotionEnabled());

            if (building.isUpgrading()) {
                jsonHouse.put("upgrading", true);
            }
        }

        // Add house type specific fields
        switch (building) {
            case Headquarter headquarter -> {
                var jsonReserved = new JSONObject();
                var jsonInReserve = new JSONObject();

                jsonHouse.put("reserved", jsonReserved);
                jsonHouse.put("inReserve", jsonInReserve);

                Arrays.stream(Rank.values()).iterator().forEachRemaining(
                        rank -> {
                            jsonReserved.put(rank.name().toUpperCase(), headquarter.getReservedSoldiers(rank));
                            jsonInReserve.put(rank.name().toUpperCase(), headquarter.getActualReservedSoldiers().get(rank));
                        });
            }

            case PigFarm pigFarm -> {
                if (pigFarm.isReady()) {
                    jsonHouse.put("pigs", pigsToJson(pigFarm.getPigs()));
                }
            }

            case DonkeyFarm donkeyFarm -> {
                if (donkeyFarm.isReady()) {
                    jsonHouse.put("donkeys", donkeysToJson(donkeyFarm.getDonkeys()));
                }
            }

            default -> {}
        }

        if (!building.getPlayer().equals(player) && building.isMilitaryBuilding() && building.isOccupied()) {
            int availableAttackers = player.getNumberOfAvailableAttackers(building);

            jsonHouse.put("availableAttackers", availableAttackers);
        }

        return jsonHouse;
    }

    private JSONArray donkeysToJson(List<DonkeyFarm.BreedingDonkey> donkeys) {
        return toJsonArray(donkeys, donkey -> new JSONObject(Map.of(
                "id", idManager.getId(donkey),
                "slot", donkey.slot().name().toUpperCase()
        )));
    }

    private JSONArray pigsToJson(List<Pig> pigs) {
        return toJsonArray(pigs, pig -> new JSONObject(Map.of(
                "id", idManager.getId(pig),
                "slot", pig.slot().name().toUpperCase(),
                "age", pig.getAge().name().toUpperCase()
        )));
    }

    <T> List<T> jsonArrayToList(JSONArray jsonArray, Function<JSONObject, T> jsonToObject) {
        var points = new ArrayList<T>();

        for (var point : jsonArray) {
            points.add(jsonToObject.apply((JSONObject) point));
        }

        return points;
    }

    public List<Point> jsonToPoints(JSONArray jsonPoints) {
        return jsonArrayToList(jsonPoints, this::jsonToPoint);
    }

    public int jsonToInt(Object jsonValue) {
        return jsonValue instanceof String ? Integer.parseInt((String) jsonValue) : ((Number) jsonValue).intValue();
    }

    public Point jsonToPoint(JSONObject point) {
        return new Point(
                jsonToInt(point.get("x")),
                jsonToInt(point.get("y"))
        );
    }

    public Building buildingFactory(JSONObject jsonHouse, Player player) {
        var buildingType = (String)jsonHouse.get("type");

        return buildingFactory(buildingType, player);
    }

    public Building buildingFactory(String buildingType, Player player) {
        return switch (buildingType) {
            case "ForesterHut" -> new ForesterHut(player);
            case "Woodcutter" -> new Woodcutter(player);
            case "Quarry" -> new Quarry(player);
            case "Headquarter" -> new Headquarter(player);
            case "Sawmill" -> new Sawmill(player);
            case "Farm" -> new Farm(player);
            case "Barracks" -> new Barracks(player);
            case "Well" -> new Well(player);
            case "Mill" -> new Mill(player);
            case "Bakery" -> new Bakery(player);
            case "Fishery" -> new Fishery(player);
            case "GoldMine" -> new GoldMine(player);
            case "IronMine" -> new IronMine(player);
            case "CoalMine" -> new CoalMine(player);
            case "GraniteMine" -> new GraniteMine(player);
            case "PigFarm" -> new PigFarm(player);
            case "Mint" -> new Mint(player);
            case "SlaughterHouse" -> new SlaughterHouse(player);
            case "DonkeyFarm" -> new DonkeyFarm(player);
            case "GuardHouse" -> new GuardHouse(player);
            case "WatchTower" -> new WatchTower(player);
            case "Fortress" -> new Fortress(player);
            case "Catapult" -> new Catapult(player);
            case "HunterHut" -> new HunterHut(player);
            case "IronSmelter" -> new IronSmelter(player);
            case "Armory" -> new Armory(player);
            case "Brewery" -> new Brewery(player);
            case "Storehouse" -> new Storehouse(player);
            case "LookoutTower" -> new LookoutTower(player);
            case "Metalworks" -> new Metalworks(player);
            case "Shipyard" -> new Shipyard(player);
            case "Harbor" -> new Harbor(player);
            default -> {
                System.out.println("DON'T KNOW HOW TO CREATE BUILDING " + buildingType);
                System.exit(1);
                yield null;
            }
        };
    }

    JSONObject treeToJson(Tree tree) {
        return new JSONObject(Map.of(
                "id", idManager.getId(tree),
                "x", tree.getPosition().x,
                "y", tree.getPosition().y,
                "type", tree.getTreeType().name().toUpperCase(),
                "size", tree.getSize().name().toUpperCase()
        ));
    }

    JSONObject stoneToJson(Stone stone) {
        return new JSONObject(Map.of(
                "id", idManager.getId(stone),
                "x", stone.getPosition().x,
                "y", stone.getPosition().y,
                "type", stone.getStoneType().name().toUpperCase(),
                "amount", stone.getStoneAmount().name().toUpperCase()
        ));
    }

    JSONObject workerToJson(Worker worker) {
        var jsonWorker = new JSONObject(Map.of(
                "id", idManager.getId(worker),
                "x", worker.getPosition().x,
                "y", worker.getPosition().y,
                "type", workerTypeToJson(worker),
                "inside", worker.isInsideBuilding(),
                "betweenPoints", !worker.isExactlyAtPoint(),
                "direction", worker.getDirection().toCompassDirection().name().toUpperCase(),
                "color", worker.getPlayer().getColor().name().toUpperCase(),
                "nation", worker.getPlayer().getNation().name().toUpperCase()
        ));

        var height = worker.getPlayer().getMap().getHeight();
        if (!worker.isExactlyAtPoint() || !GeometryMapping.isValidGamePoint(worker.getPosition(), height)) {
            jsonWorker.put("previous", pointToJson(worker.getLastPoint()));
            jsonWorker.put("next", pointToJson(worker.getNextPoint()));
            jsonWorker.put("percentageTraveled", worker.getPercentageOfDistanceTraveled());
            jsonWorker.put("plannedPath", pointsToJson(worker.getPlannedPath()));
        } else {
            jsonWorker.put("percentageTraveled", 0);
        }

        if (worker instanceof Courier courier) {
            jsonWorker.put("bodyType", courier.getBodyType().name().toUpperCase());
        }

        if (worker.getCargo() != null) {
            jsonWorker.put("cargo", worker.getCargo().getMaterial().name().toUpperCase());
        }

        return jsonWorker;
    }

    public JSONObject flagToJson(Flag flag) {
        var jsonFlag = new JSONObject(Map.of(
                "id", idManager.getId(flag),
                "x", flag.getPosition().x,
                "y", flag.getPosition().y,
                "playerId", idManager.getId(flag.getPlayer()),
                "type", flag.getType().name(),
                "nation", flag.getPlayer().getNation().name().toUpperCase(),
                "color", flag.getPlayer().getColor().name().toUpperCase()
        ));

        if (!flag.getStackedCargo().isEmpty()) {
            jsonFlag.put("stackedCargo", cargosToMaterialJson(flag.getStackedCargo()));
        }

        return jsonFlag;
    }

    private JSONArray cargosToMaterialJson(Collection<Cargo> cargos) {
        return toJsonArray(cargos, cargo -> cargo.getMaterial().name().toUpperCase());
    }

    JSONObject roadToJson(Road road) {
        return new JSONObject(Map.of(
                "id", idManager.getId(road),
                "playerId", idManager.getId(road.getPlayer()),
                "points", toJsonArray(road.getWayPoints(), this::pointToJson),
                "type", road.isMainRoad() ? "MAIN" : "NORMAL"
        ));
    }

    JSONObject borderToJson(Player player, String playerId) {
        return new JSONObject(Map.of(
                "playerId", playerId,
                "points", pointsToJson(player.getBorderPoints())
        ));
    }

    JSONObject signToJson(Sign sign) {
        var jsonSign = new JSONObject(Map.of(
                "id", idManager.getId(sign),
                "x", sign.getPosition().x,
                "y", sign.getPosition().y
        ));

        if (sign.isEmpty()) {
            jsonSign.put("type", null);
        } else {
            switch (sign.getType()) {
                case GOLD -> jsonSign.put("type", "GOLD");
                case IRON -> jsonSign.put("type", "IRON");
                case COAL -> jsonSign.put("type", "COAL");
                case STONE -> jsonSign.put("type", "STONE");
                case WATER -> jsonSign.put("type", "WATER");
                default -> {
                    System.out.println("Cannot have sign of type " + sign.getType());
                    System.exit(1);
                }
            }
        }

        if (sign.getSize() != null) {
            jsonSign.put("amount", sign.getSize().toString().toUpperCase());
        }

        return jsonSign;
    }

    JSONObject cropToJson(Crop crop) {
        return new JSONObject(Map.of(
                "id", idManager.getId(crop),
                "state", crop.getGrowthState().name().toUpperCase(),
                "type", crop.getType().name().toUpperCase(),
                "x", crop.getPosition().x,
                "y", crop.getPosition().y
        ));
    }

    public JSONObject playerToJson(Player player) {
        var jsonCoalQuota = new JSONObject(Map.of(
                "mint", player.getCoalQuota(Mint.class),
                "armory", player.getCoalQuota(Armory.class),
                "ironSmelter", player.getCoalQuota(IronSmelter.class)
        ));

        var jsonWheatQuota = new JSONObject(Map.of(
                "mill", player.getWheatQuota(Mill.class),
                "donkeyFarm", player.getWheatQuota(DonkeyFarm.class),
                "pigFarm", player.getWheatQuota(PigFarm.class),
                "brewery",  player.getWheatQuota(Brewery.class)
        ));

        var jsonWaterQuota = new JSONObject(Map.of(
                "bakery",  player.getWaterQuota(Bakery.class),
                "donkeyFarm",  player.getWaterQuota(DonkeyFarm.class),
                "pigFarm",  player.getWaterQuota(PigFarm.class),
                "brewery",  player.getWaterQuota(Brewery.class)
        ));

        var jsonIronQuota = new JSONObject(Map.of(
                "armory", player.getIronBarQuota(Armory.class),
                "metalworks", player.getIronBarQuota(Metalworks.class)
        ));

        var jsonFoodQuota = new JSONObject(Map.of(
                "ironMine", player.getFoodQuota(IronMine.class),
                "coalMine", player.getFoodQuota(CoalMine.class),
                "goldMine", player.getFoodQuota(GoldMine.class),
                "graniteMine", player.getFoodQuota(GraniteMine.class)
        ));

        var jsonPlanksQuota = new JSONObject(Map.of(
                "construction", player.getConstructionPlankQuota(),
                "shipyard", player.getShipyardPlankQuota(),
                "metalworks", player.getMetalworksPlankQuota()
        ));

        var jsonResourceQuotas = new JSONObject(Map.of(
                "COAL", jsonCoalQuota,
                "WHEAT", jsonWheatQuota,
                "WATER", jsonWaterQuota,
                "IRON", jsonIronQuota,
                "FOOD", jsonFoodQuota,
                "PLANKS", jsonPlanksQuota
        ));

        var jsonMilitarySettings = new JSONObject(Map.of(
                "strengthWhenPopulatingBuildings", player.getStrengthOfSoldiersPopulatingBuildings(),
                "defenseFromSurroundingBuildings", player.getDefenseFromSurroundingBuildings(),
                "defenseStrength", player.getDefenseStrength(),
                "soldiersAvailableForAttack", player.getAmountOfSoldiersAvailableForAttack(),
                "militaryPopulationFarFromBorder", player.getAmountOfSoldiersWhenPopulatingFarFromBorder(),
                "militaryPopulationAwayFromBorder", player.getAmountOfSoldiersWhenPopulatingAwayFromBorder(),
                "militaryPopulationCloseToBorder", player.getAmountOfSoldiersWhenPopulatingCloseToBorder()
        ));

        return new JSONObject(Map.of(
                "id", idManager.getId(player),
                "name", player.getName(),
                "color", player.getColor().name().toUpperCase(),
                "nation", player.getNation().name().toUpperCase(),
                "discoveredPoints", pointsToJson(player.getDiscoveredLand()),
                "ownedLand", pointsToJson(player.getOwnedLand()),
                "militarySettings", jsonMilitarySettings,
                "resourceQuotas", jsonResourceQuotas,
                "toolQuotas", toolQuotasToJson(player),
                "transportPriority", transportPriorityToJson(player.getTransportPriorities())
        ));
    }

    public JSONObject mapFileToJson(MapFile mapFile) {
        return new JSONObject(Map.of(
                "id", idManager.getId(mapFile),
                "name", mapFile.getTitle(),
                "author", mapFile.getAuthor(),
                "width", mapFile.getWidth(),
                "height", mapFile.getHeight(),
                "maxPlayers", mapFile.getMaxNumberOfPlayers(),
                "startingPoints", pointsToJson(
                        mapFile.getStartingPoints().stream()
                        .map(mapFilePoint -> GeometryMapping.mapFilePointToGamePoint(mapFilePoint, mapFile.getHeight()))
                        .toList())
        ));
    }

    JSONArray housesToJson(Collection<Building> buildings, Player player) throws InvalidUserActionException {
        var jsonHouses = new JSONArray();

        for (var building : buildings) {
            jsonHouses.add(houseToJson(building, player));
        }

        return jsonHouses;
    }

    /**
     * Converts the terrain of the given MapFile to a JSON representation
     *
     * The returned data is laid out in rows, starting from the bottom-left corner. Tiles are tied to their top/top-right
     * corner. Thus, the first row only contains heights. The map file doesn't specify heights for the bottom-row so
     * re-use the heights of the second-to-bottom row.
     *
     * Map file coordinate system:
     * (0,0)               (1,0)               ... (fileWidth - 1, 0)
     *      ...
     * (0, fileHeight - 1) (1, fileHeight - 1) ... (fileWidth - 1, fileHeight - 1)
     *
     * Game engine coordinate system:
     * (0, gameHeight - 1) ... (gameWidth - 1, gameHeight - 1)
     *     ...
     * (0, 0)              ... (gameWidth - 1, gameHeight - 1)
     *
     * Tiles below:      [Map-file-row-0, ..., Map-file-row-n]
     * Tiles down-right: [Map-file-row-0, ..., Map-file-row-n]
     * Heights:          [Map-file-row-0, ..., Map-file-row-n, game-engine-bottom-row]
     *
     * @param mapFile The MapFile whose terrain should be converted to JSON
     * @return JSON representation of the terrain of the MapFile
     */
    public JSONObject mapFileTerrainToJson(MapFile mapFile) {
        var jsonHeights = new JSONArray();
        var jsonTilesBelow = new JSONArray();
        var jsonTilesDownRight = new JSONArray();

        // Fill in the other rows of heights and the tiles
        for (int fileY = 0; fileY < mapFile.getHeight(); fileY++) {
            for (int fileX = 0; fileX < mapFile.getWidth(); fileX++) {
                var index = fileY * mapFile.getWidth() + fileX;

                jsonHeights.add(mapFile.getHeights().get(index));
                jsonTilesBelow.add(mapFile.getTilesBelow().get(index).toInt());
                jsonTilesDownRight.add(mapFile.getTilesDownRight().get(index).toInt());
            }
        }

        // Fill in the bottom row of heights, re-using the values of the second-to-bottom-row
        for (int i = 0; i < mapFile.getWidth(); i++) {
            jsonHeights.add(mapFile.getHeights().get(mapFile.getWidth() * (mapFile.getHeight() - 1) + i));
        }

        return new JSONObject(Map.of(
                "tilesBelow", jsonTilesBelow,
                "tilesDownRight", jsonTilesDownRight,
                "heights", jsonHeights,
                "width", GeometryMapping.mapFileWidthToGameWidth(mapFile.getWidth()),
                "height", GeometryMapping.mapFileHeightToGameHeight(mapFile.getHeight()),
                "fileWidth", mapFile.getWidth(),
                "fileHeight", mapFile.getHeight()
        ));
    }

    public JSONObject buildingLostMessageToJson(BuildingLostMessage buildingLostMessage) {
        var building = buildingLostMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(buildingLostMessage),
                "type", "BUILDING_LOST",
                "isRead", buildingLostMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    public JSONObject buildingCapturedMessageToJson(BuildingCapturedMessage buildingCapturedMessage) {
        var building = buildingCapturedMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(buildingCapturedMessage),
                "type", "BUILDING_CAPTURED",
                "isRead", buildingCapturedMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    public JSONObject storeHouseIsReadyMessageToJson(StoreHouseIsReadyMessage storeHouseIsReadyMessage) {
        var building = storeHouseIsReadyMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(storeHouseIsReadyMessage),
                "type", "STORE_HOUSE_IS_READY",
                "isRead", storeHouseIsReadyMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    JSONObject militaryBuildingReadyMessageToJson(MilitaryBuildingReadyMessage militaryBuildingReadyMessage) {
        var building = militaryBuildingReadyMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(militaryBuildingReadyMessage),
                "type", MILITARY_BUILDING_READY.toString(),
                "isRead", militaryBuildingReadyMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getClass().getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    JSONObject noMoreResourcesMessageToJson(NoMoreResourcesMessage noMoreResourcesMessage) {
        var building = noMoreResourcesMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(noMoreResourcesMessage),
                "type", NO_MORE_RESOURCES.toString(),
                "isRead", noMoreResourcesMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    JSONObject militaryBuildingOccupiedMessageToJson(MilitaryBuildingOccupiedMessage militaryBuildingOccupiedMessage) {
        var building = militaryBuildingOccupiedMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(militaryBuildingOccupiedMessage),
                "type", MILITARY_BUILDING_OCCUPIED.toString(),
                "isRead", militaryBuildingOccupiedMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    JSONObject underAttackMessageToJson(UnderAttackMessage underAttackMessage) {
        var building = underAttackMessage.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(underAttackMessage),
                "type", UNDER_ATTACK.toString(),
                "isRead", underAttackMessage.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    JSONObject geologistFindMessageToJson(GeologistFindMessage geologistFindMessage) {
        var jsonPoint = pointToJson(geologistFindMessage.point());

        return new JSONObject(Map.of(
                "id", idManager.getId(geologistFindMessage),
                "type", GEOLOGIST_FIND.toString(),
                "isRead", geologistFindMessage.isRead(),
                "point", jsonPoint,
                "material", geologistFindMessage.material().toString()
        ));
    }

    public JSONObject gameMonitoringEventToJson(GameChangesList gameChangesList, Player player) throws InvalidUserActionException {
        var jsonMonitoringEvents = new JSONObject();

        jsonMonitoringEvents.put("time", gameChangesList.time());

        var allChangedBuildings = new HashSet<>(gameChangesList.changedBuildings());

        if (gameChangesList.transportPriorityChanged()) {
            jsonMonitoringEvents.put("transportPriority", transportPriorityToJson(player.getTransportPriorities()));
        }

        if (!gameChangesList.newWorkersOutside().isEmpty()) {
            jsonMonitoringEvents.put("newWorkersOutside", workersToJson(gameChangesList.newWorkersOutside()));
        }

        if (!gameChangesList.newWorkers().isEmpty()) {
            jsonMonitoringEvents.put("newWorkers", workersToJson(gameChangesList.newWorkers()));
        }

        if (!gameChangesList.newFallingTrees().isEmpty()) {
            jsonMonitoringEvents.put("newFallingTrees", treesToJson(gameChangesList.newFallingTrees()));
        }

        if (!gameChangesList.promotedRoads().isEmpty()) {
            jsonMonitoringEvents.put("changedRoads", roadsToJson(gameChangesList.promotedRoads()));
        }

        if (!gameChangesList.newStones().isEmpty()) {
            jsonMonitoringEvents.put("newStones", stonesToJson(gameChangesList.newStones()));
        }

        if (!gameChangesList.changedStones().isEmpty()) {
            jsonMonitoringEvents.put("changedStones", stonesToJson(gameChangesList.changedStones()));
        }

        gameChangesList.upgradedBuildings().forEach(newAndOldBuilding -> {
            // Move the id to the new building
            idManager.updateObject(newAndOldBuilding.oldBuilding, newAndOldBuilding.newBuilding);

            // Tell the frontend that the house has changed
            allChangedBuildings.add(newAndOldBuilding.newBuilding);
        });

        if (!gameChangesList.workersWithNewTargets().isEmpty()) {
            jsonMonitoringEvents.put("workersWithNewTargets", workersWithNewTargetsToJson(gameChangesList.workersWithNewTargets()));

            jsonMonitoringEvents.put("wildAnimalsWithNewTargets", wildAnimalsWithNewTargetsToJson(gameChangesList.workersWithNewTargets()));
        }

        if (!gameChangesList.shipsWithNewTargets().isEmpty()) {
            jsonMonitoringEvents.put("shipsWithNewTargets",
                    shipWithNewTargetsToJson(gameChangesList.shipsWithNewTargets()));
        }

        if (!gameChangesList.workersWithStartedActions().isEmpty()) {
            jsonMonitoringEvents.put("workersWithStartedActions", workersAndActionsToJson(gameChangesList.workersWithStartedActions()));
        }

        if (!gameChangesList.newShips().isEmpty()) {
            jsonMonitoringEvents.put("newShips", shipsToJson(gameChangesList.newShips()));
        }

        if (!gameChangesList.finishedShips().isEmpty()) {
            jsonMonitoringEvents.put("finishedShips", shipsToJson(gameChangesList.finishedShips()));
        }

        if (!gameChangesList.newBuildings().isEmpty()) {
            jsonMonitoringEvents.put("newBuildings", housesToJson(gameChangesList.newBuildings(), player));
        }

        if (!gameChangesList.newFlags().isEmpty()) {
            jsonMonitoringEvents.put("newFlags", flagsToJson(gameChangesList.newFlags()));
        }

        if (!gameChangesList.newRoads().isEmpty()) {
            jsonMonitoringEvents.put("newRoads", roadsToJson(gameChangesList.newRoads()));
        }

        if (!gameChangesList.newTrees().isEmpty()) {
            jsonMonitoringEvents.put("newTrees", newTreesToJson(gameChangesList.newTrees()));
        }

        if (!gameChangesList.discoveredDeadTrees().isEmpty()) {
            jsonMonitoringEvents.put("discoveredTrees", pointsToJson(gameChangesList.discoveredDeadTrees()));
        }

        if (!gameChangesList.newDiscoveredLand().isEmpty()) {
            jsonMonitoringEvents.put("newDiscoveredLand", newDiscoveredLandToJson(gameChangesList.newDiscoveredLand()));
        }

        if (!gameChangesList.newCrops().isEmpty()) {
            jsonMonitoringEvents.put("newCrops", newCropsToJson(gameChangesList.newCrops()));
        }

        if (!gameChangesList.newSigns().isEmpty()) {
            jsonMonitoringEvents.put("newSigns", newSignsToJson(gameChangesList.newSigns()));
        }

        if (!allChangedBuildings.isEmpty()) {
            jsonMonitoringEvents.put("changedBuildings", housesToJson(allChangedBuildings, player));
        }

        if (!gameChangesList.changedFlags().isEmpty()) {
            jsonMonitoringEvents.put("changedFlags", flagsToJson(gameChangesList.changedFlags()));
        }

        if (!gameChangesList.newDecorations().isEmpty()) {
            jsonMonitoringEvents.put("newDecorations", pointsAndDecorationsToJson(gameChangesList.newDecorations()));
        }

        if (!gameChangesList.removedDecorations().isEmpty()) {
            jsonMonitoringEvents.put("removedDecorations", pointsToJson(gameChangesList.removedDecorations()));
        }

        if (!gameChangesList.removedWorkers().isEmpty()) {
            jsonMonitoringEvents.put("removedWorkers", removedWorkersToJson(gameChangesList.removedWorkers()));

            jsonMonitoringEvents.put("removedWildAnimals", removedWildAnimalsToJson(gameChangesList.removedWorkers()));
        }

        if (!gameChangesList.removedBuildings().isEmpty()) {
            jsonMonitoringEvents.put("removedBuildings", removedBuildingsToJson(gameChangesList.removedBuildings()));
        }

        if (!gameChangesList.removedFlags().isEmpty()){
            jsonMonitoringEvents.put("removedFlags", removedFlagsToJson(gameChangesList.removedFlags()));
        }

        if (!gameChangesList.removedRoads().isEmpty()) {
            jsonMonitoringEvents.put("removedRoads", removedRoadsToJson(gameChangesList.removedRoads()));
        }

        if (!gameChangesList.removedTrees().isEmpty()) {
            jsonMonitoringEvents.put("removedTrees", removedTreesToJson(gameChangesList.removedTrees()));
        }

        if (!gameChangesList.removedDeadTrees().isEmpty()) {
            jsonMonitoringEvents.put("removedDeadTrees", pointsToJson(gameChangesList.removedDeadTrees()));
        }

        if (!gameChangesList.changedBorders().isEmpty()) {
            jsonMonitoringEvents.put("changedBorders", borderChangesToJson(gameChangesList.changedBorders()));
        }

        if (!gameChangesList.changedAvailableConstruction().isEmpty()) {
            jsonMonitoringEvents.put(
                    "changedAvailableConstruction",
                    availableConstructionChangesToJson(gameChangesList.changedAvailableConstruction(), player)
            );
        }

        if (!gameChangesList.removedCrops().isEmpty()) {
            jsonMonitoringEvents.put("removedCrops", cropsToIdJson(gameChangesList.removedCrops()));
        }

        if (!gameChangesList.harvestedCrops().isEmpty()) {
            jsonMonitoringEvents.put("harvestedCrops", cropsToIdJson(gameChangesList.harvestedCrops()));
        }

        if (!gameChangesList.removedSigns().isEmpty()) {
            jsonMonitoringEvents.put("removedSigns", removedSignsToJson(gameChangesList.removedSigns()));
        }

        if (!gameChangesList.removedStones().isEmpty()) {
            jsonMonitoringEvents.put("removedStones", removedStonesToJson(gameChangesList.removedStones()));
        }

        if (!gameChangesList.newMessages().isEmpty()) {
            jsonMonitoringEvents.put("newMessages", messagesToJson(gameChangesList.newMessages()));
        }

        if (!gameChangesList.readMessages().isEmpty()) {
            jsonMonitoringEvents.put("readMessages", messagesToJson(gameChangesList.readMessages()));
        }

        if (!gameChangesList.removedMessages().isEmpty()) {
            jsonMonitoringEvents.put("removedMessages", removedMessagesToJson(gameChangesList.removedMessages()));
        }

        if (!gameChangesList.toolQuotaChanged().isEmpty()) {
            jsonMonitoringEvents.put("changedToolQuotas", toolQuotasToJson(player));
        }

        return jsonMonitoringEvents;
    }

    private JSONArray workersToJson(Collection<Worker> workers) {
        return toJsonArray(workers, this::workerToJson);
    }

    private JSONArray removedMessagesToJson(Collection<Message> removedMessages) {
        return toJsonArray(removedMessages, idManager::getId);
    }

    private JSONArray pointsAndDecorationsToJson(Map<Point, DecorationType> pointsAndDecorations) {
        return toJsonArray(pointsAndDecorations.entrySet(), entry -> new JSONObject(Map.of(
                "x", entry.getKey().x,
                "y", entry.getKey().y,
                "decoration", entry.getValue().name().toUpperCase()
        )));
    }

    private JSONArray workersAndActionsToJson(Map<Worker, WorkerAction> workersWithStartedActions) {
        return toJsonArray(workersWithStartedActions.entrySet(), entry -> new JSONObject(Map.of(
                "id", idManager.getId(entry.getKey()),
                "x", entry.getKey().getPosition().x,
                "y", entry.getKey().getPosition().y,
                "direction", entry.getKey().getDirection().toCompassDirection().name().toUpperCase(),
                "startedAction", entry.getValue().name().toUpperCase()
        )));
    }

    private JSONArray shipWithNewTargetsToJson(List<Ship> ships) {
        return toJsonArray(ships, this::shipToJson);
    }

    private JSONObject shipToJson(Ship ship) {
        var cargos = new EnumMap<Material, Integer>(Material.class);

        for (var cargo : ship.getCargos()) {
            cargos.merge(cargo.getMaterial(), 1, Integer::sum);
        }

        var jsonShip = new JSONObject(Map.of(
                "id", idManager.getId(ship),
                "constructionState", ship.isUnderConstruction() ? "UNDER_CONSTRUCTION" : "READY", // FIXME: align this with frontend!
                "x", ship.getPosition().x,
                "y", ship.getPosition().y,
                "direction", ship.getDirection().toCompassDirection().name().toUpperCase(),
                "cargo", toJsonArray(cargos.entrySet(), entry -> new JSONObject(Map.of(
                        entry.getKey().name().toUpperCase(), entry.getValue()
                )))
        ));

        if (ship.isTraveling()) {
            jsonShip.put("betweenPoints", true);
            jsonShip.put("previous", ship.getPosition());
            jsonShip.put("next", ship.getNextPoint());
            jsonShip.put("percentageTraveled", ship.getPercentageOfDistanceTraveled());
            jsonShip.put("plannedPath", pointsToJson(ship.getPlannedPath()));
        }

        if (ship.isReadyToStartExpedition()) {
            jsonShip.put(
                    "possibleExpeditionDirections",
                    toJsonArray(
                            ship.getPossibleDirectionsForExpedition(),
                            direction -> direction.toCompassDirection().name().toUpperCase()));
        }

        return jsonShip;
    }

    private String directionToJson(Direction direction) {
        return direction.name().toUpperCase();
    }

    private JSONArray shipsToJson(List<Ship> ships) {
        return toJsonArray(ships, this::shipToJson);
    }

    private JSONArray removedWildAnimalsToJson(List<Worker> removedWorkers) {
        return toJsonArrayWithFilter(
                removedWorkers,
                idManager::getId,
                worker -> worker instanceof WildAnimal
        );
    }

    private JSONArray wildAnimalsWithNewTargetsToJson(List<Worker> workersWithNewTargets) {
        return toJsonArrayWithFilter(
                workersWithNewTargets,
                worker -> wildAnimalToJson((WildAnimal) worker),
                worker -> worker instanceof WildAnimal
        );
    }

    private JSONArray stonesToJson(Collection<Stone> stones) {
        return toJsonArray(stones, this::stoneToJson);
    }

    private JSONArray messagesToJson(Collection<Message> newGameMessages) {
        return toJsonArray(newGameMessages, message ->
                switch (message.getMessageType()) {
                    case MILITARY_BUILDING_OCCUPIED -> militaryBuildingOccupiedMessageToJson((MilitaryBuildingOccupiedMessage) message);
                    case GEOLOGIST_FIND -> geologistFindMessageToJson((GeologistFindMessage) message);
                    case MILITARY_BUILDING_READY -> militaryBuildingReadyMessageToJson((MilitaryBuildingReadyMessage) message);
                    case NO_MORE_RESOURCES -> noMoreResourcesMessageToJson((NoMoreResourcesMessage) message);
                    case UNDER_ATTACK -> underAttackMessageToJson((UnderAttackMessage) message);
                    case BUILDING_CAPTURED -> buildingCapturedMessageToJson((BuildingCapturedMessage) message);
                    case BUILDING_LOST -> buildingLostMessageToJson((BuildingLostMessage) message);
                    case STORE_HOUSE_IS_READY -> storeHouseIsReadyMessageToJson((StoreHouseIsReadyMessage) message);
                    case TREE_CONSERVATION_PROGRAM_ACTIVATED -> treeConservationProgramActivatedMessageToJson((TreeConservationProgramActivatedMessage) message);
                    case TREE_CONSERVATION_PROGRAM_DEACTIVATED -> treeConservationProgramDeactivatedMessageToJson((TreeConservationProgramDeactivatedMessage) message);
                    case MILITARY_BUILDING_CAUSED_LOST_LAND -> militaryBuildingCausedLostLandMessageToJson((MilitaryBuildingCausedLostLandMessage) message);
                    case BOMBARDED_BY_CATAPULT -> bombardedByCatapultMessageToJson((BombardedByCatapultMessage) message);
                    case HARBOR_IS_FINISHED -> harborFinishedMessageToJson((HarborIsFinishedMessage) message);
                    case SHIP_READY_FOR_EXPEDITION -> shipReadyForExpeditionMessageToJson((ShipReadyForExpeditionMessage) message);
                    case SHIP_HAS_REACHED_DESTINATION -> shipHasReachedDestinationMessageToJson((ShipHasReachedDestinationMessage) message);
                    case GAME_ENDED -> gameEndedMessageToJson((GameEndedMessage) message);
                });
    }

    private JSONObject gameEndedMessageToJson(GameEndedMessage message) {
        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", GAME_ENDED.name().toUpperCase(),
                "isRead", message.isRead(),
                "winnerPlayerId", idManager.getId(message.winner())
        ));
    }

    private JSONObject shipHasReachedDestinationMessageToJson(ShipHasReachedDestinationMessage message) {
        var ship = message.ship();

        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", SHIP_HAS_REACHED_DESTINATION.name().toUpperCase(),
                "isRead", message.isRead(),
                "shipId", idManager.getId(ship),
                "point", pointToJson(ship.getPosition())
        ));
    }

    private JSONObject shipReadyForExpeditionMessageToJson(ShipReadyForExpeditionMessage message) {
        var ship = message.ship();

        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", SHIP_READY_FOR_EXPEDITION.name().toUpperCase(),
                "isRead", message.isRead(),
                "shipId", idManager.getId(ship),
                "point", pointToJson(ship.getPosition())
        ));
    }

    private JSONObject bombardedByCatapultMessageToJson(BombardedByCatapultMessage message) {
        var building = message.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", BOMBARDED_BY_CATAPULT.name().toUpperCase(),
                "isRead", message.isRead(),
                "houseType", building.getSimpleName(),
                "houseId", idManager.getId(building),
                "point", buildingToPoint(building)
        ));
    }

    private JSONObject harborFinishedMessageToJson(HarborIsFinishedMessage message) {
        var harbor = message.harbor();

        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", HARBOR_IS_FINISHED.name().toUpperCase(),
                "isRead", message.isRead(),
                "houseId", idManager.getId(harbor),
                "point", buildingToPoint(harbor)
        ));
    }

    private JSONObject militaryBuildingCausedLostLandMessageToJson(MilitaryBuildingCausedLostLandMessage message) {
        var building = message.building();

        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", MILITARY_BUILDING_CAUSED_LOST_LAND.toString(),
                "isRead", message.isRead(),
                "houseId", idManager.getId(building),
                "houseType", building.getSimpleName(),
                "point", buildingToPoint(building)
        ));
    }

    private JSONObject buildingToPoint(Building building) {
        return pointToJson(building.getPosition());
    }

    private JSONObject treeConservationProgramDeactivatedMessageToJson(TreeConservationProgramDeactivatedMessage message) {
        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", TREE_CONSERVATION_PROGRAM_DEACTIVATED.toString(),
                "isRead", message.isRead()
        ));
    }

    private JSONObject treeConservationProgramActivatedMessageToJson(TreeConservationProgramActivatedMessage message) {
        return new JSONObject(Map.of(
                "id", idManager.getId(message),
                "type", TREE_CONSERVATION_PROGRAM_ACTIVATED.toString(),
                "isRead", message.isRead()
        ));
    }

    private JSONArray availableConstructionChangesToJson(Collection<Point> changedAvailableConstruction, Player player) {
        var map = player.getMap();

        var jsonChangedAvailableConstruction = new JSONArray();

        synchronized (map) {
            for (var point : changedAvailableConstruction) {
                var jsonPointAndAvailableConstruction = pointToJson(point);
                var jsonAvailableConstruction = new JSONArray();

                if (map.isAvailableFlagPoint(player, point)) {
                    jsonAvailableConstruction.add("FLAG");
                }

                var size = map.isAvailableHousePoint(player, point);

                if (size != null) {
                    jsonAvailableConstruction.add(size.name().toUpperCase());
                }

                if (map.isAvailableMinePoint(player, point)) {
                    jsonAvailableConstruction.add("MINE");
                }

                jsonPointAndAvailableConstruction.put("available", jsonAvailableConstruction);

                jsonChangedAvailableConstruction.add(jsonPointAndAvailableConstruction);
            }
        }

        return jsonChangedAvailableConstruction;
    }

    private JSONArray borderChangesToJson(List<BorderChange> changedBorders) {
        return toJsonArray(
                changedBorders,
                borderChange -> new JSONObject(Map.of(
                        "playerId", idManager.getId(borderChange.player()),
                        "newBorder", pointsToJson(borderChange.newBorder()),
                        "removedBorder", pointsToJson(borderChange.removedBorder()),
                        "newOwnedLand", pointsToJson(borderChange.newOwnedLand()),
                        "removedOwnedLand", pointsToJson(borderChange.removedOwnedLand())
                ))
        );
    }

    private JSONArray removedStonesToJson(List<Stone> removedStones) {
        return toJsonArray(removedStones, idManager::getId);
    }

    private JSONArray removedSignsToJson(List<Sign> removedSigns) {
        return toJsonArray(removedSigns, idManager::getId);
    }

    private JSONArray newSignsToJson(List<Sign> signs) {
        return toJsonArray(signs, this::signToJson);
    }

    private JSONArray cropsToIdJson(List<Crop> crops) {
        return toJsonArray(crops, idManager::getId);
    }

    private JSONArray newCropsToJson(List<Crop> newCrops) {
        return cropsToJson(newCrops);
    }

    private JSONArray cropsToJson(List<Crop> crops) {
        return toJsonArray(crops, this::cropToJson);
    }

    private JSONArray newDiscoveredLandToJson(Collection<Point> newDiscoveredLand) {
        return pointsToJson(newDiscoveredLand);
    }

    private JSONArray removedTreesToJson(List<Tree> removedTrees) {
        return toJsonArray(removedTrees, idManager::getId);
    }

    private JSONArray newTreesToJson(List<Tree> newTrees) {
        return treesToJson(newTrees);
    }

    private JSONArray treesToJson(Collection<Tree> trees) {
        return toJsonArray(trees, this::treeToJson);
    }

    private JSONArray removedRoadsToJson(List<Road> removedRoads) {
        return toJsonArray(removedRoads, idManager::getId);
    }

    private JSONArray removedFlagsToJson(List<Flag> removedFlags) {
        return toJsonArray(removedFlags, idManager::getId);
    }

    private JSONArray removedBuildingsToJson(List<Building> removedBuildings) {
        return toJsonArray(removedBuildings, idManager::getId);
    }

    private JSONArray removedWorkersToJson(List<Worker> removedWorkers) {
        return toJsonArrayWithFilter(removedWorkers, idManager::getId, worker -> !(worker instanceof WildAnimal));
    }

    private JSONArray roadsToJson(List<Road> roads) {
        return toJsonArray(roads, this::roadToJson);
    }

    private JSONArray flagsToJson(Collection<Flag> flags) {
        return toJsonArray(flags, this::flagToJson);
    }

    private <T> JSONArray toJsonArrayWithFilter(Iterable<T> fromList, Function<T, Object> mapFunction, Function<T, Boolean> filterFunction) {
        var jsonResult = new JSONArray();

        if (fromList == null) {
            return jsonResult;
        }

        for (var t : fromList) {
            if (filterFunction.apply(t)) {
                jsonResult.add(mapFunction.apply(t));
            }
        }

        return jsonResult;
    }

    public <T> JSONArray toJsonArray(Iterable<T> fromList, Function<T, Object> mapFunction) {
        var jsonResult = new JSONArray();

        if (fromList == null) {
            return jsonResult;
        }

        for (var t : fromList) {
            jsonResult.add(mapFunction.apply(t));
        }

        return jsonResult;
    }

    private JSONArray workersWithNewTargetsToJson(List<Worker> workersWithNewTargets) {
        return toJsonArrayWithFilter(workersWithNewTargets,
                worker -> {
                    var jsonWorkerWithNewTarget = workerToJson(worker);
                    jsonWorkerWithNewTarget.put("path", pointsToJson(worker.getPlannedPath()));

                    return jsonWorkerWithNewTarget;
                },
                worker -> !(worker instanceof WildAnimal) && !(worker instanceof Ship));
    }

    private String rankToCamelCaseJson(Rank rank) {
        return switch (rank) {
            case PRIVATE_RANK -> "Private";
            case PRIVATE_FIRST_CLASS_RANK -> "PrivateFirstClass";
            case SERGEANT_RANK -> "Sergeant";
            case OFFICER_RANK -> "Officer";
            case GENERAL_RANK -> "General";
        };
    }

    private String workerTypeToJson(Worker worker) {
        return worker.isSoldier()
                ? rankToCamelCaseJson(((Soldier) worker).getRank())
                : worker.getClass().getSimpleName();
    }

    public JSONArray transportPriorityToJson(List<TransportCategory> transportPriorityList) {
        return toJsonArray(transportPriorityList, transportCategory -> transportCategory.name().toUpperCase());
    }

    public <T> List<T> jsonToList(JSONArray jsonArray, Function<JSONObject, T> fromJson) {
        var list = new ArrayList<T>();

        for (var json : jsonArray) {
            list.add(fromJson.apply((JSONObject) json));
        }

        return list;
    }

    public <T> Set<T> jsonToSet(JSONArray jsonArray, Function<JSONObject, T> fromJson) {
        var set = new HashSet<T>();

        for (var json : jsonArray) {
            set.add(fromJson.apply((JSONObject) json));
        }

        return set;
    }

    public Set<Point> jsonToPointsSet(JSONArray jsonPoints) {
        return jsonToSet(jsonPoints, this::jsonToPoint);
    }

    public JSONObject wildAnimalToJson(WildAnimal wildAnimal) {
        var jsonWildAnimal = new JSONObject(Map.of(
                "id", idManager.getId(wildAnimal),
                "x", wildAnimal.getPosition().x,
                "y", wildAnimal.getPosition().y,
                "type", wildAnimal.getType().name(),
                "betweenPoints", !wildAnimal.isExactlyAtPoint(),
                "direction", wildAnimal.getDirection().toCompassDirection().name().toUpperCase()
        ));

        if (wildAnimal.getPlannedPath() != null && !wildAnimal.getPlannedPath().isEmpty()) {
            jsonWildAnimal.put("path", pointsToJson(wildAnimal.getPlannedPath()));
        }

        if (!wildAnimal.isExactlyAtPoint()) {
            jsonWildAnimal.put("previous", pointToJson(wildAnimal.getLastPoint()));
            jsonWildAnimal.put("next", pointToJson(wildAnimal.getNextPoint()));
            jsonWildAnimal.put("percentageTraveled", wildAnimal.getPercentageOfDistanceTraveled());
        } else {
            jsonWildAnimal.put("percentageTraveled", 0);
        }

        return jsonWildAnimal;
    }

    public JSONObject playerViewToJson(GameMap map, Player player, GameResource gameResource) throws InvalidUserActionException {
        var jsonHouses = new JSONArray();
        var jsonAvailableConstruction = new JSONObject();
        var jsonDecorations = new JSONArray();

        synchronized (map) {
            var discoveredLand = player.getDiscoveredLand();

            for (var building : map.getBuildings()) {
                if (!discoveredLand.contains(building.getPosition())) {
                    continue;
                }

                jsonHouses.add(houseToJson(building, player));
            }

            var trees = toJsonArrayWithFilter(map.getTrees(),
                    this::treeToJson,
                    tree -> discoveredLand.contains(tree.getPosition()));

            var jsonStones = toJsonArrayWithFilter(
                    map.getStones(),
                    this::stoneToJson,
                    stone -> discoveredLand.contains(stone.getPosition()));

            var jsonWorkers = toJsonArrayWithFilter(
                    map.getWorkers(),
                    this::workerToJson,
                    worker -> discoveredLand.contains(worker.getPosition()) && !worker.isInsideBuilding());

            var jsonFlags = toJsonArrayWithFilter(
                    map.getFlags(),
                    this::flagToJson,
                    flag -> discoveredLand.contains(flag.getPosition()));

            var jsonRoads = toJsonArrayWithFilter(
                    map.getRoads(),
                    this::roadToJson,
                    road -> road.getWayPoints().stream().anyMatch(discoveredLand::contains)
            );

            var jsonDiscoveredPoints = pointsToJson(discoveredLand);

            var jsonBorders = new JSONArray();
            map.getPlayers().forEach(p -> jsonBorders.add(borderToJson(p, idManager.getId(p))));

            var jsonSigns = toJsonArrayWithFilter(
                    map.getSigns(),
                    this::signToJson,
                    sign -> discoveredLand.contains(sign.getPosition()));

            var jsonWildAnimals = toJsonArrayWithFilter(
                    map.getWildAnimals(),
                    this::wildAnimalToJson,
                    animal -> discoveredLand.contains(animal.getPosition()));

            var jsonCrops = toJsonArrayWithFilter(
                    map.getCrops(),
                    this::cropToJson,
                    crop -> discoveredLand.contains(crop.getPosition())
            );

            var jsonDeadTrees = toJsonArrayWithFilter(
                    map.getDeadTrees(),
                    this::pointToJson,
                    discoveredLand::contains);

            // Fill in available construction
            for (var point : map.getAvailableFlagPoints(player)) {
                if (!player.getDiscoveredLand().contains(point)) {
                    continue;
                }

                var key = point.x + "," + point.y;

                ((JSONArray)jsonAvailableConstruction.computeIfAbsent(key, k -> new JSONArray())).add("FLAG");
            }

            for (var site : map.getAvailableHousePoints(player).entrySet()) {
                if (!player.getDiscoveredLand().contains(site.getKey())) {
                    continue;
                }

                var key = site.getKey().x + "," + site.getKey().y;

                ((JSONArray)jsonAvailableConstruction
                        .computeIfAbsent(key, k -> new JSONArray()))
                        .add(site.getValue().toString().toUpperCase());
            }

            for (var point : map.getAvailableMinePoints(player)) {
                if (!player.getDiscoveredLand().contains(point)) {
                    continue;
                }

                var key = point.x + "," + point.y;

                ((JSONArray)jsonAvailableConstruction
                        .computeIfAbsent(key, k -> new JSONArray()))
                        .add("MINE");
            }

            // Fill in decorations
            for (var entry : map.getDecorations().entrySet()) {
                var point = entry.getKey();
                var decorationType = entry.getValue();

                if (!player.getDiscoveredLand().contains(point)) {
                    continue;
                }

                jsonDecorations.add(decorationToJson(decorationType, point));
            }

            // Add terrain information
            var jsonTilesBelow = new JSONArray();
            var jsonTilesDownRight = new JSONArray();
            var jsonHeights = new JSONArray();

            for (int y = map.getHeight() - 1; y > 0; y--) {
                var shift = GeometryMapping.rowShiftFromGameY(y, map.getHeight());

                for (int x = shift; x < map.getWidth(); x += 2) {
                    var point = new Point(x, y);

                    jsonTilesBelow.add(map.getVegetationBelow(point).toInt());
                    jsonTilesDownRight.add(map.getVegetationDownRight(point).toInt());
                    jsonHeights.add(map.getHeightAtPoint(point));
                }
            }

            var shift = GeometryMapping.rowShiftFromGameY(0, map.getHeight());
            for (int x = shift; x < map.getWidth(); x += 2) {
                jsonHeights.add(map.getHeightAtPoint(new Point(x, 0)));
            }

            return new JSONObject(Map.ofEntries(
                    entry("trees", trees),
                    entry("houses", jsonHouses),
                    entry("stones", jsonStones),
                    entry("workers", jsonWorkers),
                    entry("wildAnimals", jsonWildAnimals),
                    entry("flags", jsonFlags),
                    entry("roads", jsonRoads),
                    entry("discoveredPoints", jsonDiscoveredPoints),
                    entry("borders", jsonBorders),
                    entry("signs", jsonSigns),
                    entry("crops", jsonCrops),
                    entry("availableConstruction", jsonAvailableConstruction),
                    entry("deadTrees", jsonDeadTrees),
                    entry("decorations", jsonDecorations),
                    entry("players", playersToJson(map.getPlayers(), gameResource)),
                    entry("gameState", gameResource.status.name().toUpperCase()),
                    entry("messages", messagesToJson(player.getMessages())),
                    entry("tilesBelow", jsonTilesBelow),
                    entry("tilesDownRight", jsonTilesDownRight),
                    entry("heights", jsonHeights),
                    entry("width", map.getWidth()),
                    entry("height", map.getHeight()),
                    entry("transportPriority", transportPriorityToJson(player.getTransportPriorities()))
            ));
        }
    }

    public JSONObject cargoToJson(Cargo cargo) {
        return new JSONObject(Map.of(
                "material", cargo.getMaterial().name().toUpperCase(),
                "target", pointToJson(cargo.getTarget().getPosition()),
                "targetType", cargo.getTarget().getClass().getSimpleName()
        ));
    }

    public JSONObject chatMessageToPlayerToJson(ChatManager.ChatMessage chatMessage, Player player) {
        return new JSONObject(Map.of(
                "id", idManager.getId(chatMessage),
                "fromName", chatMessage.from().getName(),
                "fromPlayerId", idManager.getId(chatMessage.from()),
                "text", chatMessage.text(),
                "toPlayerId", idManager.getId(player),
                "time", timeToJson(chatMessage.time())
        ));
    }

    private JSONObject timeToJson(ChatManager.SimpleTime time) {
        return new JSONObject(Map.of(
                "hours", time.hours(),
                "minutes", time.minutes(),
                "seconds", time.seconds()
        ));
    }

    public JSONObject chatMessageToRoomToJson(ChatManager.ChatMessage chatMessage, String roomId) {
        return new JSONObject(Map.of(
                "id", idManager.getId(chatMessage),
                "fromPlayerId", idManager.getId(chatMessage.from()),
                "fromName", chatMessage.from().getName(),
                "text", chatMessage.text(),
                "toRoomId", roomId,
                "time", timeToJson(chatMessage.time())
        ));
    }

    public JSONObject flagToDebugJson(Flag flag) {
        var jsonFlag = flagToJson(flag);

        jsonFlag.put("cargos", toJsonArray(flag.getStackedCargo(), this::cargoToJson));

        return jsonFlag;
    }

    public TransportCategory jsonToTransportCategory(String material) {
        return TransportCategory.valueOf(material);
    }

    public JSONObject mapFileToDetailedJson(MapFile mapFile) {
        var jsonMapPoints = new JSONArray();

        var jsonMap = new JSONObject(Map.of(
                "id", idManager.getId(mapFile),
                "name", mapFile.getTitle(),
                "author", mapFile.getAuthor(),
                "width", mapFile.getWidth(),
                "height", mapFile.getHeight(),
                "maxPlayers", mapFile.getMaxNumberOfPlayers(),
                "terrain", mapFile.getTerrainType().name().toUpperCase(),
                "startingPoints", toJsonArray(mapFile.getStartingPoints().stream()
                        .map(mapFilePoint -> GeometryMapping.mapFilePointToGamePoint(mapFilePoint, mapFile.getHeight()))
                        .toList(), this::pointToJson),
                "points", jsonMapPoints
        ));

        for (var mapFilePoint : mapFile.getMapFilePoints()) {
            var gamePoint = mapFilePoint.getGamePointPosition();

            var jsonMapFilePoint = new JSONObject(Map.of(
                    "x", gamePoint.x,
                    "y", gamePoint.y,
                    "height", mapFilePoint.getHeight(),
                    "vegetationBelow", mapFilePoint.getVegetationBelow().name().toUpperCase(),
                    "vegetationDownRight", mapFilePoint.getVegetationDownRight().name().toUpperCase(),
                    "vegetationBelowAsInt", mapFilePoint.getVegetationBelow().ordinal(),
                    "vegetationDownRightAsInt", mapFilePoint.getVegetationDownRight().ordinal()
            ));

            if (mapFilePoint.hasStone()) {
                jsonMapFilePoint.put("stone", mapFilePoint.getStoneAmount());
            }

            if (mapFilePoint.hasTree()) {
                jsonMapFilePoint.put("tree", mapFilePoint.getTreeType().name().toUpperCase());
                jsonMapFilePoint.put("treeAsInt", mapFilePoint.getTreeType().ordinal());
            }

            if (mapFilePoint.getBuildableSite() != null) {
                jsonMapFilePoint.put("canBuild", mapFilePoint.getBuildableSite().name().toUpperCase());
                jsonMapFilePoint.put("canBuildAsInt", mapFilePoint.getBuildableSite().ordinal());
            }

            jsonMapPoints.add(jsonMapFilePoint);
        }

        return jsonMap;
    }


    public JSONObject statisticsToJson(long currentTime, Player ownPlayer, List<Player> players, StatisticsManager statisticsManager) {
        var jsonPlayerStatistics = toJsonArray(players, player -> new JSONObject(Map.of(
                "id", idManager.getId(player),
                "buildingStatistics", buildingStatisticsForPlayerToJson(player, statisticsManager),
                "general", generalStatisticsForPlayerToJson(player, statisticsManager)
        )));

        return new JSONObject(Map.of(
                "currentTime", currentTime,
                "players", jsonPlayerStatistics,
                "merchandise", merchandiseToJson(ownPlayer, statisticsManager)
        ));
    }

    private JSONObject merchandiseToJson(Player player, StatisticsManager statisticsManager) {
        var mer = statisticsManager.getPlayerStatistics(player);

        return new JSONObject(Map.ofEntries(
                entry("WOOD", toJsonArray(mer.wood().getMeasurements(), this::measurementToJson)),
                entry("PLANK", toJsonArray(mer.plank().getMeasurements(), this::measurementToJson)),
                entry("STONE", toJsonArray(mer.stone().getMeasurements(), this::measurementToJson)),
                entry("FOOD", toJsonArray(mer.food().getMeasurements(), this::measurementToJson)),
                entry("WATER", toJsonArray(mer.water().getMeasurements(), this::measurementToJson)),
                entry("BEER", toJsonArray(mer.beer().getMeasurements(), this::measurementToJson)),
                entry("COAL", toJsonArray(mer.coal().getMeasurements(), this::measurementToJson)),
                entry("IRON", toJsonArray(mer.iron().getMeasurements(), this::measurementToJson)),
                entry("GOLD", toJsonArray(mer.gold().getMeasurements(), this::measurementToJson)),
                entry("IRON_BAR", toJsonArray(mer.ironBar().getMeasurements(), this::measurementToJson)),
                entry("COIN", toJsonArray(mer.coin().getMeasurements(), this::measurementToJson)),
                entry("TOOLS", toJsonArray(mer.tools().getMeasurements(), this::measurementToJson)),
                entry("WEAPONS", toJsonArray(mer.weapons().getMeasurements(), this::measurementToJson)),
                entry("BOAT", toJsonArray(mer.boats().getMeasurements(), this::measurementToJson))
        ));
    }

    private JSONObject generalStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return new JSONObject(Map.of(
                "houses", totalHousesStatisticsForPlayerToJson(player, statisticsManager),
                "workers", workerStatisticsForPlayerToJson(player, statisticsManager),
                "goods", goodsStatisticsForPlayerToJson(player, statisticsManager),
                "military", militaryStrengthStatisticsForPlayerToJson(player, statisticsManager),
                "coins", coinStatisticsForPlayerToJson(player, statisticsManager),
                "production", new JSONArray(),
                "killedEnemies", killedEnemiesStatisticsForPlayerToJson(player, statisticsManager),
                "land", landStatisticsForPlayerToJson(player, statisticsManager)
        ));
    }

    private JSONArray goodsStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).goods().getMeasurements(),
                this::measurementToJson
        );
    }

    private JSONArray measurementToJson(Measurement measurement) {
        var jsonMeasurement = new JSONArray();

        jsonMeasurement.add(measurement.time());
        jsonMeasurement.add(measurement.value());

        return jsonMeasurement;
    }

    private JSONArray militaryStrengthStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).soldiers().getMeasurements(),
                this::measurementToJson);
    }

    private JSONArray killedEnemiesStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).killedEnemies().getMeasurements(),
                this::measurementToJson);
    }

    private JSONArray coinStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).coins().getMeasurements(),
                this::measurementToJson);
    }

    private JSONArray workerStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).workers().getMeasurements(),
                this::measurementToJson);
    }

    private JSONArray totalHousesStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        return toJsonArray(
                statisticsManager.getPlayerStatistics(player).totalAmountBuildings().getMeasurements(),
                this::measurementToJson);
    }

    private JSONArray landStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        var jsonLandStatisticsForPlayer = new JSONArray();

        for (var measurement : statisticsManager.getPlayerStatistics(player).land().getMeasurements()) {
            var jsonMeasurement = new JSONArray();

            jsonMeasurement.add(measurement.time());
            jsonMeasurement.add(measurement.value());

            jsonLandStatisticsForPlayer.add(jsonMeasurement);
        }

        return jsonLandStatisticsForPlayer;
    }

    private JSONObject buildingStatisticsForPlayerToJson(Player player, StatisticsManager statisticsManager) {
        var jsonBuildingStatisticsForPlayer = new JSONObject();

        for (var buildingTypeAndStatistics : statisticsManager.getBuildingStatistics().get(player).entrySet()) {
            var buildingName = buildingTypeAndStatistics.getKey().getSimpleName();
            var buildingStatistics = buildingTypeAndStatistics.getValue();

            jsonBuildingStatisticsForPlayer.put(
                    buildingName,
                    toJsonArray(buildingStatistics.getMeasurements(), this::measurementToJson));
        }

        return jsonBuildingStatisticsForPlayer;
    }

    public JSONObject toolQuotasToJson(Player player) {
        return new JSONObject(Map.ofEntries(
                entry(AXE, player.getProductionQuotaForTool(AXE)),
                entry(HAMMER, player.getProductionQuotaForTool(HAMMER)),
                entry(SHOVEL, player.getProductionQuotaForTool(SHOVEL)),
                entry(PICK_AXE, player.getProductionQuotaForTool(PICK_AXE)),
                entry(FISHING_ROD, player.getProductionQuotaForTool(FISHING_ROD)),
                entry(BOW, player.getProductionQuotaForTool(BOW)),
                entry(SAW, player.getProductionQuotaForTool(SAW)),
                entry(CLEAVER, player.getProductionQuotaForTool(CLEAVER)),
                entry(ROLLING_PIN, player.getProductionQuotaForTool(ROLLING_PIN)),
                entry(CRUCIBLE, player.getProductionQuotaForTool(CRUCIBLE)),
                entry(TONGS, player.getProductionQuotaForTool(TONGS)),
                entry(SCYTHE, player.getProductionQuotaForTool(SCYTHE))
        ));
    }

    public Material jsonToMaterial(String material) {
        return Material.valueOf(material);
    }

    public Enum<?> jsonToEnum(String value, Class<?> enumType) {
        if (!enumType.isEnum()) {
            throw new IllegalArgumentException("Type is not an enum: " + enumType.getName());
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        var result = Enum.valueOf((Class<? extends Enum>) enumType, value);

        return result;
    }
}

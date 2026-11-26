package org.appland.settlers.test;

import org.appland.settlers.computer.ComputerPlayer;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.Crop;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameChangesList;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerChangeListener;
import org.appland.settlers.model.PlayerGameViewMonitor;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.Projectile;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.Sign;
import org.appland.settlers.model.Size;
import org.appland.settlers.model.Stone;
import org.appland.settlers.model.Tree;
import org.appland.settlers.model.Vegetation;
import org.appland.settlers.model.WorkerAction;
import org.appland.settlers.model.actors.Builder;
import org.appland.settlers.model.actors.Butcher;
import org.appland.settlers.model.actors.Carpenter;
import org.appland.settlers.model.actors.Courier;
import org.appland.settlers.model.actors.Donkey;
import org.appland.settlers.model.actors.Farmer;
import org.appland.settlers.model.actors.Fisherman;
import org.appland.settlers.model.actors.Forester;
import org.appland.settlers.model.actors.Geologist;
import org.appland.settlers.model.actors.Hunter;
import org.appland.settlers.model.actors.Miller;
import org.appland.settlers.model.actors.PigBreeder;
import org.appland.settlers.model.actors.Rank;
import org.appland.settlers.model.actors.Ship;
import org.appland.settlers.model.actors.Soldier;
import org.appland.settlers.model.actors.Stonemason;
import org.appland.settlers.model.actors.WildAnimal;
import org.appland.settlers.model.actors.WoodcutterWorker;
import org.appland.settlers.model.actors.Worker;
import org.appland.settlers.model.buildings.Armory;
import org.appland.settlers.model.buildings.Bakery;
import org.appland.settlers.model.buildings.Barracks;
import org.appland.settlers.model.buildings.Brewery;
import org.appland.settlers.model.buildings.Building;
import org.appland.settlers.model.buildings.Catapult;
import org.appland.settlers.model.buildings.CoalMine;
import org.appland.settlers.model.buildings.DonkeyFarm;
import org.appland.settlers.model.buildings.GoldMine;
import org.appland.settlers.model.buildings.GraniteMine;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.IronMine;
import org.appland.settlers.model.buildings.IronSmelter;
import org.appland.settlers.model.buildings.Metalworks;
import org.appland.settlers.model.buildings.Mill;
import org.appland.settlers.model.buildings.Mint;
import org.appland.settlers.model.buildings.PigFarm;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.model.statistics.StatisticsListener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static java.lang.Math.abs;
import static org.appland.settlers.model.Crop.GrowthState.FULL_GROWN;
import static org.appland.settlers.model.Crop.GrowthState.HARVESTED;
import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.Size.*;
import static org.appland.settlers.model.Vegetation.MOUNTAIN_1;
import static org.appland.settlers.model.actors.Rank.*;
import static org.appland.settlers.test.AvailableConstruction.PossibleBuildings.*;
import static org.appland.settlers.test.AvailableConstruction.PossibleFlag.FLAG_POSSIBLE;
import static org.appland.settlers.test.AvailableConstruction.PossibleFlag.NO_FLAG_POSSIBLE;
import static org.junit.Assert.*;

public class Utils {

    public static void fastForward(int time, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < time; i++) {
            map.stepTime();
        }
    }

    public static void assertNoStepDirectlyUpwards(List<Point> route) {
        var previous = (Point) null;

        for (var iterator : route) {
            if (previous == null) {
                previous = iterator;
                continue;
            }

            assertFalse(iterator.x == previous.x && abs(iterator.y - previous.y) == 2);

            previous = iterator;
        }
    }

    public static void fastForwardUntilWorkersReachTarget(Worker... workers) throws InvalidUserActionException {
        var map = workers[0].getPlayer().getMap();
        fastForwardUntilWorkersReachTarget(Arrays.asList(workers));
    }

    public static void fastForwardUntilWorkersReachTarget(List<Worker> workers) throws InvalidUserActionException {
        var map = workers.getFirst().getPlayer().getMap();

        assertNotNull(map);
        assertFalse(workers.isEmpty());
        assertTrue(workers.stream().allMatch(Worker::isTraveling));

        fastForwardUntil(map, () -> workers.stream().allMatch(Worker::isArrived));
    }

    public static void waitForWoodcutterToStartCuttingTree(WoodcutterWorker woodcutterWorker) throws InvalidUserActionException {
        var map = woodcutterWorker.getPlayer().getMap();

        fastForwardUntil(map, woodcutterWorker::isCuttingTree);
    }

    public static void waitForSoldierToBeFighting(Soldier soldier) throws InvalidUserActionException {
        var map = soldier.getPlayer().getMap();

        fastForwardUntil(map, soldier::isFighting, () -> {
            assertFalse(soldier.isDying());
            assertFalse(soldier.isDead());
        });
    }

    public static void waitForSoldierToWinFight(Soldier soldier) throws InvalidUserActionException {
        var map = soldier.getPlayer().getMap();

        assertTrue(soldier.isFighting());

        fastForwardUntil(
                map,
                () -> !soldier.isFighting(),
                () -> {
                    assertFalse(soldier.isDying());
                    assertFalse(soldier.isDead());
                });
    }

    public static void fastForwardUntil(GameMap map, BooleanSupplier condition, Runnable assertFunction) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            assertFunction.run();

            if (condition.getAsBoolean()) {
                return;
            }

            map.stepTime();
        }

        fail();
    }

    public static void fastForwardUntilWorkerReachesPoint(Worker worker, Point target, Runnable assertFunction) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> Objects.equals(worker.getPosition(), target), assertFunction);
    }

    public static void fastForwardUntilWorkerReachesPoint(Worker worker, Point target) throws InvalidUserActionException {
        assertNotNull(target);
        assertNotNull(worker);

        fastForwardUntil(worker.getPlayer().getMap(), () -> Objects.equals(worker.getPosition(), target));
    }

    @Deprecated
    public static <T extends Worker> T occupyBuilding(T worker, Building building) {
        var map = building.getMap();

        map.placeWorker(worker, building);
        building.assignWorker(worker);
        worker.enterBuilding(building);

        assertEquals(building.getWorker(), worker);

        return worker;
    }

    public static void fastForwardUntilTreeIsGrown(Tree tree, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            map.stepTime();

            if (tree.getSize() == Tree.TreeSize.FULL_GROWN) {
                break;
            }
        }

        assertEquals(tree.getSize(), Tree.TreeSize.FULL_GROWN);
    }

    public static void fastForwardUntilCropIsGrown(Crop crop, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (crop.getGrowthState() == FULL_GROWN) {
                break;
            }

            map.stepTime();
        }

        assertEquals(crop.getGrowthState(), FULL_GROWN);
    }

    public static void verifyListContainsWorkerOfType(List<Worker> workers, Class<? extends Worker> workerClass) {
        assertTrue(workers.stream().anyMatch(worker -> worker.getClass().equals(workerClass)));
    }

    public static void surroundPointWithWater(Point point, GameMap map) {
        surroundPointWithVegetation(point, Vegetation.WATER, map);
    }

    public static void surroundPointWithMinableMountain(Point point, GameMap map) {
        surroundPointWithVegetation(point, MOUNTAIN_1, map);
    }

    public static void surroundPointWithSwamp(Point point, GameMap map) {
        surroundPointWithVegetation(point, Vegetation.SWAMP, map);
    }

    public static void fastForwardUntilBuildingIsConstructed(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        fastForwardUntil(map, building::isReady);
    }

    public static void fastForwardUntilBuildingIsOccupied(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        fastForwardUntil(map, () -> building.getWorker() != null);
    }

    public static void putGoldAtSurroundingTiles(Point point, Size size, GameMap map) {
        map.surroundPointWithMineral(point, GOLD, size);
    }

    public static void putIronAtSurroundingTiles(Point point, Size size, GameMap map) {
        map.surroundPointWithMineral(point, IRON, size);
    }

    public static void putCoalAtSurroundingTiles(Point point, Size size, GameMap map) {
        map.surroundPointWithMineral(point, COAL, size);
    }

    public static void putGraniteAtSurroundingTiles(Point point, Size size, GameMap map) {
        map.surroundPointWithMineral(point, STONE, size);
    }

    public static void createMinableMountainWithinRadius(Point point, int radius, GameMap map) {
        for (var p : map.getPointsWithinRadius(point, radius - 1)) {
            surroundPointWithVegetation(p, MOUNTAIN_1, map);
        }
    }

    public static void putMineralWithinRadius(Material mineral, Point point, int radius, GameMap map) {
        for (var p : map.getPointsWithinRadius(point, radius - 1)) {
            map.surroundPointWithMineral(p, mineral, LARGE);
        }
    }

    @Deprecated
    public static Courier occupyRoad(Road road) {
        var map = road.getPlayer().getMap();
        var courier = new Courier(road.getPlayer(), map);

        map.placeWorker(courier, road.getFlags()[0]);
        courier.assignToRoad(road);

        assertEquals(road.getCourier(), courier);

        return courier;
    }

    public static void adjustInventoryTo(Storehouse storehouse, Material material, int amount) {
        var map = storehouse.getMap();

        for (int i = 0; i < 1000; i++) {
            if (storehouse.getAmount(material) == amount) {
                break;
            }

            if (storehouse.getAmount(material) > amount) {
                if (material.isSoldier()) {
                    storehouse.retrieveSoldierFromInventory(material);
                } else {
                    storehouse.retrieve(material);
                }
            } else if (storehouse.getAmount(material) < amount) {
                storehouse.putCargo(new Cargo(material, map));
            }
        }

        assertEquals(storehouse.getAmount(material), amount);
    }

    @Deprecated
    public static void constructHouse(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        // Assign builder
        var builder = new Builder(building.getPlayer(), building.getMap());
        map.placeWorker(builder, building.getFlag());

        building.promiseBuilder(builder);
        builder.setTargetBuilding(building);

        assertEquals(builder.getTarget(), building.getPosition());

        fastForwardUntilWorkerReachesPoint(builder, building.getPosition());

        assertTrue(building.isUnderConstruction());

        for (int i = 0; i < 20; i++) {
            if (building.needsMaterial(PLANK)) {
                try {
                    var cargo = new Cargo(PLANK, map);

                    building.promiseDelivery(PLANK);
                    building.putCargo(cargo);
                } catch (Exception ex) {
                    Logger.getLogger(Utils.class.getName()).log(Level.SEVERE, null, ex);
                }
            }

            if (building.needsMaterial(STONE)) {
                try {
                    var cargo = new Cargo(STONE, map);

                    building.promiseDelivery(STONE);
                    building.putCargo(cargo);
                } catch (Exception ex) {
                    Logger.getLogger(Utils.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        }

        for (int i = 0; i < 500; i++) {
            if (building.isReady()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(building.isReady());
    }

    public static Cargo fastForwardUntilWorkerCarriesCargo(Worker worker, Material... materials) throws InvalidUserActionException {
        assertTrue(materials.length > 0);

        var map = worker.getPlayer().getMap();
        var setOfMaterials = new HashSet<>(Arrays.asList(materials));

        fastForwardUntil(map, () -> worker.getCargo() != null && setOfMaterials.contains(worker.getCargo().getMaterial()));

        return worker.getCargo();
    }

    public static void fastForwardUntilWorkerCarriesCargo(Worker worker, Cargo cargo) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> cargo.equals(worker.getCargo()));
    }

    public static void fastForwardUntilWorkerProducesCargo(Worker worker) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> worker.getCargo() != null);
    }

    public static void waitForMilitaryBuildingToGetPopulated(Building building, int nr) throws InvalidUserActionException {
        var map = building.getMap();
        fastForwardUntil(map, () -> building.getNumberOfHostedSoldiers() == nr);
    }

    public static void waitForMilitaryBuildingToGetPopulated(Building building) throws InvalidUserActionException {
        var map = building.getMap();
        fastForwardUntil(map, building::isOccupied);
    }

    public static void verifyPointIsWithinBorder(Player player, Point point) {
        assertTrue(player.getOwnedLand().contains(point));
    }

    public static void verifyPointIsNotWithinBorder(Player player, Point point) {
        assertFalse(player.getOwnedLand().contains(point));
    }

    public static void verifyDeliveryOfMaterial(Road road, Material material) throws InvalidUserActionException {
        var map = road.getPlayer().getMap();
        var courier = road.getCourier();

        fastForwardUntil(map, () -> courier.getCargo() != null && courier.getCargo().getMaterial() == material);
    }

    public static void verifyNoDeliveryOfMaterial(Road road) throws InvalidUserActionException {
        var map = road.getPlayer().getMap();
        var courier = road.getCourier();

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == COIN) {
                fail();
            }

            map.stepTime();
        }
    }

    public static void occupyMilitaryBuilding(Rank rank, int amount, Building building) {
        assertTrue(building.isReady());

        for (int i = 0; i < amount; i++) {
            occupyMilitaryBuilding(rank, building);
        }
    }

    public static Soldier occupyMilitaryBuilding(Rank rank, Building building) {
        var map = building.getMap();
        var player = building.getPlayer();
        var soldier = new Soldier(player, rank, map);

        map.placeWorker(soldier, building);
        building.promiseSoldier(soldier);
        soldier.enterBuilding(building);

        return soldier;
    }

    public static Soldier findSoldierOutsideBuilding(Player player) {
        return player.getMap().getWorkers().stream()
                .filter(worker -> worker instanceof Soldier)
                .map(worker -> (Soldier) worker)
                .filter(worker -> !worker.isInsideBuilding())
                .filter(worker -> Objects.equals(worker.getPlayer(), player))
                .findFirst()
                .orElse(null);
    }

    public static List<Soldier> findSoldiersOutsideBuilding(Player player) {
        return player.getMap().getWorkers().stream()
                .filter(worker -> worker instanceof Soldier &&
                        !worker.isInsideBuilding() && worker.getPlayer().equals(player))
                .map(worker -> (Soldier) worker)
                .toList();
    }

    public static void waitForWorkerToDisappear(Worker worker) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> !map.getWorkers().contains(worker));
    }

    public static Soldier waitForSoldierOutsideBuilding(Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 1000; i++) {
            var soldier = findSoldierOutsideBuilding(player);

            if (soldier != null) {
                assertEquals(soldier.getPlayer(), player);

                return soldier;
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static <T extends Worker> List<T> findWorkersOfTypeOutsideForPlayer(Class<T> aClass, Player player) {
        var map = player.getMap();
        var workersFound = new LinkedList<T>();

        for (var worker : map.getWorkers()) {
            if (worker.getClass().equals(aClass) && !worker.isInsideBuilding() && worker.getPlayer().equals(player)) {
                workersFound.add(aClass.cast(worker));
            }
        }

        return workersFound;
    }

    public static <T extends Worker> List<T> waitForWorkersOutsideBuilding(Class<T> type, int nr, Player player) throws InvalidUserActionException {
        var map = player.getMap();
        var workers = new LinkedList<T>();

        for (int i = 0; i < 5_000; i++) {
            workers.clear();

            for (var worker : map.getWorkers()) {
                if (worker.getClass().equals(type) && !worker.isInsideBuilding() && player.equals(worker.getPlayer())) {
                    workers.add(type.cast(worker));
                }
            }

            if (workers.size() == nr) {
                break;
            }

            map.stepTime();
        }

        assertEquals(workers.size(), nr);

        return workers;
    }

    public static <T extends Worker> T waitForWorkerOutsideBuilding(Class<T> type, Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 2_000; i++) {
            for (var worker : map.getWorkers()) {
                if (worker.getClass().equals(type) && !worker.isInsideBuilding() && player.equals(worker.getPlayer())) {
                    return type.cast(worker);
                }
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static <T extends Building> void waitForBuildingToDisappear(T building) throws InvalidUserActionException {
        var map = building.getMap();

        assertTrue(building.isBurningDown() || building.isDestroyed());

        for (int i = 0; i < 1000; i++) {
            if (!map.getBuildings().contains(building)) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.getBuildings().contains(building));
    }

    public static void waitForFightToStart(Soldier attacker, Soldier defender) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (attacker.isFighting() && defender.isFighting()) {
                break;
            }

            attacker.getPlayer().getMap().stepTime();
        }

        assertTrue(defender.isFighting());
        assertTrue(attacker.isFighting());
        assertEquals(defender.getOpponent(), attacker);
        assertEquals(attacker.getOpponent(), defender);
    }

    public static Soldier getMainAttacker(Building building, Collection<Soldier> attackers) throws InvalidUserActionException {
        var map = building.getMap();
        var firstAttacker = (Soldier) null;

        for (var attacker : attackers) {
            if (attacker.getTarget().equals(building.getFlag().getPosition())) {
                firstAttacker = attacker;

                break;
            }

            map.stepTime();
        }

        assertNotNull(firstAttacker);
        assertEquals(firstAttacker.getTarget(), building.getFlag().getPosition());

        return firstAttacker;
    }

    public static Projectile waitForCatapultToThrowProjectile(Catapult catapult) throws InvalidUserActionException {
        var map = catapult.getMap();

        assertTrue(map.getProjectiles().isEmpty());

        for (int i = 0; i < 1_000; i++) {
            if (!map.getProjectiles().isEmpty()) {
                return map.getProjectiles().getFirst();
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static void waitForProjectileToReachTarget(Projectile projectile, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (projectile.isArrived()) {
                break;
            }

            assertTrue(map.getProjectiles().contains(projectile));

            map.stepTime();
        }

        assertTrue(projectile.isArrived());
        assertFalse(map.getProjectiles().contains(projectile));
    }

    static WildAnimal waitForAnimalToAppear(GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!map.getWildAnimals().isEmpty()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.getWildAnimals().isEmpty());

        return map.getWildAnimals().getFirst();
    }

    public static WildAnimal waitForWildAnimalCloseToPoint(Point point, GameMap map) throws InvalidUserActionException {
        var animal = (WildAnimal) null;

        for (int i = 0; i < 5_000; i++) {

            // Check if there is a wild animal close to the hut
            for (var wa : map.getWildAnimals()) {
                if (wa.getPosition().distance(point) < 20) {
                    animal = wa;

                    break;
                }
            }

            // Exit the loop if an animal was found
            if (animal != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(animal);
        assertTrue(animal.getPosition().distance(point) < 20);

        return animal;
    }

    static void waitForActorsToGetClose(Hunter hunter, WildAnimal animal, int distance) throws InvalidUserActionException {
        for (int i = 0; i < 5_000; i++) {
            if (hunter.getPosition().distance(animal.getPosition()) <= distance) {
                break;
            }

            hunter.getPlayer().getMap().stepTime();
        }

        assertTrue(hunter.getPosition().distance(animal.getPosition()) <= distance);
    }

    public static void fastForwardUntilWorkerCarriesNoCargo(Worker worker) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> worker.getCargo() == null);
    }

    static void waitForCargoToReachTarget(GameMap map, Cargo cargo) throws InvalidUserActionException {
        assertNotNull(cargo);
        assertNotNull(cargo.getPosition());
        assertNotNull(cargo.getTarget());

        for (int i = 0; i < 20_000; i++) {
            if (cargo.getPosition().equals(cargo.getTarget().getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertEquals(cargo.getPosition(), cargo.getTarget().getPosition());
    }

    static void waitUntilAmountIs(Building building, Material material, int amount) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 2_000; i++) {
            if (building.getAmount(material) == amount) {
                break;
            }

            map.stepTime();
        }

        assertEquals(building.getAmount(material), amount);
    }

    public static void deliverCargo(Flag flag, Material material) {
        flag.putCargo(new Cargo(material, flag.getPlayer().getMap()));
    }

    public static void deliverCargo(Building building, Material material) {
        building.promiseDelivery(material);
        building.putCargo(new Cargo(material, building.getMap()));
    }

    static Cargo fastForwardUntilWorkerCarriesCargo(Worker worker, Runnable r) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();

        for (int i = 0; i < 2_000; i++) {
            r.run();

            if (worker.getCargo() != null) {
                return worker.getCargo();
            }

            map.stepTime();
        }

        fail();

        return null;
    }


    static Cargo fastForwardUntilWorkerCarriesCargo(Worker worker) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        for (int i = 0; i < 2_000; i++) {
            if (worker.getCargo() != null) {
                return worker.getCargo();
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static void waitForCropToGetReady(GameMap map, Crop crop) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (crop.getGrowthState() == FULL_GROWN) {
                break;
            }

            map.stepTime();
        }

        assertEquals(crop.getGrowthState(), FULL_GROWN);
    }

    public static Crop waitForFarmerToPlantCrop(Farmer farmer0) throws InvalidUserActionException {
        var map = farmer0.getPlayer().getMap();

        waitForFarmerToStartPlanting(farmer0);

        var position = farmer0.getPosition();

        assertFalse(map.isCropAtPoint(position));

        waitForFarmerToStopPlanting(farmer0);

        assertTrue(map.isCropAtPoint(position));

        return map.getCropAtPoint(position);
    }

    private static void waitForFarmerToStopPlanting(Farmer farmer) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (!farmer.isPlanting()) {
                break;
            }

            farmer.getPlayer().getMap().stepTime();
        }

        assertFalse(farmer.isPlanting());
    }

    public static void waitForFarmerToStartPlanting(Farmer farmer) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (farmer.isPlanting()) {
                break;
            }

            farmer.getPlayer().getMap().stepTime();
        }

        assertTrue(farmer.isPlanting());
    }

    static void waitForCropToGetHarvested(GameMap map, Crop crop) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (crop.getGrowthState() == HARVESTED) {
                break;
            }

            map.stepTime();
        }

        assertEquals(crop.getGrowthState(), HARVESTED);
    }

    static int getAmountMilitary(Headquarter headquarter0) {
        return headquarter0.getAmount(PRIVATE) +
                headquarter0.getAmount(PRIVATE_FIRST_CLASS) +
                headquarter0.getAmount(SERGEANT) +
                headquarter0.getAmount(OFFICER) +
                headquarter0.getAmount(GENERAL);
    }

    static <T> int countNumberElementAppearsInList(List<T> transportPriorityList, T element) {
        var sum = 0;

        for (var type : transportPriorityList) {
            if (element == null) {
                if (type == null) {
                    sum++;
                }
            } else {
                if (element.equals(type)) {
                    sum++;
                }
            }
        }

        return sum;
    }

    static Building waitForBuildingToGetUpgraded(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 10_000; i++) {
            if (!map.getBuildingAtPoint(building.getPosition()).equals(building)) {
                break;
            }

            map.stepTime();
        }

        assertNotEquals(map.getBuildingAtPoint(building.getPosition()), building);

        return map.getBuildingAtPoint(building.getPosition());
    }

    public static void waitForBuildingToBurnDown(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 10_000; i++) {
            if (building.isDestroyed()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(building.isDestroyed());
    }

    static void removePiecesFromStoneUntil(Stone stone, int amountLeft) {
        for (int i = 0; i < 1000; i++) {
            if (stone.getAmount() > amountLeft) {
                stone.removeOnePart();
            }
        }

        assertEquals(stone.getAmount(), amountLeft);
    }

    static void waitForTreeToGetPlanted(GameMap map, Point point) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (map.isTreeAtPoint(point)) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.isTreeAtPoint(point));

    }

    public static void verifyWorkerStaysAtHome(Worker worker) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            assertEquals(worker.getHome().getPosition(), worker.getPosition());

            worker.getPlayer().getMap().stepTime();
        }
    }

    public static void plantTreesOnPoints(List<Point> points, GameMap map) {
        for (var point : points) {
            if (map.isTreeAtPoint(point)) {
                continue;
            }

            try {
                map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
            } catch (Exception e) {}
        }
    }

    public static void putStoneOnOnePoint(List<Point> points, GameMap map) {
        for (var point : points) {
            if (map.isStoneAtPoint(point)) {
                continue;
            }

            try {
                map.placeStone(point, Stone.StoneType.STONE_1, 7);
                break;
            } catch (Exception e) {}
        }
    }

    public static void putWildAnimalOnOnePoint(List<Point> points, GameMap map) {
        for (var point : points) {
            try {
                map.placeWildAnimal(point);
                break;
            } catch (Exception e) {}
        }
    }

    public static void fillMapWithVegetation(GameMap map, Vegetation vegetation) {
        map.fillMapWithVegetation(vegetation);
    }

    public static Courier waitForRoadToGetAssignedCourier(Road road0) throws InvalidUserActionException {
        var map = road0.getPlayer().getMap();
        var courier = (Courier) null;

        for (int i = 0; i < 10_000; i++) {
            courier = road0.getCourier();

            if (courier != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(courier);

        return courier;
    }

    public static Worker waitForNonMilitaryBuildingToGetPopulated(Building building) throws InvalidUserActionException {
        var map = building.getMap();
        var worker = (Worker) null;

        for (int i = 0; i < 10_000; i++) {
            worker = building.getWorker();

            if (worker != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(worker);

        return worker;
    }

    public static Cargo waitForFlagToHaveCargoWaiting(Flag flag) throws InvalidUserActionException {
        var cargo = (Cargo) null;

        for (int i = 0; i < 1000; i++) {
            if (flag.getStackedCargo().size() > 0) {
                cargo = flag.getStackedCargo().getFirst();

                break;
            }

            flag.getPlayer().getMap().stepTime();
        }

        assertNotNull(cargo);

        return cargo;
    }

    public static Cargo waitForFlagToHaveCargoWaiting(Flag flag, Material material) throws InvalidUserActionException {
        var cargo = (Cargo) null;

        for (int i = 0; i < 10_000; i++) {
            cargo = flag.getStackedCargo().stream()
                    .filter(cargoCandidate -> cargoCandidate.getMaterial() == material)
                    .findFirst()
                    .orElse(null);

            if (cargo != null) {
                break;
            }

            flag.getPlayer().getMap().stepTime();
        }

        assertNotNull(cargo);

        return cargo;
    }

    public static Set<Courier> waitForRoadsToGetAssignedCouriers(Road... roads) throws InvalidUserActionException {
        assertNotEquals(0, roads.length);

        var couriers = new HashSet<Courier>();
        for (int i = 0; i < 1000; i++) {
            for (var road : roads) {
                if (road.getCourier() == null) {
                    continue;
                }

                couriers.add(road.getCourier());

                if (couriers.size() == roads.length) {
                    break;
                }
            }

            roads[0].getPlayer().getMap().stepTime();
        }

        assertEquals(couriers.size(), roads.length);

        return couriers;
    }

    public static void waitForNewMessage(Player player0) throws InvalidUserActionException {
        var map = player0.getMap();
        var amountMessages = player0.getMessages().size();

        for (int i = 0; i < 1000; i++) {
            if (player0.getMessages().size() > amountMessages) {
                break;
            }

            map.stepTime();
        }

        assertTrue(amountMessages < player0.getMessages().size());
    }

    public static void waitForBuildingToBeConstructed(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 10_000; i++) {
            if (building.isReady()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(building.isReady());
    }

    public static void waitForStonemasonToStartGettingStone(Stonemason stonemason) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (stonemason.isGettingStone()) {
                break;
            }

            stonemason.getPlayer().getMap().stepTime();
        }

        assertTrue(stonemason.isGettingStone());
    }

    public static void waitForStonemasonToFinishGettingStone(Stonemason stonemason) throws InvalidUserActionException {
        assertTrue(stonemason.isGettingStone());

        for (int i = 0; i < 1000; i++) {
            if (!stonemason.isGettingStone()) {
                break;
            }

            stonemason.getPlayer().getMap().stepTime();
        }

        assertFalse(stonemason.isGettingStone());
    }

    public static void waitForSignToDisappear(GameMap map, Sign sign0) throws InvalidUserActionException {
        assertTrue(map.isSignAtPoint(sign0.getPosition()));

        for (int i = 0; i < 5_000; i++) {
            if (!map.isSignAtPoint(sign0.getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.isSignAtPoint(sign0.getPosition()));
    }

    public static void waitForFarmerToHarvestCrop(Farmer farmer, Crop crop0) throws InvalidUserActionException {
        assertTrue(farmer.isHarvesting());
        assertEquals(farmer.getPosition(), crop0.getPosition());

        var map = farmer.getPlayer().getMap();

        assertTrue(map.isCropAtPoint(crop0.getPosition()));

        for (int i = 0; i < 1000; i++) {
            if (!farmer.isHarvesting()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(farmer.isHarvesting());
        assertEquals(map.getCropAtPoint(crop0.getPosition()).getGrowthState(), HARVESTED);
        assertEquals(farmer.getCargo().getMaterial(), WHEAT);
    }

    public static void waitForWorkerToGoToPoint(Worker worker, Point point) throws InvalidUserActionException {
        for (int i = 0; i < 5_000; i++) {
            if (worker.isExactlyAtPoint() && worker.getPosition().equals(point)) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertTrue(worker.isExactlyAtPoint());
        assertEquals(worker.getPosition(), point);
    }

    public static void waitForWorkerToSetTarget(Worker worker, Point point) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();
        fastForwardUntil(map, () -> point.equals(worker.getTarget()));
    }

    public static void waitForHarvestedCropToDisappear(GameMap map, Crop crop0) throws InvalidUserActionException {
        assertTrue(map.isCropAtPoint(crop0.getPosition()));
        assertEquals(crop0.getGrowthState(), HARVESTED);

        for (int i = 0; i < 5_000; i++) {
            if (!map.isCropAtPoint(crop0.getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.isCropAtPoint(crop0.getPosition()));
    }

    public static void waitForTreeToDisappearFromMap(Tree tree0, GameMap map) throws InvalidUserActionException {
        assertTrue(map.isTreeAtPoint(tree0.getPosition()));
        assertEquals(map.getTreeAtPoint(tree0.getPosition()), tree0);

        for (int i = 0; i < 1000; i++) {
            if (!map.isTreeAtPoint(tree0.getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.isTreeAtPoint(tree0.getPosition()));
    }

    public static void waitForWorkerToBeOutside(Worker worker) throws InvalidUserActionException {
        assertTrue(worker.isInsideBuilding());

        for (int i = 0; i < 1000; i++) {
            if (!worker.isInsideBuilding()) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertFalse(worker.isInsideBuilding());
    }

    public static void waitForUpgradeToFinish(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        assertTrue(building.isUpgrading());

        for (int i = 0; i < 1000; i++) {
            if (!map.getBuildingAtPoint(building.getPosition()).isUpgrading()) {
                break;
            }

            assertEquals(map.getBuildingAtPoint(building.getPosition()), building);
            assertTrue(building.isUpgrading());
            assertTrue(map.getBuildingAtPoint(building.getPosition()).isUpgrading());

            map.stepTime();
        }

        assertFalse(map.getBuildingAtPoint(building.getPosition()).isUpgrading());
    }

    public static void waitForTreeConservationProgramToActivate(Player player0) throws InvalidUserActionException {
        var map = player0.getMap();

        for (int i = 0; i < 1000; i++) {
            if (player0.isTreeConservationProgramActive()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(player0.isTreeConservationProgramActive());
    }

    public static void waitForStonesToDisappear(GameMap map, Stone... stones) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            var allStonesGone = true;

            for (var stone : stones) {
                if (map.isStoneAtPoint(stone.getPosition())) {
                    allStonesGone = false;

                    break;
                }
            }

            if (allStonesGone) {
                break;
            }

            map.stepTime();
        }

        for (var stone : stones) {
            assertFalse(map.isStoneAtPoint(stone.getPosition()));
        }
    }

    public static Point getPointAtMaxX(Collection<Point> points) {
        var pointAtMaxX = new Point(0, 0);

        for (var point : points) {
            if (point.x > pointAtMaxX.x) {
                pointAtMaxX = point;
            }
        }

        return pointAtMaxX;
    }

    public static Point getPointAtMaxY(Collection<Point> points) {
        var pointAtMaxY = new Point(0, 0);

        for (var point : points) {
            if (point.y > pointAtMaxY.y) {
                pointAtMaxY = point;
            }
        }

        return pointAtMaxY;
    }

    public static Collection<Point> getPointsForX(Collection<Point> fieldOfView, int x) {
        var points = new ArrayList<Point>();
        for (var point : fieldOfView) {
            if (point.x == x) {
                points.add(point);
            }
        }

        return points;
    }

    public static Point getPointAtMinX(Collection<Point> points) {
        var pointAtMinX = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);

        for (var point : points) {
            if (point.x < pointAtMinX.x) {
                pointAtMinX = point;
            }
        }

        return pointAtMinX;
    }

    public static Point getPointAtMinY(Collection<Point> points) {
        var pointAtMinY = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);

        for (var point : points) {
            if (point.y < pointAtMinY.y) {
                pointAtMinY = point;
            }
        }

        return pointAtMinY;
    }

    static Set<Point> getHexagonBorder(Point point0, int radius) {
        var hexagonBorder = new HashSet<Point>();
        var upperY = point0.y;
        var lowerY = point0.y;
        for (int x = point0.x - (radius * 2); x < point0.x - radius; x++) {
            hexagonBorder.add(new Point(x, upperY));
            hexagonBorder.add(new Point(x, lowerY));

            upperY++;
            lowerY--;
        }

        upperY = point0.y + radius;
        lowerY = point0.y - radius;
        for (int x = point0.x + radius; x <= point0.x + (radius * 2); x++) {
            hexagonBorder.add(new Point(x, upperY));
            hexagonBorder.add(new Point(x, lowerY));

            upperY--;
            lowerY++;
        }

        for (int x = point0.x - radius; x < point0.x + radius; x += 2) {
            hexagonBorder.add(new Point(x, point0.y + radius));
            hexagonBorder.add(new Point(x, point0.y - radius));
        }
        return hexagonBorder;
    }

    public static void printMaxMinPoints(Collection<Point> points) {
        var minX = Integer.MAX_VALUE;
        var maxX = Integer.MIN_VALUE;
        var minY = Integer.MAX_VALUE;
        var maxY = Integer.MIN_VALUE;

        var pointAtMinX = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointAtMaxX = new Point(Integer.MIN_VALUE, Integer.MIN_VALUE);
        var pointAtMinY = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointAtMaxY = new Point(Integer.MIN_VALUE, Integer.MIN_VALUE);

        for (var point : points) {
            if (point.x > maxX) {
                maxX = point.x;
                pointAtMaxX = point;
            }

            if (point.x < minX) {
                minX = point.x;
                pointAtMinX = point;
            }

            if (point.y > maxY) {
                maxY = point.y;
                pointAtMaxY = point;
            }

            if (point.y < minY) {
                minY = point.y;
                pointAtMinY = point;
            }
        }

        System.out.println(" -- Right: " + maxX + " " + pointAtMaxX);
        System.out.println(" -- Left:  " + minX + " " + pointAtMinX);
        System.out.println(" -- Upper: " + maxY + " " + pointAtMaxY);
        System.out.println(" -- Lower: " + minY + " " + pointAtMinY);
    }

    public static void printAdjacentPointsForX(Collection<Point> borderPoints, int x) {
        for (var point : borderPoints) {
            if (point.x == x || point.x == x - 1 || point.x == x + 1) {
                System.out.print(point + " ");
            }
        }

        System.out.println();
    }

    public static Barracks placeAndOccupyBarracks(Player player, Point point) throws InvalidUserActionException {
        var map = player.getMap();
        var barracks = map.placeBuilding(new Barracks(player), point);

        // Finish construction of barracks
        constructHouse(barracks);

        // Occupy barracks
        occupyMilitaryBuilding(PRIVATE_RANK, barracks);

        return barracks;
    }

    public static void printMinYAdjacentToX(Collection<Point> landInPoints, int x) {
        var pointMinYLeft = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointMinY = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointMinYRight = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);

        for (var point : landInPoints) {
            if (point.x == x - 1 && pointMinYLeft.y > point.y) {
                pointMinYLeft = point;
            }

            if (point.x == x && pointMinY.y > point.y) {
                pointMinY = point;
            }

            if (point.x == x + 1 && pointMinYRight.y > point.y) {
                pointMinYRight = point;
            }
        }

        System.out.println(pointMinYLeft + " " + pointMinY + " " + pointMinYRight);
    }

    public static void waitForCouriersToBeIdle(Courier... couriers) throws InvalidUserActionException {
        var map = couriers[0].getPlayer().getMap();
        var listOfCouriers = new ArrayList<>(Arrays.asList(couriers));
        waitForCouriersToBeIdle(listOfCouriers);
    }

    public static void waitForCouriersToBeIdle(Collection<Courier> couriers) throws InvalidUserActionException {
        var map = couriers.iterator().next().getPlayer().getMap();
        for (int i = 0; i < 5_000; i++) {
            var allIdle = true;

            for (var courier : couriers) {
                if (!courier.isIdle()) {
                    allIdle = false;

                    break;
                }
            }

            if (allIdle) {
                break;
            }

            map.stepTime();
        }

        for (var courier : couriers) {
            assertTrue(courier.isIdle());
        }
    }

    public static Cargo placeCargo(Material material, Flag flag, Building building) {
        var map = building.getPlayer().getMap();
        var cargo = new Cargo(material, map);

        cargo.setPosition(flag.getPosition());
        cargo.setTarget(building);

        flag.promiseCargo(cargo);
        flag.putCargo(cargo);

        return cargo;
    }

    public static void placeCargos(Material material, int amount, Flag flag, Building building) {
        var map = building.getMap();
        for (int i = 0; i < amount; i++) {
            placeCargo(material, flag, building);
        }
    }

    public static void waitForBuildingToGetAmountOfMaterial(Building building, Material material, int targetAmount) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 10_000; i++) {
            if (building.getAmount(material) == targetAmount) {
                break;
            }

            map.stepTime();
        }

        assertEquals(building.getAmount(material), targetAmount);
    }

    public static void waitForFlagToGetStackedCargo(Flag flag, int amount) throws InvalidUserActionException {
        var map = flag.getPlayer().getMap();
        fastForwardUntil(map, () -> flag.getStackedCargo().size() == amount);
    }

    public static void waitForBuildingsToBeConstructed(Building... buildings) throws InvalidUserActionException {
        var map = buildings[0].getMap();

        for (int i = 0; i < 50_000; i++) {
            var allDone = true;

            for (var building : buildings) {
                if (!building.isReady()) {
                    allDone = false;

                    break;
                }
            }

            if (allDone) {
                break;
            }

            map.stepTime();
        }

        for (var building : buildings) {
            assertTrue(building.isReady());
        }
    }

    public static void waitForNonMilitaryBuildingsToGetPopulated(Building... buildings) throws InvalidUserActionException {
        var map = buildings[0].getMap();

        for (int i = 0; i < 4000; i++) {
            if (Arrays.stream(buildings).allMatch(Building::isOccupied)) {
                break;
            }

            map.stepTime();
        }

        assertTrue(Arrays.stream(buildings).allMatch(Building::isOccupied));
    }

    public static void verifyWorkerWalksToTargetOnRoads(Worker worker, Point point) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();

        for (int i = 0; i < 10_000; i++) {
            if (worker.isExactlyAtPoint() && point.equals(worker.getPosition())) {
                break;
            }

            if (worker.isExactlyAtPoint()) {
                assertTrue(map.isRoadAtPoint(worker.getPosition()));
            }

            map.stepTime();
        }

        assertTrue(worker.isExactlyAtPoint());
        assertEquals(worker.getPosition(), point);
    }

    public static void waitForWorkersToBeInside(Worker... workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(workers).allMatch(Worker::isInsideBuilding)) {
                break;
            }

            workers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(workers).allMatch(Worker::isInsideBuilding));
    }

    public static void waitForWorkerToBeInside(Worker worker) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (worker.isInsideBuilding()) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertTrue(worker.isInsideBuilding());
    }

    public static void verifyWorkerCarriesTool(Worker worker) {
        assertNotNull(worker.getCargo());

        switch (worker.getCargo().getMaterial()) {
            case AXE:
            case HAMMER:
            case SHOVEL:
            case PICK_AXE:
            case FISHING_ROD:
            case BOW:
            case SAW:
            case CLEAVER:
            case ROLLING_PIN:
            case CRUCIBLE:
            case TONGS:
            case SCYTHE:
                break;
            default:
                fail();
        }
    }

    public static void blockDeliveryOfTools(Storehouse storehouse) {
        storehouse.blockDeliveryOfMaterial(AXE);
        storehouse.blockDeliveryOfMaterial(SHOVEL);
        storehouse.blockDeliveryOfMaterial(PICK_AXE);
        storehouse.blockDeliveryOfMaterial(FISHING_ROD);
        storehouse.blockDeliveryOfMaterial(BOW);
        storehouse.blockDeliveryOfMaterial(SAW);
        storehouse.blockDeliveryOfMaterial(CLEAVER);
        storehouse.blockDeliveryOfMaterial(ROLLING_PIN);
        storehouse.blockDeliveryOfMaterial(CRUCIBLE);
        storehouse.blockDeliveryOfMaterial(TONGS);
        storehouse.blockDeliveryOfMaterial(SCYTHE);
    }

    public static void verifyWorkerDoesNotCarryTool(Worker worker) {
        switch (worker.getCargo().getMaterial()) {
            case BOW:
            case SAW:
                fail();
                break;
            default:
                break;
        }
    }

    public static void removeAllFish(GameMap map, Point point1) {
        for (int i = 0; i < 1000; i++) {
            if (map.getAmountFishAtPoint(point1) == 0) {
                break;
            }

            map.catchFishAtPoint(point1);
        }

        assertEquals(map.getAmountFishAtPoint(point1), 0);
    }

    public static void removeAllFishExceptOne(GameMap map, Point point0) {
        for (int i = 0; i < 1000; i++) {
            if (map.getAmountFishAtPoint(point0) <= 1) {
                break;
            }

            map.catchFishAtPoint(point0);
        }

        assertEquals(map.getAmountFishAtPoint(point0), 1);
    }

    public static void waitForFishermanToStopFishing(Fisherman fisherman) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (!fisherman.isFishing()) {
                break;
            }

            fisherman.getPlayer().getMap().stepTime();
        }

        assertFalse(fisherman.isFishing());
    }

    public static void waitForMilitaryBuildingsToGetPopulated(Building... buildings) throws InvalidUserActionException {
        var map = buildings[0].getMap();

        for (int i = 0; i < 10_000; i++) {
            var allPopulated = true;

            for (var building : buildings) {
                if (!building.isOccupied()) {
                    allPopulated = false;

                    break;
                }
            }

            if (allPopulated) {
                break;
            }

            map.stepTime();
        }

        for (var building : buildings) {
            assertTrue(building.isOccupied());
        }
    }

    public static void constructHouses(Building... buildings) throws InvalidUserActionException {
        var map = buildings[0].getMap();

        // Place builders
        var builders = new ArrayList<Worker>();        for (var building : buildings) {
            var player = building.getPlayer();

            var builder = new Builder(player, map);
            map.placeWorker(builder, building.getFlag());

            building.promiseBuilder(builder);
            builder.setTargetBuilding(building);

            builders.add(builder);
        }

        // Make the builders reach the buildings
        fastForwardUntilWorkersReachTarget(builders);

        // Wait for the buildings to get constructed
        for (var building : buildings) {
            assertTrue(building.isUnderConstruction());

            for (int i = 0; i < 20; i++) {
                if (building.needsMaterial(PLANK)) {
                    try {
                        var cargo = new Cargo(PLANK, map);

                        building.promiseDelivery(PLANK);
                        building.putCargo(cargo);
                    } catch (Exception ex) {
                        Logger.getLogger(Utils.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }

                if (building.needsMaterial(STONE)) {
                    try {
                        var cargo = new Cargo(STONE, map);

                        building.promiseDelivery(STONE);
                        building.putCargo(cargo);
                    } catch (Exception ex) {
                        Logger.getLogger(Utils.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
            }
        }

        for (int i = 0; i < 500; i++) {
            if (Arrays.stream(buildings).allMatch(Building::isReady)) {
                break;
            }

            map.stepTime();
        }

        assertTrue(Arrays.stream(buildings).allMatch(Building::isReady));
    }

    public static void waitForWorkerToBeExactlyOnPoint(Worker worker) throws InvalidUserActionException {
        for (int i = 0; i < 500; i++) {
            if (worker.isExactlyAtPoint()) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertTrue(worker.isExactlyAtPoint());
    }

    public static void verifyWorkerWalksOnPath(Worker worker, Point... points) throws InvalidUserActionException {
        var map = worker.getPlayer().getMap();

        for (var point : points) {
            assertTrue(worker.isExactlyAtPoint());
            assertEquals(point, worker.getPosition());

            if (worker.getPosition().equals(points[points.length - 1])) {
                break;
            }

            map.stepTime();

            for (int i = 0; i < 20; i++) {
                if (worker.isExactlyAtPoint()) {
                    break;
                }

                map.stepTime();
            }

            waitForWorkerToBeExactlyOnPoint(worker);
        }
    }

    public static void verifyWorkerDoesNotMove(Courier courier, int time) throws InvalidUserActionException {
        var point = courier.getPosition();

        for (int i = 0; i < time; i++) {
            assertTrue(courier.isExactlyAtPoint());

            courier.getPlayer().getMap().stepTime();
        }

        assertEquals(point, courier.getPosition());
    }

    public static void fastForwardUntilWorkersCarryCargo(Material material, Worker... workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.length);

        for (int i = 0; i < 5_000; i++) {
            var allWorkersCarryCargo = true;

            for (var worker : workers) {
                if (worker.getCargo() == null || worker.getCargo().getMaterial() != material) {
                    allWorkersCarryCargo = false;

                    break;
                }
            }

            if (allWorkersCarryCargo) {
                break;
            }

            workers[0].getPlayer().getMap().stepTime();
        }

        for (var worker : workers) {
            assertNotNull(worker.getCargo());
            assertEquals(worker.getCargo().getMaterial(), material);
        }
    }

    public static void verifyWorkersDoNotMove(Worker... workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.length);

        var positions = new HashMap<Worker, Point>();

        for (var worker : workers) {
            positions.put(worker, worker.getPosition());
        }

        for (int i = 0; i < 500; i++) {
            workers[0].getPlayer().getMap().stepTime();

            for (var worker : workers) {
                assertEquals(worker.getPosition(), positions.get(worker));
            }
        }
    }

    public static void waitForCouriersToGetBlocked(Courier... couriers) throws InvalidUserActionException {
        assertNotEquals(0, couriers.length);

        var map = couriers[0].getPlayer().getMap();

        for (int i = 0; i < 20_000; i++) {
            var allCouriersBlocked = true;

            for (var courier : couriers) {
                if (courier.getCargo() != null && courier.getTarget() == null && !map.isFlagAtPoint(courier.getPosition())) {
                    continue;
                }

                allCouriersBlocked = false;

                break;
            }

            if (allCouriersBlocked) {
                break;
            }

            map.stepTime();
        }

        for (var courier : couriers) {
            assertNotNull(courier.getCargo());
            assertNull(courier.getTarget());
            assertFalse(map.isFlagAtPoint(courier.getPosition()));
        }
    }

    public static void deliverCargos(Flag flag, Material material, int amount) {
        for (int i = 0; i < amount; i++) {
            deliverCargo(flag, material);
        }
    }

    public static void deliverCargos(Building building, Material material, int amount) {
        for (int i = 0; i < amount; i++) {
            deliverCargo(building, material);
        }
    }

    public static Cargo retrieveOneCargo(Flag flag) {
        var cargo = flag.getStackedCargo().getFirst();

        flag.retrieveCargo(cargo);

        return cargo;
    }

    public static void fastForwardUntilWorkersCarryCargo(Worker... workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.length);

        for (int i = 0; i < 5_000; i++) {
            var allWorkersCarryCargo = true;

            for (var worker : workers) {
                if (worker.getCargo() != null) {
                    continue;
                }

                allWorkersCarryCargo = false;

                break;
            }

            if (allWorkersCarryCargo) {
                break;
            }

            workers[0].getPlayer().getMap().stepTime();
        }

        for (var worker : workers) {
            assertNotNull(worker.getCargo());
        }
    }

    public static void waitForSoldierToStopFighting(Soldier soldier) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!soldier.isFighting()) {
                break;
            }

            soldier.getPlayer().getMap().stepTime();
        }

        assertFalse(soldier.isFighting());
    }

    public static void waitForSoldierToStartFighting(Soldier soldier) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (soldier.isFighting()) {
                break;
            }

            soldier.getPlayer().getMap().stepTime();
        }

        assertTrue(soldier.isFighting());
    }

    public static void verifyWorkerWalksToTarget(Worker worker, Point point) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (worker.isExactlyAtPoint() && worker.getPosition().equals(point)) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertTrue(worker.isExactlyAtPoint());
        assertEquals(worker.getPosition(), point);
    }

    public static void printMaxMinAdjacentToX(Set<Point> discoveredLand, int x) {
        var pointMin0 = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointMin1 = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointMin2 = new Point(Integer.MAX_VALUE, Integer.MAX_VALUE);
        var pointMax0 = new Point(Integer.MIN_VALUE, Integer.MIN_VALUE);
        var pointMax1 = new Point(Integer.MIN_VALUE, Integer.MIN_VALUE);
        var pointMax2 = new Point(Integer.MIN_VALUE, Integer.MIN_VALUE);

        for (var point : discoveredLand) {
            if (pointMin0.y > point.y && point.x == x - 1) {
                pointMin0 = point;
            }

            if (pointMin1.y > point.y && point.x == x) {
                pointMin1 = point;
            }

            if (pointMin2.y > point.y && point.x == x + 1) {
                pointMin2 = point;
            }

            if (pointMax0.y < point.y && point.x == x - 1) {
                pointMax0 = point;
            }

            if (pointMax1.y < point.y && point.x == x) {
                pointMax1 = point;
            }

            if (pointMax2.y < point.y && point.x == x + 1) {
                pointMax2 = point;
            }
        }

        System.out.println("Max: " + pointMax0 + ", " + pointMax1 + ", " + pointMax2);
        System.out.println("Min: " + pointMin0 + ", " + pointMin1 + ", " + pointMin2);
    }

    public static void surroundPointWithVegetation(Point point, Vegetation vegetation, GameMap map) {
        map.setVegetationUpLeft(point, vegetation);
        map.setVegetationAbove(point, vegetation);
        map.setVegetationUpRight(point, vegetation);
        map.setVegetationDownRight(point, vegetation);
        map.setVegetationBelow(point, vegetation);
        map.setVegetationDownLeft(point, vegetation);
    }

    public static void waitForWorkerToHaveTargetSet(Worker worker, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 5_000; i++) {
            if (worker.getTarget() != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(worker.getTarget());
    }

    public static void waitForWorkerToHaveTargetSet(Worker worker) throws InvalidUserActionException {
        assertNotNull(worker.getPlayer());

        for (int i = 0; i < 5_000; i++) {
            if (worker.getTarget() != null) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertNotNull(worker.getTarget());
    }

    public static void verifyBuilderHammersInPlaceForDuration(Builder builder0, int time) throws InvalidUserActionException {
        var point = builder0.getPosition();

        for (int i = 0; i < time; i++) {
            assertEquals(point, builder0.getPosition());
            assertTrue(builder0.isHammering());

            builder0.getPlayer().getMap().stepTime();
        }
    }

    public static void assignBuilder(Building building) throws InvalidUserActionException {
        var map = building.getMap();
        var builder = new Builder(building.getPlayer(), map);

        map.placeWorker(builder, building.getFlag());
        builder.setTargetBuilding(building);
        building.promiseBuilder(builder);

        assertEquals(builder.getTarget(), building.getPosition());

        fastForwardUntilWorkerReachesPoint(builder, building.getPosition());
    }

    public static Builder waitForBuilderToGetAssignedToBuilding(Building building) throws InvalidUserActionException {
        var map = building.getMap();
        var builder = (Builder) null;

        for (int i = 0; i < 10_000; i++) {
            for (var worker : map.getWorkers()) {
                if (! (worker instanceof Builder)) {
                    continue;
                }

                if (!building.equals(worker.getTargetBuilding())) {
                    continue;
                }

                builder = (Builder) worker;

                break;
            }

            if (builder != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(builder);
        assertEquals(builder.getTargetBuilding(), building);

        return builder;
    }

    public static void waitForShipToGetBuilt(Ship ship) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (ship.isReady()) {
                break;
            }

            ship.getPlayer().getMap().stepTime();
        }

        assertTrue(ship.isReady());
    }

    public static void waitForNewShipToBeBuilt(GameMap map) throws InvalidUserActionException {
        var shipsBefore = new HashSet<Ship>(map.getShips());
        for (int i = 0; i < 10_000; i++) {
            var currentShips = new HashSet<Ship>(map.getShips());
            currentShips.removeAll(shipsBefore);

            var foundNewConstructedShip = false;

            if (currentShips.size() > 0) {
                for (var ship : currentShips) {
                    if (ship.isReady()) {
                        foundNewConstructedShip = true;

                        break;
                    }
                }
            }

            if (foundNewConstructedShip) {
                break;
            }

            map.stepTime();
        }

        var currentShips = new HashSet<Ship>(map.getShips());
        currentShips.removeAll(shipsBefore);

        assertNotEquals(currentShips.size(), 0);

        var foundNewConstructedShip = false;

        for (var ship : currentShips) {
            if (ship.isReady()) {
                foundNewConstructedShip = true;

                break;
            }
        }

        assertTrue(foundNewConstructedShip);
    }

    public static Set<Ship> waitForNewShipToStartConstruction(GameMap map) throws InvalidUserActionException {
        var shipsBefore = new HashSet<Ship>(map.getShips());
        for (int i = 0; i < 10_000; i++) {
            var currentShips = new HashSet<Ship>(map.getShips());
            currentShips.removeAll(shipsBefore);

            var foundNewUnderConstructionShip = false;

            if (currentShips.size() > 0) {
                for (var ship : currentShips) {
                    if (ship.isUnderConstruction()) {
                        foundNewUnderConstructionShip = true;

                        break;
                    }
                }
            }

            if (foundNewUnderConstructionShip) {
                break;
            }

            map.stepTime();
        }

        var currentShips = new HashSet<Ship>(map.getShips());
        currentShips.removeAll(shipsBefore);

        assertNotEquals(currentShips.size(), 0);

        var foundNewUnderConstructionShip = false;

        for (var ship : currentShips) {
            if (ship.isUnderConstruction()) {
                foundNewUnderConstructionShip = true;

                break;
            }
        }

        assertTrue(foundNewUnderConstructionShip);

        return currentShips;
    }

    public static void waitForBuildingToGetBuilder(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 2_000; i++) {
            if (building.getBuilder() != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(building.getBuilder());
    }

    public static void waitForBuildingToBeUnderConstruction(Building building) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 2_000; i++) {
            if (building.isUnderConstruction()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(building.isUnderConstruction());
    }

    public static void waitForShipToBeReadyForExpedition(Ship ship) throws InvalidUserActionException {
        for (int i = 0; i < 5_000; i++) {
            if (ship.isReadyToStartExpedition()) {
                break;
            }

            ship.getPlayer().getMap().stepTime();
        }

        assertTrue(ship.isReadyToStartExpedition());
    }

    public static void waitForWorkerToHaveNoTargetSet(Ship ship) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (ship.getTarget() == null) {
                break;
            }

            ship.getPlayer().getMap().stepTime();
        }

        assertNull(ship.getTarget());
    }

    public static void waitForNumberItems(List<Ship> ships, int amount) throws InvalidUserActionException {
        assertNotEquals(0, ships.size());

        for (int i = 0; i < 10_000; i++) {
            if (ships.size() == amount) {
                break;
            }

            ships.getFirst().getPlayer().getMap().stepTime();
        }

        assertEquals(ships.size(), amount);
    }

    public static void waitForForesterToBePlantingTree(Forester forester) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (forester.isPlanting()) {
                break;
            }

            forester.getPlayer().getMap().stepTime();
        }

        assertTrue(forester.isPlanting());
    }

    public static void waitForForesterToStopPlantingTree(Forester forester) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (!forester.isPlanting()) {
                break;
            }

            forester.getPlayer().getMap().stepTime();
        }

        assertFalse(forester.isPlanting());

    }

    public static Iterable<? extends Point> getAllPointsOnMap(GameMap map) {
        var pointsOnMap = new ArrayList<Point>();
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {
                if ((x + y) % 2 != 0) {
                    continue;
                }

                pointsOnMap.add(new Point(x, y));
            }
        }

        return pointsOnMap;
    }

    public static void waitForCourierToChewGum(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (courier.isChewingGum()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isChewingGum());
    }

    public static void waitForCourierToReadPaper(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 20000; i++) {
            if (courier.isReadingPaper()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isReadingPaper());
    }

    public static void waitForCourierToTouchNose(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (courier.isTouchingNose()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isTouchingNose());
    }

    public static void waitForCourierToJumpSkipRope(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (courier.isJumpingSkipRope()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isJumpingSkipRope());
    }

    public static void waitForCourierToSitDown(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (courier.isSittingDown()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isSittingDown());
    }

    public static void waitForCourierToBeIdle(Courier courier) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (courier.isIdle()) {
                break;
            }

            courier.getPlayer().getMap().stepTime();
        }

        assertTrue(courier.isIdle());
    }

    public static int countMonitoredEventsForDecoration(Point point, GameViewMonitor monitor) {
        var count = 0;

        for (var gameChangesList : monitor.getEvents()) {
            for (var decoratedPoint : gameChangesList.removedDecorations()) {
                if (Objects.equals(point, decoratedPoint)) {
                    count = count + 1;
                }
            }
        }

        return count;
    }

    public static int countMonitoredEventsForNewDecoration(Point point, GameViewMonitor monitor) {
        var count = 0;

        for (var gameChangesList : monitor.getEvents()) {
            for (var entry : gameChangesList.newDecorations().entrySet()) {
                var decoratedPoint = entry.getKey();
                var decorationType = entry.getValue();

                if (Objects.equals(point, decoratedPoint)) {
                    count = count + 1;
                }
            }
        }

        return count;

    }

    public static void waitForNoWorkerOutsideBuilding(Class<? extends Worker> workerClass, Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (var i = 0; i < 20_000; i++) {
            if (map.getWorkers().stream().noneMatch(worker -> worker.getClass().equals(workerClass) && !worker.isInsideBuilding())) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.getWorkers().stream().noneMatch(worker -> worker.getClass().equals(workerClass) && !worker.isInsideBuilding()));
    }

    public static void removeAllSoldiersFromStorage(Storehouse storehouse) {
        adjustInventoryTo(storehouse, PRIVATE, 0);
        adjustInventoryTo(storehouse, PRIVATE_FIRST_CLASS, 0);
        adjustInventoryTo(storehouse, SERGEANT, 0);
        adjustInventoryTo(storehouse, OFFICER, 0);
        adjustInventoryTo(storehouse, GENERAL, 0);
    }

    public static void waitUntilBuildingDoesntNeedMaterial(Building building, Material material) throws InvalidUserActionException {
        for (int i = 0; i < 20000; i++) {
            if (!building.needsMaterial(material)) {
                break;
            }

            building.getMap().stepTime();
        }

        assertFalse(building.needsMaterial(material));
    }

    public static void clearInventory(Storehouse storehouse, Material... materials) {
        for (var material : materials) {
            adjustInventoryTo(storehouse, material, 0);
        }
    }

    public static void deliverCargos(Building building, Material... materials) {
        for (var material : materials) {
            deliverCargo(building, material);
        }
    }

    public static void deliverMaxCargos(Building building, Material material) {
        for (int i = 0; i < 10; i++) {
            if (!building.needsMaterial(material)) {
                break;
            }

            deliverCargo(building, material);
        }

        assertEquals(building.getAmount(material), building.getCanHoldAmount(material));
        assertFalse(building.needsMaterial(material));
    }

    public static Worker fastForwardUntilOneOfWorkersCarriesCargo(Cargo cargo, Worker... workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.length);

        var workerWithCargo = (Worker) null;

        for (int j = 0; j < 20000; j++) {
            for (var worker : workers) {
                if (worker == null) {
                    continue;
                }

                if (Objects.equals(worker.getCargo(), cargo)) {
                    workerWithCargo = worker;

                    break;
                }
            }

            if (workerWithCargo != null) {
                break;
            }

            workers[0].getPlayer().getMap().stepTime();
        }

        assertNotNull(workerWithCargo);
        assertNotNull(workerWithCargo.getCargo());
        assertEquals(workerWithCargo.getCargo(), cargo);

        return workerWithCargo;
    }

    public static void waitForOneOfSoldiersToAttack(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isAttacking)) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(Soldier::isAttacking));
    }

    public static void waitForOneOfSoldiersToHit(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isHitting)) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(Soldier::isHitting));
    }

    public static void waitForOneOfSoldiersToJumpBack(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isJumpingBack)) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(Soldier::isJumpingBack));
    }

    public static void waitForOneOfSoldiersToGetHit(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isGettingHit)) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(Soldier::isGettingHit));
    }

    public static void waitForOneOfSoldiersToStandAside(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isStandingAside)) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(Soldier::isStandingAside));
    }

    public static void waitForFightToEnd(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        for (int i = 0; i < 10_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(soldier -> !soldier.isFighting())) {
                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertTrue(Arrays.stream(soldiers).anyMatch(soldier -> !soldier.isFighting()));
    }

    public static Soldier waitForSoldierToBeDying(Soldier... soldiers) throws InvalidUserActionException {
        assertNotEquals(0, soldiers.length);

        var dyingSoldier = (Soldier) null;

        for (int i = 0; i < 2_000; i++) {
            if (Arrays.stream(soldiers).anyMatch(Soldier::isDying)) {
                dyingSoldier = Arrays.stream(soldiers).filter(Soldier::isDying).findFirst().get();

                break;
            }

            soldiers[0].getPlayer().getMap().stepTime();
        }

        assertNotNull(dyingSoldier);

        return dyingSoldier;
    }

    public static void waitForSoldierToBeDying(Soldier soldier) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (soldier.isDying()) {
                break;
            }

            soldier.getPlayer().getMap().stepTime();
        }

        assertTrue(soldier.isDying());
    }

    public static void waitForWorkerToDie(Worker worker) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (worker.isDead()) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertTrue(worker.isDead());
    }

    public static void waitForWorkerToHaveTarget(Worker worker, Point point) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (Objects.equals(worker.getTarget(), point)) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertEquals(worker.getTarget(), point);
    }

    public static Soldier waitForSoldierNotDyingOutsideBuilding(Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 1000; i++) {
            if (map.getWorkers().stream()
                    .anyMatch(soldier -> soldier.isSoldier() &&
                            soldier.getPlayer().equals(player) &&
                            !((Soldier)soldier).isDying() &&
                            !soldier.isInsideBuilding())) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.getWorkers().stream()
                .anyMatch(soldier -> soldier.isSoldier() &&
                        soldier.getPlayer().equals(player) &&
                        !((Soldier)soldier).isDying() &&
                        !soldier.isInsideBuilding()));

        return (Soldier) map.getWorkers().stream()
                .filter(soldier -> soldier.isSoldier() &&
                        soldier.getPlayer().equals(player) &&
                        !((Soldier)soldier).isDying() &&
                        !soldier.isInsideBuilding())
                .findFirst()
                .get();
    }

    public static void waitForSoldierToBeCloseToDying(Soldier soldier) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (soldier.getHealth() < 10) {
                break;
            }

            soldier.getPlayer().getMap().stepTime();
        }

        assertTrue(soldier.getHealth() < 10);
    }

    public static void waitForSoldiersToReachTargets(Collection<Soldier> soldiers) throws InvalidUserActionException {
        assertFalse(soldiers.isEmpty());

        for (int i = 0; i < 1000; i++) {
            if (soldiers.stream().allMatch(soldier -> !soldier.isTraveling() || soldier.isFighting())) {
                break;
            }

            soldiers.iterator().next().getPlayer().getMap().stepTime();
        }

        soldiers.forEach(soldier -> assertTrue(!soldier.isTraveling() || soldier.isFighting()));
    }

    public static List<Soldier> findSoldiersOutsideWithHome(Player player, Building building) {
        List<Soldier> soldiers = building.getMap().getWorkers()
                .stream()
                .filter(worker -> worker.getPlayer().equals(player))
                .filter(worker -> Objects.equals(worker.getHome(), building))
                .filter(worker -> !worker.isInsideBuilding())
                .filter(Worker::isSoldier)
                .map(worker -> (Soldier) worker)
                .collect(Collectors.toList());

        soldiers.forEach(soldier -> assertEquals(soldier.getHome(), building));

        return soldiers;
    }

    public static void setReservedSoldiers(
            Headquarter headquarter0,
            int privates,
            int privates_first_class,
            int sergeants,
            int officers,
            int generals) {
        headquarter0.setReservedSoldiers(PRIVATE_RANK, privates);
        headquarter0.setReservedSoldiers(PRIVATE_FIRST_CLASS_RANK, privates_first_class);
        headquarter0.setReservedSoldiers(SERGEANT_RANK, sergeants);
        headquarter0.setReservedSoldiers(Rank.OFFICER_RANK, officers);
        headquarter0.setReservedSoldiers(Rank.GENERAL_RANK, generals);

        assertEquals(headquarter0.getReservedSoldiers(PRIVATE_RANK), privates);
        assertEquals(headquarter0.getReservedSoldiers(PRIVATE_FIRST_CLASS_RANK), privates_first_class);
        assertEquals(headquarter0.getReservedSoldiers(SERGEANT_RANK), sergeants);
        assertEquals(headquarter0.getReservedSoldiers(OFFICER_RANK), officers);
        assertEquals(headquarter0.getReservedSoldiers(GENERAL_RANK), generals);
    }

    public static void printPlayersLand(Collection<Player> players, List<Point> points) {
        var places = new HashMap<Point, String>();
        var map = players.iterator().next().getMap();

        int playerIndex = 0;

        for (var player : players) {
            var border = playerIndex == 0 ? "o" : "x";
            var flag = playerIndex == 0 ? "F" : "f";

            map.getBuildings().stream()
                    .filter(building -> Objects.equals(building.getPlayer(), player))
                    .forEach(building -> places.put(
                            building.getPosition(),
                            building.getClass().getSimpleName().substring(0, 1)));

            player.getBorderPoints()
                    .forEach(point -> places.put(point, border));

            map.getFlags().stream()
                    .filter(flagObject -> Objects.equals(flagObject.getPlayer(), player))
                    .forEach(flagObject -> places.put(flagObject.getPosition(), flag));

            map.getTrees().stream()
                    .forEach(tree -> places.put(tree.getPosition(), "A"));

            for (var road : map.getRoads()) {
                if (!Objects.equals(road.getPlayer(), player)) {
                    continue;
                }

                if (road.getLength() == 2) {
                    continue;
                }

                Point previous = null;
                for (var point : road.getWayPoints()) {
                    if (Objects.equals(point, road.getStart()) ||
                            Objects.equals(point, road.getEnd())) {
                        previous = point;

                        continue;
                    }

                    if (!places.containsKey(point)) {
                        if (previous.y == point.y) {
                            places.put(point, "_");
                        } else if (previous.isDownLeftOf(point) || previous.isUpRightOf(point)) {
                            places.put(point, "/");
                        } else if (previous.isDownRightOf(point) || previous.isUpLeftOf(point)) {
                            places.put(point, "\\");
                        } else {
                            places.put(point, "r");
                        }
                    }

                    previous = point;
                }
            }

            playerIndex++;
        }

        if (points != null) {
            for (int i = 0; i < points.size(); i++) {
                places.put(points.get(i), "" + i);
            }
        }

        var minX = Integer.MAX_VALUE;
        var maxX = Integer.MIN_VALUE;
        var minY = Integer.MAX_VALUE;
        var maxY = Integer.MIN_VALUE;

        for (var point : places.keySet()) {
            minX = Math.min(minX, point.x);
            maxX = Math.max(maxX, point.x);

            minY = Math.min(minY, point.y);
            maxY = Math.max(maxY, point.y);
        }

        System.out.println("Map:");

        for (int y = maxY; y >= minY; y--) {
            for (int x = minX; x <= maxX; x++) {
                var point = new Point(x, y);
                var dot = places.get(point);

                if (dot == null) {
                    if (players.stream().anyMatch(player -> player.getOwnedLand().contains(point))) {
                        dot = ".";
                    } else {
                        dot = " ";
                    }
                }

                System.out.print(dot);
            }

            System.out.println();
        }
    }

    public static void printPlayerLand(Player player, Collection<Point> points) {
        var places = new HashMap<Point, String>();
        var map = player.getMap();

        map.getBuildings().stream()
                .filter(building -> Objects.equals(building.getPlayer(), player))
                .forEach(building -> places.put(building.getPosition(), building.getClass().getSimpleName().substring(0, 1)));

        player.getBorderPoints()
                .forEach(point -> places.put(point, "o"));

        map.getFlags().stream()
                .filter(flag -> Objects.equals(flag.getPlayer(), player))
                .forEach(flag -> places.put(flag.getPosition(), "F"));

        for (var road : map.getRoads()) {
            if (!Objects.equals(road.getPlayer(), player)) {
                continue;
            }

            if (road.getLength() == 2) {
                continue;
            }

            var previous = (Point) null;
            for (var point : road.getWayPoints()) {
                if (Objects.equals(point, road.getStart()) || Objects.equals(point, road.getEnd())) {
                    previous = point;

                    continue;
                }

                if (!places.containsKey(point)) {
                    if (previous.y == point.y) {
                        places.put(point, "_");
                    } else if (previous.isDownLeftOf(point) || previous.isUpRightOf(point)) {
                        places.put(point, "/");
                    } else if (previous.isDownRightOf(point) || previous.isUpLeftOf(point)) {
                        places.put(point, "\\");
                    } else {
                        places.put(point, "r");
                    }
                }

                previous = point;
            }
        }

        if (points != null) {
            points.forEach(point -> {
                System.out.println("Put + at " + point);
                places.put(point, "+");
            });
        }

        var minX = 500;
        var maxX = 0;
        var minY = 500;
        var maxY = 0;

        for (var point : places.keySet()) {
            minX = Math.min(minX, point.x);
            maxX = Math.max(maxX, point.x);

            minY = Math.min(minY, point.y);
            maxY = Math.max(maxY, point.y);
        }

        System.out.println("Land of player: " + player.getName());

        for (int y = maxY; y >= minY; y--) {
            for (int x = minX; x <= maxX; x++) {
                var point = new Point(x, y);
                var dot = places.getOrDefault(point, " ");

                if (dot != null && dot.equals(" ") && player.getOwnedLand().contains(point)) {
                    dot = ".";
                }

                System.out.print(dot);
            }

            System.out.println();
        }
    }

    public static void setNoReservedSoldiers(Headquarter... headquarters) {
        Arrays.stream(headquarters).forEach(headquarter -> {
            Arrays.stream(Rank.values()).forEach(rank -> headquarter.setReservedSoldiers(rank, 0));

            Arrays.stream(Rank.values()).forEach(rank -> assertEquals(headquarter.getReservedSoldiers(rank), 0));
        });
    }

    public static void waitFor(Function<Void, Boolean> f, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (f.apply(null)) {
                break;
            }

            map.stepTime();
        }

        assertTrue(f.apply(null));

    }

    public static void waitForSoldierToGetHit(Soldier soldier) throws InvalidUserActionException {
        for (int i = 0; i < 1000; i++) {
            if (soldier.isGettingHit()) {
                break;
            }

            soldier.getPlayer().getMap().stepTime();
        }

        assertTrue(soldier.isGettingHit());
    }

    public static void waitForSoldierToStopGettingHit(Soldier soldier) throws InvalidUserActionException {
        waitFor((Void v) -> !soldier.isGettingHit(), soldier.getPlayer().getMap());
    }

    public static void waitForSoldierToHit(Soldier soldier) throws InvalidUserActionException {
        waitFor((Void v) -> soldier.isHitting(), soldier.getPlayer().getMap());
    }

    public static void waitForSoldierToStopHitting(Soldier soldier) throws InvalidUserActionException {
        waitFor((Void v) -> !soldier.isHitting(), soldier.getPlayer().getMap());
    }

    public static void waitForSoldierToHitOrBeDying(Soldier soldier) throws InvalidUserActionException {
        waitFor((Void v) -> soldier.isHitting() || soldier.isDying(), soldier.getPlayer().getMap());
    }

    public static List<Soldier> findAliveSoldiersOutsideBuilding(Player player) {
        return player.getMap().getWorkers().stream()
                .filter(Worker::isSoldier)
                .map(worker -> (Soldier) worker)
                .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                .filter(soldier -> !soldier.isInsideBuilding())
                .filter(soldier -> !soldier.isDead())
                .toList();
    }

    public static Soldier waitForAliveSoldierOutsideGivenBuilding(Player player, Building building) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 2_000; i++) {
            List<Soldier> result = map.getWorkers().stream()
                    .filter(Worker::isSoldier)
                    .map(worker -> (Soldier) worker)
                    .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                    .filter(soldier -> Objects.equals(soldier.getHome(), building))
                    .filter(soldier -> !soldier.isInsideBuilding())
                    .filter(soldier -> !soldier.isDead())
                    .toList();

            if (!result.isEmpty()) {
                return result.getFirst();
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static List<Soldier> waitForAliveSoldiersOutsideBuilding(Player player, int amount) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 2_000; i++) {
            List<Soldier> result = map.getWorkers().stream()
                    .filter(Worker::isSoldier)
                    .map(worker -> (Soldier) worker)
                    .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                    .filter(soldier -> !soldier.isInsideBuilding())
                    .filter(soldier -> !soldier.isDead())
                    .toList();

            if (result.size() >= amount) {
                return result;
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static <T extends Worker> void verifyNoWorkersOutsideBuildings(Class<T> soldierClass, Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 2_000; i++) {
            assertTrue(map.getWorkers().stream().filter(worker -> Objects.equals(worker.getClass(), soldierClass))
                    .filter(worker -> Objects.equals(player, worker.getPlayer()))
                    .allMatch(Worker::isInsideBuilding));

            map.stepTime();
        }
    }

    public static <T extends Worker> void verifyWorkersOutsideBuildings(Class<T> soldierClass, int amount, Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 2_000; i++) {
            if (map.getWorkers().stream().filter(worker -> Objects.equals(worker.getClass(), soldierClass))
                    .filter(worker -> Objects.equals(player, worker.getPlayer()))
                    .filter(worker -> !worker.isInsideBuilding()).count() == amount) {
                break;
            }

            map.stepTime();
        }

        assertEquals(map.getWorkers().stream().filter(worker -> Objects.equals(worker.getClass(), soldierClass))
                .filter(worker -> Objects.equals(player, worker.getPlayer()))
                .filter(worker -> !worker.isInsideBuilding()).count(), amount);
    }

    public static void waitForWoodcutterToStopCutting(WoodcutterWorker woodcutterWorker) throws InvalidUserActionException {
        waitFor((Void v) -> !woodcutterWorker.isCuttingTree(), woodcutterWorker.getPlayer().getMap());
    }

    public static void waitForDoorToClose(Building building) throws InvalidUserActionException {
        waitFor((Void v) -> building.isDoorClosed(), building.getMap());

        assertTrue(building.isDoorClosed());
    }

    public static Donkey waitForRoadToGetAssignedDonkey(Road road0) throws InvalidUserActionException {
        var map = road0.getPlayer().getMap();

        waitFor((Void v) -> road0.getDonkey() != null, map);

        assertNotNull(road0.getDonkey());

        return road0.getDonkey();
    }

    public static void adjustFishAvailable(GameMap map, Point point, int amount) {
        while (amount < map.getAmountFishAtPoint(point)) {
            map.catchFishAtPoint(point);
        }

        assertEquals(map.getAmountFishAtPoint(point), amount);
    }

    public static void waitForDoorToOpen(Building building) throws InvalidUserActionException {
        waitFor((Void v) -> !building.isDoorClosed(), building.getMap());

        assertFalse(building.isDoorClosed());
    }

    public static void clearSoldiersFromInventory(Storehouse... storehouses) {
        for (var storehouse : storehouses) {
            clearInventory(storehouse, PRIVATE, PRIVATE_FIRST_CLASS, SERGEANT, OFFICER, GENERAL);
        }
    }

    public static void waitForInventoryToContain(Building building, Material material, int amount) throws InvalidUserActionException {
        var map = building.getMap();

        for (int i = 0; i < 2_000; i++) {
            if (building.getAmount(material) == amount) {
                break;
            }

            map.stepTime();
        }

        assertEquals(building.getAmount(material), amount);
    }

    public static void waitForBuildingToHave(Building building, Material material, int amount) throws InvalidUserActionException {
        for (int i = 0; i < 10_000; i++) {
            if (building.getAmount(material) == amount) {
                break;
            }

            building.getMap().stepTime();
        }

        assertEquals(building.getAmount(material), amount);
    }

    public static void waitForFishermanToStartFishing(Fisherman fisherman) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (fisherman.isFishing()) {
                break;
            }

            fisherman.getPlayer().getMap().stepTime();
        }

        assertTrue(fisherman.isFishing());
    }

    public static void waitForMillerToStopProducingFlour(Miller miller) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!miller.isWorking()) {
                break;
            }

            miller.getPlayer().getMap().stepTime();
        }

        assertFalse(miller.isWorking());
    }

    public static void waitForFarmerToStartHarvesting(Farmer farmer) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (farmer.isHarvesting()) {
                break;
            }

            farmer.getPlayer().getMap().stepTime();
        }

        assertTrue(farmer.isHarvesting());
    }

    public static void fillWithTrees(GameMap map, Point point4) throws InvalidUserActionException {
        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        assertFalse(map.isTreeAtPoint(point4));
    }

    public static void waitForCropToGetPlantedAtPoint(GameMap map, Point point) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (map.isCropAtPoint(point)) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.isCropAtPoint(point));
        assertNotNull(map.getCropAtPoint(point));
    }

    public static void waitForCarpenterToBeSawing(Carpenter carpenter) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (carpenter.isWorking()) {
                break;
            }

            carpenter.getPlayer().getMap().stepTime();
        }

        assertTrue(carpenter.isWorking());
    }

    public static void waitForCarpenterToStopSawing(Carpenter carpenter) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!carpenter.isWorking()) {
                break;
            }

            carpenter.getPlayer().getMap().stepTime();

        }

        assertFalse(carpenter.isWorking());
    }

    public static void waitForButcherToWork(Butcher butcher) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (butcher.isWorking()) {
                break;
            }

            butcher.getPlayer().getMap().stepTime();
        }

        assertTrue(butcher.isWorking());
    }

    public static void waitForBuildingToStopWorking(Building building) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!building.isWorking()) {
                break;
            }

            building.getMap().stepTime();
        }

        assertFalse(building.isWorking());
    }

    public static void waitForPigBreederToBeFeedingPigs(PigBreeder pigBreeder) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (pigBreeder.isFeeding()) {
                break;
            }

            pigBreeder.getPlayer().getMap().stepTime();
        }

        assertTrue(pigBreeder.isFeeding());
    }

    public static void waitForPigBreederToNotBeFeedingPigs(PigBreeder pigBreeder) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!pigBreeder.isFeeding()) {
                break;
            }

            pigBreeder.getPlayer().getMap().stepTime();
        }

        assertFalse(pigBreeder.isFeeding());
    }

    public static void removeStonePieces(Stone stone, int remaining) {
        for (int i = 0; i < 2_000; i++) {
            if (stone.getAmount() == remaining) {
                break;
            }

            stone.removeOnePart();
        }

        assertEquals(stone.getAmount(), remaining);
    }

    public static void waitForNoSoldiersToBeOutside(GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (map.getWorkers().stream().noneMatch(worker -> worker.isSoldier() && !worker.isInsideBuilding())) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.getWorkers().stream().noneMatch(worker -> worker.isSoldier() && !worker.isInsideBuilding()));
    }

    public static void waitForRoadToGetPromoted(Road road) throws InvalidUserActionException {
        var map = road.getPlayer().getMap();

        for (int i = 0; i < 200_000; i++) {
            if (road.isMainRoad()) {
                break;
            }

            System.out.println(map.getRoads().stream().filter(Road::isMainRoad).count());

            map.stepTime();
        }

        assertTrue(road.isMainRoad());
    }

    public static <T extends Worker> void waitForWorkerToStopWalking(T worker) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (!worker.isTraveling()) {
                break;
            }

            worker.getPlayer().getMap().stepTime();
        }

        assertFalse(worker.isTraveling());
    }

    public static <T extends Worker> void waitForWorkersToStopWalking(List<T> workers) throws InvalidUserActionException {
        assertNotEquals(0, workers.size());

        for (int i = 0; i < 2_000; i++) {
            if (workers.stream().noneMatch(Worker::isTraveling)) {
                break;
            }

            workers.getFirst().getPlayer().getMap().stepTime();
        }

        verifyWorkersAreNotTraveling(workers);
    }

    private static <T extends Worker> void verifyWorkersAreNotTraveling(List<T> workers) {
        for (var worker : workers) {
            assertFalse(worker.isTraveling());
        }
    }

    public static <T extends Worker> void printWorkers(List<T> workers) {
        var minX = Integer.MAX_VALUE;
        var maxX = Integer.MIN_VALUE;
        var minY = Integer.MAX_VALUE;
        var maxY = Integer.MIN_VALUE;

        for (var worker : workers) {
            minX = Math.min(minX, worker.getPosition().x);
            maxX = Math.max(maxX, worker.getPosition().x);
            minY = Math.min(minY, worker.getPosition().y);
            maxY = Math.max(maxY, worker.getPosition().y);
        }

        var locations = workers.stream().map(Worker::getPosition).collect(Collectors.toSet());

        System.out.println("%d   <--->   %d".formatted(minX, maxX));

        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
                if (locations.contains(new Point(x, y))) {
                    System.out.print("o");
                } else {
                    System.out.print(".");
                }
            }

            System.out.println("  (%d)".formatted(y));
        }
    }

    public static void waitForFlagToHaveAmountStackedCargo(Flag flag, int amount) throws InvalidUserActionException {
        var map = flag.getPlayer().getMap();
        fastForwardUntil(map, () -> flag.getStackedCargo().size() == amount);
    }

    public static void waitForBuildingToHaveProductivity(Building building, int productivity) throws InvalidUserActionException {
        var map = building.getMap();
        fastForwardUntil(map, () -> building.getProductivity() == productivity);
    }

    public static void waitForBuildingToChangeProductivity(Building building) throws InvalidUserActionException {
        int previousProductivity = building.getProductivity();
        var map = building.getMap();

        fastForwardUntil(map, () -> building.getProductivity() != previousProductivity);
    }

    public static void waitForGeologistToStopInvestigating(Geologist geologist) throws InvalidUserActionException {
        var map = geologist.getPlayer().getMap();
        fastForwardUntil(map, () -> !geologist.isInvestigating());
    }

    public static <T extends Worker> T waitForOneOfWorkersToReachPoint(List<T> workers, Point point) throws InvalidUserActionException {
        var map = workers.getFirst().getPlayer().getMap();
        fastForwardUntil(map, () -> workers.stream().anyMatch(worker -> Objects.equals(worker.getPosition(), point)));

        return workers.stream().filter(worker -> Objects.equals(worker.getPosition(), point)).findFirst().get();
    }

    public static Soldier waitForSoldierToBeFightingOpponent(Soldier soldier) throws InvalidUserActionException {
        var map = soldier.getPlayer().getMap();

        fastForwardUntil(map, () -> soldier.isFighting() && soldier.getOpponent() != null);

        var opponent = soldier.getOpponent();

        if (!opponent.isFighting()) {
            map.stepTime();
        }

        System.out.println(opponent);

        assertTrue(soldier.isFighting());
        assertEquals(soldier.getPosition(), opponent.getPosition());
        assertTrue(opponent.isFighting());

        return opponent;
    }

    public static <T extends Worker> void waitForWorkersToDie(List<T> workers) throws InvalidUserActionException {
        var map = workers.getFirst().getPlayer().getMap();
        fastForwardUntil(map, () -> workers.stream().allMatch(Worker::isDead));
    }

    public static int countAliveSoldiersOutsideForPlayer(Player player) {
        return (int) player.getMap().getWorkers().stream()
                .filter(Worker::isSoldier)
                .filter(worker -> !worker.isDead())
                .filter(worker -> worker.getPlayer().equals(player))
                .filter(worker -> !worker.isInsideBuilding())
                .count();
    }

    public static void waitForBuildingToHaveHostedSoldiers(Building building, int amount) throws InvalidUserActionException {
        assertTrue(building.isMilitaryBuilding());

        var map = building.getPlayer().getMap();
        fastForwardUntil(map, () -> building.getHostedSoldiers().size() == amount);
    }

    public static void setReserves(Headquarter headquarter, int privates, int privatesFirstClass, int sergeants, int officers, int generals) {
        headquarter.setReservedSoldiers(PRIVATE_RANK, privates);
        headquarter.setReservedSoldiers(PRIVATE_FIRST_CLASS_RANK, privatesFirstClass);
        headquarter.setReservedSoldiers(SERGEANT_RANK, sergeants);
        headquarter.setReservedSoldiers(OFFICER_RANK, officers);
        headquarter.setReservedSoldiers(GENERAL_RANK, generals);
    }

    public static List<Soldier> waitForRemoteDefenders(Building building) throws InvalidUserActionException {
        for (int i = 0; i < 20_000; i++) {
            var remoteDefenders = building.getMap().getWorkers().stream()
                    .filter(Worker::isSoldier)
                    .filter(worker -> !worker.isDead())
                    .filter(worker -> worker.getPlayer().equals(building.getPlayer()))
                    .filter(worker -> !worker.isInsideBuilding())
                    .filter(worker -> !Objects.equals(worker.getHome(), building))
                    .filter(worker -> !Objects.equals(worker.getTarget(), building.getPosition()))
                    .filter(worker -> Math.abs(worker.getPosition().x - building.getPosition().x) <= 4 &&
                            Math.abs(worker.getPosition().y - building.getPosition().y) < 4)
                    .map(worker -> (Soldier) worker)
                    .toList();

            if (!remoteDefenders.isEmpty()) {
                return remoteDefenders;
            }

            building.getMap().stepTime();
        }

        return Collections.emptyList();
    }

    public static List<Soldier> waitForRemoteDefenders(Building building, int amount) throws InvalidUserActionException {
        for (int i = 0; i < 20_000; i++) {
            var remoteDefenders = building.getMap().getWorkers().stream()
                    .filter(Worker::isSoldier)
                    .filter(worker -> !worker.isDead())
                    .filter(worker -> worker.getPlayer().equals(building.getPlayer()))
                    .filter(worker -> !worker.isInsideBuilding())
                    .filter(worker -> !Objects.equals(worker.getHome(), building))
                    .filter(worker -> !Objects.equals(worker.getTarget(), building.getPosition()))
                    .filter(worker -> Math.abs(worker.getPosition().x - building.getFlag().getPosition().x) <= 4 &&
                            Math.abs(worker.getPosition().y - building.getFlag().getPosition().y) < 4)
                    .map(worker -> (Soldier) worker)
                    .toList();

            if (remoteDefenders.size() == amount) {
                return remoteDefenders;
            }

            building.getMap().stepTime();
        }

        fail();

        return Collections.emptyList();
    }

    public static void waitForSoldierToWalkToFixedPoint(Soldier soldier) throws InvalidUserActionException {
        var map = soldier.getPlayer().getMap();
        fastForwardUntil(map, () -> !soldier.isTraveling());
    }

    public static void waitForSoldierToStopWalkingApart(Soldier soldier) throws InvalidUserActionException {
        var map = soldier.getPlayer().getMap();
        fastForwardUntil(map, () -> soldier.getPercentageOfDistanceTraveled() == 50);
    }

    public static void waitForMilitaryBuildingToHaveNumberOfHostedSoldiers(Building building, int amount) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            assertEquals(building.getNumberOfHostedSoldiers(), building.getHostedSoldiers().size());

            if (building.getNumberOfHostedSoldiers() == amount) {
                break;
            }

            building.getMap().stepTime();
        }

        assertEquals(building.getNumberOfHostedSoldiers(), amount);
        assertEquals(building.getHostedSoldiers().size(), amount);
    }

    public static Soldier findPrimaryAttacker(Building building, Player player) {
        return (Soldier) player.getMap().getWorkers().stream()
                .filter(Worker::isSoldier)
                .filter(soldier -> !soldier.isInsideBuilding())
                .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                .filter(soldier -> Objects.equals(soldier.getPosition(), building.getFlag().getPosition()) ||
                        Objects.equals(soldier.getTarget(), building.getFlag().getPosition()))
                .findFirst()
                .get();
    }

    public static Soldier waitForPrimaryAttacker(Building building, Player player) throws InvalidUserActionException {
        var map = building.getPlayer().getMap();

        for (int i = 0; i < 2_000; i++) {
            var maybePrimaryAttacker = player.getMap().getWorkers().stream()
                    .filter(Worker::isSoldier)
                    .filter(soldier -> !soldier.isInsideBuilding())
                    .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                    .filter(soldier -> Objects.equals(soldier.getPosition(), building.getFlag().getPosition()) ||
                            Objects.equals(soldier.getTarget(), building.getFlag().getPosition()))
                    .findFirst();

            if (maybePrimaryAttacker.isPresent()) {
                return (Soldier) maybePrimaryAttacker.get();
            }

            map.stepTime();
        }

        fail();

        return null;
    }

    public static Soldier findDefendingSoldierOutside(Player player) {
        return player.getMap().getWorkers().stream()
                .filter(Worker::isSoldier)
                .map(worker -> (Soldier) worker)
                .filter(soldier -> !soldier.isInsideBuilding())
                .filter(soldier -> Objects.equals(soldier.getPlayer(), player))
                .filter(Soldier::isDefending)
                .findFirst()
                .orElse(null);
    }

    public static void waitUntil(BooleanSupplier condition, GameMap map) throws InvalidUserActionException {
        for (int i = 0; i < 2_000; i++) {
            if (condition.getAsBoolean()) {
                return;
            }

            map.stepTime();
        }

        fail();
    }

    public static void clearReserves(Headquarter... headquarters) {
        Arrays.stream(headquarters).forEach(
                storehouse -> Arrays.stream(Rank.values()).forEach(
                        rank -> storehouse.setReservedSoldiers(rank, 0)
        ));
    }

    public static void fastForward(int steps, GameMap map, Runnable assertFunction) throws InvalidUserActionException {
        for (int i = 0; i < steps; i++) {
            assertFunction.run();

            map.stepTime();
        }
    }

    public static void fastForwardUntil(int steps, GameMap map, BooleanSupplier condition) throws InvalidUserActionException {
        for (int i = 0; i < steps; i++) {
            if (condition.getAsBoolean()) {
                return;
            }

            map.stepTime();
        }

        fail();
    }

    public static void fastForwardUntil(GameMap map, BooleanSupplier condition) throws InvalidUserActionException {
        for (var i = 0; i < 20_000; i++) {
            if (condition.getAsBoolean()) {
                return;
            }

            map.stepTime();
        }

        fail();
    }

    public static void waitForWorkerToHavePointNext(Worker worker, Point point) throws InvalidUserActionException {
        fastForwardUntil(worker.getPlayer().getMap(), () -> Objects.equals(worker.getNextPoint(), point));
    }

    public static void deliverCargoIfNeeded(Building building, Material material) {
        if (building.needsMaterial(material)) {
            deliverCargo(building, material);
        }
    }

    public static class GameViewMonitor implements PlayerGameViewMonitor, StatisticsListener {
        private final List<GameChangesList> gameChanges;
        private final HashMap<Point, AvailableConstruction> mirroredAvailableConstruction;
        private final List<StatisticsUpdatedEvent> statisticsEvents = new ArrayList<>();

        public GameViewMonitor() {
            gameChanges = new ArrayList<>();
            mirroredAvailableConstruction = new HashMap<>();
        }

        @Override
        public void onViewChangesForPlayer(Player player, GameChangesList gameChangesList) {
            var copiedGameChangesList = Utils.copyGameChangesList(gameChangesList);

            gameChanges.add(copiedGameChangesList);

            // Update the monitoring of available construction
            var map = player.getMap();
            var availableBuildingsOnMap = map.getAvailableHousePoints(player);
            var availableFlagsOnMap = map.getAvailableFlagPoints(player);
            var availableMinesOnMap = map.getAvailableMinePoints(player);

            for (var point : gameChangesList.changedAvailableConstruction()) {
                var possibleBuilding = NO_BUILDING_POSSIBLE;
                var possibleFlag = NO_FLAG_POSSIBLE;

                if (!mirroredAvailableConstruction.containsKey(point)) {
                    mirroredAvailableConstruction.put(point, new AvailableConstruction(NO_BUILDING_POSSIBLE, NO_FLAG_POSSIBLE, point));
                }

                if (availableBuildingsOnMap.containsKey(point)) {
                    var size = availableBuildingsOnMap.get(point);

                    if (size == LARGE) {
                        possibleBuilding = LARGE_POSSIBLE;
                    } else if (size == MEDIUM) {
                        possibleBuilding = MEDIUM_POSSIBLE;
                    } else if (size == SMALL) {
                        possibleBuilding = SMALL_POSSIBLE;
                    }
                }

                if (availableFlagsOnMap.contains(point)) {
                    possibleFlag = FLAG_POSSIBLE;
                }

                if (availableMinesOnMap.contains(point)) {
                    possibleBuilding = MINE_POSSIBLE;
                }

                mirroredAvailableConstruction.get(point).setAvailableBuilding(possibleBuilding);

                if (possibleFlag == FLAG_POSSIBLE) {
                    mirroredAvailableConstruction.get(point).setFlagPossible();
                } else {
                    mirroredAvailableConstruction.get(point).setFlagNotPossible();
                }
            }
        }

        public List<GameChangesList> getEvents() {
            return gameChanges;
        }

        public GameChangesList getLastEvent() {
            if (gameChanges.isEmpty()) {
                return null;
            }

            return gameChanges.getLast();
        }

        public List<GameChangesList> getEventsAfterEvent(GameChangesList gameChangesEvent) {
            if (gameChangesEvent == null) {
                return gameChanges;
            }

            if (gameChangesEvent.equals(getLastEvent())) {
                return new ArrayList<>();
            }

            var index = gameChanges.indexOf(gameChangesEvent);

            return gameChanges.subList(index + 1, gameChanges.size());
        }

        public void setAvailableConstruction(Map<Point, Size> availableHousePoints, Collection<Point> availableFlagPoints, List<Point> availableMinePoints) {
            mirroredAvailableConstruction.clear();

            for (var entry : availableHousePoints.entrySet()) {
                if (entry.getValue() == LARGE) {
                    mirroredAvailableConstruction.put(entry.getKey(), new AvailableConstruction(LARGE_POSSIBLE, NO_FLAG_POSSIBLE, entry.getKey()));
                } else if (entry.getValue() == MEDIUM) {
                    mirroredAvailableConstruction.put(entry.getKey(), new AvailableConstruction(MEDIUM_POSSIBLE, NO_FLAG_POSSIBLE, entry.getKey()));
                } else if (entry.getValue() == SMALL) {
                    mirroredAvailableConstruction.put(entry.getKey(), new AvailableConstruction(SMALL_POSSIBLE, NO_FLAG_POSSIBLE, entry.getKey()));
                }
            }

            for (var flagPoint : availableFlagPoints) {
                var availableConstructionAtPoint = mirroredAvailableConstruction.get(flagPoint);

                if (availableConstructionAtPoint == null) {
                    mirroredAvailableConstruction.put(flagPoint, new AvailableConstruction(NO_BUILDING_POSSIBLE, FLAG_POSSIBLE, flagPoint));
                } else {
                    mirroredAvailableConstruction.get(flagPoint).setFlagPossible();
                }
            }

            for (var minePoint : availableMinePoints) {
                var availableConstructionAtPoint = mirroredAvailableConstruction.get(minePoint);

                if (availableConstructionAtPoint == null) {
                    mirroredAvailableConstruction.put(minePoint, new AvailableConstruction(MINE_POSSIBLE, NO_FLAG_POSSIBLE, minePoint));
                } else {
                    mirroredAvailableConstruction.get(minePoint).setAvailableBuilding(MINE_POSSIBLE);
                }
            }
        }

        public void assertMonitoredAvailableConstructionMatchesWithMap(Player player0) {
            var map = player0.getMap();

            var availableBuildingsOnMap = map.getAvailableHousePoints(player0);
            var availableFlagsOnMap = map.getAvailableFlagPoints(player0);
            var availableMinesOnMap = map.getAvailableMinePoints(player0);

            // Run monitored against real
            for (var entry : mirroredAvailableConstruction.entrySet()) {
                var point = entry.getKey();

                if (entry.getValue().getAvailableBuilding() == NO_BUILDING_POSSIBLE) {
                    if (availableBuildingsOnMap.containsKey(point)) {
                        System.out.println("Monitor - SHOULD BE NO AVAILABLE BUILDING: " + point);
                        System.out.println("Monitor - " + availableBuildingsOnMap.get(point));
                        System.out.println("Monitor - " + map.isAvailableHousePoint(player0, point));
                        System.out.println("Monitor - " + map.isAvailableFlagPoint(player0, point.downRight()));
                        System.out.println("Monitor - " + map.getCropAtPoint(point.downRight()));
                    }

                    assertFalse(availableBuildingsOnMap.containsKey(point));
                    assertNull(map.isAvailableHousePoint(player0, point));
                }

                if (entry.getValue().getAvailableBuilding() == LARGE_POSSIBLE) {
                    assertEquals(availableBuildingsOnMap.get(point), LARGE);
                    assertEquals(map.isAvailableHousePoint(player0, point), LARGE);
                }

                if (entry.getValue().getAvailableBuilding() == MEDIUM_POSSIBLE) {
                    assertEquals(availableBuildingsOnMap.get(point), MEDIUM);
                    assertEquals(map.isAvailableHousePoint(player0, point), MEDIUM);
                }

                if (entry.getValue().getAvailableBuilding() == SMALL_POSSIBLE) {
                    assertEquals(availableBuildingsOnMap.get(point), SMALL);
                    assertEquals(map.isAvailableHousePoint(player0, point), SMALL);
                }

                if (entry.getValue().getAvailableFlag() == FLAG_POSSIBLE) {
                    assertTrue(availableFlagsOnMap.contains(point));
                    assertTrue(map.isAvailableFlagPoint(player0, point));
                } else {
                    assertFalse(availableFlagsOnMap.contains(point));
                    assertFalse(map.isAvailableFlagPoint(player0, point));
                }

                if (entry.getValue().getAvailableBuilding() == MINE_POSSIBLE) {
                    assertTrue(availableMinesOnMap.contains(point));
                    assertTrue(map.isAvailableMinePoint(player0, point));
                } else {
                    assertFalse(availableMinesOnMap.contains(point));
                    assertFalse(map.isAvailableMinePoint(player0, point));
                }
            }

            // Run real against monitored
            for (var point : player0.getDiscoveredLand()) {
                var availableHouse = map.isAvailableHousePoint(player0, point);
                var availableMine = map.isAvailableMinePoint(player0, point);
                var availableFlag = map.isAvailableFlagPoint(player0, point);

                if (availableHouse == LARGE) {
                    assertEquals(mirroredAvailableConstruction.get(point).getAvailableBuilding(), LARGE_POSSIBLE);
                }

                if (availableHouse == MEDIUM) {
                    assertEquals(mirroredAvailableConstruction.get(point).getAvailableBuilding(), MEDIUM_POSSIBLE);
                }

                if (availableHouse == SMALL) {
                    assertEquals(mirroredAvailableConstruction.get(point).getAvailableBuilding(), SMALL_POSSIBLE);
                }

                if (availableHouse == null) {
                    assertTrue(
                            !mirroredAvailableConstruction.containsKey(point) ||
                                    mirroredAvailableConstruction.get(point).getAvailableBuilding() == NO_BUILDING_POSSIBLE
                    );
                }

                if (availableMine) {
                    assertEquals(mirroredAvailableConstruction.get(point).getAvailableBuilding(), MINE_POSSIBLE);
                } else {
                    assertTrue(
                            !mirroredAvailableConstruction.containsKey(point) ||
                                    mirroredAvailableConstruction.get(point).getAvailableBuilding() != MINE_POSSIBLE
                    );
                }

                if (availableFlag) {
                    assertEquals(mirroredAvailableConstruction.get(point).getAvailableFlag(), FLAG_POSSIBLE);
                } else {
                    assertTrue(
                            !mirroredAvailableConstruction.containsKey(point) ||
                                    mirroredAvailableConstruction.get(point).getAvailableFlag() == NO_FLAG_POSSIBLE
                    );
                }
            }
        }

        public void clearEvents() {
            this.gameChanges.clear();
        }

        public List<StatisticsUpdatedEvent> getStatisticsEvents() {
            return statisticsEvents;
        }

        public void clearStatisticsEvents() {
            statisticsEvents.clear();
        }

        @Override
        public void buildingStatisticsChanged(Building building) {
            System.out.println("Adding event to list");

            statisticsEvents.add(new StatisticsUpdatedEvent(StatisticsChangeType.BUILDINGS_CHANGED));
        }

        @Override
        public void generalStatisticsChanged(Player player) {
            statisticsEvents.add(new StatisticsUpdatedEvent(StatisticsChangeType.GENERAL_STATISTICS_CHANGED));
        }
    }

    public enum StatisticsChangeType {
        GENERAL_STATISTICS_CHANGED, BUILDINGS_CHANGED
    }

    public record StatisticsUpdatedEvent(StatisticsChangeType changetype) { }

    private static GameChangesList copyGameChangesList(GameChangesList gameChangesList) {
        return new GameChangesList(gameChangesList.time(),
                new ArrayList<>(gameChangesList.workersWithNewTargets()),
                new ArrayList<>(gameChangesList.newFlags()),
                new ArrayList<>(gameChangesList.removedFlags()),
                new ArrayList<>(gameChangesList.newBuildings()),
                new ArrayList<>(gameChangesList.changedBuildings()),
                new ArrayList<>(gameChangesList.removedBuildings()),
                new ArrayList<>(gameChangesList.newRoads()),
                new ArrayList<>(gameChangesList.removedRoads()),
                new ArrayList<>(gameChangesList.removedWorkers()),
                new ArrayList<>(gameChangesList.newTrees()),
                new ArrayList<>(gameChangesList.removedTrees()),
                new ArrayList<>(gameChangesList.removedStones()),
                new ArrayList<>(gameChangesList.newSigns()),
                new ArrayList<>(gameChangesList.removedSigns()),
                new ArrayList<>(gameChangesList.newCrops()),
                new ArrayList<>(gameChangesList.removedCrops()),
                new ArrayList<>(gameChangesList.newDiscoveredLand()),
                new ArrayList<>(gameChangesList.changedBorders()),
                new ArrayList<>(gameChangesList.newStones()),
                new ArrayList<>(gameChangesList.newWorkers()),
                new ArrayList<>(gameChangesList.changedAvailableConstruction()),
                new ArrayList<>(gameChangesList.newMessages()),
                new ArrayList<>(gameChangesList.promotedRoads()),
                new ArrayList<>(gameChangesList.changedFlags()),
                new ArrayList<>(gameChangesList.removedDeadTrees()),
                new ArrayList<>(gameChangesList.discoveredDeadTrees()),
                new ArrayList<>(gameChangesList.harvestedCrops()),
                new ArrayList<>(gameChangesList.newShips()),
                new ArrayList<>(gameChangesList.finishedShips()),
                new ArrayList<>(gameChangesList.shipsWithNewTargets()),
                new HashMap<>(gameChangesList.workersWithStartedActions()),
                new ArrayList<>(gameChangesList.removedDecorations()),
                new HashMap<>(gameChangesList.newDecorations()),
                new ArrayList<>(gameChangesList.upgradedBuildings()),
                new ArrayList<>(gameChangesList.removedMessages()),
                new ArrayList<>(gameChangesList.changedStones()),
                new ArrayList<>(gameChangesList.newFallingTrees()),
                gameChangesList.transportPriorityChanged(),
                new ArrayList<>(gameChangesList.readMessages()),
                new HashSet<>(gameChangesList.toolQuotaChanged()),
                new HashSet<>(gameChangesList.newWorkersOutside()),
                new HashSet<>(gameChangesList.newWorkersInside()));
    }

    static Set<Point> getAreaInsideHexagon(int radius, Point position) {
        var area = new HashSet<Point>();
        var xStart = position.x - radius;
        var xEnd = position.x + radius;

        for (int y = position.y - radius; y < position.y; y++) {
            for (int x = xStart; x <= xEnd; x += 2) {
                area.add(new Point(x, y));
            }

            xStart--;
            xEnd++;
        }

        xStart = position.x - radius;
        xEnd = position.x + radius;

        for (int y = position.y + radius; y >= position.y; y--) {
            for (int x = xStart; x <= xEnd; x += 2) {
                area.add(new Point(x, y));
            }

            xStart--;
            xEnd++;
        }
        return area;
    }

    static void fillMapWithCrops(GameMap map) {
        for (int x = 0; x < map.getWidth(); x++) {
            for (int y = 0; y < map.getHeight(); y++) {

                if ((x + y) % 2 != 0) {
                    continue;
                }

                var point = new Point(x, y);

                if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                    continue;
                }

                var crop = map.placeCrop(point, Crop.CropType.TYPE_1);
            }
        }
    }

    public static int countMonitoredWorkerActionForWorker(Worker worker, WorkerAction workerAction, GameViewMonitor monitor) {
        var count = 0;

        for (var gameChangesList : monitor.getEvents()) {
            for (var entry : gameChangesList.workersWithStartedActions().entrySet()) {
                if (Objects.equals(entry.getKey(), worker) && Objects.equals(entry.getValue(), workerAction)) {
                    count++;
                }
            }
        }

        return count;
    }

    public static <T extends Building> T verifyPlayerPlacesOnlyBuilding(ComputerPlayer computerPlayer, Class<T> aClass) throws Exception {
        var player = computerPlayer.getControlledPlayer();
        var amount = player.getBuildings().size();

        var building = waitForComputerPlayerToPlaceBuilding(computerPlayer, aClass);

        assertEquals(player.getBuildings().size(), amount + 1);

        return building;
    }

    public static <T extends Building>
    T waitForComputerPlayerToPlaceBuilding(ComputerPlayer computerPlayer, Class<T> aClass) throws Exception {
        var player = computerPlayer.getControlledPlayer();
        var map = player.getMap();
        var found = (T) null;

        var buildingsBefore = new HashSet<>(player.getBuildings());
        for (int i = 0; i < 10_000; i++) {
            for (var building : player.getBuildings()) {
                if (building.getClass().equals(aClass) && !buildingsBefore.contains(building)) {
                    found = (T)building;

                    break;
                }
            }

            if (found != null) {
                break;
            }

            computerPlayer.turn();

            map.stepTime();
        }

        assertNotNull(found);

        return found;
    }

    public static void verifyPlayersBuildingsContain(Player player0, Class<? extends Building> aClass) {
        var found = false;

        for (var b : player0.getBuildings()) {
            if (b.getClass().equals(aClass)) {
                found = true;
                break;
            }
        }

        assertTrue(found);
    }

    public static void waitForBuildingToGetCapturedByPlayer(Building building, Player player) throws InvalidUserActionException {
        var map = player.getMap();

        for (int i = 0; i < 20_000; i++) {
            if (building.getPlayer().equals(player)) {
                break;
            }

            map.stepTime();
        }

        assertEquals(building.getPlayer(), player);
    }

    public static void waitForBuildingToGetOccupied(ComputerPlayer computerPlayer, Building building) throws Exception {
        var map = computerPlayer.getControlledPlayer().getMap();

        for (int i = 0; i < 10_000; i++) {
            if (building.isOccupied()) {
                break;
            }

            computerPlayer.turn();

            map.stepTime();
        }

        assertTrue(building.isOccupied());
    }

    public static <T extends Building> void waitForBuildingToGetConstructedWithComputerPlayer(ComputerPlayer computerPlayer, T building) throws Exception {
        var map = computerPlayer.getControlledPlayer().getMap();

        for (int i = 0; i < 1000; i++) {
            if (building.isReady()) {
                break;
            }

            computerPlayer.turn();

            map.stepTime();
        }

        assertTrue(building.isReady());
    }

    public static double distanceToKnownBorder(Barracks barracks, Player player) {

        // Check how close the barracks is to the enemy's border
        var distance = Double.MAX_VALUE;

        for (var p : player.getBorderPoints()) {
            var tmpDistance = barracks.getPosition().distance(p);

            if (barracks.getPlayer().getDiscoveredLand().contains(p) && tmpDistance < distance) {
                distance = tmpDistance;
            }
        }

        return distance;
    }

    public static void waitForStoneToRunOut(ComputerPlayer computerPlayer, Stone stone) throws Exception {
        var map = computerPlayer.getControlledPlayer().getMap();

        for (int i = 0; i < 20000; i++) {
            computerPlayer.turn();

            if (!map.isStoneAtPoint(stone.getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertFalse(map.isStoneAtPoint(stone.getPosition()));
    }

    public static <T extends Building> void waitForBuildingToGetTornDown(ComputerPlayer computerPlayer, T quarry) throws Exception {
        var map = computerPlayer.getControlledPlayer().getMap();

        for (int i = 0; i < 1000; i++) {
            computerPlayer.turn();

            if (quarry.isBurningDown()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(quarry.isBurningDown());
    }

    public record CoalQuota(
            int mint,
            int armory,
            int ironSmelter
    ) {
        public static CoalQuota from(Player player) {
            return new CoalQuota(
                    player.getCoalQuota(Mint.class),
                    player.getCoalQuota(Armory.class),
                    player.getCoalQuota(IronSmelter.class)
            );
        }
    }

    public record WheatQuota(
            int mill,
            int donkeyFarm,
            int pigFarm,
            int brewery
    ) {
        public static WheatQuota from(Player player) {
            return new WheatQuota(
                    player.getWheatQuota(Mill.class),
                    player.getWheatQuota(DonkeyFarm.class),
                    player.getWheatQuota(PigFarm.class),
                    player.getWheatQuota(Brewery.class)
            );
        }
    }

    public record WaterQuota(
            int bakery,
            int donkeyFarm,
            int pigFarm,
            int brewery
    ) {
        public static WaterQuota from(Player player) {
            return new WaterQuota(
                    player.getWaterQuota(Bakery.class),
                    player.getWaterQuota(DonkeyFarm.class),
                    player.getWaterQuota(PigFarm.class),
                    player.getWaterQuota(Brewery.class)
            );
        }
    }

    public record IronQuota(
            int armory,
            int metalworks
    ) {
        public static IronQuota from(Player player) {
            return new IronQuota(
                    player.getIronBarQuota(Armory.class),
                    player.getIronBarQuota(Metalworks.class)
            );
        }
    }

    public record FoodQuota(
            int ironMine,
            int coalMine,
            int goldMine,
            int graniteMine
    ) {
        public static FoodQuota from(Player player) {
            return new FoodQuota(
                    player.getFoodQuota(IronMine.class),
                    player.getFoodQuota(CoalMine.class),
                    player.getFoodQuota(GoldMine.class),
                    player.getFoodQuota(GraniteMine.class)
            );
        }
    }

    public record PlayerSnapshot(
            int defenseFromSurroundingBuildings,
            int defenseStrength,
            int strengthOfSoldiersPopulatingBuildings,
            int closeToBorder,
            int awayFromBorder,
            int farFromBorder,
            int soldiersAvailableForAttack,
            CoalQuota coalQuota,
            IronQuota ironQuota,
            FoodQuota foodQuota,
            WaterQuota waterQuota,
            WheatQuota wheatQuota
    ) {}

    public static class PlayerMonitor implements PlayerChangeListener {
        private final Map<Player, List<PlayerSnapshot>> eventsByPlayer = new HashMap<>();

        @Override
        public void onPlayerChanged(Player player) {
            if (!eventsByPlayer.containsKey(player)) {
                eventsByPlayer.put(player, new ArrayList<>());
            }

            eventsByPlayer.get(player).add(
                    new PlayerSnapshot(
                            player.getDefenseFromSurroundingBuildings(),
                            player.getDefenseStrength(),
                            player.getStrengthOfSoldiersPopulatingBuildings(),
                            player.getAmountOfSoldiersWhenPopulatingCloseToBorder(),
                            player.getAmountOfSoldiersWhenPopulatingAwayFromBorder(),
                            player.getAmountOfSoldiersWhenPopulatingFarFromBorder(),
                            player.getAmountOfSoldiersAvailableForAttack(),
                            CoalQuota.from(player),
                            IronQuota.from(player),
                            FoodQuota.from(player),
                            WaterQuota.from(player),
                            WheatQuota.from(player)
                    )
            );
        }

        public Map<Player, List<PlayerSnapshot>> getEvents() {
            return eventsByPlayer;
        }

        public List<PlayerSnapshot> getEventsForPlayer(Player player) {
            return eventsByPlayer.getOrDefault(player, new ArrayList<>());
        }
    }
}

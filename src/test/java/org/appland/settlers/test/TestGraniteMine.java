/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

package org.appland.settlers.test;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.DecorationType;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.actors.Courier;
import org.appland.settlers.model.actors.Miner;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.GraniteMine;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Mint;
import org.appland.settlers.model.buildings.Storehouse;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedList;

import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.Size.LARGE;
import static org.appland.settlers.model.Size.SMALL;
import static org.appland.settlers.model.actors.Rank.PRIVATE_RANK;
import static org.appland.settlers.test.Utils.constructHouse;
import static org.junit.Assert.*;

/**
 *
 * @author johan
 */
public class TestGraniteMine {

    @Test
    public void testGraniteMineCanHoldTwoFishTwoBreadsTwoMeats() throws InvalidUserActionException {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place mountain
        var point1 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter0.getFlag());

        // Make sure the headquarters has enough resources
        Utils.adjustInventoryTo(headquarter0, PLANK, 20);
        Utils.adjustInventoryTo(headquarter0, STONE, 20);
        Utils.adjustInventoryTo(headquarter0, FISH, 20);
        Utils.adjustInventoryTo(headquarter0, MEAT, 20);
        Utils.adjustInventoryTo(headquarter0, BREAD, 20);

        // Wait for the granite mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(graniteMine);

        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Stop production
        graniteMine.stopProduction();

        // Wait for the granite mine to get six iron bars and six planks
        Utils.waitForBuildingToGetAmountOfMaterial(graniteMine, FISH, 2);
        Utils.waitForBuildingToGetAmountOfMaterial(graniteMine, MEAT, 2);
        Utils.waitForBuildingToGetAmountOfMaterial(graniteMine, BREAD, 2);

        // Verify that the granite mine doesn't need any more resources and doesn't get any more deliveries
        assertFalse(graniteMine.needsMaterial(FISH));
        assertFalse(graniteMine.needsMaterial(MEAT));
        assertFalse(graniteMine.needsMaterial(BREAD));

        for (int i = 0; i < 2000; i++) {
            assertFalse(graniteMine.needsMaterial(FISH));
            assertFalse(graniteMine.needsMaterial(MEAT));
            assertFalse(graniteMine.needsMaterial(BREAD));
            assertEquals(graniteMine.getAmount(FISH), 2);
            assertEquals(graniteMine.getAmount(MEAT), 2);
            assertEquals(graniteMine.getAmount(BREAD), 2);

            map.stepTime();
        }
    }

    @Test
    public void testGraniteMineOnlyNeedsFourPlanksForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Put a small mountain on the map
        var point22 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point22, map);

        // Place headquarter
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point22);

        // Deliver four planks
        var cargo = new Cargo(PLANK, map);

        graniteMine0.putCargo(cargo);
        graniteMine0.putCargo(cargo);
        graniteMine0.putCargo(cargo);
        graniteMine0.putCargo(cargo);

        // Assign builder
        Utils.assignBuilder(graniteMine0);

        // Verify that this is enough to construct the granite mine
        for (int i = 0; i < 100; i++) {
            assertTrue(graniteMine0.isUnderConstruction());

            map.stepTime();
        }

        assertTrue(graniteMine0.isReady());
    }

    @Test
    public void testGraniteMineCannotBeConstructedWithThreePlanks() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Put a small mountain on the map
        var point22 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point22, map);

        // Place headquarter
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point22);

        // Deliver three planks
        var cargo = new Cargo(PLANK, map);

        graniteMine0.putCargo(cargo);
        graniteMine0.putCargo(cargo);
        graniteMine0.putCargo(cargo);

        // Assign builder
        Utils.assignBuilder(graniteMine0);

        // Verify that this is not enough to construct the granite mine
        for (int i = 0; i < 500; i++) {
            assertTrue(graniteMine0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(graniteMine0.isReady());
    }

    @Test
    public void testConstructGraniteMine() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(12, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(7, 7);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        assertTrue(mine.isPlanned());

        constructHouse(mine);

        assertTrue(mine.isReady());
    }

    @Test
    public void testGraniteMineIsNotMilitary() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);

        // Create game map
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(12, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(7, 7);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Verify that the mine is not a military building
        assertFalse(mine.isMilitaryBuilding());

        constructHouse(mine);

        assertFalse(mine.isMilitaryBuilding());
    }

    @Test
    public void testGraniteMineUnderConstructionNotNeedsMiner() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);

        // Create game map
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(12, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(7, 7);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Verify that the unfinished mine does not need a worker
        assertFalse(mine.needsWorker());
    }

    @Test
    public void testFinishedGraniteMineNeedsMiner() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);

        // Create game map
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(12, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(7, 7);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        constructHouse(mine);

        // Verify that the finished mine needs a worker
        assertTrue(mine.needsWorker());
    }

    @Test
    public void testMinerIsAssignedToFinishedGraniteMine() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place a headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point1);

        // Place a road between the headquarter and the granite mine
        var road0 = map.placeAutoSelectedRoad(player0, headquarter.getFlag(), mine.getFlag());

        // Construct the mine
        constructHouse(mine);

        assertTrue(mine.isReady());

        // Run game logic twice, once to place courier and once to place miner
        Utils.fastForward(2, map);

        assertTrue(map.getWorkers().size() >= 3);

        Utils.verifyListContainsWorkerOfType(map.getWorkers(), Miner.class);

        // Keep running the game loop and make sure no more workers are allocated
        Utils.fastForward(200, map);

        assertTrue(map.getWorkers().size() >= 3);
    }

    @Test
    public void testCanPlaceMineOnPointSurroundedByMountain() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place a headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point1);

        assertEquals(map.getBuildings().size(), 2);
    }

    @Test
    public void testArrivedMinerRests() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Construct the granite mine
        constructHouse(mine);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Run the game logic 99 times and make sure the miner stays in the house
        for (int i = 0; i < 99; i++) {
            assertTrue(miner.isInsideBuilding());
            assertNull(miner.getCargo());
            assertFalse(miner.isMining());
            map.stepTime();
        }

        assertNull(miner.getCargo());
        assertFalse(miner.isMining());
        assertTrue(miner.isInsideBuilding());
    }

    @Test
    public void testMinerMinesGranite() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);
        mine.putCargo(food);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Verify that the miner mines for granite
        var amountGranite = map.getAmountOfMineralAtPoint(STONE, point0);

        for (int i = 0; i < 50; i++) {
            assertTrue(miner.isMining());
            map.stepTime();
        }

        // Verify that the miner finishes mining on time and has granite
        assertFalse(miner.isMining());
        assertFalse(miner.isInsideBuilding());
        assertNotNull(miner.getCargo());
        assertEquals(miner.getCargo().getMaterial(), STONE);
        assertTrue(map.getAmountOfMineralAtPoint(STONE, point0) < amountGranite);
    }

    @Test
    public void testGraniteMineGoesToFlagWithCargoAndBack() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        var headquarter = map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Place a road from headquarter to mine
        map.placeAutoSelectedRoad(player0, headquarter.getFlag(), mine.getFlag());

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);
        mine.putCargo(food);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Wait for the miner to mine granite
        Utils.fastForward(50, map);

        // Verify that the miner leaves the granite at the flag
        assertFalse(miner.isMining());
        assertFalse(miner.isInsideBuilding());
        assertNotNull(miner.getCargo());
        assertEquals(miner.getTarget(), mine.getFlag().getPosition());
        assertTrue(mine.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(miner, mine.getFlag().getPosition());

        assertNull(miner.getCargo());
        assertFalse(mine.getFlag().getStackedCargo().isEmpty());
        assertEquals(miner.getTarget(), mine.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, mine.getPosition());

        assertTrue(miner.isInsideBuilding());
    }

    @Test
    public void testStoneCargoIsDeliveredToMintWhichIsCloserThanHeadquarters() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Remove all stone from the headquarters
        Utils.adjustInventoryTo(headquarter, STONE, 0);

        // Place mint
        var point4 = new Point(10, 4);
        var mint = map.placeBuilding(new Mint(player0), point4);

        // Connect the mint to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, mint.getFlag(), headquarter.getFlag());

        // Place mountain
        var point1 = new Point(14, 4);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place the granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the mint
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), mint.getFlag());

        // Wait for the granite mine to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(graniteMine);

        Utils.waitForNonMilitaryBuildingsToGetPopulated(graniteMine);

        // Wait for the courier on the road between the mint and the granite mine hut to have a stone cargo
        Utils.waitForFlagToGetStackedCargo(graniteMine.getFlag(), 1);

        assertEquals(graniteMine.getFlag().getStackedCargo().getFirst().getMaterial(), STONE);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the granite to the mint (and not the headquarters)
        assertEquals(graniteMine.getAmount(STONE), 0);
        assertTrue(mint.needsMaterial(STONE));

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), mint.getPosition());

        assertEquals(mint.getAmount(STONE), 1);
    }

    @Test
    public void testStoneIsNotDeliveredToStorehouseUnderConstruction() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory
        Utils.clearInventory(headquarter, STONE, MEAT, BREAD, FISH, PLANK);

        // Place storehouse
        var point4 = new Point(10, 4);
        var storehouse = map.placeBuilding(new Storehouse(player0), point4);

        // Connect the storehouse to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter.getFlag());

        // Add stones to the storehouse doesn't need any more stones
        Utils.deliverMaxCargos(storehouse, STONE);

        // Place mountain
        var point1 = new Point(14, 4);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place the granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the storehouse
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), storehouse.getFlag());

        // Deliver the needed material to construct the granite mine
        Utils.deliverCargos(graniteMine, PLANK, 4);

        // Wait for the granite mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(graniteMine);

        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Wait for the courier on the road between the storehouse and the granite mine to have a plank cargo
        Utils.deliverCargo(graniteMine, BREAD);

        Utils.waitForFlagToGetStackedCargo(graniteMine.getFlag(), 1);

        assertEquals(graniteMine.getFlag().getStackedCargo().getFirst().getMaterial(), STONE);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the storehouse's flag so that it can continue to the headquarters
        assertEquals(headquarter.getAmount(STONE), 0);
        assertEquals(graniteMine.getAmount(STONE), 0);
        assertFalse(storehouse.needsMaterial(STONE));
        assertTrue(storehouse.isUnderConstruction());

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), storehouse.getFlag().getPosition());

        assertEquals(storehouse.getFlag().getStackedCargo().size(), 1);
        assertTrue(storehouse.getFlag().getStackedCargo().getFirst().getMaterial().equals(STONE));
        assertNull(road0.getCourier().getCargo());
    }

    @Test
    public void testStoneIsNotDeliveredTwiceToBuildingThatOnlyNeedsOne() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory
        Utils.clearInventory(headquarter, PLANK, STONE, BREAD, FISH, MEAT);

        // Place storehouse
        var point4 = new Point(10, 4);
        var storehouse = map.placeBuilding(new Storehouse(player0), point4);

        // Deliver stones to the storehouse so it only needs one more stone
        Utils.deliverCargos(storehouse, STONE, 2);

        // Connect the storehouse to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter.getFlag());

        // Place mountain
        var point1 = new Point(14, 4);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place the granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the storehouse
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), storehouse.getFlag());

        // Deliver the needed material to construct the granite mine
        Utils.deliverCargos(graniteMine, PLANK, 4);

        // Wait for the granite mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(graniteMine);

        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Wait for the flag on the road between the storehouse and the granite mine to have a stone cargo
        Utils.deliverCargo(graniteMine, BREAD);

        Utils.waitForFlagToGetStackedCargo(graniteMine.getFlag(), 1);

        assertEquals(graniteMine.getFlag().getStackedCargo().getFirst().getMaterial(), STONE);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that no stone is delivered from the headquarters
        Utils.adjustInventoryTo(headquarter, STONE, 1);

        assertEquals(storehouse.getCanHoldAmount(STONE) - storehouse.getAmount(STONE), 1);
        assertFalse(storehouse.needsMaterial(STONE));

        for (int i = 0; i < 200; i++) {
            assertNull(headquarter.getWorker().getCargo());

            map.stepTime();
        }

        assertEquals(headquarter.getAmount(STONE), 1);
    }

    @Test
    public void testCanNotPlaceMineOnGrass() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 12, 13);

        // Place headquarter
        var point0 = new Point(7, 7);
        map.placeBuilding(new Headquarter(player0), point0);

        var point1 = new Point(2, 2);
        try {
            map.placeBuilding(new GraniteMine(player0), point1);
            fail();
        } catch (Exception e) {}

        assertEquals(map.getBuildings().size(), 1);
    }

    @Test
    public void testGraniteMineRunsOutOfGranite() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, SMALL, map);

        // Remove all granite but one
        for (int i = 0; i < 1000; i++) {
            if (map.getAmountOfMineralAtPoint(STONE, point0) > 1) {
                map.mineMineralAtPoint(STONE, point0);
            }
        }

        // Place a headquarter
        var point1 = new Point(15, 15);
        var headquarter = map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Place a road from headquarter to mine
        map.placeAutoSelectedRoad(player0, headquarter.getFlag(), mine.getFlag());

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food to the miner
        Utils.deliverCargo(mine, BREAD);
        Utils.deliverCargo(mine, FISH);
        Utils.deliverCargo(mine, MEAT);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Wait for the miner to mine granite
        assertFalse(mine.isOutOfNaturalResources());

        Utils.fastForward(50, map);

        // Wait for the miner to leave the granite at the flag
        assertEquals(miner.getTarget(), mine.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, mine.getFlag().getPosition());

        assertNull(miner.getCargo());

        Utils.fastForwardUntilWorkerReachesPoint(miner, mine.getPosition());

        assertTrue(miner.isInsideBuilding());

        // Verify that the granite is gone and that the miner gets no granite
        assertEquals(map.getAmountOfMineralAtPoint(STONE, point0), 0);

        for (int i = 0; i < 200; i++) {
            assertTrue(miner.isInsideBuilding());
            assertNull(miner.getCargo());

            map.stepTime();
        }

        // Verify that the granite mine can run out of resources
        assertTrue(mine.isOutOfNaturalResources());
    }

    @Test
    public void testGraniteMineWithoutGraniteProducesNothing() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        var headquarter = map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Place a road from headquarter to mine
        map.placeAutoSelectedRoad(player0, headquarter.getFlag(), mine.getFlag());

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);
        mine.putCargo(food);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Verify that there is no granite and that the miner gets no granite
        assertEquals(map.getAmountOfMineralAtPoint(STONE, point0), 0);

        for (int i = 0; i < 200; i++) {
            assertTrue(miner.isInsideBuilding());
            assertNull(miner.getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testGraniteMineWithoutFoodProducesNothing() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        var headquarter = map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Construct the granite mine
        constructHouse(mine);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Verify that the miner gets no granite

        for (int i = 0; i < 200; i++) {
            assertTrue(miner.isInsideBuilding());
            assertNull(miner.getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testMiningConsumesFood() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);
        mine.putCargo(food);

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Wait for the miner to rest
        Utils.fastForward(100, map);

        // Verify that the miner mines for granite
        assertEquals(mine.getAmount(BREAD), 1);

        Utils.fastForward(50, map);

        // Verify that the miner consumed the bread
        assertEquals(mine.getAmount(BREAD), 0);
    }

    @Test
    public void testGraniteMineCanConsumeAllTypesOfFood() throws Exception {

        // Start new game with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place a headquarter
        var point1 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point1);

        // Place a granite mine
        var mine = map.placeBuilding(new GraniteMine(player0), point0);

        // Construct the granite mine
        constructHouse(mine);

        // Deliver food of all types to the miner
        assertTrue(mine.needsMaterial(FISH));
        assertTrue(mine.needsMaterial(MEAT));
        assertTrue(mine.needsMaterial(BREAD));

        mine.putCargo(new Cargo(FISH, map));
        mine.putCargo(new Cargo(MEAT, map));
        mine.putCargo(new Cargo(BREAD, map));

        // Manually place miner
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, mine);

        assertTrue(miner.isInsideBuilding());

        // Mine three times and verify that the miner consumed all food
        for (int i = 0; i < 3; i++) {

            // Wait for the miner to produce ore
            Utils.fastForwardUntilWorkerCarriesCargo(miner, STONE);

            // Wait for the miner to leave the ore at the flag
            assertEquals(miner.getTarget(), mine.getFlag().getPosition());

            Utils.fastForwardUntilWorkerReachesPoint(miner, mine.getFlag().getPosition());

            assertNull(miner.getCargo());
        }

        assertEquals(mine.getAmount(BREAD), 0);
        assertEquals(mine.getAmount(FISH), 0);
        assertEquals(mine.getAmount(MEAT), 0);
    }
    @Test
    public void testGraniteMineWithoutConnectedStorageKeepsProducing() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point0);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Deliver material to the granite mine
        var fishCargo = new Cargo(FISH, map);

        graniteMine0.putCargo(fishCargo);
        graniteMine0.putCargo(fishCargo);

        // Let the miner rest
        Utils.fastForward(100, map);

        // Wait for the miner to produce a new stone cargo
        Utils.fastForward(50, map);

        var miner = graniteMine0.getWorker();

        assertNotNull(miner.getCargo());

        // Verify that the miner puts the stone cargo at the flag
        assertEquals(miner.getTarget(), graniteMine0.getFlag().getPosition());
        assertTrue(graniteMine0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        assertNull(miner.getCargo());
        assertFalse(graniteMine0.getFlag().getStackedCargo().isEmpty());

        // Wait for the worker to go back to the granite mine
        assertEquals(miner.getTarget(), graniteMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getPosition());

        // Wait for the worker to rest and produce another cargo
        Utils.fastForward(150, map);

        assertNotNull(miner.getCargo());

        // Verify that the second cargo is put at the flag
        assertEquals(miner.getTarget(), graniteMine0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        assertNull(miner.getCargo());
        assertEquals(graniteMine0.getFlag().getStackedCargo().size(), 2);
    }

    @Test
    public void testCargoProducedWithoutConnectedStorageAreDeliveredWhenStorageIsAvailable() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point0);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Deliver material to the granite mine
        var fishCargo = new Cargo(FISH, map);

        graniteMine0.putCargo(fishCargo);
        graniteMine0.putCargo(fishCargo);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Let the miner rest
        Utils.fastForward(100, map);

        // Wait for the miner to produce a new stone cargo
        Utils.fastForward(50, map);

        var miner = graniteMine0.getWorker();

        assertNotNull(miner.getCargo());

        // Verify that the miner puts the stone cargo at the flag
        assertEquals(miner.getTarget(), graniteMine0.getFlag().getPosition());
        assertTrue(graniteMine0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        assertNull(miner.getCargo());
        assertFalse(graniteMine0.getFlag().getStackedCargo().isEmpty());

        // Wait to let the cargo remain at the flag without any connection to the storage
        var cargo = graniteMine0.getFlag().getStackedCargo().getFirst();

        Utils.fastForward(50, map);

        assertEquals(cargo.getPosition(), graniteMine0.getFlag().getPosition());

        // Remove the resources the iron mine needs from the headquarter
        Utils.adjustInventoryTo(headquarter0, MEAT, 0);
        Utils.adjustInventoryTo(headquarter0, BREAD, 0);
        Utils.adjustInventoryTo(headquarter0, FISH, 0);

        // Connect the granite mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), graniteMine0.getFlag());

        // Assign a courier to the road
        var courier = new Courier(player0, map);
        map.placeWorker(courier, headquarter0.getFlag());
        courier.assignToRoad(road0);

        // Wait for the courier to reach the idle point of the road
        assertNotEquals(courier.getTarget(), headquarter0.getFlag().getPosition());
        assertNotEquals(courier.getTarget(), graniteMine0.getFlag().getPosition());
        assertTrue(road0.getWayPoints().contains(courier.getTarget()));

        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier walks to pick up the cargo
        map.stepTime();

        assertEquals(courier.getTarget(), graniteMine0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier has picked up the cargo
        assertNotNull(courier.getCargo());
        assertEquals(courier.getCargo(), cargo);

        // Verify that the courier delivers the cargo to the headquarter
        assertEquals(courier.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(STONE);

        Utils.fastForwardUntilWorkerReachesPoint(courier, headquarter0.getPosition());

        // Verify that the courier has delivered the cargo to the headquarter
        assertNull(courier.getCargo());
        assertEquals(headquarter0.getAmount(STONE), amount + 1);
    }

    @Test
    public void testMinerGoesBackToStorageWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point0);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(MINER);

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(MINER), amount + 1);
    }

    @Test
    public void testMinerGoesBackOnToStorageOnRoadsIfPossibleWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point0 = new Point(10, 8);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point0);

        // Connect the granite mine with the headquarter
        map.placeAutoSelectedRoad(player0, graniteMine0.getFlag(), headquarter0.getFlag());

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        // Verify that the worker plans to use the roads
        var firstStep = true;
        for (var point : miner.getPlannedPath()) {
            if (firstStep) {
                firstStep = false;
                continue;
            }

            assertTrue(map.isRoadAtPoint(point));
        }
    }

    @Test
    public void testProductionInGraniteMineCanBeStopped() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point1 = new Point(10, 6);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine and the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine0.getFlag(), headquarter.getFlag());

        // Finish the granite mine
        constructHouse(graniteMine0);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);
        graniteMine0.putCargo(food);

        // Assign a worker to the granite mine
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, graniteMine0);

        assertTrue(miner.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the miner to produce cargo
        Utils.fastForwardUntilWorkerProducesCargo(miner);

        assertEquals(miner.getCargo().getMaterial(), STONE);

        // Wait for the worker to deliver the cargo
        assertEquals(miner.getTarget(), graniteMine0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        // Stop production and verify that no stone is produced
        graniteMine0.stopProduction();

        assertFalse(graniteMine0.isProductionEnabled());

        for (int i = 0; i < 300; i++) {
            assertNull(miner.getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testProductionInGraniteMineCanBeResumed() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Put a small mountain on the map
        var point1 = new Point(10, 6);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine and the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine0.getFlag(), headquarter.getFlag());

        // Finish the granite mine
        constructHouse(graniteMine0);

        // Deliver food to the miner
        var food = new Cargo(BREAD, map);

        graniteMine0.putCargo(food);
        graniteMine0.putCargo(food);

        // Assign a worker to the granite mine
        var miner = new Miner(player0, map);

        Utils.occupyBuilding(miner, graniteMine0);

        assertTrue(miner.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the miner to produce stone
        Utils.fastForwardUntilWorkerProducesCargo(miner);

        assertEquals(miner.getCargo().getMaterial(), STONE);

        // Wait for the worker to deliver the cargo
        assertEquals(miner.getTarget(), graniteMine0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        // Stop production
        graniteMine0.stopProduction();

        for (int i = 0; i < 300; i++) {
            assertNull(miner.getCargo());

            map.stepTime();
        }

        // Resume production and verify that the granite mine produces stone again
        graniteMine0.resumeProduction();

        assertTrue(graniteMine0.isProductionEnabled());

        Utils.fastForwardUntilWorkerProducesCargo(miner);

        assertNotNull(miner.getCargo());
    }

    @Test
    public void testAssignedMinerHasCorrectlySetPlayer() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);

        // Create game map
        var map = new GameMap(players, 50, 51);

        // Put a small mountain on the map
        var point0 = new Point(10, 10);
        Utils.surroundPointWithMinableMountain(point0, map);
        Utils.putGraniteAtSurroundingTiles(point0, LARGE, map);

        // Place headquarter
        var point1 = new Point(15, 15);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point1);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point0);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Connect the granite mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), graniteMine0.getFlag());

        // Wait for miner to get assigned and leave the headquarter
        var workers = Utils.waitForWorkersOutsideBuilding(Miner.class, 1, player0);

        assertNotNull(workers);
        assertEquals(workers.size(), 1);

        // Verify that the player is set correctly in the worker
        var worker = workers.getFirst();

        assertEquals(worker.getPlayer(), player0);
    }

    @Test
    public void testWorkerGoesBackToOwnStorageEvenWithoutRoadsAndEnemiesStorageIsCloser() throws Exception {

        // Create player list with two players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var player1 = new Player("Player 1", PlayerColor.GREEN, Nation.ROMANS, PlayerType.HUMAN);
        var player2 = new Player("Player 2", PlayerColor.RED, Nation.ROMANS, PlayerType.HUMAN);

        var players = new LinkedList<Player>();
        players.add(player0);
        players.add(player1);
        players.add(player2);

        // Create game map choosing two players
        var map = new GameMap(players, 100, 101);

        // Put a small mountain on the map
        var point4 = new Point(28, 12);
        Utils.surroundPointWithMinableMountain(point4, map);
        Utils.putGraniteAtSurroundingTiles(point4, LARGE, map);

        // Place player 2's headquarter
        var point10 = new Point(70, 70);
        var headquarter2 = map.placeBuilding(new Headquarter(player2), point10);

        // Place player 0's headquarter
        var point0 = new Point(9, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place player 1's headquarter
        var point3 = new Point(45, 5);
        var headquarter1 = map.placeBuilding(new Headquarter(player1), point3);

        // Place fortress for player 0
        var point2 = new Point(21, 5);
        var fortress0 = map.placeBuilding(new Fortress(player0), point2);

        // Finish construction of the fortress
        constructHouse(fortress0);

        // Occupy the fortress
        Utils.occupyMilitaryBuilding(PRIVATE_RANK, fortress0);

        // Place granite mine close to the new border
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point4);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        var worker = Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Verify that the worker goes back to its own storage when the fortress is torn down
        fortress0.tearDown();

        assertEquals(worker.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testMinerReturnsEarlyIfNextPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Put a small mountain on the map
        var point2 = new Point(13, 5);
        Utils.surroundPointWithMinableMountain(point2, map);
        Utils.putGraniteAtSurroundingTiles(point2, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point2);

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, graniteMine0.getFlag());

        // Wait for the miner to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Miner.class, 1, player0);

        var miner = (Miner) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Miner) {
                miner = (Miner) worker;
            }
        }

        assertNotNull(miner);
        assertEquals(miner.getTarget(), graniteMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the miner has started walking
        assertFalse(miner.isExactlyAtPoint());

        // Remove the next road
        map.removeRoad(road1);

        // Verify that the miner continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(miner, flag0.getPosition());

        assertEquals(miner.getPosition(), flag0.getPosition());

        // Verify that the miner returns to the headquarter when it reaches the flag
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getPosition());
    }

    @Test
    public void testMinerContinuesIfCurrentPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Put a small mountain on the map
        var point2 = new Point(13, 5);
        Utils.surroundPointWithMinableMountain(point2, map);
        Utils.putGraniteAtSurroundingTiles(point2, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point2);

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, graniteMine0.getFlag());

        // Wait for the miner to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Miner.class, 1, player0);

        var miner = (Miner) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Miner) {
                miner = (Miner) worker;
            }
        }

        assertNotNull(miner);
        assertEquals(miner.getTarget(), graniteMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the miner has started walking
        assertFalse(miner.isExactlyAtPoint());

        // Remove the current road
        map.removeRoad(road0);

        // Verify that the miner continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(miner, flag0.getPosition());

        assertEquals(miner.getPosition(), flag0.getPosition());

        // Verify that the miner continues to the final flag
        assertEquals(miner.getTarget(), graniteMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        // Verify that the miner goes out to miner instead of going directly back
        assertNotEquals(miner.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testMinerReturnsToStorageIfGraniteMineIsDestroyed() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Put a small mountain on the map
        var point2 = new Point(13, 5);
        Utils.surroundPointWithMinableMountain(point2, map);
        Utils.putGraniteAtSurroundingTiles(point2, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point2);

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, graniteMine0.getFlag());

        // Wait for the miner to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Miner.class, 1, player0);

        var miner = (Miner) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Miner) {
                miner = (Miner) worker;
            }
        }

        assertNotNull(miner);
        assertEquals(miner.getTarget(), graniteMine0.getPosition());

        // Wait for the miner to reach the first flag
        Utils.fastForwardUntilWorkerReachesPoint(miner, flag0.getPosition());

        map.stepTime();

        // See that the miner has started walking
        assertFalse(miner.isExactlyAtPoint());

        // Tear down the granite mine
        graniteMine0.tearDown();

        // Verify that the miner continues walking to the next flag
        Utils.fastForwardUntilWorkerReachesPoint(miner, graniteMine0.getFlag().getPosition());

        assertEquals(miner.getPosition(), graniteMine0.getFlag().getPosition());

        // Verify that the miner goes back to storage
        assertEquals(miner.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testMinerGoesOffroadBackToClosestStorageWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point1 = new Point(17, 17);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Place a second storage closer to the granite mine
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), storehouse0.getPosition());

        var amount = storehouse0.getAmount(MINER);

        Utils.fastForwardUntilWorkerReachesPoint(miner, storehouse0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(storehouse0.getAmount(MINER), amount + 1);
    }

    @Test
    public void testMinerReturnsOffroadAndAvoidsBurningStorageWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point1 = new Point(17, 17);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Place a second storage closer to the granite mine
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(MINER);

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(MINER), amount + 1);
    }

    @Test
    public void testMinerReturnsOffroadAndAvoidsDestroyedStorageWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point1 = new Point(17, 17);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Place a second storage closer to the granite mine
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Wait for the storage to burn down
        Utils.waitForBuildingToBurnDown(storehouse0);

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(MINER);

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(MINER), amount + 1);
    }

    @Test
    public void testMinerReturnsOffroadAndAvoidsUnfinishedStorageWhenGraniteMineIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point1 = new Point(17, 17);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Occupy the granite mine
        Utils.occupyBuilding(new Miner(player0, map), graniteMine0);

        // Place a second storage closer to the granite mine
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Destroy the granite mine
        var miner = graniteMine0.getWorker();

        assertTrue(miner.isInsideBuilding());
        assertEquals(miner.getPosition(), graniteMine0.getPosition());

        graniteMine0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(miner.isInsideBuilding());
        assertEquals(miner.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(MINER);

        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(MINER), amount + 1);
    }

    @Test
    public void testWorkerDoesNotEnterBurningBuilding() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Put a small mountain on the map
        var point1 = new Point(17, 17);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Place road to connect the headquarter and the granite mine
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), graniteMine0.getFlag());

        // Finish construction of the granite mine
        constructHouse(graniteMine0);

        // Wait for a worker to start walking to the building
        var worker = Utils.waitForWorkersOutsideBuilding(Miner.class, 1, player0).getFirst();

        // Wait for the worker to get to the building's flag
        Utils.fastForwardUntilWorkerReachesPoint(worker, graniteMine0.getFlag().getPosition());

        // Tear down the building
        graniteMine0.tearDown();

        // Verify that the worker goes to the building and then returns to the headquarter instead of entering
        assertEquals(worker.getTarget(), graniteMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, graniteMine0.getPosition());

        assertEquals(worker.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getPosition());
    }

    @Test
    public void testGraniteMineWithoutResourcesHasZeroProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine);

        // Populate the granite mine
        var miner0 = Utils.occupyBuilding(new Miner(player0, map), graniteMine);

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), graniteMine);
        assertEquals(graniteMine.getWorker(), miner0);

        // Verify that the productivity is 0% when the granite mine doesn't produce anything
        for (int i = 0; i < 500; i++) {
            assertTrue(graniteMine.getFlag().getStackedCargo().isEmpty());
            assertNull(miner0.getCargo());
            assertEquals(graniteMine.getProductivity(), 0);
            map.stepTime();
        }
    }

    @Test
    public void testGraniteMineWithAbundantResourcesHasFullProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine);

        // Populate the granite mine
        var miner0 = Utils.occupyBuilding(new Miner(player0, map), graniteMine);

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), graniteMine);
        assertEquals(graniteMine.getWorker(), miner0);

        // Connect the granite mine with the headquarter
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), graniteMine.getFlag());

        // Make the granite mine create some granite with full resources available
        for (int i = 0; i < 1000; i++) {

            map.stepTime();

            if (graniteMine.needsMaterial(FISH)) {
                graniteMine.putCargo(new Cargo(FISH, map));
            }
        }

        // Verify that the productivity is 100% and stays there
        assertEquals(graniteMine.getProductivity(), 100);

        for (int i = 0; i < 1000; i++) {

            map.stepTime();

            if (graniteMine.needsMaterial(FISH)) {
                graniteMine.putCargo(new Cargo(FISH, map));
            }

            assertEquals(graniteMine.getProductivity(), 100);
        }
    }

    @Test
    public void testGraniteMineLosesProductivityWhenResourcesRunOut() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine);

        // Populate the granite mine
        var miner0 = Utils.occupyBuilding(new Miner(player0, map), graniteMine);

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), graniteMine);
        assertEquals(graniteMine.getWorker(), miner0);

        // Connect the granite mine with the headquarter
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), graniteMine.getFlag());

        // Make the granite mine create some granite with full resources available
        for (int i = 0; i < 1000; i++) {

            map.stepTime();

            if (graniteMine.needsMaterial(FISH) && graniteMine.getAmount(FISH) < 2) {
                graniteMine.putCargo(new Cargo(FISH, map));
            }
        }

        // Verify that the productivity goes down when resources run out
        assertEquals(graniteMine.getProductivity(), 100);

        for (int i = 0; i < 5000; i++) {
            map.stepTime();
        }

        assertEquals(graniteMine.getProductivity(), 0);
    }

    @Test
    public void testUnoccupiedGraniteMineHasNoProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the granite mine
        constructHouse(graniteMine);

        // Verify that the unoccupied granite mine is unproductive
        for (int i = 0; i < 1000; i++) {
            assertEquals(graniteMine.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testGraniteMineCanProduce() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Finish construction of the stone mine
        constructHouse(graniteMine);

        // Populate the granite mine
        var miner = Utils.occupyBuilding(new Miner(player0, map), graniteMine);

        // Verify that the granite mine can produce
        assertTrue(graniteMine.canProduce());
    }

    @Test
    public void testGraniteMineReportsCorrectOutput() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain
        var point1 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Construct the granite mine
        constructHouse(graniteMine0);

        // Verify that the reported output is correct
        assertEquals(graniteMine0.getProducedMaterial().length, 1);
        assertEquals(graniteMine0.getProducedMaterial()[0], STONE);
    }

    @Test
    public void testGraniteMineReportsCorrectMaterialsNeededForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain
        var point1 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Verify that the reported needed construction material is correct
        assertEquals(graniteMine0.getTypesOfMaterialNeeded().size(), 1);
        assertTrue(graniteMine0.getTypesOfMaterialNeeded().contains(PLANK));
        assertEquals(graniteMine0.getCanHoldAmount(PLANK), 4);

        for (var material : Material.values()) {
            if (material == PLANK) {
                continue;
            }

            assertEquals(graniteMine0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testGraniteMineReportsCorrectMaterialsNeededForProduction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain
        var point1 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Construct the granite mine
        constructHouse(graniteMine0);

        // Verify that the reported needed construction material is correct
        assertEquals(graniteMine0.getTypesOfMaterialNeeded().size(), 3);
        assertTrue(graniteMine0.getTypesOfMaterialNeeded().contains(BREAD));
        assertTrue(graniteMine0.getTypesOfMaterialNeeded().contains(MEAT));
        assertTrue(graniteMine0.getTypesOfMaterialNeeded().contains(FISH));
        assertEquals(graniteMine0.getCanHoldAmount(BREAD), 2);
        assertEquals(graniteMine0.getCanHoldAmount(MEAT), 2);
        assertEquals(graniteMine0.getCanHoldAmount(FISH), 2);

        for (var material : Material.values()) {
            if (material == BREAD || material == MEAT || material == FISH) {
                continue;
            }

            assertEquals(graniteMine0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testGraniteMineWaitsWhenFlagIsFull() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain
        var point1 = new Point(16, 6);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter.getFlag());

        // Wait for the granite mine to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(graniteMine);
        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Give material to the granite mine
        Utils.deliverCargo(graniteMine, BREAD);
        Utils.deliverCargo(graniteMine, BREAD);
        Utils.deliverCargo(graniteMine, FISH);
        Utils.deliverCargo(graniteMine, FISH);

        // Fill the flag with flour cargos
        Utils.placeCargos(FLOUR, 8, graniteMine.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // Verify that the granite mine waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);
            assertNull(graniteMine.getWorker().getCargo());

            map.stepTime();
        }

        // Reconnect the granite mine with the headquarter
        var road1 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(graniteMine.getWorker().getCargo());
            assertNull(courier.getCargo());
            assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(graniteMine.getFlag().getStackedCargo().size(), 7);

        // Verify that the worker produces a cargo of flour and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(graniteMine.getWorker(), STONE);
    }

    @Test
    public void testGraniteMineDeliversThenWaitsWhenFlagIsFullAgain() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place a small mountain
        var point1 = new Point(16, 6);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter.getFlag());

        // Wait for the granite mine to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(graniteMine);
        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Give material to the granite mine
        Utils.deliverCargo(graniteMine, BREAD);
        Utils.deliverCargo(graniteMine, BREAD);
        Utils.deliverCargo(graniteMine, FISH);
        Utils.deliverCargo(graniteMine, FISH);

        // Fill the flag with cargos
        Utils.placeCargos(FLOUR, 8, graniteMine.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // The granite mine waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);
            assertNull(graniteMine.getWorker().getCargo());

            map.stepTime();
        }

        // Reconnect the granite mine with the headquarter
        var road1 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(graniteMine.getWorker().getCargo());
            assertNull(courier.getCargo());
            assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(graniteMine.getFlag().getStackedCargo().size(), 7);

        // Remove the road
        map.removeRoad(road1);

        // The worker produces a cargo and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(graniteMine.getWorker(), STONE);

        // Wait for the worker to put the cargo on the flag
        assertEquals(graniteMine.getWorker().getTarget(), graniteMine.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(graniteMine.getWorker(), graniteMine.getFlag().getPosition());

        assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);

        // Verify that the granite mine doesn't produce anything because the flag is full
        for (int i = 0; i < 400; i++) {
            assertEquals(graniteMine.getFlag().getStackedCargo().size(), 8);
            assertNull(graniteMine.getWorker().getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testWhenStoneDeliveryAreBlockedGraniteMineFillsUpFlagAndThenStops() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place Stone mine
        var stoneMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Place road to connect the stone mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, stoneMine0.getFlag(), headquarter0.getFlag());

        // Wait for the stone mine to get constructed and occupied
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        Utils.waitForBuildingToBeConstructed(stoneMine0);

        var miner0 = Utils.waitForNonMilitaryBuildingToGetPopulated(stoneMine0);

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), stoneMine0);
        assertEquals(stoneMine0.getWorker(), miner0);

        // Add a lot of material to the headquarter for the stone mine to consume
        Utils.adjustInventoryTo(headquarter0, MEAT, 40);
        Utils.adjustInventoryTo(headquarter0, BREAD, 40);

        // Block storage of stone
        headquarter0.blockDeliveryOfMaterial(STONE);

        // Verify that the stone mine puts eight stones on the flag and then stops
        Utils.waitForFlagToGetStackedCargo(stoneMine0.getFlag(), 8);

        Utils.fastForwardUntilWorkerReachesPoint(miner0, stoneMine0.getPosition());

        for (int i = 0; i < 300; i++) {
            map.stepTime();

            assertEquals(stoneMine0.getFlag().getStackedCargo().size(), 8);
            assertTrue(miner0.isInsideBuilding());

            if (road0.getCourier().getCargo() != null) {
                assertNotEquals(road0.getCourier().getCargo().getMaterial(), STONE);
            }
        }
    }

    @Test
    public void testWorkerGoesToOtherStorageWhereStorageIsBlockedAndGraniteMineIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Put a small mountain on the map
        var point2 = new Point(18, 6);
        Utils.surroundPointWithMinableMountain(point2, map);
        Utils.putGraniteAtSurroundingTiles(point2, LARGE, map);

        // Place stone mine
        var stoneMine0 = map.placeBuilding(new GraniteMine(player0), point2);

        // Place road to connect the storehouse with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarter with the stone mine
        var road1 = map.placeAutoSelectedRoad(player0, stoneMine0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarter
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the stone mine and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, stoneMine0);

        // Add a lot of material to the headquarter for the stone mine to consume
        Utils.adjustInventoryTo(headquarter0, MEAT, 40);
        Utils.adjustInventoryTo(headquarter0, BREAD, 40);

        // Wait for the stone mine and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, stoneMine0);

        var miner0 = stoneMine0.getWorker();

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), stoneMine0);
        assertEquals(stoneMine0.getWorker(), miner0);

        // Verify that the worker goes to the storage when the stone mine is torn down
        headquarter0.blockDeliveryOfMaterial(MINER);

        stoneMine0.tearDown();

        map.stepTime();

        assertFalse(miner0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(miner0, stoneMine0.getFlag().getPosition());

        assertEquals(miner0.getTarget(), storehouse.getPosition());

        Utils.verifyWorkerWalksToTargetOnRoads(miner0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(miner0));
    }

    @Test
    public void testWorkerGoesToOtherStorageOffRoadWhereStorageIsBlockedAndGraniteMineIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Put a small mountain on the map
        var point2 = new Point(18, 6);
        Utils.surroundPointWithMinableMountain(point2, map);
        Utils.putGraniteAtSurroundingTiles(point2, LARGE, map);

        // Place stone mine
        var stoneMine0 = map.placeBuilding(new GraniteMine(player0), point2);

        // Place road to connect the storehouse with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarter with the stone mine
        var road1 = map.placeAutoSelectedRoad(player0, stoneMine0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarter
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the stone mine and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, stoneMine0);

        // Add a lot of material to the headquarter for the stone mine to consume
        Utils.adjustInventoryTo(headquarter0, MEAT, 40);
        Utils.adjustInventoryTo(headquarter0, BREAD, 40);

        // Wait for the stone mine and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, stoneMine0);

        var miner0 = stoneMine0.getWorker();

        assertTrue(miner0.isInsideBuilding());
        assertEquals(miner0.getHome(), stoneMine0);
        assertEquals(stoneMine0.getWorker(), miner0);

        // Verify that the worker goes to the storage off-road when the stone mine is torn down
        headquarter0.blockDeliveryOfMaterial(MINER);

        stoneMine0.tearDown();

        map.removeRoad(road0);

        map.stepTime();

        assertFalse(miner0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(miner0, stoneMine0.getFlag().getPosition());

        assertEquals(miner0.getTarget(), storehouse.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(miner0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(miner0));
    }

    @Test
    public void testWorkerGoesOutAndBackInWhenSentOutWithoutBlocking() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, MINER, 1);

        assertEquals(headquarter0.getAmount(MINER), 1);

        headquarter0.pushOutAll(MINER);

        for (int i = 0; i < 10; i++) {
            var worker = Utils.waitForWorkerOutsideBuilding(Miner.class, player0);

            assertEquals(headquarter0.getAmount(MINER), 0);
            assertEquals(worker.getPosition(), headquarter0.getPosition());
            assertEquals(worker.getTarget(), headquarter0.getFlag().getPosition());

            Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getFlag().getPosition());

            assertEquals(worker.getPosition(), headquarter0.getFlag().getPosition());
            assertEquals(worker.getTarget(), headquarter0.getPosition());

            Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getPosition());

            assertFalse(map.getWorkers().contains(worker));
        }
    }

    @Test
    public void testPushedOutWorkerWithNowhereToGoWalksAwayAndDies() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, MINER, 1);

        headquarter0.blockDeliveryOfMaterial(MINER);
        headquarter0.pushOutAll(MINER);

        var worker = Utils.waitForWorkerOutsideBuilding(Miner.class, player0);

        assertEquals(worker.getPosition(), headquarter0.getPosition());
        assertEquals(worker.getTarget(), headquarter0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getFlag().getPosition());

        assertEquals(worker.getPosition(), headquarter0.getFlag().getPosition());
        assertNotNull(worker.getTarget());
        assertNotEquals(worker.getTarget(), headquarter0.getPosition());
        assertFalse(worker.isDead());

        Utils.fastForwardUntilWorkerReachesPoint(worker, worker.getTarget());

        assertTrue(worker.isDead());
    }

    @Test
    public void testWorkerWithNowhereToGoWalksAwayAndDiesWhenHouseIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place stone mine
        var stoneMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Place road to connect the stone mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, stoneMine0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the stone mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(stoneMine0);
        Utils.waitForNonMilitaryBuildingToGetPopulated(stoneMine0);

        /* Verify that worker goes out and then walks away and dies when the building is torn down because delivery is
           blocked in the headquarter
        */
        headquarter0.blockDeliveryOfMaterial(MINER);

        var worker = stoneMine0.getWorker();

        stoneMine0.tearDown();

        assertEquals(worker.getPosition(), stoneMine0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, stoneMine0.getFlag().getPosition());

        assertEquals(worker.getPosition(), stoneMine0.getFlag().getPosition());
        assertNotNull(worker.getTarget());
        assertNotEquals(worker.getTarget(), stoneMine0.getPosition());
        assertNotEquals(worker.getTarget(), headquarter0.getPosition());
        assertFalse(worker.isDead());

        Utils.fastForwardUntilWorkerReachesPoint(worker, worker.getTarget());

        assertTrue(worker.isDead());
        assertTrue(map.isDecoratedAtPoint(worker.getPosition()));
        assertEquals(map.getDecorationAtPoint(worker.getPosition()), DecorationType.HUMAN_SKELETON_FRESH);

        // Verify that the skeleton decays
        for (int i = 0; i < 6000; i++) {
            assertTrue(worker.isDead());
            assertTrue(map.getWorkers().contains(worker));
            assertTrue(map.isDecoratedAtPoint(worker.getPosition()));
            assertEquals(map.getDecorationAtPoint(worker.getPosition()), DecorationType.HUMAN_SKELETON_FRESH);

            map.stepTime();
        }

        assertTrue(map.isDecoratedAtPoint(worker.getPosition()));
        assertEquals(DecorationType.HUMAN_SKELETON_DECAYED, map.getDecorationAtPoint(worker.getPosition()));

        // Verify that the skeleton disappears
        for (int i = 0; i < 4000; i++) {
            assertTrue(map.isDecoratedAtPoint(worker.getPosition()));
            assertEquals(map.getDecorationAtPoint(worker.getPosition()), DecorationType.HUMAN_SKELETON_DECAYED);

            map.stepTime();
        }

        assertFalse(map.getWorkers().contains(worker));
        assertFalse(map.isDecoratedAtPoint(worker.getPosition()));
        assertNotEquals(map.getDecorationAtPoint(worker.getPosition()), DecorationType.HUMAN_SKELETON_DECAYED);
    }

    @Test
    public void testWorkerGoesAwayAndDiesWhenItReachesTornDownHouseAndStorageIsBlocked() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Put a small mountain on the map
        var point1 = new Point(7, 9);
        Utils.surroundPointWithMinableMountain(point1, map);
        Utils.putGraniteAtSurroundingTiles(point1, LARGE, map);

        // Place stone mine
        var stoneMine0 = map.placeBuilding(new GraniteMine(player0), point1);

        // Place road to connect the stone mine with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, stoneMine0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the stone mine to get constructed
        Utils.waitForBuildingToBeConstructed(stoneMine0);

        // Wait for a miner to start walking to the stone mine
        var miner = Utils.waitForWorkerOutsideBuilding(Miner.class, player0);

        // Wait for the miner to go past the headquarter's flag
        Utils.fastForwardUntilWorkerReachesPoint(miner, headquarter0.getFlag().getPosition());

        map.stepTime();

        // Verify that the miner goes away and dies when the house has been torn down and storage is not possible
        assertEquals(miner.getTarget(), stoneMine0.getPosition());

        headquarter0.blockDeliveryOfMaterial(MINER);

        stoneMine0.tearDown();

        Utils.fastForwardUntilWorkerReachesPoint(miner, stoneMine0.getFlag().getPosition());

        assertEquals(miner.getPosition(), stoneMine0.getFlag().getPosition());
        assertNotEquals(miner.getTarget(), headquarter0.getPosition());
        assertFalse(miner.isInsideBuilding());
        assertNull(stoneMine0.getWorker());
        assertNotNull(miner.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(miner, miner.getTarget());

        assertTrue(miner.isDead());
    }


    @Test
    public void testCannotEvacuateGraniteMine() throws InvalidUserActionException {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var players = new ArrayList<Player>();
        players.add(player0);
        var map = new GameMap(players, 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place mountain
        var point1 = new Point(6, 12);
        Utils.surroundPointWithMinableMountain(point1, map);

        // Place granite mine
        var graniteMine = map.placeBuilding(new GraniteMine(player0), point1);

        // Connect the granite mine with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, graniteMine.getFlag(), headquarter0.getFlag());

        // Make sure the headquarters has enough resources
        Utils.adjustInventoryTo(headquarter0, PLANK, 20);
        Utils.adjustInventoryTo(headquarter0, STONE, 20);
        Utils.adjustInventoryTo(headquarter0, FISH, 20);
        Utils.adjustInventoryTo(headquarter0, MEAT, 20);
        Utils.adjustInventoryTo(headquarter0, BREAD, 20);

        // Wait for the granite mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(graniteMine);

        Utils.waitForNonMilitaryBuildingToGetPopulated(graniteMine);

        // Verify that the granite mine can't be evacuated
        try {
            graniteMine.evacuate();

            fail();
        } catch (InvalidUserActionException e) { }
    }
}

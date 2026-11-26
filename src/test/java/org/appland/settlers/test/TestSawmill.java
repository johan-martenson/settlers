package org.appland.settlers.test;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.DecorationType;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.actors.Carpenter;
import org.appland.settlers.model.actors.Courier;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.GuardHouse;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Sawmill;
import org.appland.settlers.model.buildings.Storehouse;
import org.junit.Test;

import java.util.List;

import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.actors.Rank.PRIVATE_RANK;
import static org.junit.Assert.*;

/**
 *
 * @author johan
*/
public class TestSawmill {

    @Test
    public void testSawmillOnlyNeedsTwoPlanksAndTwoStonesForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place sawmill
        var point22 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point22);

        // Deliver two plank and two stone
        Utils.deliverCargo(sawmill0, PLANK);
        Utils.deliverCargo(sawmill0, PLANK);
        Utils.deliverCargo(sawmill0, STONE);
        Utils.deliverCargo(sawmill0, STONE);

        // Assign builder
        Utils.assignBuilder(sawmill0);

        // Verify that this is enough to construct the sawmill
        for (int i = 0; i < 150; i++) {
            assertTrue(sawmill0.isUnderConstruction());

            map.stepTime();
        }

        assertTrue(sawmill0.isReady());
    }

    @Test
    public void testSawmillCannotBeConstructedWithTooFewPlanks() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place sawmill
        var point22 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point22);

        // Deliver one plank and two stone
        Utils.deliverCargo(sawmill0, PLANK);
        Utils.deliverCargo(sawmill0, STONE);
        Utils.deliverCargo(sawmill0, STONE);

        // Assign builder
        Utils.assignBuilder(sawmill0);

        // Verify that this is not enough to construct the sawmill
        for (int i = 0; i < 500; i++) {
            assertTrue(sawmill0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(sawmill0.isReady());
    }

    @Test
    public void testSawmillCannotBeConstructedWithTooFewStones() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place sawmill
        var point22 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point22);

        // Deliver two planks and one stone
        Utils.deliverCargo(sawmill0, PLANK);
        Utils.deliverCargo(sawmill0, PLANK);
        Utils.deliverCargo(sawmill0, STONE);

        // Assign builder
        Utils.assignBuilder(sawmill0);

        // Verify that this is not enough to construct the sawmill
        for (int i = 0; i < 500; i++) {
            assertTrue(sawmill0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(sawmill0.isReady());
    }

    @Test
    public void testSawmillNeedsWorker() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Unfinished sawmill doesn't need worker
        assertFalse(sawmill.needsWorker());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        assertTrue(sawmill.needsWorker());
    }

    @Test
    public void testSawmillCanHoldTotal() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Remove all wood from the headquarters
        Utils.adjustInventoryTo(headquarter, WOOD, 0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Verify that the sawmill can hold the right amount when it's empty
        assertEquals(sawmill.getCanHoldAmount(WOOD), 6);

        // Verify that the sawmill can hold the right amount when production is stopped
        sawmill.stopProduction();

        assertEquals(sawmill.getCanHoldAmount(WOOD), 6);

        // Verify that the sawmill can hold the right amount when it has one piece of wood in its inventory
        sawmill.resumeProduction();

        Utils.deliverCargo(sawmill, WOOD);

        assertEquals(sawmill.getCanHoldAmount(WOOD), 6);
    }

    @Test
    public void testHeadquarterHasAtLeastOneCarpenterAtStart() {
        var player = new Player("Player 1", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var headquarter = new Headquarter(player);

        assertTrue(headquarter.getAmount(CARPENTER) >= 1);
    }

    @Test
    public void testSawmillGetsAssignedWorker() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Place a road between the headquarters and the sawmill
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        assertTrue(sawmill.needsWorker());

        // Verify that a carpenter leaves the headquarters
        var carpenter0 = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

        // Let the carpenter reach the sawmill
        assertNotNull(carpenter0);
        assertEquals(carpenter0.getTarget(), sawmill.getPosition());

        Utils.fastForwardUntilWorkersReachTarget(carpenter0);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);
    }

    @Test
    public void testSawmillIsNotASoldier() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Place a road between the headquarters and the sawmill
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        assertTrue(sawmill.needsWorker());

        // Verify that a carpenter leaves the headquarters
        var carpenter0 = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

        // Verify that the carpenter is not a soldier
        assertNotNull(carpenter0);
        assertFalse(carpenter0.isSoldier());
    }

    @Test
    public void testCarpenterGetsCreatedFromSaw() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Remove all carpenters from the headquarters and add a saw
        Utils.adjustInventoryTo(headquarter, CARPENTER, 0);
        Utils.adjustInventoryTo(headquarter, Material.SAW, 1);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Place a road between the headquarters and the sawmill
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        assertTrue(sawmill.needsWorker());

        // Verify that a carpenter leaves the headquarters
        var carpenter0 = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

        // Let the carpenter reach the sawmill
        assertNotNull(carpenter0);
        assertEquals(carpenter0.getTarget(), sawmill.getPosition());

        Utils.fastForwardUntilWorkersReachTarget(carpenter0);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);
    }

    @Test
    public void testOccupiedSawmillWithoutWoodProducesNothing() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Occupy the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Verify that the sawmill doesn't produce anything
        for (int i = 0; i < 500; i++) {
            assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
            assertNull(carpenter0.getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testUnoccupiedSawmillProducesNothing() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Verify that the sawmill doesn't produce anything
        for (int i = 0; i < 500; i++) {
            assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
            assertFalse(sawmill.isWorking());

            map.stepTime();
        }
    }

    @Test
    public void testOccupiedSawmillWithWoodProducesPlanks() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Occupy the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);

        // Verify that the sawmill produces planks
        assertFalse(sawmill.isWorking());

        for (int i = 0; i < 99; i++) {
            map.stepTime();

            assertFalse(sawmill.isWorking());
            assertFalse(carpenter0.isWorking());
        }

        for (int i = 0; i < 50; i++) {
            map.stepTime();

            assertTrue(sawmill.isWorking());
            assertTrue(carpenter0.isWorking());
            assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
            assertNull(carpenter0.getCargo());
        }

        map.stepTime();

        assertNotNull(carpenter0.getCargo());
        assertEquals(carpenter0.getCargo().getMaterial(), PLANK);
        assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
        assertFalse(sawmill.isWorking());
    }

    @Test
    public void testCarpenterLeavesPlanksAtTheFlag() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Place a road between the headquarters and the sawmill
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Occupy the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);

        // Verify that the sawmill produces planks
        for (int i = 0; i < 149; i++) {
            map.stepTime();

            assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
            assertNull(carpenter0.getCargo());
        }

        map.stepTime();

        assertNotNull(carpenter0.getCargo());
        assertEquals(carpenter0.getCargo().getMaterial(), PLANK);
        assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());

        // Verify that the carpenter leaves the cargo at the flag
        assertEquals(carpenter0.getTarget(), sawmill.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter0, sawmill.getFlag().getPosition());

        assertFalse(sawmill.getFlag().getStackedCargo().isEmpty());
        assertNull(carpenter0.getCargo());
        assertEquals(carpenter0.getTarget(), sawmill.getPosition());

        Utils.fastForwardUntilWorkersReachTarget(carpenter0);

        assertTrue(carpenter0.isInsideBuilding());
    }

    @Test
    public void testPlankCargoIsDeliveredToGuardHouseUnderConstructionWhichIsCloserThanHeadquarters() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Place flag
        var point2 = new Point(11, 3);
        var flag = map.placeFlag(player0, point2);

        // Place road between the headquarters and the flag
        var road1 = map.placeAutoSelectedRoad(player0, flag, headquarter.getFlag());

        // Place the sawmill
        var point1 = new Point(14, 4);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the flag
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), flag);

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill);

        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Remove all planks from the headquarters
        Utils.adjustInventoryTo(headquarter, PLANK, 0);

        // Place guard house
        var point4 = new Point(10, 4);
        var guardHouse = map.placeBuilding(new GuardHouse(player0), point4);

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill, WOOD);

        // Wait for the courier on the road between the guard house and the quarry hut to have a cargo
        Utils.waitForFlagToGetStackedCargo(sawmill.getFlag(), 1);

        assertEquals(sawmill.getFlag().getStackedCargo().getFirst().getMaterial(), PLANK);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the guard house (and not the headquarters)
        assertEquals(sawmill.getAmount(PLANK), 0);
        assertTrue(guardHouse.needsMaterial(PLANK));
        assertTrue(guardHouse.isUnderConstruction());

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), guardHouse.getPosition());

        assertEquals(guardHouse.getAmount(PLANK), 1);
    }

    @Test
    public void testPlankIsNotDeliveredToStorehouseUnderConstructionThatDoesntNeedPlanks() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory so that there are no stones, planks, or wood
        Utils.adjustInventoryTo(headquarter, PLANK, 0);
        Utils.adjustInventoryTo(headquarter, STONE, 0);
        Utils.adjustInventoryTo(headquarter, WOOD, 0);

        // Place storehouse
        var point4 = new Point(10, 4);
        var storehouse = map.placeBuilding(new Storehouse(player0), point4);

        // Connect the storehouse to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter.getFlag());

        // Add planks to the storehouse doesn't need any more planks
        Utils.deliverCargos(storehouse, PLANK, 4);

        assertFalse(storehouse.needsMaterial(PLANK));

        // Place the sawmill
        var point1 = new Point(14, 4);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the storehouse
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), storehouse.getFlag());

        // Deliver the needed material to construct the sawmill
        Utils.deliverCargos(sawmill, PLANK, 2);
        Utils.deliverCargos(sawmill, STONE, 2);

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill);

        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Wait for the courier on the road between the storehouse and the sawmill to have a plank cargo
        Utils.deliverCargo(sawmill, WOOD);

        Utils.waitForFlagToGetStackedCargo(sawmill.getFlag(), 1);

        assertEquals(sawmill.getFlag().getStackedCargo().getFirst().getMaterial(), PLANK);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the storehouse's flag so that it can continue to the headquarters
        assertEquals(headquarter.getAmount(PLANK), 0);
        assertEquals(sawmill.getAmount(PLANK), 0);
        assertFalse(storehouse.needsMaterial(PLANK));
        assertTrue(storehouse.isUnderConstruction());

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), storehouse.getFlag().getPosition());

        assertEquals(storehouse.getFlag().getStackedCargo().size(), 1);
        assertTrue(storehouse.getFlag().getStackedCargo().getFirst().getMaterial().equals(PLANK));
        assertNull(road0.getCourier().getCargo());
    }

    @Test
    public void testPlankIsNotDeliveredTwiceToBuildingThatOnlyNeedsOne() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory so that there are no planks, stones or wood*/
        Utils.adjustInventoryTo(headquarter, PLANK, 0);
        Utils.adjustInventoryTo(headquarter, WOOD, 0);
        Utils.adjustInventoryTo(headquarter, STONE, 0);

        // Place storehouse
        var point4 = new Point(10, 4);
        var storehouse = map.placeBuilding(new Storehouse(player0), point4);

        // Deliver planks to the storehouse, so it only needs one more plank
        Utils.deliverCargos(storehouse, PLANK, 3);

        assertTrue(storehouse.needsMaterial(PLANK));
        assertEquals(storehouse.getAmount(PLANK), 3);

        // Connect the storehouse to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter.getFlag());

        // Place the sawmill
        var point1 = new Point(14, 4);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the storehouse
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), storehouse.getFlag());

        // Deliver the needed material to construct the sawmill
        Utils.deliverCargos(sawmill, PLANK, 2);
        Utils.deliverCargos(sawmill, STONE, 2);

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill);

        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Wait for the flag on the road between the storehouse and the sawmill to have a plank cargo
        Utils.deliverCargo(sawmill, WOOD);

        Utils.waitForFlagToGetStackedCargo(sawmill.getFlag(), 1);

        assertEquals(sawmill.getFlag().getStackedCargo().getFirst().getMaterial(), PLANK);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier(), PLANK);

        assertEquals(road0.getCourier().getCargo().getMaterial(), PLANK);
        assertEquals(road0.getCourier().getCargo().getTarget(), storehouse);

        // Verify that no plank is delivered from the headquarters
        Utils.adjustInventoryTo(headquarter, PLANK, 1);

        assertEquals(storehouse.getCanHoldAmount(PLANK) - storehouse.getAmount(PLANK), 1);
        assertFalse(storehouse.needsMaterial(PLANK));

        for (int i = 0; i < 200; i++) {
            assertNull(headquarter.getWorker().getCargo());

            map.stepTime();
        }

        assertEquals(headquarter.getAmount(PLANK), 1);
    }

    @Test
    public void testProductionOfOnePlankConsumesOneWood() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Occupy the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill, WOOD);

        // Wait until the carpenter produces a plank
        assertEquals(sawmill.getAmount(WOOD), 1);

        Utils.fastForward(150, map);

        assertEquals(sawmill.getAmount(WOOD), 0);
        assertTrue(sawmill.needsMaterial(WOOD));
    }

    @Test
    public void testProductionCountdownStartsWhenWoodIsAvailable() throws Exception {

        // Create a single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point3 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point3);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Occupy the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        // Fast forward so that the carpenter would produced planks if it had had any wood
        Utils.fastForward(150, map);

        assertNull(carpenter0.getCargo());

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill, WOOD);

        // Verify that it takes 50 steps for the carpenter to produce the plank
        for (int i = 0; i < 50; i++) {
            assertNull(carpenter0.getCargo());

            map.stepTime();
        }

        assertNotNull(carpenter0.getCargo());
    }

    @Test
    public void testSawmillWithoutConnectedStorageKeepsProducing() throws Exception {

        // Creating new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Occupy the sawmill
        Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Deliver material to the sawmill
        Utils.deliverCargo(sawmill0, WOOD);
        Utils.deliverCargo(sawmill0, WOOD);

        // Let the carpenter rest
        Utils.fastForward(100, map);

        // Wait for the carpenter to produce a new plank cargo
        Utils.fastForward(50, map);

        var carpenter = sawmill0.getWorker();

        assertNotNull(carpenter.getCargo());

        // Verify that the carpenter puts the plank cargo at the flag
        assertEquals(carpenter.getTarget(), sawmill0.getFlag().getPosition());
        assertTrue(sawmill0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        assertNull(carpenter.getCargo());
        assertFalse(sawmill0.getFlag().getStackedCargo().isEmpty());

        // Wait for the worker to go back to the sawmill
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getPosition());

        // Wait for the worker to rest and produce another cargo
        Utils.fastForward(150, map);

        assertNotNull(carpenter.getCargo());

        // Verify that the second cargo is put at the flag
        assertEquals(carpenter.getTarget(), sawmill0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        assertNull(carpenter.getCargo());
        assertEquals(sawmill0.getFlag().getStackedCargo().size(), 2);
    }

    @Test
    public void testCargoProducedWithoutConnectedStorageAreDeliveredWhenStorageIsAvailable() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Deliver material to the sawmill
        Utils.deliverCargo(sawmill0, WOOD);
        Utils.deliverCargo(sawmill0, WOOD);

        // Occupy the sawmill
        Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Let the carpenter rest
        Utils.fastForward(100, map);

        // Wait for the carpenter to produce a new plank cargo
        Utils.fastForward(50, map);

        var carpenter = sawmill0.getWorker();

        assertNotNull(carpenter.getCargo());

        // Verify that the carpenter puts the plank cargo at the flag
        assertEquals(carpenter.getTarget(), sawmill0.getFlag().getPosition());
        assertTrue(sawmill0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        assertNull(carpenter.getCargo());
        assertFalse(sawmill0.getFlag().getStackedCargo().isEmpty());

        // Wait to let the cargo remain at the flag without any connection to the storage
        var cargo = sawmill0.getFlag().getStackedCargo().getFirst();

        Utils.fastForward(50, map);

        assertEquals(cargo.getPosition(), sawmill0.getFlag().getPosition());

        // Connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Assign a courier to the road
        var courier = new Courier(player0, map);
        map.placeWorker(courier, headquarter0.getFlag());
        courier.assignToRoad(road0);

        // Wait for the courier to reach the idle point of the road
        assertNotEquals(courier.getTarget(), headquarter0.getFlag().getPosition());
        assertNotEquals(courier.getTarget(), sawmill0.getFlag().getPosition());
        assertTrue(road0.getWayPoints().contains(courier.getTarget()));

        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier walks to pick up the cargo
        for (int i = 0; i < 1000; i++) {
            if (courier.getTarget().equals(sawmill0.getFlag().getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertEquals(courier.getTarget(), sawmill0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier has picked up the cargo
        assertNotNull(courier.getCargo());
        assertEquals(courier.getCargo(), cargo);

        // Verify that the courier delivers the cargo to the headquarters
        assertEquals(courier.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(PLANK);

        Utils.fastForwardUntilWorkerReachesPoint(courier, headquarter0.getPosition());

        // Verify that the courier has delivered the cargo to the headquarters
        assertNull(courier.getCargo());
        assertEquals(headquarter0.getAmount(PLANK), amount + 1);
    }

    @Test
    public void testCarpenterGoesBackToStorageWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Occupy the sawmill
        Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Destroy the sawmill
        var carpenter = sawmill0.getWorker();

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(CARPENTER);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getPosition());

        // Verify that the carpenter is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(CARPENTER), amount + 1);
    }

    @Test
    public void testCarpenterGoesBackOnToStorageOnRoadsIfPossibleWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Connect the sawmill with the headquarters
        map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Occupy the sawmill
        Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Destroy the sawmill
        var carpenter = sawmill0.getWorker();

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        // Verify that the worker plans to use the roads
        var firstStep = true;
        for (var point : carpenter.getPlannedPath()) {
            if (firstStep) {
                firstStep = false;
                continue;
            }

            assertTrue(map.isRoadAtPoint(point));
        }
    }

    @Test
    public void testDestroyedSawmillIsRemovedAfterSomeTime() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Connect the sawmill with the headquarters
        map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Destroy the sawmill
        sawmill0.tearDown();

        assertTrue(sawmill0.isBurningDown());

        // Wait for the sawmill to stop burning
        Utils.fastForward(50, map);

        assertTrue(sawmill0.isDestroyed());

        // Wait for the sawmill to disappear
        for (int i = 0; i < 100; i++) {
            assertEquals(map.getBuildingAtPoint(point26), sawmill0);

            map.stepTime();
        }

        assertFalse(map.isBuildingAtPoint(point26));
        assertFalse(map.getBuildings().contains(sawmill0));
        assertNull(map.getBuildingAtPoint(point26));
    }

    @Test
    public void testDrivewayIsRemovedWhenFlagIsRemoved() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Remove the flag and verify that the driveway is removed
        assertNotNull(map.getRoad(sawmill0.getPosition(), sawmill0.getFlag().getPosition()));

        map.removeFlag(sawmill0.getFlag());

        assertNull(map.getRoad(sawmill0.getPosition(), sawmill0.getFlag().getPosition()));
    }

    @Test
    public void testDrivewayIsRemovedWhenBuildingIsRemoved() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(8, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Tear down the building and verify that the driveway is removed
        assertNotNull(map.getRoad(sawmill0.getPosition(), sawmill0.getFlag().getPosition()));

        sawmill0.tearDown();

        assertNull(map.getRoad(sawmill0.getPosition(), sawmill0.getFlag().getPosition()));
    }

    @Test
    public void testProductionInSawmillCanBeStopped() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(10, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill and the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter.getFlag());

        // Finish the sawmill
        Utils.constructHouse(sawmill0);

        // Assign a worker to the sawmill
        var carpenter = new Carpenter(player0, map);

        Utils.occupyBuilding(carpenter, sawmill0);

        assertTrue(carpenter.isInsideBuilding());

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill0, WOOD);

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the carpenter to produce cargo
        Utils.fastForwardUntilWorkerProducesCargo(carpenter);

        assertEquals(carpenter.getCargo().getMaterial(), PLANK);

        // Wait for the worker to deliver the cargo
        assertEquals(carpenter.getTarget(), sawmill0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        // Stop production and verify that no plank is produced
        sawmill0.stopProduction();

        assertFalse(sawmill0.isProductionEnabled());

        for (int i = 0; i < 300; i++) {
            assertNull(carpenter.getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testProductionInSawmillCanBeResumed() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(10, 8);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill and the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter.getFlag());

        // Finish the sawmill
        Utils.constructHouse(sawmill0);

        // Assign a worker to the sawmill
        var carpenter = new Carpenter(player0, map);

        Utils.occupyBuilding(carpenter, sawmill0);

        assertTrue(carpenter.isInsideBuilding());

        // Deliver wood to the sawmill
        Utils.deliverCargo(sawmill0, WOOD);

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the carpenter to produce plank
        Utils.fastForwardUntilWorkerProducesCargo(carpenter);

        assertEquals(carpenter.getCargo().getMaterial(), PLANK);

        // Wait for the worker to deliver the cargo
        assertEquals(carpenter.getTarget(), sawmill0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        // Stop production
        sawmill0.stopProduction();

        for (int i = 0; i < 300; i++) {
            assertNull(carpenter.getCargo());

            map.stepTime();
        }

        // Resume production and verify that the sawmill produces plank again
        sawmill0.resumeProduction();

        assertTrue(sawmill0.isProductionEnabled());

        Utils.fastForwardUntilWorkerProducesCargo(carpenter);

        assertNotNull(carpenter.getCargo());
    }

    @Test
    public void testAssignedCarpenterHasCorrectlySetPlayer() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 50, 51);

        // Place headquarters
        var point0 = new Point(15, 15);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(20, 14);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Wait for carpenter to get assigned and leave the headquarters
        var workers = Utils.waitForWorkersOutsideBuilding(Carpenter.class, 1, player0);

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
        var map = new GameMap(List.of(player0, player1, player2), 100, 101);

        // Place player 2's headquarters
        var point10 = new Point(70, 70);
        var headquarter2 = map.placeBuilding(new Headquarter(player2), point10);

        // Place player 0's headquarters
        var point0 = new Point(11, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place player 1's headquarters
        var point1 = new Point(45, 5);
        var headquarter1 = map.placeBuilding(new Headquarter(player1), point1);

        // Place var for player 0
        var point2 = new Point(21, 9);
        var fortress0 = map.placeBuilding(new Fortress(player0), point2);

        // Finish construction of the fortress
        Utils.constructHouse(fortress0);

        // Occupy the fortress
        Utils.occupyMilitaryBuilding(PRIVATE_RANK, fortress0);

        // Place sawmill close to the new border
        var point4 = new Point(28, 18);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point4);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Occupy the sawmill
        var worker = Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Verify that the worker goes back to its own storage when the fortress is torn down
        fortress0.tearDown();

        assertEquals(worker.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testCarpenterReturnsEarlyIfNextPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place sawmill
        var point2 = new Point(14, 4);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill0.getFlag());

        // Wait for the carpenter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Carpenter.class, 1, player0);

        var carpenter = (Carpenter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Carpenter) {
                carpenter = (Carpenter) worker;
            }
        }

        assertNotNull(carpenter);
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the carpenter has started walking
        assertFalse(carpenter.isExactlyAtPoint());

        // Remove the next road
        map.removeRoad(road1);

        // Verify that the carpenter continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(carpenter, flag0.getPosition());

        assertEquals(carpenter.getPosition(), flag0.getPosition());

        // Verify that the carpenter returns to the headquarters when it reaches the flag
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getPosition());
    }

    @Test
    public void testCarpenterContinuesIfCurrentPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place sawmill
        var point2 = new Point(14, 4);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill0.getFlag());

        // Wait for the carpenter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Carpenter.class, 1, player0);

        var carpenter = (Carpenter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Carpenter) {
                carpenter = (Carpenter) worker;
            }
        }

        assertNotNull(carpenter);
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the carpenter has started walking
        assertFalse(carpenter.isExactlyAtPoint());

        // Remove the current road
        map.removeRoad(road0);

        // Verify that the carpenter continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(carpenter, flag0.getPosition());

        assertEquals(carpenter.getPosition(), flag0.getPosition());

        // Verify that the carpenter continues to the final flag
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        // Verify that the carpenter goes out to sawmill instead of going directly back
        assertNotEquals(carpenter.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testCarpenterReturnsToStorageIfSawmillIsDestroyed() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place sawmill
        var point2 = new Point(14, 4);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill0.getFlag());

        // Wait for the carpenter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Carpenter.class, 1, player0);

        var carpenter = (Carpenter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Carpenter) {
                carpenter = (Carpenter) worker;
            }
        }

        assertNotNull(carpenter);
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        // Wait for the carpenter to reach the first flag
        Utils.fastForwardUntilWorkerReachesPoint(carpenter, flag0.getPosition());

        map.stepTime();

        // See that the carpenter has started walking
        assertFalse(carpenter.isExactlyAtPoint());

        // Tear down the sawmill
        sawmill0.tearDown();

        // Verify that the carpenter continues walking to the next flag
        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        assertEquals(carpenter.getPosition(), sawmill0.getFlag().getPosition());

        // Verify that the carpenter goes back to storage
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testCarpenterGoesOffroadBackToClosestStorageWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(17, 17);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill0);

        var carpenter = Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill0);

        // Place a second storage closer to the sawmill
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        Utils.constructHouse(storehouse0);

        // Destroy the sawmill
        Utils.waitForWorkerToBeInside(carpenter);

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), storehouse0.getPosition());

        var amount = storehouse0.getAmount(CARPENTER);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, storehouse0.getPosition());

        // Verify that the carpenter is stored correctly in the headquarters
        assertEquals(storehouse0.getAmount(CARPENTER), amount + 1);
    }

    @Test
    public void testCarpenterReturnsOffroadAndAvoidsBurningStorageWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 17);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill and connect it to the headquarters
        var point26 = new Point(17, 17);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill0);

        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill0);

        // Place a second storage closer to the sawmill and connect it to the headquarters
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), storehouse0.getFlag());

        // Wait for the second storage to get constructed
        Utils.waitForBuildingToBeConstructed(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Destroy the sawmill with the carpenter inside
        var carpenter = sawmill0.getWorker();

        Utils.waitForWorkerToBeInside(carpenter);

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(CARPENTER);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getPosition());

        // Verify that the carpenter is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(CARPENTER), amount + 1);
    }

    @Test
    public void testCarpenterReturnsOffroadAndAvoidsDestroyedStorageWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(17, 17);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill0);

        var carpenter = Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill0);

        // Place a second storage closer to the sawmill
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        Utils.constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Wait for the storage to burn down
        Utils.waitForBuildingToBurnDown(storehouse0);

        // Destroy the sawmill
        Utils.waitForWorkerToBeInside(carpenter);

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(CARPENTER);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getPosition());

        // Verify that the carpenter is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(CARPENTER), amount + 1);
    }

    @Test
    public void testCarpenterReturnsOffroadAndAvoidsUnfinishedStorageWhenSawmillIsDestroyed() throws Exception {

        // Creating new game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(17, 17);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Occupy the sawmill
        Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Place a second storage closer to the sawmill
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Destroy the sawmill
        var carpenter = sawmill0.getWorker();

        assertTrue(carpenter.isInsideBuilding());
        assertEquals(carpenter.getPosition(), sawmill0.getPosition());

        sawmill0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(carpenter.isInsideBuilding());
        assertEquals(carpenter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(CARPENTER);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getPosition());

        // Verify that the carpenter is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(CARPENTER), amount + 1);
    }

    @Test
    public void testWorkerDoesNotEnterBurningBuilding() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place sawmill
        var point26 = new Point(17, 17);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point26);

        // Place road to connect the headquarters and the sawmill
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill0.getFlag());

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Wait for a worker to start walking to the building
        var worker = Utils.waitForWorkersOutsideBuilding(Carpenter.class, 1, player0).getFirst();

        // Wait for the worker to get to the building's flag
        Utils.fastForwardUntilWorkerReachesPoint(worker, sawmill0.getFlag().getPosition());

        // Tear down the building
        sawmill0.tearDown();

        // Verify that the worker goes to the building and then returns to the headquarters instead of entering
        assertEquals(worker.getTarget(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, sawmill0.getPosition());

        assertEquals(worker.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getPosition());
    }

    @Test
    public void testSawmillWithoutResourcesHasZeroProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Populate the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Verify that the productivity is 0% when the sawmill doesn't produce anything
        for (int i = 0; i < 500; i++) {
            assertTrue(sawmill.getFlag().getStackedCargo().isEmpty());
            assertNull(carpenter0.getCargo());
            assertEquals(sawmill.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testSawmillWithAbundantResourcesHasFullProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Populate the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Connect the sawmill with the headquarters
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill.getFlag());

        // Make the sawmill create some bread with full resources available
        for (int i = 0; i < 1000; i++) {
            map.stepTime();

            if (sawmill.needsMaterial(WOOD)) {
                Utils.deliverCargo(sawmill, WOOD);
            }
        }

        // Verify that the productivity is 100% and stays there
        assertEquals(sawmill.getProductivity(), 100);

        for (int i = 0; i < 1000; i++) {
            map.stepTime();

            if (sawmill.needsMaterial(WOOD)) {
                Utils.deliverCargo(sawmill, WOOD);
            }

            assertEquals(sawmill.getProductivity(), 100);
        }
    }

    @Test
    public void testSawmillLosesProductivityWhenResourcesRunOut() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Populate the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill);
        assertEquals(sawmill.getWorker(), carpenter0);

        // Connect the sawmill with the headquarters
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), sawmill.getFlag());

        // Make the sawmill create some planks with full resources available
        for (int i = 0; i < 1000; i++) {
            map.stepTime();

            if (sawmill.needsMaterial(WOOD) && sawmill.getAmount(WOOD) < 2) {
                Utils.deliverCargo(sawmill, WOOD);
            }
        }

        // Verify that the productivity goes down when resources run out
        assertEquals(sawmill.getProductivity(), 100);

        for (int i = 0; i < 5000; i++) {
            map.stepTime();
        }

        assertEquals(sawmill.getProductivity(), 0);
    }

    @Test
    public void testUnoccupiedSawmillHasNoProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill);

        // Verify that the unoccupied sawmill is unproductive
        for (int i = 0; i < 1000; i++) {
            assertEquals(sawmill.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testSawmillCanProduce() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(10, 10);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Finish construction of the sawmill
        Utils.constructHouse(sawmill0);

        // Populate the sawmill
        var carpenter0 = Utils.occupyBuilding(new Carpenter(player0, map), sawmill0);

        // Verify that the sawmill can produce
        assertTrue(sawmill0.canProduce());
    }

    @Test
    public void testSawmillReportsCorrectOutput() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Construct the sawmill
        Utils.constructHouse(sawmill0);

        // Verify that the reported output is correct
        assertEquals(sawmill0.getProducedMaterial().length, 1);
        assertEquals(sawmill0.getProducedMaterial()[0], PLANK);
    }

    @Test
    public void testSawmillReportsCorrectMaterialsNeededForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Verify that the reported needed construction material is correct
        assertEquals(sawmill0.getTypesOfMaterialNeeded().size(), 2);
        assertTrue(sawmill0.getTypesOfMaterialNeeded().contains(PLANK));
        assertTrue(sawmill0.getTypesOfMaterialNeeded().contains(STONE));
        assertEquals(sawmill0.getCanHoldAmount(PLANK), 2);
        assertEquals(sawmill0.getCanHoldAmount(STONE), 2);

        for (var material : Material.values()) {
            if (material == PLANK || material == STONE) {
                continue;
            }

            assertEquals(sawmill0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testSawmillReportsCorrectMaterialsNeededForProduction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(6, 12);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Construct the sawmill
        Utils.constructHouse(sawmill0);

        // Verify that the reported needed construction material is correct
        assertEquals(sawmill0.getTypesOfMaterialNeeded().size(), 1);
        assertTrue(sawmill0.getTypesOfMaterialNeeded().contains(WOOD));
        assertEquals(sawmill0.getCanHoldAmount(WOOD), 6);

        for (var material : Material.values()) {
            if (material == WOOD) {
                continue;
            }

            assertEquals(sawmill0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testSawmillWaitsWhenFlagIsFull() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(16, 6);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Wait for the sawmill to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(sawmill);
        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Give material to the sawmill
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);

        // Fill the flag with flour cargos
        Utils.placeCargos(FLOUR, 8, sawmill.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // Verify that the sawmill waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);
            assertNull(sawmill.getWorker().getCargo());

            map.stepTime();
        }

        // Reconnect the sawmill with the headquarters
        var road1 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(sawmill.getWorker().getCargo());
            assertNull(courier.getCargo());
            assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(sawmill.getFlag().getStackedCargo().size(), 7);

        // Verify that the worker produces a cargo of flour and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(sawmill.getWorker(), PLANK);
    }

    @Test
    public void testSawmillDeliversThenWaitsWhenFlagIsFullAgain() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(16, 6);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Wait for the sawmill to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(sawmill);
        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Give material to the sawmill
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);
        Utils.deliverCargo(sawmill, WOOD);

        // Fill the flag with cargos
        Utils.placeCargos(FLOUR, 8, sawmill.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // The sawmill waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);
            assertNull(sawmill.getWorker().getCargo());

            map.stepTime();
        }

        // Reconnect the sawmill with the headquarters
        var road1 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(sawmill.getWorker().getCargo());
            assertNull(courier.getCargo());
            assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(sawmill.getFlag().getStackedCargo().size(), 7);

        // Remove the road
        map.removeRoad(road1);

        // The worker produces a cargo and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(sawmill.getWorker(), PLANK);

        // Wait for the worker to put the cargo on the flag
        assertEquals(sawmill.getWorker().getTarget(), sawmill.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(sawmill.getWorker(), sawmill.getFlag().getPosition());

        assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);

        // Verify that the sawmill doesn't produce anything because the flag is full
        for (int i = 0; i < 400; i++) {
            assertEquals(sawmill.getFlag().getStackedCargo().size(), 8);
            assertNull(sawmill.getWorker().getCargo());

            map.stepTime();
        }
    }

    @Test
    public void testWhenWoodDeliveryAreBlockedSawmillFillsUpFlagAndThenStops() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place Sawmill
        var point1 = new Point(7, 9);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Place road to connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        // Wait for the sawmill to get constructed and occupied
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        Utils.waitForBuildingToBeConstructed(sawmill0);

        var carpenter0 = Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill0);

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill0);
        assertEquals(sawmill0.getWorker(), carpenter0);

        // Add a lot of material to the headquarters for the sawmill to consume
        Utils.adjustInventoryTo(headquarter0, WOOD, 40);

        // Block storage of planks
        headquarter0.blockDeliveryOfMaterial(PLANK);

        // Verify that the sawmill puts eight planks on the flag and then stops
        Utils.waitForFlagToGetStackedCargo(sawmill0.getFlag(), 8);

        Utils.fastForwardUntilWorkerReachesPoint(carpenter0, sawmill0.getPosition());

        for (int i = 0; i < 300; i++) {
            map.stepTime();

            assertEquals(sawmill0.getFlag().getStackedCargo().size(), 8);
            assertNotEquals(carpenter0.getTarget(), sawmill0.getFlag().getPosition());

            if (road0.getCourier().getCargo() != null) {
                assertNotEquals(road0.getCourier().getCargo().getMaterial(), PLANK);
            }
        }
    }

    @Test
    public void testWorkerGoesToOtherStorageWhereStorageIsBlockedAndSawmillIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place sawmill
        var point2 = new Point(18, 6);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point2);

        // Place road to connect the storehouse with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarters with the sawmill
        var road1 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarters
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the sawmill and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, sawmill0);

        // Add a lot of material to the headquarters for the sawmill to consume
        Utils.adjustInventoryTo(headquarter0, WOOD, 40);

        // Wait for the sawmill and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, sawmill0);

        var carpenter0 = sawmill0.getWorker();

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill0);
        assertEquals(sawmill0.getWorker(), carpenter0);

        // Verify that the worker goes to the storage when the sawmill is torn down
        headquarter0.blockDeliveryOfMaterial(CARPENTER);

        sawmill0.tearDown();

        map.stepTime();

        assertFalse(carpenter0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter0, sawmill0.getFlag().getPosition());

        assertEquals(carpenter0.getTarget(), storehouse.getPosition());

        Utils.verifyWorkerWalksToTargetOnRoads(carpenter0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(carpenter0));
    }

    @Test
    public void testWorkerGoesToOtherStorageOffRoadWhereStorageIsBlockedAndSawmillIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place sawmill
        var point2 = new Point(18, 6);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point2);

        // Place road to connect the storehouse with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarters with the sawmill
        var road1 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarters
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the sawmill and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, sawmill0);

        // Add a lot of material to the headquarters for the sawmill to consume
        Utils.adjustInventoryTo(headquarter0, WOOD, 40);

        // Wait for the sawmill and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, sawmill0);

        var carpenter0 = sawmill0.getWorker();

        assertTrue(carpenter0.isInsideBuilding());
        assertEquals(carpenter0.getHome(), sawmill0);
        assertEquals(sawmill0.getWorker(), carpenter0);

        // Verify that the worker goes to the storage off-road when the sawmill is torn down
        headquarter0.blockDeliveryOfMaterial(CARPENTER);

        sawmill0.tearDown();

        map.removeRoad(road0);

        map.stepTime();

        assertFalse(carpenter0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter0, sawmill0.getFlag().getPosition());

        assertEquals(carpenter0.getTarget(), storehouse.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(carpenter0));
    }

    @Test
    public void testWorkerGoesOutAndBackInWhenSentOutWithoutBlocking() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, CARPENTER, 1);

        assertEquals(headquarter0.getAmount(CARPENTER), 1);

        headquarter0.pushOutAll(CARPENTER);

        for (int i = 0; i < 10; i++) {
            var worker = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

            assertEquals(headquarter0.getAmount(CARPENTER), 0);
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
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, CARPENTER, 1);

        headquarter0.blockDeliveryOfMaterial(CARPENTER);
        headquarter0.pushOutAll(CARPENTER);

        var worker = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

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
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Place road to connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill0);
        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill0);

        /* Verify that worker goes out and then walks away and dies when the building is torn down because delivery is
           blocked in the headquarters */
          
       
        headquarter0.blockDeliveryOfMaterial(CARPENTER);

        var worker = sawmill0.getWorker();

        sawmill0.tearDown();

        assertEquals(worker.getPosition(), sawmill0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, sawmill0.getFlag().getPosition());

        assertEquals(worker.getPosition(), sawmill0.getFlag().getPosition());
        assertNotNull(worker.getTarget());
        assertNotEquals(worker.getTarget(), sawmill0.getPosition());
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
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place sawmill
        var point1 = new Point(7, 9);
        var sawmill0 = map.placeBuilding(new Sawmill(player0), point1);

        // Place road to connect the sawmill with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, sawmill0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the sawmill to get constructed
        Utils.waitForBuildingToBeConstructed(sawmill0);

        // Wait for a carpenter to start walking to the sawmill
        var carpenter = Utils.waitForWorkerOutsideBuilding(Carpenter.class, player0);

        // Wait for the carpenter to go past the headquarters's flag
        Utils.fastForwardUntilWorkerReachesPoint(carpenter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // Verify that the carpenter goes away and dies when the house has been torn down and storage is not possible
        assertEquals(carpenter.getTarget(), sawmill0.getPosition());

        headquarter0.blockDeliveryOfMaterial(CARPENTER);

        sawmill0.tearDown();

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, sawmill0.getFlag().getPosition());

        assertEquals(carpenter.getPosition(), sawmill0.getFlag().getPosition());
        assertNotEquals(carpenter.getTarget(), headquarter0.getPosition());
        assertFalse(carpenter.isInsideBuilding());
        assertNull(sawmill0.getWorker());
        assertNotNull(carpenter.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(carpenter, carpenter.getTarget());

        assertTrue(carpenter.isDead());
    }

    @Test
    public void testCannotEvacuateSawmill() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Place flag
        var point2 = new Point(11, 3);
        var flag = map.placeFlag(player0, point2);

        // Place road between the headquarters and the flag
        var road1 = map.placeAutoSelectedRoad(player0, flag, headquarter.getFlag());

        // Place the sawmill
        var point1 = new Point(14, 4);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);

        // Connect the sawmill with the flag
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), flag);

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill);

        Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        // Verify that the sawmill can't be evacuated
        try {
            sawmill.evacuate();

            fail();
        } catch (InvalidUserActionException e) { }
    }
}

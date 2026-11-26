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
import org.appland.settlers.model.Stone;
import org.appland.settlers.model.Vegetation;
import org.appland.settlers.model.actors.Hunter;
import org.appland.settlers.model.buildings.CoalMine;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.GoldMine;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.HunterHut;
import org.appland.settlers.model.buildings.Storehouse;
import org.junit.Ignore;
import org.junit.Test;

import java.util.List;

import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.actors.Rank.PRIVATE_RANK;
import static org.appland.settlers.test.Utils.constructHouse;
import static org.junit.Assert.*;

public class TestHunterHut {

    /*
    TODO:
     - Test wait for space on flag 1) inside house, 2) before putting caught prey on flag
     - Production goes down while waiting for space on flag
     */

    @Test
    public void testHunterHutOnlyNeedsTwoPlanksForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place var hut
        var point22 = new Point(6, 12);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point22);

        // Deliver two planks
        var plankCargo = new Cargo(PLANK, map);

        hunterHut0.putCargo(plankCargo);
        hunterHut0.putCargo(plankCargo);

        // Assign builder
        Utils.assignBuilder(hunterHut0);

        // Verify that this is enough to construct the var hut
        for (int i = 0; i < 100; i++) {
            assertTrue(hunterHut0.isUnderConstruction());

            map.stepTime();
        }

        assertTrue(hunterHut0.isReady());
    }

    @Test
    public void testHunterHutCannotBeConstructedWithOnePlank() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place var hut
        var point22 = new Point(6, 12);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point22);

        // Deliver two planks
        var plankCargo = new Cargo(PLANK, map);

        hunterHut0.putCargo(plankCargo);

        // Assign builder
        Utils.assignBuilder(hunterHut0);

        // Verify that this is enough to construct the var hut
        for (int i = 0; i < 500; i++) {
            assertTrue(hunterHut0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(hunterHut0.isReady());
    }

    @Test
    public void testConstructHunter() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 10);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        assertTrue(hunterHut.isPlanned());
        assertFalse(hunterHut.needsWorker());

        // Connect the forester with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter0.getFlag());

        // Wait for the forester hut to get constructed
        Utils.waitForBuildingToBeConstructed(hunterHut);

        // Verify that the forrester is unoccupied when it's newly constructed
        assertTrue(hunterHut.needsWorker());

        // Verify that the var hut requires a worker
        assertTrue(hunterHut.needsWorker());

        var hunter = new Hunter(null, null);

        // Assign worker
        hunterHut.assignWorker(hunter);

        assertFalse(hunterHut.needsWorker());
        assertEquals(hunterHut.getWorker(), hunter);
    }

    @Test
    public void testPromiseWorkerToUnfinishedHunter() {
        var hunterHut = new HunterHut(null);

        assertTrue(hunterHut.isPlanned());

        try {
            hunterHut.promiseWorker(new Hunter(null, null));

            fail();
        } catch (Exception e) {}
    }

    @Test
    public void testAssignWorkerToUnfinishedHunter() {
        var hunterHut = new HunterHut(null);

        assertTrue(hunterHut.isPlanned());

        try {
            hunterHut.assignWorker(new Hunter(null, null));

            fail();
        } catch (Exception e) {}
    }

    @Test
    public void testAssignWorkerTwice() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(15, 5);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut);

        // Assign a worker
        hunterHut.assignWorker(new Hunter(null, null));

        // Verify that it's not possible to assign a second worker
        try {
            hunterHut.assignWorker(new Hunter(null, null));

            fail();
        } catch (Exception e) {}
    }

    @Test
    public void testPromiseWorkerTwice() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(15, 5);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut);

        // Promise a worker to the var hut
        hunterHut.promiseWorker(new Hunter(null, null));

        // Verify that it's not possible to promise a second worker
        try {
            hunterHut.promiseWorker(new Hunter(null, null));

            fail();
        } catch (Exception e) {}
    }

    @Test
    public void testHunterHutIsNotMilitary() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 10);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        assertTrue(hunterHut.isPlanned());
        assertFalse(hunterHut.needsWorker());

        // Connect the forester with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter0.getFlag());

        // Wait for the forester hut to get constructed
        Utils.waitForBuildingToBeConstructed(hunterHut);

        assertFalse(hunterHut.isMilitaryBuilding());
        assertEquals(hunterHut.getNumberOfHostedSoldiers(), 0);
        assertEquals(hunterHut.getMaxHostedSoldiers(), 0);
    }

    @Test
    public void testHunterHutUnderConstructionNotNeedsWorker() {
        var hunterHut = new HunterHut(null);

        assertFalse(hunterHut.needsWorker());
    }

    @Test
    public void testHunterIsAssignedToHunterHut() throws Exception {

        // Create game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Finish the var hut
        constructHouse(hunterHut);

        // Run game logic twice, once to place courier and once to place hunter
        Utils.fastForward(2, map);

        Utils.verifyListContainsWorkerOfType(map.getWorkers(), Hunter.class);
    }

    @Test
    public void testHunterIsNotASoldier() throws Exception {

        // Create game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Finish the var hut
        constructHouse(hunterHut);

        // Wait for a hunter to walk out
        var hunter0 = Utils.waitForWorkerOutsideBuilding(Hunter.class, player0);

        // Verify that the hunter is not a soldier
        assertNotNull(hunter0);
        assertFalse(hunter0.isSoldier());
    }

    @Test
    public void testHunterIsCreatedFromBow() throws Exception {

        // Create game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Remove all hunters from the headquarter and add a bow
        Utils.adjustInventoryTo(headquarter, HUNTER, 0);
        Utils.adjustInventoryTo(headquarter, Material.BOW, 1);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Finish the var hut
        constructHouse(hunterHut);

        // Run game logic twice, once to place courier and once to place hunter
        Utils.fastForward(2, map);

        Utils.verifyListContainsWorkerOfType(map.getWorkers(), Hunter.class);
    }

    @Test
    public void testOnlyOneHunterIsAssignedToHunterHut() throws Exception {

        // Create game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Construct the var hut
        constructHouse(hunterHut);

        // Run game logic twice, once to place courier and once to place hunter
        Utils.fastForward(2, map);

        assertTrue(map.getWorkers().size() >= 3);

        // Keep running the game loop and make sure no more workers are allocated
        Utils.fastForward(200, map);

        assertTrue(map.getWorkers().size() >= 3);
    }

    @Test
    public void testArrivedHunterFirstRestsInHut() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut);

        // Manually place hunter
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut);

        assertTrue(hunter.isInsideBuilding());

        // Run the game logic 99 times and make sure the hunter stays in the hut
        for (int i = 0; i < 99; i++) {
            assertTrue(hunter.isInsideBuilding());
            assertFalse(hunterHut.isWorking());

            map.stepTime();
        }

        assertTrue(hunter.isInsideBuilding());
    }

    @Test
    public void testHunterStaysInHutWhenThereAreNoWildAnimalsNear() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut);

        // Manually place hunter
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut);

        assertTrue(hunter.isInsideBuilding());

        // Verify that the hunter stays in the hut as long as there are no wild animals close
        boolean animalClose;
        for (int i = 0; i < 500; i++) {

            // Break if there are wild animals close
            animalClose = false;
            for (var animal : map.getWildAnimals()) {
                if (animal.getPosition().distance(hunterHut.getPosition()) < 20) {
                    animalClose = true;

                    break;
                }
            }

            if (animalClose) {
                break;
            }

            assertTrue(hunter.isInsideBuilding());
            assertFalse(hunterHut.isWorking());

            map.stepTime();
        }
    }

    @Test
    public void testHunterLeavesHutWhenAWildAnimalIsNear() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut);

        // Manually place hunter
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut);

        assertTrue(hunter.isInsideBuilding());

        // Let the hunter rest
        Utils.fastForward(99, map);

        assertTrue(hunter.isInsideBuilding());

        // Wait for a wild animal to come close to the hut
        var animal = Utils.waitForWildAnimalCloseToPoint(hunterHut.getPosition(), map);

        // Step once and make sure the hunter goes out of the hut
        map.stepTime();

        assertFalse(hunter.isInsideBuilding());
        assertTrue(hunterHut.isWorking());

        var point = hunter.getTarget();

        assertNotNull(point);
    }

    @Test
    public void testHunterTracksWildAnimal() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut);

        // Manually place hunter
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut);

        assertTrue(hunter.isInsideBuilding());

        // Let the hunter rest
        Utils.fastForward(99, map);

        assertTrue(hunter.isInsideBuilding());
        assertFalse(hunterHut.isWorking());

        // Wait for a wild animal to come close to the hut
        var animal = Utils.waitForWildAnimalCloseToPoint(hunterHut.getPosition(), map);

        map.stepTime();

        assertNotNull(hunter.getTarget());
        assertTrue(hunterHut.isWorking());

        // Wait for the hunter to go out the hut and reach the flag
        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut.getFlag().getPosition());

        // Verify that the hunter tracks the wild animal
        for (int i = 0; i < 1000; i++) {

            // Break if the animal is too far away from the var hut
            if (animal.getPosition().distance(hunterHut.getPosition()) > 70) {
                break;
            }

            // Break if the hunter reaches the prey
            if (animal.getPosition().distance(hunter.getPosition()) <= 2) {
                break;
            }

            // Verify that the next planned step is toward the animal
            assertTrue(hunter.getTarget().distance(animal.getPosition()) <=
                    hunter.getPosition().distance(animal.getPosition()));

            // Verify that the hunter doesn't plan too far ahead
            assertTrue(hunter.getTarget().distance(hunter.getPosition()) < 3);
            assertTrue(hunterHut.isWorking());

            // Wait for the hunter to reach the next spot
            Utils.fastForwardUntilWorkerReachesPoint(hunter, hunter.getTarget());
        }
    }

    @Test
    public void testHunterReachesAndKillsWildAnimalAndPicksUpMeat() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut);

        // Manually place hunter
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut);

        assertTrue(hunter.isInsideBuilding());

        // Let the hunter rest
        Utils.fastForward(100, map);

        assertTrue(hunter.isInsideBuilding());

        // Wait for a wild animal to come close to the hut
        Utils.waitForWildAnimalCloseToPoint(hunterHut.getPosition(), map);

        map.stepTime();

        var animal = hunter.getPrey();

        assertNotNull(hunter.getPrey());

        // Wait for the hunter to reach the wild animal and start shooting
        assertTrue(animal.isAlive());
        assertFalse(hunter.isShooting());

        for (int i = 0; i < 5000; i++) {
            if (hunter.isShooting()) {
                assertTrue(hunter.getPosition().distance(animal.getPosition()) <= 2);
                assertTrue(hunter.isExactlyAtPoint());

                break;
            }

            map.stepTime();
        }

        // Verify that the hunter shoots for five steps of time
        for (int i = 0; i < 5; i++) {
            assertTrue(hunter.isShooting());
            assertTrue(animal.isAlive());
            assertTrue(hunterHut.isWorking());

            map.stepTime();
        }

        assertFalse(hunter.isShooting());

        // Verify that the hunter killed the animal
        assertFalse(animal.isAlive());

        // Verify that the animal doesn't move after it's dead
        var lastAnimalPoint = animal.getPosition();

        // Wait for the hunter to reach the dead animal
        assertTrue(hunter.getTarget().equals(lastAnimalPoint) || hunter.getPosition().equals(lastAnimalPoint));

        if (hunter.getTarget().equals(lastAnimalPoint)) {
            Utils.fastForwardUntilWorkerReachesPoint(hunter, lastAnimalPoint);
        }

        assertEquals(animal.getPosition(), lastAnimalPoint);
        assertNotNull(hunter.getCargo());
        assertEquals(hunter.getCargo().getMaterial(), MEAT);
        assertTrue(hunterHut.isWorking());
    }

    @Test
    public void testHunterReturnsHomeWithMeat() throws Exception {

        // Start new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the hut with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the hunter hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        var hunter = (Hunter) Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Let the hunter rest
        assertTrue(hunter.isInsideBuilding());

        Utils.fastForward(99, map);

        assertTrue(hunter.isInsideBuilding());

        // Wait for a wild animal to come close to the hut
        var animal = Utils.waitForWildAnimalCloseToPoint(hunterHut.getPosition(), map);

        // Wait for the hunter to reach the wild animal
        Utils.waitForActorsToGetClose(hunter, animal, 2);

        // Wait for the hunter to kill the wild animal
        Utils.fastForward(6, map);

        assertFalse(hunter.isShooting());
        assertFalse(animal.isAlive());

        // Wait for the hunter to reach the dead animal
        assertTrue(hunter.getTarget().equals(animal.getPosition()) || hunter.getPosition().equals(animal.getPosition()));

        if (hunter.getTarget().equals(animal.getPosition())) {
            Utils.fastForwardUntilWorkerReachesPoint(hunter, animal.getPosition());
        }

        assertNotNull(hunter.getCargo());

        // Verify that the hunter walks home with the meat and puts it at the flag
        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());
        assertTrue(hunterHut.isWorking());
        assertNotNull(hunter.getCargo());

        var cargo = hunter.getCargo();

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut.getFlag().getPosition());

        assertNull(hunter.getCargo());
        assertTrue(hunterHut.getFlag().getStackedCargo().contains(cargo));

        // Verify that the hunter goes to the hut
        assertEquals(hunter.getTarget(), hunterHut.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut.getPosition());

        assertEquals(hunter.getPosition(), hunterHut.getPosition());
        assertTrue(hunter.isInsideBuilding());
        assertFalse(hunterHut.isWorking());
    }

    @Test
    public void testHunterWithMeatWaitsForSpaceOnFlag() throws Exception {

        // Start new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the hut with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the hunter hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        var hunter = (Hunter) Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Let the hunter rest
        assertTrue(hunter.isInsideBuilding());

        Utils.fastForward(99, map);

        assertTrue(hunter.isInsideBuilding());

        // Wait for a wild animal to come close to the hut
        var animal = Utils.waitForWildAnimalCloseToPoint(hunterHut.getPosition(), map);

        // Wait for the hunter to reach the wild animal
        Utils.waitForActorsToGetClose(hunter, animal, 2);

        // Wait for the hunter to kill the wild animal
        Utils.fastForward(6, map);

        assertFalse(hunter.isShooting());
        assertFalse(animal.isAlive());

        // Wait for the hunter to reach the dead animal
        assertTrue(hunter.getTarget().equals(animal.getPosition()) || hunter.getPosition().equals(animal.getPosition()));

        if (hunter.getTarget().equals(animal.getPosition())) {
            Utils.fastForwardUntilWorkerReachesPoint(hunter, animal.getPosition());
        }

        assertNotNull(hunter.getCargo());

        // Fill the flag with cargos and block delivery to the headquarters
        Utils.deliverCargos(hunterHut.getFlag(), FLOUR, 8);

        map.removeRoad(road0);

        // Verify that the hunter walks close to the flag and then waits because it's full
        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());
        assertTrue(hunterHut.isWorking());
        assertNotNull(hunter.getCargo());

        Utils.waitForWorkerToStopWalking(hunter);

        var point = hunter.getPosition();

        for (int i = 0; i < 200; i++) {
            assertEquals(hunter.getPosition(), point);
            assertFalse(hunter.isTraveling());

            map.stepTime();
        }

        // Verify that the hunter goes to the flag and leaves the meat when there is space
        var road1 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        Utils.waitForFlagToHaveAmountStackedCargo(hunterHut.getFlag(), 7);

        map.stepTime();

        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());

        var cargo = hunter.getCargo();

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut.getFlag().getPosition());

        assertNull(hunter.getCargo());
        assertTrue(hunterHut.getFlag().getStackedCargo().contains(cargo));

        // Verify that the hunter goes to the hut
        assertEquals(hunter.getTarget(), hunterHut.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut.getPosition());

        assertEquals(hunter.getPosition(), hunterHut.getPosition());
        assertTrue(hunter.isInsideBuilding());
        assertFalse(hunterHut.isWorking());
    }

    @Test
    public void testHunterProductivityGoesDownWhenWaitingOutsideForSpaceOnFlag() throws Exception {

        // Start new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the hut with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the hunter hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        var hunter = (Hunter) Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Surround the hunter hut with wild animals
        for (var point : Utils.getAreaInsideHexagon(5, hunterHut.getPosition())) {
            if (map.isWithinMap(point) && !map.isBuildingAtPoint(point) && !map.isFlagAtPoint(point) && !map.isRoadAtPoint(point)) {
                map.placeWildAnimal(point);
            }
        }

        // Wait for the hunter to reach full productivity
        Utils.waitForBuildingToHaveProductivity(hunterHut, 100);

        // Wait for the hunter to have meat and be walking to put it on the flag
        for (int i = 0; i < 20_000; i++) {
            if (hunter.getCargo() != null &&
                    hunter.getTarget().equals(hunterHut.getFlag().getPosition()) &&
                    (Math.abs(hunter.getPosition().x - hunterHut.getFlag().getPosition().x) > 2 ||
                    Math.abs(hunter.getPosition().y - hunterHut.getFlag().getPosition().y) > 1)) {
                break;
            }
        }

        assertNotNull(hunter.getCargo());
        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());
        assertTrue(Math.abs(hunter.getPosition().x - hunterHut.getFlag().getPosition().x) > 2 ||
                Math.abs(hunter.getPosition().y - hunterHut.getFlag().getPosition().y) > 1);

        // Fill the flag with cargos and block delivery to the headquarters
        Utils.deliverCargos(hunterHut.getFlag(), FLOUR, 8);

        map.removeRoad(road0);

        // Wait for the hunter to walk close to the flag and then wait because it's full
        assertEquals(hunter.getTarget(), hunterHut.getFlag().getPosition());
        assertTrue(hunterHut.isWorking());
        assertNotNull(hunter.getCargo());

        Utils.waitForWorkerToStopWalking(hunter);

        var point = hunter.getPosition();

        for (int i = 0; i < 200; i++) {
            assertEquals(hunter.getPosition(), point);
            assertFalse(hunter.isTraveling());

            map.stepTime();
        }

        // Verify that the productivity goes down
        for (int i = 0; i < 1_000; i++) {
            if (hunterHut.getProductivity() < 100) {
                break;
            }

            map.stepTime();
        }

        assertTrue(hunterHut.getProductivity() < 100);
    }


    @Test
    public void testHunterProductivityGoesDownWhenWaitingInsideForSpaceOnFlag() throws Exception {

        // Start new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the hut with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the hunter hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        var hunter = (Hunter) Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Surround the hunter hut with wild animals
        for (var point : Utils.getAreaInsideHexagon(5, hunterHut.getPosition())) {
            if (map.isWithinMap(point) && !map.isBuildingAtPoint(point) && !map.isFlagAtPoint(point) && !map.isRoadAtPoint(point)) {
                map.placeWildAnimal(point);
            }
        }

        // Wait for the hunter to reach full productivity
        Utils.waitForBuildingToHaveProductivity(hunterHut, 100);

        // Wait for the hunter to be inside the hunter hut
        Utils.waitForWorkerToBeInside(hunter);

        // Fill the flag with cargos and make sure they don't get removed
        Utils.deliverCargos(hunterHut.getFlag(), FLOUR, 8);

        map.removeRoad(road0);

        // Verify that the hunter stays inside and that the productivity goes down
        Utils.waitForBuildingToChangeProductivity(hunterHut);
    }

    @Test
    public void testMeatCargoIsDeliveredToMineWhichIsCloserThanHeadquarters() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Remove all food from the headquarters
        Utils.adjustInventoryTo(headquarter, BREAD, 0);
        Utils.adjustInventoryTo(headquarter, MEAT, 0);
        Utils.adjustInventoryTo(headquarter, FISH, 0);

        // Place a small mountain
        var point4 = new Point(10, 4);
        Utils.surroundPointWithMinableMountain(point4, map);

        // Place coal mine
        var coalMine = map.placeBuilding(new CoalMine(player0), point4);

        // Connect the coal mine to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, coalMine.getFlag(), headquarter.getFlag());

        // Wait for the coal mine to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(coalMine);

        Utils.waitForNonMilitaryBuildingToGetPopulated(coalMine);

        // Place the hunter
        var point1 = new Point(14, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the coal mine
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), coalMine.getFlag());

        // Wait for the var hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Wait for the courier on the road between the coal mine and the var hut to have a meat cargo
        Utils.waitForFlagToGetStackedCargo(hunterHut.getFlag(), 1);

        assertEquals(hunterHut.getFlag().getStackedCargo().getFirst().getMaterial(), MEAT);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the coal mine (and not the headquarters)
        assertEquals(hunterHut.getAmount(MEAT), 0);

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), coalMine.getPosition());

        assertEquals(coalMine.getAmount(MEAT), 1);
    }

    @Test
    public void testMeatIsNotDeliveredToStorehouseUnderConstruction() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory
        Utils.clearInventory(headquarter, PLANK, STONE, MEAT);

        // Place storehouse
        var point4 = new Point(10, 4);
        var storehouse = map.placeBuilding(new Storehouse(player0), point4);

        // Connect the storehouse to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter.getFlag());

        // Place the var hut
        var point1 = new Point(14, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the storehouse
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), storehouse.getFlag());

        // Deliver the needed material to construct the var hut
        Utils.deliverCargos(hunterHut, PLANK, 2);

        // Wait for the var hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Wait for the courier on the road between the storehouse and the var hut to have a meat cargo
        Utils.waitForFlagToGetStackedCargo(hunterHut.getFlag(), 1);

        assertEquals(hunterHut.getFlag().getStackedCargo().getFirst().getMaterial(), MEAT);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the storehouse's flag so that it can continue to the headquarters
        assertEquals(headquarter.getAmount(MEAT), 0);
        assertEquals(hunterHut.getAmount(MEAT), 0);
        assertFalse(storehouse.needsMaterial(MEAT));
        assertTrue(storehouse.isUnderConstruction());

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), storehouse.getFlag().getPosition());

        assertEquals(storehouse.getFlag().getStackedCargo().size(), 1);
        assertTrue(storehouse.getFlag().getStackedCargo().getFirst().getMaterial().equals(MEAT));
        assertNull(road0.getCourier().getCargo());
    }

    @Test
    public void testMeatIsNotDeliveredTwiceToBuildingThatOnlyNeedsOne() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Adjust the inventory so that there is no iron
        Utils.clearInventory(headquarter, IRON, MEAT, BREAD, FISH);

        // Place mountain
        var point4 = new Point(10, 4);
        Utils.surroundPointWithMinableMountain(point4, map);

        // Place gold mine
        var goldMine = map.placeBuilding(new GoldMine(player0), point4);

        // Connect the gold mine to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, goldMine.getFlag(), headquarter.getFlag());

        // Wait for the gold mine to get constructed
        Utils.waitForBuildingToBeConstructed(goldMine);

        // Fill up the gold mine so there is only space for one more meat
        Utils.deliverCargo(goldMine, MEAT);

        // Stop production in the gold mine
        goldMine.stopProduction();

        // Place the var hut
        var point1 = new Point(14, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the gold mine
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), goldMine.getFlag());

        // Wait for the var hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Wait for the flag on the road between the gold mine and the var hut to have a meat cargo
        Utils.waitForFlagToGetStackedCargo(hunterHut.getFlag(), 1);

        assertEquals(hunterHut.getFlag().getStackedCargo().getFirst().getMaterial(), MEAT);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that no stone is delivered from the headquarters
        Utils.adjustInventoryTo(headquarter, MEAT, 1);

        assertEquals(goldMine.getCanHoldAmount(MEAT) - goldMine.getAmount(MEAT), 1);
        assertFalse(goldMine.needsMaterial(MEAT));

        for (int i = 0; i < 200; i++) {
            assertNull(headquarter.getWorker().getCargo());

            map.stepTime();
        }

        assertEquals(headquarter.getAmount(MEAT), 1);
    }

    @Test
    public void testHunterGoesBackToStorageWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(8, 8);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(HUNTER);

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getPosition());

        // Verify that the miner is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(HUNTER), amount + 1);
    }

    @Test
    public void testHunterGoesBackOnToStorageOnRoadsIfPossibleWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(8, 8);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Connect the var hut with the headquarter
        map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        // Verify that the worker plans to use the roads
        var firstStep = true;
        for (var point : hunter.getPlannedPath()) {
            if (firstStep) {
                firstStep = false;
                continue;
            }

            assertTrue(map.isRoadAtPoint(point));
        }
    }

    @Test
    public void testProductionInHunterHutCanBeStopped() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(8, 6);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut and the headquarter
        var point2 = new Point(6, 4);
        var point3 = new Point(8, 4);
        var point4 = new Point(9, 5);
        var road0 = map.placeRoad(player0, point2, point3, point4);

        // Finish the var hut
        constructHouse(hunterHut0);

        // Assign a worker to the var hut
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut0);

        assertTrue(hunter.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        assertTrue(hunter.isInsideBuilding());

        // Stop production and verify that no tree is planted
        hunterHut0.stopProduction();

        assertFalse(hunterHut0.isProductionEnabled());

        for (int i = 0; i < 3000; i++) {
            assertTrue(hunter.isInsideBuilding());

            map.stepTime();
        }
    }

    @Test
    public void testProductionInHunterHutCanBeResumed() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(8, 6);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut and the headquarter
        var point2 = new Point(6, 4);
        var point3 = new Point(8, 4);
        var point4 = new Point(9, 5);
        var road0 = map.placeRoad(player0, point2, point3, point4);

        // Finish the var hut
        constructHouse(hunterHut0);

        // Assign a worker to the var hut
        var hunter = new Hunter(player0, map);

        Utils.occupyBuilding(hunter, hunterHut0);

        assertTrue(hunter.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the hunter to leave the var hut
        for (int i = 0; i < 5000; i++) {
            if (!hunter.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(hunter.isInsideBuilding());

        // Wait for the hunter to go back to the var hut
        for (int i = 0; i < 300; i++) {
            if (hunter.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(hunter.isInsideBuilding());

        // Stop production
        hunterHut0.stopProduction();

        for (int i = 0; i < 10000; i++) {
            assertNull(hunter.getCargo());

            map.stepTime();
        }

        // Resume production and verify that the hunter plants trees again
        hunterHut0.resumeProduction();

        assertTrue(hunterHut0.isProductionEnabled());

        for (int i = 0; i < 300; i++) {
            if (!hunter.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(hunter.isInsideBuilding());
    }

    @Test
    public void testAssignedHunterHasCorrectlySetPlayer() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 50, 51);

        // Place headquarter
        var point0 = new Point(15, 15);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(20, 14);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), hunterHut0.getFlag());

        // Wait for hunter to get assigned and leave the headquarter
        var workers = Utils.waitForWorkersOutsideBuilding(Hunter.class, 1, player0);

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

        // Place player 2's headquarter
        var point10 = new Point(70, 70);
        var headquarter2 = map.placeBuilding(new Headquarter(player2), point10);

        // Place player 0's headquarter
        var point0 = new Point(9, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place player 1's headquarter
        var point1 = new Point(45, 5);
        var headquarter1 = map.placeBuilding(new Headquarter(player1), point1);

        // Place fortress for player 0
        var point2 = new Point(21, 9);
        var fortress0 = map.placeBuilding(new Fortress(player0), point2);

        // Finish construction of the fortress
        constructHouse(fortress0);

        // Occupy the fortress
        Utils.occupyMilitaryBuilding(PRIVATE_RANK, fortress0);

        // Place var hut close to the new border
        var point4 = new Point(28, 18);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point4);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        var worker = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Verify that the worker goes back to its own storage when the fortress is torn down
        fortress0.tearDown();

        assertEquals(worker.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testHunterReturnsEarlyIfNextPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place var hut
        var point2 = new Point(14, 4);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point2.upLeft());

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, hunterHut0.getFlag());

        // Wait for the hunter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Hunter.class, 1, player0);

        var hunter = (Hunter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Hunter) {
                hunter = (Hunter) worker;
            }
        }

        assertNotNull(hunter);
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the var has started walking
        assertFalse(hunter.isExactlyAtPoint());

        // Remove the next road
        map.removeRoad(road1);

        // Verify that the hunter continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(hunter, flag0.getPosition());

        assertEquals(hunter.getPosition(), flag0.getPosition());

        // Verify that the hunter returns to the headquarter when it reaches the flag
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getPosition());
    }

    @Test
    public void testHunterContinuesIfCurrentPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place var hut
        var point2 = new Point(14, 4);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point2.upLeft());

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, hunterHut0.getFlag());

        // Wait for the hunter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Hunter.class, 1, player0);

        var hunter = (Hunter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Hunter) {
                hunter = (Hunter) worker;
            }
        }

        assertNotNull(hunter);
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the var has started walking
        assertFalse(hunter.isExactlyAtPoint());

        // Remove the current road
        map.removeRoad(road0);

        // Verify that the hunter continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(hunter, flag0.getPosition());

        assertEquals(hunter.getPosition(), flag0.getPosition());

        // Verify that the hunter continues to the final flag
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut0.getFlag().getPosition());

        // Verify that the hunter goes out to hunter instead of going directly back
        assertNotEquals(hunter.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testHunterReturnsToStorageIfHunterHutIsDestroyed() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place var hut
        var point2 = new Point(14, 4);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point2.upLeft());

        // Connect headquarter and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, hunterHut0.getFlag());

        // Wait for the hunter to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Hunter.class, 1, player0);

        var hunter = (Hunter) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Hunter) {
                hunter = (Hunter) worker;
            }
        }

        assertNotNull(hunter);
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        // Wait for the hunter to reach the first flag
        Utils.fastForwardUntilWorkerReachesPoint(hunter, flag0.getPosition());

        map.stepTime();

        // See that the var has started walking
        assertFalse(hunter.isExactlyAtPoint());

        // Tear down the var hut
        hunterHut0.tearDown();

        // Verify that the hunter continues walking to the next flag
        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut0.getFlag().getPosition());

        assertEquals(hunter.getPosition(), hunterHut0.getFlag().getPosition());

        // Verify that the hunter goes back to storage
        assertEquals(hunter.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testHunterGoesOffroadBackToClosestStorageWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(17, 17);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Place a second storage closer to the var hut
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), storehouse0.getPosition());

        var amount = storehouse0.getAmount(HUNTER);

        Utils.fastForwardUntilWorkerReachesPoint(hunter, storehouse0.getPosition());

        // Verify that the hunter is stored correctly in the headquarter
        assertEquals(storehouse0.getAmount(HUNTER), amount + 1);
    }

    @Test
    public void testHunterReturnsOffroadAndAvoidsBurningStorageWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(17, 17);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Place a second storage closer to the var hut
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(HUNTER);

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getPosition());

        // Verify that the hunter is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(HUNTER), amount + 1);
    }

    @Test
    public void testHunterReturnsOffroadAndAvoidsDestroyedStorageWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(17, 17);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Place a second storage closer to the var hut
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Wait for the storage to burn down
        Utils.waitForBuildingToBurnDown(storehouse0);

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(HUNTER);

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getPosition());

        // Verify that the hunter is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(HUNTER), amount + 1);
    }

    @Test
    public void testHunterReturnsOffroadAndAvoidsUnfinishedStorageWhenHunterHutIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(17, 17);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Occupy the var hut
        Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Place a second storage closer to the var hut
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Destroy the var hut
        var hunter = hunterHut0.getWorker();

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        hunterHut0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarter
        assertFalse(hunter.isInsideBuilding());
        assertEquals(hunter.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(HUNTER);

        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getPosition());

        // Verify that the hunter is stored correctly in the headquarter
        assertEquals(headquarter0.getAmount(HUNTER), amount + 1);
    }

    @Test
    public void testWorkerDoesNotEnterBurningBuilding() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(17, 17);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Place road to connect the headquarter and the var hut
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), hunterHut0.getFlag());

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Wait for a worker to start walking to the building
        var worker = Utils.waitForWorkersOutsideBuilding(Hunter.class, 1, player0).getFirst();

        // Wait for the worker to get to the building's flag
        Utils.fastForwardUntilWorkerReachesPoint(worker, hunterHut0.getFlag().getPosition());

        // Tear down the building
        hunterHut0.tearDown();

        // Verify that the worker goes to the building and then returns to the headquarter instead of entering
        assertEquals(worker.getTarget(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, hunterHut0.getPosition());

        assertEquals(worker.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getPosition());
    }

    @Test
    public void testHunterHutWithoutResourcesHasZeroProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Populate the var hut
        var hunter = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunter);

        // Verify that the productivity is 0% when the var hut doesn't produce anything
        for (int i = 0; i < 500; i++) {
            map.getWildAnimals().clear();

            assertTrue(hunterHut0.getFlag().getStackedCargo().isEmpty());
            assertNull(hunter.getCargo());
            assertEquals(hunterHut0.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testHunterHutWithAbundantResourcesHasFullProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(5, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Populate the var hut
        var hunterHut = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        assertTrue(hunterHut.isInsideBuilding());
        assertEquals(hunterHut.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunterHut);

        // Connect the var hut with the headquarter
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), hunterHut0.getFlag());

        // Place a wild animal on the map
        Utils.putWildAnimalOnOnePoint(map.getPointsWithinRadius(hunterHut0.getPosition(), 4), map);

        // Make the var hut produce meat when wild animals are close by
        for (int i = 0; i < 2000; i++) {
            map.stepTime();

            // Add a new wild animal close to the var hut if there is only one left
            if (map.getWildAnimals().size() < 2) {
                Utils.putWildAnimalOnOnePoint(map.getPointsWithinRadius(hunterHut0.getPosition(), 4), map);
            }

            if (hunterHut0.getProductivity() == 100) {
                break;
            }
        }

        // Verify that the productivity is 100% and stays there
        assertEquals(hunterHut0.getProductivity(), 100);

        for (int i = 0; i < 1000; i++) {

            // Make sure there are two wild animals close to the var hut
            if (map.getWildAnimals().size() < 2) {
                Utils.putWildAnimalOnOnePoint(map.getPointsWithinRadius(hunterHut0.getPosition(), 4), map);
            }

            map.stepTime();

            assertEquals(hunterHut0.getProductivity(), 100);
        }
    }

    @Ignore
    @Test
    public void testHunterHutLosesProductivityWhenResourcesRunOut() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Populate the var hut
        var hunter = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        assertTrue(hunter.isInsideBuilding());
        assertEquals(hunter.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunter);

        // Connect the var hut with the headquarter
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), hunterHut0.getFlag());

        // Put a new wild animal if the current one is gone
        if (map.getWildAnimals().isEmpty()) {
            Utils.putWildAnimalOnOnePoint(map.getPointsWithinRadius(hunterHut0.getPosition(), 4), map);
        }

        // Make the var hut take down wild animals and reach full productivity
        for (int i = 0; i < 5000; i++) {
            map.stepTime();

            // Put a new wild animal if the current one is gone
            if (map.getWildAnimals().size() == 1) {
                Utils.putWildAnimalOnOnePoint(map.getPointsWithinRadius(hunterHut0.getPosition(), 4), map);
            }

            if (hunterHut0.getProductivity() == 100) {
                break;
            }
        }

        assertEquals(hunterHut0.getProductivity(), 100);

        // Wait for the hunter to rest in the house
        for (int i = 0; i < 1000; i++) {
            if (hunter.getCargo() == null &&
                hunter.getPosition().equals(hunterHut0.getFlag().getPosition()) &&
                hunter.getTarget().equals(hunterHut0.getPosition())) {
                break;
            }

            map.stepTime();
        }

        assertNull(hunter.getCargo());
        assertEquals(hunter.getPosition(), hunterHut0.getFlag().getPosition());
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut0.getPosition());

        assertEquals(hunter.getPosition(), hunterHut0.getPosition());

        // Put stones all over the map so there is nowhere to plant trees
        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point1)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point) || map.isStoneAtPoint(point)) {
                continue;
            }

            map.placeStone(point, Stone.StoneType.STONE_1, 7);
        }

        // Verify that the productivity goes down when the hunter can't reach any wild animals
        for (int i = 0; i < 5000; i++) {
            map.stepTime();

            assertEquals(hunter.getPosition(), hunterHut0.getPosition());
        }

        assertEquals(hunterHut0.getProductivity(), 0);
    }

    @Test
    public void testUnoccupiedHunterHutHasNoProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Verify that the unoccupied var hut is unproductive
        for (int i = 0; i < 1000; i++) {
            assertEquals(hunterHut0.getProductivity(), 0);
            assertFalse(hunterHut0.isWorking());

            map.stepTime();
        }
    }

    @Test
    public void testHunterDoesNotGoToUnreachableWildAnimal() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place var hut
        var point26 = new Point(15, 5);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point26);

        // Surround the var hut with water the hunter cannot cross
        var point2 = new Point(15, 7);
        var point3 = new Point(18, 6);
        var point4 = new Point(18, 4);
        var point5 = new Point(15, 3);
        var point6 = new Point(12, 4);
        var point7 = new Point(12, 6);
        Utils.surroundPointWithVegetation(point2, Vegetation.WATER, map);
        Utils.surroundPointWithVegetation(point3, Vegetation.WATER, map);
        Utils.surroundPointWithVegetation(point4, Vegetation.WATER, map);
        Utils.surroundPointWithVegetation(point5, Vegetation.WATER, map);
        Utils.surroundPointWithVegetation(point6, Vegetation.WATER, map);
        Utils.surroundPointWithVegetation(point7, Vegetation.WATER, map);

        // Construct the var hut
        constructHouse(hunterHut0);

        // Put a wild animal on the other side of the water
        var point8 = new Point(15, 9);
        map.placeStone(point8, Stone.StoneType.STONE_1, 7);

        // Occupy the var hut
        var hunter = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Verify that the hunter doesn't try to the wild animal
        for (int i = 0; i < 2000; i++) {
            map.stepTime();

            assertTrue(hunter.isInsideBuilding());
            assertEquals(hunter.getPosition(), hunterHut0.getPosition());
        }
    }

    @Test
    public void testHunterHutCanProduce() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 10);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Finish construction of the var hut
        constructHouse(hunterHut0);

        // Populate the var hut
        var hunter = Utils.occupyBuilding(new Hunter(player0, map), hunterHut0);

        // Verify that the var hut can produce
        assertTrue(hunterHut0.canProduce());
    }

    @Test
    public void testHunterHutReportsCorrectOutput() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(6, 12);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut0);

        // Verify that the reported output is correct
        assertEquals(hunterHut0.getProducedMaterial().length, 1);
        assertEquals(hunterHut0.getProducedMaterial()[0], MEAT);
    }

    @Test
    public void testHunterHutReportsCorrectMaterialsNeededForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(6, 12);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Verify that the reported needed construction material is correct
        assertEquals(hunterHut0.getTypesOfMaterialNeeded().size(), 1);
        assertTrue(hunterHut0.getTypesOfMaterialNeeded().contains(PLANK));
        assertEquals(hunterHut0.getCanHoldAmount(PLANK), 2);

        for (var material : Material.values()) {
            if (material == PLANK) {
                continue;
            }

            assertEquals(hunterHut0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testHunterHutReportsCorrectMaterialsNeededForProduction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(6, 12);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Construct the var hut
        constructHouse(hunterHut0);

        // Verify that the reported needed construction material is correct
        assertEquals(hunterHut0.getTypesOfMaterialNeeded().size(), 0);

        for (var material : Material.values()) {
            assertEquals(hunterHut0.getCanHoldAmount(material), 0);
        }
    }

    @Test
    public void testHunterHutWaitsWhenFlagIsFull() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(16, 6);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the var hut to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(hunterHut);
        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Fill the flag with flour cargos
        Utils.placeCargos(FLOUR, 8, hunterHut.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // Verify that the var hut waits for the flag to get empty and produces nothing
        for (int i = 0; i < 800; i++) {
            assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);
            assertFalse(hunterHut.isWorking());

            map.stepTime();
        }

        // Reconnect the var hut with the headquarter
        var road1 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 800; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(courier.getCargo());
            assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(hunterHut.getFlag().getStackedCargo().size(), 7);

        // Verify that the worker produces a cargo of flour and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(hunterHut.getWorker(), MEAT);
    }

    @Test
    public void testHunterHutDeliversThenWaitsWhenFlagIsFullAgain() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(16, 6);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the var hut to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(hunterHut);
        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Fill the flag with cargos
        Utils.placeCargos(FLOUR, 8, hunterHut.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // The var hut waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        // Reconnect the var hut with the headquarter
        var road1 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 800; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(courier.getCargo());
            assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(hunterHut.getFlag().getStackedCargo().size(), 7);

        // Remove the road
        map.removeRoad(road1);

        // Wait for the hunter to get more meat
        Utils.fastForwardUntilWorkerCarriesCargo(hunterHut.getWorker(), MEAT);

        // Wait for the worker to put the cargo on the flag
        Utils.waitForFlagToGetStackedCargo(hunterHut.getFlag(), 8);

        assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);

        // Verify that the var hut doesn't produce anything because the flag is full
        for (int i = 0; i < 800; i++) {
            assertEquals(hunterHut.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }
    }

    @Test
    public void testWhenMeatDeliveryAreBlockedHunterHutFillsUpFlagAndThenStops() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Place road to connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        // Wait for the var hut to get constructed and occupied
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        Utils.waitForBuildingToBeConstructed(hunterHut0);

        var hunter0 = Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut0);

        assertTrue(hunter0.isInsideBuilding());
        assertEquals(hunter0.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunter0);

        // Add a lot of material to the headquarter for the var hut to consume
        Utils.adjustInventoryTo(headquarter0, WATER, 40);
        Utils.adjustInventoryTo(headquarter0, WHEAT, 40);

        // Block storage of wheat
        headquarter0.blockDeliveryOfMaterial(MEAT);

        // Verify that the var hut puts eight wheats on the flag and then stops
        Utils.waitForFlagToGetStackedCargo(hunterHut0.getFlag(), 8);

        Utils.fastForwardUntilWorkerReachesPoint(hunter0, hunterHut0.getPosition());

        for (int i = 0; i < 300; i++) {
            map.stepTime();

            assertEquals(hunterHut0.getFlag().getStackedCargo().size(), 8);

            if (road0.getCourier().getCargo() != null) {
                assertNotEquals(road0.getCourier().getCargo().getMaterial(), MEAT);
            }
        }
    }

    @Test
    public void testWorkerGoesToOtherStorageWhereStorageIsBlockedAndHunterHutIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place var hut
        var point2 = new Point(18, 6);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point2);

        // Place road to connect the storehouse with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarter with the var hut
        var road1 = map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarter
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the var hut and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, hunterHut0);

        // Add a lot of material to the headquarter for the var hut to consume
        Utils.adjustInventoryTo(headquarter0, WATER, 40);
        Utils.adjustInventoryTo(headquarter0, WHEAT, 40);

        // Wait for the var hut and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, hunterHut0);

        var hunter0 = hunterHut0.getWorker();

        assertEquals(hunter0.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunter0);

        // Verify that the worker goes to the storage when the var hut is torn down
        Utils.waitForWorkerToBeInside(hunter0);

        headquarter0.blockDeliveryOfMaterial(HUNTER);

        hunterHut0.tearDown();

        map.stepTime();

        assertFalse(hunter0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(hunter0, hunterHut0.getFlag().getPosition());

        assertEquals(hunter0.getTarget(), storehouse.getPosition());

        Utils.verifyWorkerWalksToTargetOnRoads(hunter0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(hunter0));
    }

    @Test
    public void testWorkerGoesToOtherStorageOffRoadWhereStorageIsBlockedAndHunterHutIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place var hut
        var point2 = new Point(18, 6);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point2);

        // Place road to connect the storehouse with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarter with the var hut
        var road1 = map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarter
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the var hut and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, hunterHut0);

        // Add a lot of material to the headquarter for the var hut to consume
        Utils.adjustInventoryTo(headquarter0, WATER, 40);
        Utils.adjustInventoryTo(headquarter0, WHEAT, 40);

        // Wait for the var hut and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, hunterHut0);

        var hunter0 = hunterHut0.getWorker();

        assertEquals(hunter0.getHome(), hunterHut0);
        assertEquals(hunterHut0.getWorker(), hunter0);

        // Verify that the worker goes to the storage off-road when the var hut is torn down
        Utils.waitForWorkerToBeInside(hunter0);

        headquarter0.blockDeliveryOfMaterial(HUNTER);

        hunterHut0.tearDown();

        map.removeRoad(road0);

        map.stepTime();

        assertFalse(hunter0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(hunter0, hunterHut0.getFlag().getPosition());

        assertEquals(hunter0.getTarget(), storehouse.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(hunter0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(hunter0));
    }

    @Test
    public void testWorkerGoesOutAndBackInWhenSentOutWithoutBlocking() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, HUNTER, 1);

        assertEquals(headquarter0.getAmount(HUNTER), 1);

        headquarter0.pushOutAll(HUNTER);

        for (int i = 0; i < 10; i++) {
            var worker = Utils.waitForWorkerOutsideBuilding(Hunter.class, player0);

            assertEquals(headquarter0.getAmount(HUNTER), 0);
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

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Verify that worker goes out and in continuously when sent out without being blocked
        Utils.adjustInventoryTo(headquarter0, HUNTER, 1);

        headquarter0.blockDeliveryOfMaterial(HUNTER);
        headquarter0.pushOutAll(HUNTER);

        var worker = Utils.waitForWorkerOutsideBuilding(Hunter.class, player0);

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

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Place road to connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the var hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut0);
        Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut0);

        /* Verify that worker goes out and then walks away and dies when the building is torn down because delivery is
           blocked in the headquarter */
       
        headquarter0.blockDeliveryOfMaterial(HUNTER);

        var worker = hunterHut0.getWorker();

        hunterHut0.tearDown();

        assertEquals(worker.getPosition(), hunterHut0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, hunterHut0.getFlag().getPosition());

        assertEquals(worker.getPosition(), hunterHut0.getFlag().getPosition());
        assertNotNull(worker.getTarget());
        assertNotEquals(worker.getTarget(), hunterHut0.getPosition());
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

        // Place headquarter
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(7, 9);
        var hunterHut0 = map.placeBuilding(new HunterHut(player0), point1);

        // Place road to connect the var hut with the headquarter
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the var hut to get constructed
        Utils.waitForBuildingToBeConstructed(hunterHut0);

        // Wait for a hunter to start walking to the var hut
        var hunter = Utils.waitForWorkerOutsideBuilding(Hunter.class, player0);

        // Wait for the hunter to go past the headquarter's flag
        Utils.fastForwardUntilWorkerReachesPoint(hunter, headquarter0.getFlag().getPosition());

        map.stepTime();

        // Verify that the hunter goes away and dies when the house has been torn down and storage is not possible
        assertEquals(hunter.getTarget(), hunterHut0.getPosition());

        headquarter0.blockDeliveryOfMaterial(HUNTER);

        hunterHut0.tearDown();

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunterHut0.getFlag().getPosition());

        assertEquals(hunter.getPosition(), hunterHut0.getFlag().getPosition());
        assertNotEquals(hunter.getTarget(), headquarter0.getPosition());
        assertFalse(hunter.isInsideBuilding());
        assertNull(hunterHut0.getWorker());
        assertNotNull(hunter.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(hunter, hunter.getTarget());

        assertTrue(hunter.isDead());
    }


    @Test
    public void testCannotEvacuateHunterHut() throws Exception {

        // Start new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarter
        var point0 = new Point(15, 9);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place var hut
        var point1 = new Point(10, 4);
        var hunterHut = map.placeBuilding(new HunterHut(player0), point1);

        // Connect the hut with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, hunterHut.getFlag(), headquarter.getFlag());

        // Wait for the hunter hut to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(hunterHut);

        var hunter = (Hunter) Utils.waitForNonMilitaryBuildingToGetPopulated(hunterHut);

        // Verify that it's not possible to evacuate the hunter hut
        try {
            hunterHut.evacuate();

            fail();
        } catch (InvalidUserActionException e) { }
    }
}

package org.appland.settlers.test.courier;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Sawmill;
import org.appland.settlers.test.Utils;
import org.junit.Test;

import java.util.List;
import java.util.Objects;

import static org.appland.settlers.model.Material.PLANK;
import static org.appland.settlers.model.Material.STONE;
import static org.junit.Assert.*;

public class TestRouting {

    /*
     * Test:
     *  - Cargo rests with no target. It should resume and get sent to a consumer or storehouse when possible
     *
     */

    @Test
    public void testCourierReturnsCargoToHeadquartersBuildingThroughOwnRoadWhenTargetBuildingJustGotTornDown() throws InvalidUserActionException {

        //     S     Hq
        //      F-----F

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters
        var point0 = new Point(15, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Remove planks and stones from the headquarters
        Utils.clearInventory(headquarter0, STONE, PLANK);

        // Place sawmill and connect it to the flag
        var point1 = new Point(19, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter0.getFlag());

        // Wait for the second road to get an assigned courier
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road0);

        // Place a cargo at the flag and wait for the courier to pick it up
        var cargo = Utils.placeCargo(map, PLANK, headquarter0.getFlag(), sawmill);

        Utils.fastForwardUntilWorkerCarriesCargo(courier0, cargo);

        // Wait for the courier to reach the flag of the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        // Tear down the sawmill
        sawmill.tearDown();

        // Wait for the courier to reach the sawmill and discover that it's been torn down
        assertEquals(sawmill.getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getPosition());

        // Verify that the courier goes back to the sawmill's flag
        assertEquals(sawmill.getFlag().getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        assertNotNull(courier0.getCargo());

        // Verify that the courier continues to the headquarters and delivers the cargo
        assertEquals(headquarter0.getPosition(), courier0.getTarget());
        assertEquals(0, headquarter0.getAmount(PLANK));
        assertNotNull(courier0.getCargo());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, headquarter0.getPosition());

        assertNull(courier0.getCargo());
        assertEquals(1, headquarter0.getAmount(PLANK));

        // Verify that the courier goes back to its resting point on its road
        var point3 = new Point(16, 26);

        assertEquals(point3, courier0.getTarget());
        assertNull(courier0.getCargo());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, point3);

        assertNull(courier0.getCargo());
    }

    @Test
    public void testCourierReturnsCargoThroughOwnRoadToFlagTowardsHeadquartersWhenTargetBuildingJustGotTornDown() throws InvalidUserActionException {
        // Hq         S
        //   F -- F -- F

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters and provide enough resources for a mint and its deliveries
        var point0 = new Point(15, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Remove planks and stones from the headquarters
        Utils.clearInventory(headquarter0, STONE, PLANK);

        // Place a flag and a second road from the flag to the sawmill
        var point2 = new Point(20, 26);
        var flag0 = map.placeFlag(player0, point2);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, headquarter0.getFlag());

        // Place sawmill and connect it to the flag
        var point1 = new Point(23, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), flag0);

        // Wait for the second road to get an assigned courier
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road0);

        // Place a cargo at the flag and wait for the courier to pick it up
        var cargo = Utils.placeCargo(map, PLANK, flag0, sawmill);

        Utils.fastForwardUntilWorkerCarriesCargo(courier0, cargo);

        // Wait for the courier to reach the flag of the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        // Tear down the sawmill
        sawmill.tearDown();

        // Wait for the courier to reach the sawmill and discover that it's been torn down
        assertEquals(sawmill.getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getPosition());

        // Verify that the courier goes back to the sawmill's flag
        assertEquals(sawmill.getFlag().getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        assertNotNull(courier0.getCargo());

        // Verify that the courier delivers the cargo to its other flag
        assertEquals(flag0.getPosition(), courier0.getTarget());
        assertNotNull(courier0.getCargo());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, flag0.getPosition());

        assertNull(courier0.getCargo());

        // Verify that the courier goes back to its resting point on its road
        var point3 = new Point(22, 26);

        assertEquals(point3, courier0.getTarget());
        assertNull(courier0.getCargo());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, point3);

        assertNull(courier0.getCargo());
    }

    @Test
    public void testCourierReturnsCargoToHeadquartersWithoutGoingThroughOwnRoadWhenTargetBuildingJustGotTornDown() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters and provide enough resources for a mint and its deliveries
        var point0 = new Point(15, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Place sawmill and connect it to the headquarters
        var point1 = new Point(11, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter0.getFlag());

        // Place a flag and a second road from the flag to the sawmill
        var point2 = new Point(3, 27);
        var flag0 = map.placeFlag(player0, point2);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill.getFlag());

        // Wait for the second road to get an assigned courier
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road1);

        // Place a cargo at the flag and wait for the courier to pick it up
        var cargo = Utils.placeCargo(map, PLANK, flag0, sawmill);

        Utils.fastForwardUntilWorkerCarriesCargo(courier0, cargo);

        // Wait for the courier to reach the flag of the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        // Tear down the sawmill
        sawmill.tearDown();

        // Wait for the courier to reach the sawmill and discover that it's been torn down
        assertEquals(sawmill.getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getPosition());

        // Verify that the courier goes back to the sawmill's flag and returns the cargo to the headquarters by placing it at the flag
        assertNotNull(courier0.getCargo());
        assertEquals(sawmill.getFlag().getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        assertNull(courier0.getCargo());

        // Verify that the courier goes back to its resting point on its road
        var point3 = new Point(6, 26);
        var point4 = new Point(8, 26);

        assertTrue(Objects.equals(point3, courier0.getTarget()) || Objects.equals(point4, courier0.getTarget()));
        assertNull(courier0.getCargo());

        if (Objects.equals(point3, courier0.getTarget())) {
            Utils.fastForwardUntilWorkerReachesPoint(courier0, point3);
        } else {
            Utils.fastForwardUntilWorkerReachesPoint(courier0, point4);
        }

        assertNull(courier0.getCargo());
    }

    @Test
    public void testCourierPutsCargoOnFlagWhenTargetJustGotTornDownAndThereIsNoStorehouseToReturnItTo() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters and provide enough resources for a mint and its deliveries
        var point0 = new Point(15, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Place sawmill and connect it to the headquarters
        var point1 = new Point(11, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter0.getFlag());

        // Place a flag and a second road from the flag to the sawmill
        var point2 = new Point(3, 27);
        var flag0 = map.placeFlag(player0, point2);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill.getFlag());

        // Wait for the second road to get an assigned courier
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road1);

        // Place a cargo at the flag and wait for the courier to pick it up
        var cargo = Utils.placeCargo(map, PLANK, flag0, sawmill);

        Utils.fastForwardUntilWorkerCarriesCargo(courier0, cargo);

        // Wait for the courier to reach the flag of the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        // Tear down the sawmill
        sawmill.tearDown();

        // Remove the road between the sawmill and the headquarters to make it impossible to return the cargo to the storehouse
        map.removeRoad(road0);

        // Wait for the courier to reach the sawmill and discover that it's been torn down
        assertEquals(sawmill.getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getPosition());

        // Verify that the courier goes back to the sawmill's flag and drops the cargo there
        assertNotNull(courier0.getCargo());
        assertEquals(sawmill.getFlag().getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        assertNull(courier0.getCargo());
        assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));

        // Verify that the cargo doesn't get delivered to the headquarters because delivery there is blocked and the
        // courier goes back to its idle point
        var point3 = new Point(6, 26);
        var point4 = new Point(8, 26);

        assertTrue(Objects.equals(point3, courier0.getTarget()) || Objects.equals(point4, courier0.getTarget()));

        Utils.fastForwardUntil(
                map,
                () -> Objects.equals(courier0.getPosition(), point3) || Objects.equals(courier0.getPosition(), point4),
                () -> {
                    assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));
                    assertNull(courier0.getCargo());
                }
        );

        courier0.isIdle();
        assertNull(courier0.getCargo());
        assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));
    }

    @Test
    public void testCourierDiscardsCargoWhenTargetJustGotTornDownAndTheStorehouseBlocksTheCargo() throws InvalidUserActionException {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters and provide enough resources for a mint and its deliveries
        var point0 = new Point(15, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Place sawmill and connect it to the headquarters
        var point1 = new Point(11, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point1);
        var road0 = map.placeAutoSelectedRoad(player0, sawmill.getFlag(), headquarter0.getFlag());

        // Place a flag and a second road from the flag to the sawmill
        var point2 = new Point(3, 27);
        var flag0 = map.placeFlag(player0, point2);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill.getFlag());

        // Wait for the second road to get an assigned courier
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road1);

        // Place a cargo at the flag and wait for the courier to pick it up
        var cargo = Utils.placeCargo(map, PLANK, flag0, sawmill);

        Utils.fastForwardUntilWorkerCarriesCargo(courier0, cargo);

        // Wait for the courier to reach the flag of the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        // Tear down the sawmill
        sawmill.tearDown();

        // Block delivery of planks to the headquarters so the cargo can't be returned there
        headquarter0.blockDeliveryOfMaterial(PLANK);

        // Wait for the courier to reach the sawmill and discover that it's been torn down
        assertEquals(sawmill.getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getPosition());

        // Verify that the courier goes back to the sawmill's flag and drops the cargo there
        assertNotNull(courier0.getCargo());
        assertEquals(sawmill.getFlag().getPosition(), courier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(courier0, sawmill.getFlag().getPosition());

        assertNull(courier0.getCargo());
        assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));

        // Verify that the cargo doesn't get delivered to the headquarters because delivery there is blocked and the
        // courier goes back to its idle point
        var point3 = new Point(6, 26);
        var point4 = new Point(8, 26);

        assertTrue(Objects.equals(point3, courier0.getTarget()) || Objects.equals(point4, courier0.getTarget()));

        Utils.fastForwardUntil(
                map,
                () -> Objects.equals(courier0.getPosition(), point3) || Objects.equals(courier0.getPosition(), point4),
                () -> {
                    assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));
                    assertNull(courier0.getCargo());
                }
        );

        courier0.isIdle();
        assertNull(courier0.getCargo());
        assertTrue(sawmill.getFlag().getStackedCargo().contains(cargo));
    }
}

package org.appland.settlers.test.courier;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Mint;
import org.appland.settlers.model.buildings.Sawmill;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.test.Utils;
import org.junit.Test;

import java.util.List;

import static org.appland.settlers.model.Material.COAL;
import static org.appland.settlers.model.Material.WOOD;
import static org.junit.Assert.*;

public class TestRouting {

    @Test
    public void testCourierDoesNotRouteCargoAtFlagOutsideItsAssignedRoadAfterReturningToStorage() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters
        var point0 = new Point(5, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Place a flag between the headquarters and the sawmill
        var point1 = new Point(10, 26);
        var flag0 = map.placeFlag(player0, point1);

        // Place sawmill
        var point2 = new Point(13, 27);
        var sawmill = map.placeBuilding(new Sawmill(player0), point2);

        // Place an unconnected storehouse
        var point3 = new Point(5, 35);
        var storehouse = map.placeBuilding(new Storehouse(player0), point3);

        // Connect the sawmill to the headquarters with two roads
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, sawmill.getFlag());

        assertNotNull(road0);
        assertNotNull(road1);
        assertEquals(headquarter0.getFlag().getPosition(), road0.getStart());
        assertEquals(flag0.getPosition(), road0.getEnd());
        assertEquals(flag0.getPosition(), road1.getStart());
        assertEquals(sawmill.getFlag().getPosition(), road1.getEnd());
        assertNotEquals(headquarter0.getFlag().getPosition(), road1.getStart());
        assertNotEquals(headquarter0.getFlag().getPosition(), road1.getEnd());
        assertFalse(map.arePointsConnectedByRoads(headquarter0.getFlag().getPosition(), storehouse.getPosition()));

        // Wait for the roads to get couriers
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road0);
        var courier1 = Utils.waitForRoadToGetAssignedCourier(road1);

        assertNotNull(courier0);
        assertSame(road0, courier0.getAssignedRoad());
        assertNotNull(courier1);
        assertSame(courier1, road1.getCourier());
        assertSame(road1, courier1.getAssignedRoad());

        // Wait for the sawmill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(sawmill);

        assertTrue(sawmill.isReady());

        var sawmillWorker = Utils.waitForNonMilitaryBuildingToGetPopulated(sawmill);

        assertNotNull(sawmillWorker);
        assertSame(sawmillWorker, sawmill.getWorker());

        // Wait for the courier to pick up a delivery for the sawmill
        Utils.fastForwardUntil(map, () -> courier1.getCargo() != null &&
                courier1.getCargo().getMaterial() == WOOD &&
                courier1.getCargo().getTarget() == sawmill);

        var cargo = courier1.getCargo();

        assertNotNull(cargo);
        assertEquals(WOOD, cargo.getMaterial());
        assertSame(sawmill, cargo.getTarget());
        assertSame(road1, courier1.getAssignedRoad());

        // Wait until the courier reaches the sawmill's flag
        Utils.fastForwardUntilWorkerReachesPoint(courier1, sawmill.getFlag().getPosition());

        assertEquals(sawmill.getFlag().getPosition(), courier1.getPosition());
        assertSame(cargo, courier1.getCargo());
        assertSame(sawmill, cargo.getTarget());

        // Let the courier start walking to the sawmill
        map.stepTime();

        assertEquals(sawmill.getPosition(), courier1.getTarget());
        assertSame(cargo, courier1.getCargo());

        // Tear down the sawmill while the courier is delivering cargo
        sawmill.tearDown();

        assertTrue(sawmill.isBurningDown());
        assertEquals(sawmill.getPosition(), courier1.getTarget());
        assertSame(cargo, courier1.getCargo());

        // Wait until the courier reaches the sawmill
        Utils.fastForwardUntilWorkerReachesPoint(courier1, sawmill.getPosition());

        assertEquals(sawmill.getPosition(), courier1.getPosition());
        assertSame(cargo, courier1.getCargo());
        assertSame(sawmill, cargo.getTarget());

        // Wait until the courier returns to the sawmill's flag and redirects the cargo to storage
        Utils.fastForwardUntilWorkerReachesPoint(courier1, sawmill.getFlag().getPosition());

        assertEquals(sawmill.getFlag().getPosition(), courier1.getPosition());
        assertSame(cargo, courier1.getCargo());
        assertSame(headquarter0, cargo.getTarget());
        assertSame(headquarter0.getPosition(), courier1.getTarget());

        // Wait until the courier returns the cargo to the headquarters
        Utils.fastForwardUntilWorkerReachesPoint(courier1, headquarter0.getPosition());

        assertEquals(headquarter0.getPosition(), courier1.getPosition());
        assertNull(courier1.getCargo());
        assertEquals(headquarter0.getFlag().getPosition(), courier1.getTarget());
        assertSame(road1, courier1.getAssignedRoad());

        // Queue cargo at the headquarters flag and target an unconnected storehouse
        var waitingCargo = new Cargo(WOOD, map);
        headquarter0.getFlag().putCargo(waitingCargo);
        assertSame(headquarter0, waitingCargo.getTarget());

        waitingCargo.setTarget(storehouse);

        assertSame(storehouse, waitingCargo.getTarget());
        assertTrue(headquarter0.getFlag().getStackedCargo().contains(waitingCargo));
        assertFalse(waitingCargo.isPickupPromised());

        // Let the courier reach the headquarters flag through normal game logic
        Utils.fastForwardUntilWorkerReachesPoint(courier1, headquarter0.getFlag().getPosition());

        assertEquals(headquarter0.getFlag().getPosition(), courier1.getPosition());
        assertNull(courier1.getCargo());
        assertTrue(headquarter0.getFlag().getStackedCargo().contains(waitingCargo));
        assertFalse(waitingCargo.isPickupPromised());
    }

    @Test
    public void testCourierCrashesWhenTornDownTargetAndDisconnectedStorageLeaveNoReroute() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 100, 101);

        // Place headquarters and provide enough resources for a mint and its deliveries
        var point0 = new Point(5, 27);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);
        headquarter0.setInitialResources(ResourceLevel.HIGH);

        // Place a flag between the headquarters and the mint
        var point1 = new Point(10, 26);
        var flag0 = map.placeFlag(player0, point1);

        // Place the mint
        var point2 = new Point(13, 27);
        var mint = map.placeBuilding(new Mint(player0), point2);

        // Connect the mint to the headquarters through the intermediate flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);
        var road1 = map.placeAutoSelectedRoad(player0, flag0, mint.getFlag());

        assertNotNull(road0);
        assertNotNull(road1);
        assertEquals(headquarter0.getFlag().getPosition(), road0.getStart());
        assertEquals(flag0.getPosition(), road0.getEnd());
        assertEquals(flag0.getPosition(), road1.getStart());
        assertEquals(mint.getFlag().getPosition(), road1.getEnd());
        assertTrue(map.arePointsConnectedByRoads(mint.getFlag().getPosition(), headquarter0.getPosition()));

        // Wait for both roads to receive couriers
        var courier0 = Utils.waitForRoadToGetAssignedCourier(road0);
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        assertNotNull(courier0);
        assertSame(road0, courier0.getAssignedRoad());
        assertNotNull(courier);
        assertSame(courier, road1.getCourier());
        assertSame(road1, courier.getAssignedRoad());

        // Let the mint be constructed and staffed through normal game logic
        Utils.waitForBuildingToBeConstructed(mint);
        assertTrue(mint.isReady());

        var minter = Utils.waitForNonMilitaryBuildingToGetPopulated(mint);
        assertNotNull(minter);
        assertSame(minter, mint.getWorker());

        // Wait until the road courier carries coal to the mint
        Utils.fastForwardUntil(map, () -> courier.getCargo() != null
                && courier.getCargo().getMaterial() == COAL
                && courier.getCargo().getTarget() == mint, () -> {
                    assertSame(road1, courier.getAssignedRoad());
                    assertTrue(mint.needsMaterial(COAL));
                });

        var cargo = courier.getCargo();

        assertNotNull(cargo);
        assertEquals(COAL, cargo.getMaterial());
        assertSame(mint, cargo.getTarget());
        assertSame(road1, courier.getAssignedRoad());

        // Let the courier leave the mint flag and start walking to the mint
        Utils.fastForwardUntilWorkerReachesPoint(courier, mint.getFlag().getPosition());
        assertEquals(mint.getFlag().getPosition(), courier.getPosition());
        assertSame(cargo, courier.getCargo());
        assertSame(mint, cargo.getTarget());

        map.stepTime();

        assertEquals(mint.getPosition(), courier.getTarget());
        assertSame(cargo, courier.getCargo());

        // Tear down the mint while the courier is on its final delivery leg
        mint.tearDown();

        assertTrue(mint.isBurningDown());
        assertEquals(mint.getPosition(), courier.getTarget());
        assertSame(cargo, courier.getCargo());
        assertSame(mint, cargo.getTarget());

        // Remove the only road connection between the courier and the headquarters storage
        map.removeRoad(road0);

        assertFalse(map.getRoads().contains(road0));
        assertFalse(map.arePointsConnectedByRoads(mint.getFlag().getPosition(), headquarter0.getPosition()));
        assertTrue(headquarter0.isReady());
        assertEquals(1L, player0.getBuildings().stream().filter(Storehouse.class::isInstance).count());

        // The courier reaches the torn-down target and returns to the old mint flag
        Utils.fastForwardUntilWorkerReachesPoint(courier, mint.getPosition());

        assertEquals(mint.getPosition(), courier.getPosition());
        assertEquals(mint.getFlag().getPosition(), courier.getTarget());
        assertSame(cargo, courier.getCargo());
        assertSame(mint, cargo.getTarget());

        // With no connected storage, the courier should safely discard the undeliverable cargo
        Utils.fastForwardUntilWorkerReachesPoint(courier, mint.getFlag().getPosition());

        assertEquals(mint.getFlag().getPosition(), courier.getPosition());
        assertSame(road1, courier.getAssignedRoad());
        assertNull(courier.getCargo());
    }
}

package org.appland.settlers.test.attacks;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.actors.Soldier;
import org.appland.settlers.model.buildings.Barracks;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.test.Utils;
import org.junit.Test;

import java.util.List;

import static org.appland.settlers.model.Material.GENERAL;
import static org.appland.settlers.model.Material.PRIVATE;
import static org.junit.Assert.*;

public class TestReinforcements {

    @Test
    public void testReinforcementArrivesWhenBuildingHasBeenTakenOver() throws InvalidUserActionException {

        // Create player list with two players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var player1 = new Player("Player 1", PlayerColor.GREEN, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0, player1), 100, 101);

        // Place player 0's headquarters
        var point0 = new Point(9, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place player 1's headquarters
        var point1 = new Point(80, 70);
        var headquarter1 = map.placeBuilding(new Headquarter(player1), point1);

        // Set the amount of soldiers for both players
        Utils.setNoReservedSoldiers(headquarter0, headquarter1);

        Utils.clearSoldiersFromInventory(headquarter0, headquarter1);

        Utils.adjustInventoryTo(headquarter0, GENERAL, 1);
        Utils.adjustInventoryTo(headquarter1, PRIVATE, 1);

        // Disable remote defenders for player 1 to make sure it chooses to send reinforcements instead of remote
        // defenders
        player1.setDefenseFromSurroundingBuildings(0);

        // Place barracks for player 1 and wait for it to get constructed and occupied
        var point3 = new Point(21, 15);
        var barracks1 = map.placeBuilding(new Barracks(player1), point3);

        map.placeAutoSelectedRoad(player1, barracks1.getFlag(), headquarter1.getFlag());

        Utils.waitForBuildingToBeConstructed(barracks1);
        Utils.waitForMilitaryBuildingToGetPopulated(barracks1);

        // Let player 0 attack player 1's barracks
        assertTrue(barracks1.isOccupied());
        assertTrue(player0.canAttack(barracks1));

        player0.attack(barracks1, 1, AttackStrength.STRONG);

        var attacker = Utils.waitForSoldierOutsideBuilding(player0);
        Utils.fastForwardUntilWorkerReachesPoint(attacker, barracks1.getFlag().getPosition());
        Utils.waitForSoldierToBeFighting(attacker);

        // Add a soldier to player 1 so it can reinforce the barracks
        var defender = attacker.getOpponent();
        Utils.adjustInventoryTo(headquarter1, PRIVATE, 1);

        Utils.fastForwardUntil(map,
                () -> Utils.findSoldiersOutsideBuilding(player1).stream()
                        .anyMatch(soldier -> !soldier.isDead() && !soldier.equals(defender)));

        var reinforcement = Utils.findSoldiersOutsideBuilding(player1).stream()
                .filter(soldier -> !soldier.isDead() && !soldier.equals(defender))
                .findFirst()
                .orElseThrow();

        assertEquals(barracks1.getPosition(), reinforcement.getTarget());

        // Wait for the building to get taken over
        // -- ensure the reinforcement doesn't reach the building before it's taken over
        Utils.fastForwardUntil(map,
                () -> barracks1.getPlayer().equals(player0),
                () -> assertNotEquals(barracks1.getPosition(), reinforcement.getPosition()));

        // Verify that the reinforcement soldier goes back to the headquarters instead of entering the building
        Utils.waitForWorkerToHaveTarget(map, reinforcement, headquarter1.getPosition());
        Utils.fastForwardUntilWorkerReachesPoint(reinforcement, headquarter1.getPosition());

        assertEquals(player0, barracks1.getPlayer());
        assertEquals(1, barracks1.getNumberOfHostedSoldiers());
        assertFalse(barracks1.getHostedSoldiers().contains(reinforcement));
        assertEquals(1, headquarter1.getAmount(PRIVATE));
    }

    @Test
    public void testReinforcementArrivesWhenBuildingHasBeenTornDown() {

    }

    @Test
    public void testReinforcementArrivesWhenAttackerIsWalkingToTakeOverBuildingAndHasNotYetReachedFlag() {
    }

    @Test
    public void testReinforcementArrivesWhenAttackerIsWalkingToTakeOverBuildingAndHasWalkedExactlyToFlag() {

    }

    @Test
    public void testReinforcementArrivesWhenAttackerIsWalkingToTakeOverBuildingAndHasWalkedPastFlag() {

    }
}

package org.appland.settlers.test.attacks;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.buildings.Barracks;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.test.Utils;
import org.junit.Test;

import java.util.List;
import java.util.Objects;

import static org.appland.settlers.model.Material.GENERAL;
import static org.appland.settlers.model.Material.PRIVATE;
import static org.appland.settlers.model.actors.Rank.GENERAL_RANK;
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
        var point1 = new Point(33, 23);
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
        var point3 = new Point(24, 16);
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

        // Wait for the fight to be close to over
        var defender = attacker.getOpponent();

        Utils.waitForSoldierToBeDying(defender);

        // Add a soldier to player 1 so it can reinforce the barracks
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

        // Verify that the reinforcement doesn't enter the building but instead goes back to the headquarters
        assertEquals(barracks1.getPosition(), reinforcement.getTarget());

        Utils.fastForwardUntil(
                map,
                () -> Objects.equals(reinforcement.getTarget(), headquarter1.getPosition()),
                () -> {
                    assertFalse(reinforcement.isInsideBuilding());
                }
        );

        Utils.fastForwardUntilWorkerReachesPoint(reinforcement, headquarter1.getPosition());

        assertEquals(player0, barracks1.getPlayer());
        assertEquals(1, barracks1.getNumberOfHostedSoldiers());
        assertFalse(barracks1.getHostedSoldiers().contains(reinforcement));
        assertEquals(1, headquarter1.getAmount(PRIVATE));
    }

    @Test
    public void testHeadquartersWaitsToReinforceFortressUntilAttackFails() throws InvalidUserActionException {

        // Create player list with two players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var player1 = new Player("Player 1", PlayerColor.GREEN, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0, player1), 100, 101);

        // Place player 0's headquarters
        var headquarter0 = map.placeBuilding(new Headquarter(player0), new Point(9, 5));

        // Place player 1's headquarters
        var headquarter1 = map.placeBuilding(new Headquarter(player1), new Point(27, 13));

        // Set the amount of soldiers for both players
        Utils.setNoReservedSoldiers(headquarter0, headquarter1);
        Utils.clearSoldiersFromInventory(headquarter0, headquarter1);

        Utils.adjustInventoryTo(headquarter0, PRIVATE, 8);
        Utils.adjustInventoryTo(headquarter1, PRIVATE, 4);
        Utils.adjustInventoryTo(headquarter1, GENERAL, 5);

        // Keep two generals in reserve for the headquarters
        headquarter1.setReservedSoldiers(GENERAL_RANK, 2);

        // Populate the fortress with four privates and leave the generals in the headquarters
        player1.setDefenseFromSurroundingBuildings(7);
        player1.setStrengthOfSoldiersPopulatingBuildings(0);
        player1.setAmountOfSoldiersWhenPopulatingCloseToBorder(4);
        player1.setAmountOfSoldiersWhenPopulatingAwayFromBorder(4);
        player1.setAmountOfSoldiersWhenPopulatingFarFromBorder(4);

        // Place player 1's fortress
        var fortress = map.placeBuilding(new Fortress(player1), new Point(24, 20));

        // Connect the fortress with the headquarters and wait for it to get constructed and occupied
        map.placeAutoSelectedRoad(player1, fortress.getFlag(), headquarter1.getFlag());

        Utils.waitForBuildingToBeConstructed(fortress);
        Utils.waitForMilitaryBuildingToGetPopulated(fortress, 4);

        assertEquals(4, fortress.getHostedSoldiers().size());
        assertTrue(fortress.getHostedSoldiers().stream().allMatch(soldier -> soldier.getRank().toMaterial() == PRIVATE));
        assertEquals(5, headquarter1.getHostedSoldiersWithRank(GENERAL_RANK));
        assertTrue(Utils.findSoldiersOutsideBuilding(player1).isEmpty());

        // Let player 0 attack player 1's headquarters
        assertTrue(player0.canAttack(headquarter1));
        assertEquals(4, fortress.getNumberOfHostedSoldiers());

        player0.attack(headquarter1, 8, AttackStrength.STRONG);

        var attackers = Utils.waitForAliveSoldiersOutsideBuilding(player0, 8);

        assertEquals(8, attackers.size());

        // Wait for the primary attacker to fight a headquarters defender
        var primaryAttacker = Utils.waitForOneOfWorkersToReachPoint(attackers, headquarter1.getFlag().getPosition());
        var homeDefender = Utils.waitForSoldierToBeFightingOpponent(primaryAttacker);

        assertEquals(headquarter1, homeDefender.getHome());

        // Wait for a fortress soldier to leave and defend the headquarters
        var remoteDefenders = Utils.waitForRemoteDefenders(headquarter1, 2);
        assertTrue(remoteDefenders.stream().allMatch(soldier -> fortress.equals(soldier.getHome())));
        assertEquals(2, fortress.getHostedSoldiers().size());

        // Verify that the headquarters does not send a soldier to replenish the fortress during the attack
        Utils.fastForwardUntil(map,
                () -> remoteDefenders.stream().anyMatch(soldier -> soldier.isFighting()),
                () -> assertFalse(Utils.findSoldiersOutsideBuilding(player1).stream()
                        .anyMatch(soldier -> headquarter1.equals(soldier.getHome()) &&
                                fortress.getPosition().equals(soldier.getTarget()))));

        // Wait for the attack to fail
        Utils.fastForwardUntil(map,
                () -> attackers.stream().allMatch(soldier -> soldier.isDead()),
                () -> {
                    if (headquarter1.isUnderAttack()) {
                        assertFalse(Utils.findSoldiersOutsideBuilding(player1).stream()
                                .anyMatch(soldier -> headquarter1.equals(soldier.getHome()) &&
                                        fortress.getPosition().equals(soldier.getTarget())));
                    }
                });

        assertEquals(player1, headquarter1.getPlayer());
        assertTrue(remoteDefenders.stream().allMatch(soldier -> soldier.isDead()));
        assertFalse(headquarter1.isUnderAttack());

        // After the attack fails, the headquarters sends generals to replace the fallen fortress defenders
        Utils.waitForBuildingToHaveHostedSoldiers(fortress, 4);

        assertEquals(4, fortress.getHostedSoldiers().size());
        assertEquals(2, fortress.getHostedSoldiers().stream()
                .filter(soldier -> soldier.getRank().toMaterial() == GENERAL)
                .count());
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

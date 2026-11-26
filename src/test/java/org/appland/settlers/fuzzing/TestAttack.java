package org.appland.settlers.fuzzing;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.Material;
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
import java.util.Objects;

import static org.appland.settlers.model.Material.*;
import static org.junit.Assert.*;

public class TestAttack {

    @Test
    public void testEvacuatedSoldierWhereNowhereToGoWandersAroundAimlesslyOffroadUntilItHasSomewhereToGo() throws Exception {

        // Create player list and game map
        var player = new Player("Player", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player), 100, 101);

        // Place the player's headquarters and barracks
        var headquarter = map.placeBuilding(new Headquarter(player), new Point(5, 5));
        var barracks = map.placeBuilding(new Barracks(player), new Point(6, 12));

        // Set the headquarters to only have one soldier
        Utils.clearSoldiersFromInventory(headquarter);
        Utils.adjustInventoryTo(headquarter, PRIVATE, 1);

        // Connect the barracks to the headquarters
        map.placeAutoSelectedRoad(player, barracks.getFlag(), headquarter.getFlag());

        // Wait for the barracks to finish construction and receive a soldier from the headquarters
        Utils.fastForwardUntilBuildingIsConstructed(barracks);
        Utils.fastForwardUntil(map, () -> barracks.getNumberOfHostedSoldiers() > 0);
        assertTrue(barracks.getNumberOfHostedSoldiers() > 0);

        // Evacuate the headquarters and barracks so the barracks soldier returns to storage
        headquarter.blockDeliveryOfMaterial(PRIVATE);
        headquarter.blockDeliveryOfMaterial(Material.PRIVATE_FIRST_CLASS);
        headquarter.blockDeliveryOfMaterial(Material.SERGEANT);
        headquarter.blockDeliveryOfMaterial(Material.OFFICER);
        headquarter.blockDeliveryOfMaterial(Material.GENERAL);
        assertEquals(1, barracks.getNumberOfHostedSoldiers());
        assertEquals(
                0,
                map.getWorkers().stream()
                .filter(w -> w instanceof Soldier && !w.isInsideBuilding())
                .count());

        barracks.evacuate();

        // Verify that the soldier is evacuated
        var soldier0 = Utils.waitForSoldierOutsideBuilding(player);

        // Verify that the soldier walks around aimlessly offroad, does not enter the headquarters, and stays alive
        var hasBeenOffroad = false;

        for (int i = 0; i < 2_00; i++) {
            assertNotNull(soldier0.getTarget());
            assertNotEquals(headquarter.getPosition(), soldier0.getTarget());

            if (!map.isRoadAtPoint(soldier0.getPosition())) {
                hasBeenOffroad = true;
            }

            Utils.fastForwardUntilWorkerReachesPoint(soldier0, soldier0.getTarget());
        }

        assertTrue(hasBeenOffroad);

        // Verify that the soldier goes to the headquarters when the blockage is removed
        headquarter.allowDeliveryOfMaterial(PRIVATE);
        headquarter.allowDeliveryOfMaterial(PRIVATE_FIRST_CLASS);
        headquarter.allowDeliveryOfMaterial(SERGEANT);
        headquarter.allowDeliveryOfMaterial(OFFICER);
        headquarter.allowDeliveryOfMaterial(GENERAL);

        if (soldier0.getTarget() != null && !Objects.equals(soldier0.getTarget(), headquarter.getPosition())) {
            Utils.fastForwardUntilWorkerReachesPoint(soldier0, soldier0.getTarget());
        }

        assertEquals(headquarter.getPosition(), soldier0.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(soldier0, headquarter.getPosition());

        assertEquals(0, Utils.countAliveSoldiersOutsideForPlayer(player));
    }
}

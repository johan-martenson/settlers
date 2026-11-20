package org.appland.settlers.test.quota;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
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
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static org.junit.Assert.fail;

public class TestInvalidBuildings {

    private static final Set<Class<? extends Building>> BUILDINGS = Set.of(
            Fortress.class,
            Bakery.class,
            Fishery.class,
            GraniteMine.class,
            Farm.class,
            IronMine.class,
            LookoutTower.class,
            Sawmill.class,
            Mint.class,
            Armory.class,
            Mill.class,
            DonkeyFarm.class,
            Catapult.class,
            Storehouse.class,
            Shipyard.class,
            Barracks.class,
            SlaughterHouse.class,
            Brewery.class,
            Woodcutter.class,
            HunterHut.class,
            Metalworks.class,
            CoalMine.class,
            Well.class,
            GuardHouse.class,
            GoldMine.class,
            WatchTower.class,
            ForesterHut.class,
            PigFarm.class,
            Quarry.class,
            IronSmelter.class
    );
    private static final Set<Class<? extends Building>> COAL_USERS = Set.of(IronSmelter.class, Mint.class, Armory.class);
    private static final Set<Class<? extends Building>> IRON_USERS = Set.of(Armory.class, Metalworks.class);
    private static final Set<Class<? extends Building>> WHEAT_USERS = Set.of(Mill.class, DonkeyFarm.class, PigFarm.class, Brewery.class);
    private static final Set<Class<? extends Building>> WATER_USERS = Set.of(Bakery.class, DonkeyFarm.class, PigFarm.class, Brewery.class);
    private static final Set<Class<? extends Building>> FOOD_USERS = Set.of(CoalMine.class, IronMine.class, GraniteMine.class, GoldMine.class);

    @Test
    public void testSetCoalAllocationForNonCoalUser() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Verify that setting coal allocation for any non-coal user is invalid
        for (var buildingType : BUILDINGS) {
            if (COAL_USERS.contains(buildingType)) {
                continue;
            }

            try {
                player0.setCoalQuota(buildingType, 5);

                fail();
            } catch (InvalidUserActionException e) { }
        }
    }


    @Test
    public void testSetWaterAllocationForNonCoalUser() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Verify that setting coal allocation for any non-coal user is invalid
        for (var buildingType : BUILDINGS) {
            if (WATER_USERS.contains(buildingType)) {
                continue;
            }

            try {
                player0.setWaterQuota(buildingType, 5);

                fail();
            } catch (InvalidUserActionException e) { }
        }
    }

    @Test
    public void testSetIronAllocationForNonCoalUser() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Verify that setting coal allocation for any non-coal user is invalid
        for (var buildingType : BUILDINGS) {
            if (IRON_USERS.contains(buildingType)) {
                continue;
            }

            try {
                player0.setIronBarQuota(buildingType, 5);

                fail();
            } catch (InvalidUserActionException e) { }
        }
    }

    @Test
    public void testSetFoodAllocationForNonCoalUser() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Verify that setting coal allocation for any non-coal user is invalid
        for (var buildingType : BUILDINGS) {
            if (FOOD_USERS.contains(buildingType)) {
                continue;
            }

            try {
                player0.setFoodQuota(buildingType, 5);

                fail();
            } catch (InvalidUserActionException iuae) { }
        }
    }

    @Test
    public void testSetWheatAllocationForNonCoalUser() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Verify that setting coal allocation for any non-coal user is invalid
        for (var buildingType : BUILDINGS) {
            if (WHEAT_USERS.contains(buildingType)) {
                continue;
            }

            try {
                player0.setWheatQuota(buildingType, 5);

                fail();
            } catch (InvalidUserActionException iuae) { }
        }
    }
}

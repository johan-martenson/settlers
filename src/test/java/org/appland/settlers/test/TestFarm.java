package org.appland.settlers.test;

import org.appland.settlers.assets.Nation;
import org.appland.settlers.model.Crop;
import org.appland.settlers.model.DecorationType;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.Size;
import org.appland.settlers.model.Stone;
import org.appland.settlers.model.Tree;
import org.appland.settlers.model.actors.Courier;
import org.appland.settlers.model.actors.Farmer;
import org.appland.settlers.model.actors.Forester;
import org.appland.settlers.model.buildings.Farm;
import org.appland.settlers.model.buildings.ForesterHut;
import org.appland.settlers.model.buildings.Fortress;
import org.appland.settlers.model.buildings.Headquarter;
import org.appland.settlers.model.buildings.Mill;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.model.buildings.Woodcutter;
import org.junit.Ignore;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import static org.appland.settlers.model.Crop.GrowthState.*;
import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.actors.Rank.PRIVATE_RANK;
import static org.junit.Assert.*;

/**
 *
 * @author johan
 */
public class TestFarm {

    /**
     * TODO:
     *  - Test flag gets full while harvesting is ongoing
     *  - Test production measurement while farmer is waiting/planting
     *  - Test production measurement while farmer is waiting after having harvested
     *  - Test wait when crop was up/down left/right from flag
     *  - Test wait when crop was directly up/down of flag
     *  - Test what farmer does when flag is blocked. How much does it keep planting?
     */

    @Test
    public void testFarmOnlyNeedsThreePlanksAndThreeStonesForConstruction() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place farm
        var point22 = new Point(6, 12);
        var farm0 = map.placeBuilding(new Farm(player0), point22);

        // Deliver three plank and three stone
        Utils.deliverCargos(farm0, PLANK, 3);
        Utils.deliverCargos(farm0, STONE, 3);

        // Assign builder
        Utils.assignBuilder(farm0);

        // Verify that this is enough to construct the farm
        for (int i = 0; i < 200; i++) {
            assertTrue(farm0.isUnderConstruction());

            map.stepTime();
        }

        assertTrue(farm0.isReady());
    }

    @Test
    public void testFarmCannotBeConstructedWithTooFewPlanks() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place farm
        var point22 = new Point(6, 12);
        var farm0 = map.placeBuilding(new Farm(player0), point22);

        // Deliver two plank and three stone
        Utils.deliverCargos(farm0, PLANK, 2);
        Utils.deliverCargos(farm0, STONE, 3);

        // Assign builder
        Utils.assignBuilder(farm0);

        // Verify that this is not enough to construct the farm
        for (int i = 0; i < 500; i++) {
            assertTrue(farm0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(farm0.isReady());
    }

    @Test
    public void testFarmCannotBeConstructedWithTooFewStones() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point21 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point21);

        // Place farm
        var point22 = new Point(6, 12);
        var farm0 = map.placeBuilding(new Farm(player0), point22);

        // Deliver three planks and two stones
        Utils.deliverCargos(farm0, PLANK, 3);
        Utils.deliverCargos(farm0, STONE, 2);

        // Assign builder
        Utils.assignBuilder(farm0);

        // Verify that this is not enough to construct the farm
        for (int i = 0; i < 500; i++) {
            assertTrue(farm0.isUnderConstruction());

            map.stepTime();
        }

        assertFalse(farm0.isReady());
    }

    @Test
    public void testPlaceCrop() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 10, 11);

        // Place crop
        var point0 = new Point(3, 3);
        var crop = map.placeCrop(point0, Crop.CropType.TYPE_1);

        assertNotNull(crop);
        assertTrue(map.isCropAtPoint(point0));
    }

    @Test
    public void testCropGrowsOverTime() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 10, 11);

        // Place crop
        var point0 = new Point(3, 3);
        var crop = map.placeCrop(point0, Crop.CropType.TYPE_1);

        assertEquals(crop.getGrowthState(), JUST_PLANTED);

        Utils.fastForward(199, map);

        assertEquals(crop.getGrowthState(), JUST_PLANTED);

        map.stepTime();

        assertEquals(crop.getGrowthState(), Crop.GrowthState.SMALL);

        Utils.fastForward(199, map);

        assertEquals(crop.getGrowthState(), Crop.GrowthState.SMALL);

        map.stepTime();

        assertEquals(crop.getGrowthState(), Crop.GrowthState.ALMOST_GROWN);

        Utils.fastForward(199, map);

        assertEquals(crop.getGrowthState(), Crop.GrowthState.ALMOST_GROWN);

        map.stepTime();

        assertEquals(crop.getGrowthState(), Crop.GrowthState.FULL_GROWN);
    }

    @Test
    public void testUnfinishedFarmNeedsNoFarmer() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        assertTrue(farm.isPlanned());
        assertFalse(farm.needsWorker());
    }

    @Test
    public void testFinishedFarmNeedsFarmer() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(15, 15);
        map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        Utils.constructHouse(farm);

        assertTrue(farm.isReady());
        assertTrue(farm.needsWorker());
    }

    @Test
    public void testFarmerIsAssignedToFinishedFarm() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Finish the farm
        Utils.constructHouse(farm);

        // Run game logic twice, once to place courier and once to place forester
        Utils.fastForward(2, map);

        // Verify that there was a farmer added
        assertTrue(map.getWorkers().size() >= 3);

        Utils.verifyListContainsWorkerOfType(map.getWorkers(), Farmer.class);
    }

    @Test
    public void testFarmerIsNotASoldier() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Finish the forester hut
        Utils.constructHouse(farm);

        // Run game logic twice, once to place courier and once to place forester
        Utils.fastForward(2, map);

        // Wait for a farm to walk out
        var farmer0 = Utils.waitForWorkerOutsideBuilding(Farmer.class, player0);

        assertNotNull(farmer0);
        assertFalse(farmer0.isSoldier());
    }

    @Test
    public void testFarmerIsCreatedFromScythe() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Remove all farmers from the headquarters and add one scythe
        Utils.adjustInventoryTo(headquarter, FARMER, 0);
        Utils.adjustInventoryTo(headquarter, Material.SCYTHE, 1);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Finish the forester hut
        Utils.constructHouse(farm);

        // Run game logic twice, once to place courier and once to place forester
        Utils.fastForward(2, map);

        // Verify that there was a farmer added
        assertTrue(map.getWorkers().size() >= 3);

        Utils.verifyListContainsWorkerOfType(map.getWorkers(), Farmer.class);
    }

    @Test
    public void testFarmerRestsInFarmThenLeaves() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Construct house
        Utils.constructHouse(farm);

        // Occupy the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm);

        assertTrue(farmer.isInsideBuilding());

        // Run the game logic 99 times and make sure the forester stays in the hut
        for (int i = 0; i < 99; i++) {
            assertTrue(farmer.isInsideBuilding());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());

        // Step once and make sure the forester goes out of the hut
        map.stepTime();

        assertFalse(farmer.isInsideBuilding());
    }

    @Test
    public void testFarmerGoesOutViaFlag() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Construct the house
        Utils.constructHouse(farm);

        // Occupy the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm);

        assertTrue(farmer.isInsideBuilding());

        // Run the game logic 99 times and make sure the forester stays in the hut
        for (int i = 0; i < 99; i++) {
            assertTrue(farmer.isInsideBuilding());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());

        // Step once and make sure the forester goes out of the hut
        map.stepTime();

        assertFalse(farmer.isInsideBuilding());

        // Verify that the farmer goes out via the flag
        assertTrue(farmer.getPlannedPath().contains(farm.getFlag().getPosition()));
    }

    @Test
    public void testFarmerPlantsWhenThereAreFreeSpotsAndNothingToHarvest() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Occupy the farm
        var farmer = Utils.occupyBuilding(new Farmer(player0, map), farm);

        assertTrue(farmer.isInsideBuilding());

        // Let the farmer rest
        Utils.fastForward(99, map);

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farm.isWorking());

        // Step once and make sure the farmer goes out of the farm
        map.stepTime();

        assertFalse(farmer.isInsideBuilding());
        assertTrue(farm.isWorking());

        var point = farmer.getTarget();

        assertTrue(farmer.isTraveling());

        // Let the farmer reach the spot and start to plant
        Utils.fastForwardUntilWorkersReachTarget(farmer);

        assertTrue(farmer.isArrived());
        assertTrue(farmer.isAt(point));
        assertTrue(farmer.isPlanting());

        for (int i = 0; i < 19; i++) {
            assertTrue(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isPlanting());
        assertFalse(map.isCropAtPoint(point));

        map.stepTime();

        // Verify that the farmer stopped planting and there is a crop
        assertFalse(farmer.isPlanting());
        assertTrue(map.isCropAtPoint(point));
        assertNull(farmer.getCargo());
        assertEquals(map.getCropAtPoint(point).getGrowthState(), JUST_PLANTED);
    }

    @Test
    public void testFarmerReturnsViaFlagAfterPlanting() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Assign a farmer to the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm);

        assertTrue(farmer.isInsideBuilding());

        // Wait for the farmer to rest
        Utils.fastForward(99, map);

        assertTrue(farmer.isInsideBuilding());

        // Step once to let the farmer go out to plant
        map.stepTime();

        assertFalse(farmer.isInsideBuilding());

        var point = farmer.getTarget();

        assertTrue(farmer.isTraveling());

        // Let the farmer reach the intended spot and start to plant
        Utils.fastForwardUntilWorkersReachTarget(farmer);

        assertTrue(farmer.isArrived());
        assertTrue(farmer.isAt(point));
        assertTrue(farmer.isPlanting());

        // Wait for the farmer to plant
        Utils.fastForward(19, map);

        assertTrue(farmer.isPlanting());
        assertFalse(map.isCropAtPoint(point));

        map.stepTime();

        // Verify that the farmer stopped planting and is walking back to the farm
        assertFalse(farmer.isPlanting());
        assertTrue(map.isCropAtPoint(point));
        assertTrue(farmer.isTraveling());
        assertEquals(farmer.getTarget(), farm.getPosition());
        assertTrue(farmer.getPlannedPath().contains(farm.getFlag().getPosition()));

        Utils.fastForwardUntilWorkersReachTarget(farmer);

        assertTrue(farmer.isArrived());
        assertTrue(farmer.isInsideBuilding());
        assertFalse(farm.isWorking());
    }

    @Test
    public void testFarmerHarvestsAndDeliversCropToFlag() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place crop
        var crop = map.placeCrop(point3.upRight().upRight(), Crop.CropType.TYPE_1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Wait for the crop to grow
        Utils.fastForwardUntilCropIsGrown(crop, map);

        // Assign a farmer to the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm);

        assertTrue(farmer.isInsideBuilding());

        // Wait for the farmer to rest
        Utils.fastForward(99, map);

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farm.isWorking());

        // Step once to let the farmer go out to harvest
        map.stepTime();

        assertFalse(farmer.isInsideBuilding());
        assertTrue(farm.isWorking());

        var point = farmer.getTarget();

        assertTrue(farmer.isTraveling());
        assertEquals(point, crop.getPosition());

        // Let the farmer reach the crop and start harvesting
        Utils.fastForwardUntilWorkersReachTarget(farmer);

        assertTrue(farmer.isArrived());
        assertTrue(farmer.isAt(point));
        assertTrue(farmer.isHarvesting());
        assertFalse(farmer.isPlanting());

        for (int i = 0; i < 19; i++) {
            assertFalse(farmer.isPlanting());
            assertTrue(farmer.isHarvesting());

            map.stepTime();
        }

        assertTrue(farmer.isHarvesting());
        assertTrue(map.isCropAtPoint(point));
        assertNull(farmer.getCargo());

        map.stepTime();

        // Verify that the farmer harvested successfully
        assertFalse(farmer.isHarvesting());
        assertEquals(crop.getGrowthState(), HARVESTED);
        assertNotNull(farmer.getCargo());
        assertEquals(farmer.getCargo().getMaterial(), WHEAT);

        // Verify that the farmer delivers the wheat cargo to the flag
        assertEquals(farmer.getTarget(), farm.getFlag().getPosition());
        assertNotNull(farmer.getCargo());
        assertEquals(farm.getFlag().getStackedCargo().size(), 0);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm.getFlag().getPosition());

        assertNull(farmer.getCargo());
        assertEquals(farm.getFlag().getStackedCargo().size(), 1);

        // Verify that the farmer goes back to the farm from the flag
        assertEquals(farmer.getTarget(), farm.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm.getPosition());

        assertTrue(farmer.isInsideBuilding());
    }

    @Test
    public void testWheatCargoIsDeliveredToMillWhichIsCloserThanHeadquarters() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point3 = new Point(6, 4);
        var headquarter = map.placeBuilding(new Headquarter(player0), point3);

        // Remove all wheat from the headquarters
        Utils.adjustInventoryTo(headquarter, WHEAT, 0);

        // Place mill
        var point4 = new Point(10, 4);
        var mill = map.placeBuilding(new Mill(player0), point4);

        // Connect the mill to the headquarters
        var road2 = map.placeAutoSelectedRoad(player0, mill.getFlag(), headquarter.getFlag());

        // Wait for the mill to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(mill);

        Utils.waitForNonMilitaryBuildingToGetPopulated(mill);

        // Place the farm
        var point1 = new Point(14, 4);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm with the mill
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), mill.getFlag());

        // Wait for the farm to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(farm);

        Utils.waitForNonMilitaryBuildingToGetPopulated(farm);

        // Wait for the courier on the road between the mill and the farm hut to have a wheat cargo
        Utils.waitForFlagToGetStackedCargo(farm.getFlag(), 1);

        assertEquals(farm.getFlag().getStackedCargo().getFirst().getMaterial(), WHEAT);

        // Wait for the courier to pick up the cargo
        Utils.fastForwardUntilWorkerCarriesCargo(road0.getCourier());

        // Verify that the courier delivers the cargo to the mill (and not the headquarters)
        assertEquals(farm.getAmount(WHEAT), 0);

        Utils.fastForwardUntilWorkerReachesPoint(road0.getCourier(), mill.getPosition());

        assertEquals(mill.getAmount(WHEAT), 1);
    }

    @Test
    public void testFarmWithoutFarmerProducesNothing() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Ensure there are no farmers in the headquarters
        Utils.adjustInventoryTo(headquarter, FARMER, 0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Place crop
        var crop = map.placeCrop(point3.upRight().upRight(), Crop.CropType.TYPE_1);

        // Construct the farm
        Utils.constructHouse(farm);

        // Verify that the farm does not produce any wheat
        for (int i = 0; i < 200; i++) {
            assertTrue(farm.getFlag().getStackedCargo().isEmpty());
            assertNull(farm.getWorker());
            assertFalse(farm.isWorking());

            map.stepTime();
        }

        assertTrue(farm.getFlag().getStackedCargo().isEmpty());
    }

    @Test
    public void testFarmerPlantsOnHarvestedCrops() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point3 = new Point(10, 6);
        var farm = map.placeBuilding(new Farm(player0), point3);

        // Place road
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        Utils.constructHouse(farm);

        // Fill all available points to plant with harvested crops
        var possibleSpotsToPlant = new HashSet<Point>();
        possibleSpotsToPlant.addAll(Arrays.asList(point3.getAdjacentPoints()));
        possibleSpotsToPlant.addAll(Arrays.asList(point3.upLeft().getAdjacentPoints()));
        possibleSpotsToPlant.addAll(Arrays.asList(point3.upRight().getAdjacentPoints()));

        possibleSpotsToPlant.remove(point3);
        possibleSpotsToPlant.remove(point3.upLeft());
        possibleSpotsToPlant.remove(point3.upRight());

        var crops = new ArrayList<Crop>();
        //      ... place crops 
        for (var point : possibleSpotsToPlant) {
            crops.add(map.placeCrop(point, Crop.CropType.TYPE_1));
        }

        //      ... harvest crops 
        for (var crop : crops) {
            crop.harvest();
            assertEquals(crop.getGrowthState(), HARVESTED);
        }

        // Assign a farmer to the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm);

        assertTrue(farmer.isInsideBuilding());

        // Wait for the farmer to rest
        Utils.fastForward(99, map);

        assertTrue(farmer.isInsideBuilding());

        // Let the farmer go out to plant
        map.stepTime();

        // Check that the farmer goes out to plant
        assertFalse(farmer.isInsideBuilding());

        var point = farmer.getTarget();

        assertTrue(map.isCropAtPoint(point));
        assertEquals(map.getCropAtPoint(point).getGrowthState(), HARVESTED);
        assertTrue(farmer.isTraveling());

        // Let the farmer reach the spot to plant
        Utils.fastForwardUntilWorkersReachTarget(farmer);

        assertTrue(farmer.isArrived());
        assertTrue(farmer.isAt(point));
        assertTrue(farmer.isPlanting());

        // Verify that the farmer plants
        for (int i = 0; i < 19; i++) {
            assertTrue(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isPlanting());
        assertFalse(map.isTreeAtPoint(point));

        map.stepTime();

        // Verify that the farmer stops planting at the correct time
        assertFalse(farmer.isPlanting());
        assertTrue(map.isCropAtPoint(point));
        assertEquals(map.getCropAtPoint(point).getGrowthState(), JUST_PLANTED);
    }

    @Test
    public void testCropCanBePlacedOnHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);
        var point0 = new Point(5, 5);

        // Place a crop
        var crop = map.placeCrop(point0, Crop.CropType.TYPE_1);

        // Harvest the crop
        crop.harvest();

        // Verify that it's possible to place a new crop on the harvested crop
        var crop1 = map.placeCrop(point0, Crop.CropType.TYPE_1);

        assertTrue(map.isCropAtPoint(point0));
        assertEquals(map.getCropAtPoint(point0), crop1);
    }

    @Test
    public void testHarvestedCropDisappearsEventually() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);
        var point0 = new Point(5, 5);

        // Place a crop
        var crop = map.placeCrop(point0, Crop.CropType.TYPE_1);

        // Harvest the crop
        crop.harvest();

        // Verify that the harvested crop disappears after a specific time
        for (int i = 0; i < 200; i++) {
            assertTrue(map.isCropAtPoint(point0));

            map.stepTime();
        }

        assertFalse(map.isCropAtPoint(point0));
        assertFalse(map.getCrops().iterator().hasNext());
    }

    @Test
    public void testCanNotPlaceCropOnNotHarvestedCrop() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place crop
        var point0 = new Point(5, 5);
        var crop = map.placeCrop(point0, Crop.CropType.TYPE_1);

        // Verify that it's not possible to place a second crop at the same place
        try {
            map.placeCrop(point0, Crop.CropType.TYPE_1);

            fail();
        } catch (Exception e) { }
    }

    @Test
    public void testFarmWithoutConnectedStorageKeepsProducing() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(8, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Let the farmer rest
        Utils.fastForward(100, map);

        // Wait for the farmer to plant and harvest a new crop
        var farmer = farm0.getWorker();

        for (int i = 0; i < 1000; i++) {
            if (farmer.getCargo() != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(farmer.getCargo());

        // Wait one tick for the farmer to start walking to the flag
        map.stepTime();

        assertEquals(farmer.getTarget(), farm0.getFlag().getPosition());

        // Verify that the farmer puts the wheat cargo at the flag
        assertEquals(farmer.getTarget(), farm0.getFlag().getPosition());
        assertTrue(farm0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        assertNull(farmer.getCargo());
        assertFalse(farm0.getFlag().getStackedCargo().isEmpty());

        // Wait for the worker to go back to the farm
        assertEquals(farmer.getTarget(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getPosition());

        // Wait for the worker to rest and produce another cargo
        for (int i = 0; i < 1000; i++) {
            if (farmer.getCargo() != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(farmer.getCargo());

        // Verify that the second cargo is put at the flag
        map.stepTime();

        assertEquals(farmer.getTarget(), farm0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        assertNull(farmer.getCargo());
        assertEquals(farm0.getFlag().getStackedCargo().size(), 2);
    }

    @Test
    public void testCargoProducedWithoutConnectedStorageAreDeliveredWhenStorageIsAvailable() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(8, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Let the farmer rest
        Utils.fastForward(100, map);

        // Wait for the farmer to produce a new wheat cargo
        var farmer = farm0.getWorker();

        Utils.fastForwardUntilWorkerCarriesCargo(farmer, WHEAT);

        assertNotNull(farmer.getCargo());

        // Verify that the farmer puts the wheat cargo at the flag
        assertEquals(farmer.getTarget(), farm0.getFlag().getPosition());
        assertTrue(farm0.getFlag().getStackedCargo().isEmpty());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        assertNull(farmer.getCargo());
        assertFalse(farm0.getFlag().getStackedCargo().isEmpty());

        // Wait to let the cargo remain at the flag without any connection to the storage
        var cargo = farm0.getFlag().getStackedCargo().getFirst();

        Utils.fastForward(50, map);

        assertEquals(cargo.getPosition(), farm0.getFlag().getPosition());

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), farm0.getFlag());

        // Assign a courier to the road
        var courier = new Courier(player0, map);
        map.placeWorker(courier, headquarter0.getFlag());
        courier.assignToRoad(road0);

        // Wait for the courier to reach the idle point of the road
        assertNotEquals(courier.getTarget(), headquarter0.getFlag().getPosition());
        assertNotEquals(courier.getTarget(), farm0.getFlag().getPosition());
        assertTrue(road0.getWayPoints().contains(courier.getTarget()));


        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier walks to pick up the cargo
        map.stepTime();

        assertEquals(courier.getTarget(), farm0.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(courier, courier.getTarget());

        // Verify that the courier has picked up the cargo
        assertNotNull(courier.getCargo());
        assertEquals(courier.getCargo(), cargo);

        // Verify that the courier delivers the cargo to the headquarters
        assertEquals(courier.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(WHEAT);

        Utils.fastForwardUntilWorkerReachesPoint(courier, headquarter0.getPosition());

        // Verify that the courier has delivered the cargo to the headquarters
        assertNull(courier.getCargo());
        assertEquals(headquarter0.getAmount(WHEAT), amount + 1);
    }

    @Test
    public void testFarmerGoesBackToStorageWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(8, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Destroy the farm
        var farmer = farm0.getWorker();

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(FARMER);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getPosition());

        // Verify that the farmer is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(FARMER), amount + 1);
    }

    @Test
    public void testFarmerGoesBackOnToStorageOnRoadsIfPossibleWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(8, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Connect the farm with the headquarters
        map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Destroy the farm
        var farmer = farm0.getWorker();

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        // Verify that the worker plans to use the roads
        var firstStep = true;
        for (var point : farmer.getPlannedPath()) {
            if (firstStep) {
                firstStep = false;
                continue;
            }

            assertTrue(map.isRoadAtPoint(point));
        }
    }

    @Test
    public void testProductionInFarmCanBeStopped() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(12, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm and the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter.getFlag());

        // Finish the farm
        Utils.constructHouse(farm0);

        // Assign a worker to the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm0);

        assertTrue(farmer.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the farmer to produce leave the farm
        for (int i = 0; i < 100; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());

        // Wait for the farmer to return to the farm
        for (int i = 0; i < 200; i++) {
            if (farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());

        // Stop production and verify that the farmer stays in the farm
        farm0.stopProduction();

        assertFalse(farm0.isProductionEnabled());

        for (int i = 0; i < 300; i++) {
            assertTrue(farmer.isInsideBuilding());

            map.stepTime();
        }
    }

    @Test
    public void testProductionInFarmCanBeResumed() throws Exception {

        // Create game map
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(12, 8);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm and the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter.getFlag());

        // Finish the farm
        Utils.constructHouse(farm0);

        // Assign a worker to the farm
        var farmer = new Farmer(player0, map);

        Utils.occupyBuilding(farmer, farm0);

        assertTrue(farmer.isInsideBuilding());

        // Let the worker rest
        Utils.fastForward(100, map);

        // Wait for the farmer to produce leave the farm
        for (int i = 0; i < 100; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());

        // Wait for the farmer to return to the farm
        for (int i = 0; i < 200; i++) {
            if (farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());

        // Stop production
        farm0.stopProduction();

        for (int i = 0; i < 300; i++) {
            assertTrue(farmer.isInsideBuilding());

            map.stepTime();
        }

        // Resume production and verify that the farmer leaves the farm
        farm0.resumeProduction();

        assertTrue(farm0.isProductionEnabled());

        for (int i = 0; i < 200; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());
    }

    @Test
    public void testAssignedFarmerHasCorrectlySetPlayer() throws Exception {

        // Create players
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 50, 51);

        // Place headquarters
        var point0 = new Point(15, 15);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(20, 14);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), farm0.getFlag());

        // Wait for farmer to get assigned and leave the headquarters
        var workers = Utils.waitForWorkersOutsideBuilding(Farmer.class, 1, player0);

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
        var point0 = new Point(9, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place player 1's headquarters
        var point1 = new Point(45, 5);
        var headquarter1 = map.placeBuilding(new Headquarter(player1), point1);

        // Place fortress for player 0
        var point2 = new Point(21, 9);
        var fortress0 = map.placeBuilding(new Fortress(player0), point2);

        // Finish construction of the fortress
        Utils.constructHouse(fortress0);

        // Occupy the fortress
        Utils.occupyMilitaryBuilding(PRIVATE_RANK, fortress0);

        // Place farm close to the new border
        var point4 = new Point(28, 18);
        var farm0 = map.placeBuilding(new Farm(player0), point4);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var worker = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Verify that the worker goes back to its own storage when the fortress is torn down
        fortress0.tearDown();

        assertEquals(worker.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testCannotPlaceBuildingOnGrowingCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);
        var point0 = new Point(5, 5);

        // Place headquarters
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a crop
        var point1 = new Point(10, 10);
        var crop = map.placeCrop(point1, Crop.CropType.TYPE_1);

        // Verify that it's not possible to place a building on the growing crop
        try {
            var woodcutter0 = map.placeBuilding(new Woodcutter(player0), point1);

            fail();
        } catch (Exception e) { }
    }

    @Test
    public void testNoAvailableBuildingSpaceOnGrowingCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a crop
        var point1 = new Point(10, 10);
        var crop = map.placeCrop(point1, Crop.CropType.TYPE_1);

        // Verify that there is no available building space on the growing crop
        assertNull(map.isAvailableHousePoint(player0, point0));
    }

    @Test
    public void testCannotPlaceBuildingOnNewlyHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = Utils.waitForFarmerToPlantCrop(farmer0);

        // Let the crop grow fully
        Utils.waitForCropToGetReady(map, crop);

        // Wait for the crop to get harvested
        Utils.waitForCropToGetHarvested(map, crop);

        // Verify that it's possible to place a building on the growing crop
        try {
            var woodcutter0 = map.placeBuilding(new Woodcutter(player0), crop.getPosition());

            fail();
        } catch (Exception e) { }
    }

    @Test
    public void testNotAvailableBuildingSpaceOnNewlyHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = Utils.waitForFarmerToPlantCrop(farmer0);

        // Let the crop grow fully
        Utils.waitForCropToGetReady(map, crop);

        // Wait for the crop to get harvested
        Utils.waitForCropToGetHarvested(map, crop);

        // Verify that there is available building space on the growing crop
        assertNull(map.isAvailableHousePoint(player0, crop.getPosition()));
    }

    @Test
    public void testCanPlaceFlagOnNewlyHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = (Crop) null;

        for (int i = 0; i < 1000; i++) {
            crop = Utils.waitForFarmerToPlantCrop(farmer0);

            // Look for a point where there is no flag too close
            var noCloseFlag = true;
            for (var point : crop.getPosition().getAdjacentPoints()) {
                if (map.isFlagAtPoint(point)) {
                    noCloseFlag = false;
                }
            }

            if (noCloseFlag) {
                break;
            }
        }

        assertNotNull(crop);

        // Let the crop grow fully
        Utils.waitForCropToGetReady(map, crop);

        // Wait for the crop to get harvested
        Utils.waitForCropToGetHarvested(map, crop);

        // Verify that it's possible to place a flag on the growing crop
        var flag0 = map.placeFlag(player0, crop.getPosition());
    }

    @Test
    public void testCannotPlaceFlagOnGrowingCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 15);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(15, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = (Crop) null;

        for (int i = 0; i < 1000; i++) {
            crop = Utils.waitForFarmerToPlantCrop(farmer0);

            // Look for a point where there is no flag too close
            var noCloseFlag = true;
            for (var point : crop.getPosition().getAdjacentPoints()) {
                if (map.isFlagAtPoint(point)) {
                    noCloseFlag = false;
                }
            }

            if (noCloseFlag) {
                break;
            }
        }

        assertNotNull(crop);
        assertTrue(map.isCropAtPoint(crop.getPosition()));
        assertNotEquals(crop.getGrowthState(), HARVESTED);

        // Verify that it's possible to place a flag on the growing crop
        try {
            var flag0 = map.placeFlag(player0, crop.getPosition());

            fail();
        } catch (Exception e) { }
    }

    @Test
    public void testNoAvailableFlagOnGrowingCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = (Crop) null;

        for (int i = 0; i < 1000; i++) {
            crop = Utils.waitForFarmerToPlantCrop(farmer0);

            // Look for a point where there is no flag too close
            var noCloseFlag = true;
            for (var point : crop.getPosition().getAdjacentPoints()) {
                if (map.isFlagAtPoint(point)) {
                    noCloseFlag = false;
                }
            }

            if (noCloseFlag) {
                break;
            }
        }

        assertNotNull(crop);
        assertTrue(map.isCropAtPoint(crop.getPosition()));
        assertNotEquals(crop.getGrowthState(), HARVESTED);

        // Verify that it's possible to place a flag on the growing crop
        assertFalse(map.isAvailableFlagPoint(player0, crop.getPosition()));
    }

    @Test
    public void testAvailableFlagSpaceOnNewlyHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 15);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Wait for the farmer to plant a crop
        var crop = (Crop) null;

        for (int i = 0; i < 1000; i++) {
            crop = Utils.waitForFarmerToPlantCrop(farmer0);

            // Look for a point where there is no flag too close
            var noCloseFlag = true;
            for (var point : crop.getPosition().getAdjacentPoints()) {
                if (map.isFlagAtPoint(point)) {
                    noCloseFlag = false;
                }
            }

            if (noCloseFlag) {
                break;
            }
        }

        assertNotNull(crop);

        // Let the crop grow fully
        assertFalse(map.isAvailableFlagPoint(player0, crop.getPosition()));

        Utils.waitForCropToGetReady(map, crop);

        // Wait for the crop to get harvested
        assertFalse(map.isAvailableFlagPoint(player0, crop.getPosition()));

        Utils.waitForCropToGetHarvested(map, crop);

        // Verify that there is available building space on the growing crop
        assertTrue(map.isAvailableFlagPoint(player0, crop.getPosition()));
    }

    @Test
    public void testAvailableHouseUpLeftFromNewlyHarvestedCrop() throws Exception {

        // Create new game map with one player
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm
        var point1 = new Point(5, 13);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Store available houses before planting crop
        var availableHousesBeforeCrop = new HashMap<Point, Size>();

        for (var point : player0.getOwnedLand()) {
            availableHousesBeforeCrop.put(point, map.isAvailableHousePoint(player0, point));
        }

        // Wait for the farmer to plant a crop
        var crop = (Crop) null;

        for (int i = 0; i < 1000; i++) {
            crop = Utils.waitForFarmerToPlantCrop(farmer0);

            // Look for a point where there is no flag too close
            var noCloseFlag = true;
            for (var point : crop.getPosition().getAdjacentPoints()) {
                if (map.isFlagAtPoint(point)) {
                    noCloseFlag = false;
                }
            }

            if (noCloseFlag) {
                break;
            }
        }

        assertNotNull(crop);

        // Let the crop grow fully
        assertNull(map.isAvailableHousePoint(player0, crop.getPosition().upLeft()));
        assertFalse(map.getAvailableHousePoints(player0).containsKey(crop.getPosition().upLeft()));

        Utils.waitForCropToGetReady(map, crop);

        // Wait for the crop to get harvested
        assertNull(map.isAvailableHousePoint(player0, crop.getPosition().upLeft()));
        assertFalse(map.getAvailableHousePoints(player0).containsKey(crop.getPosition().upLeft()));

        Utils.waitForCropToGetHarvested(map, crop);

        // Verify that there is available building space on the growing crop
        assertEquals(map.isAvailableHousePoint(player0, crop.getPosition().upLeft()), Size.LARGE);
        assertEquals(map.getAvailableHousePoints(player0).get(crop.getPosition().upLeft()), Size.LARGE);
    }

    /*
    Test building point available on crop
    crop blocking flag
    building point available with crop blocking flag

    place crop on building
    place crop on flag
    */


    @Test
    public void testFarmerReturnsEarlyIfNextPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place farm
        var point2 = new Point(14, 4);
        var farm0 = map.placeBuilding(new Farm(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, farm0.getFlag());

        // Wait for the farmer to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Farmer.class, 1, player0);

        var farmer = (Farmer) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Farmer) {
                farmer = (Farmer) worker;
            }
        }

        assertNotNull(farmer);
        assertEquals(farmer.getTarget(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the farmer has started walking
        assertFalse(farmer.isExactlyAtPoint());

        // Remove the next road
        map.removeRoad(road1);

        // Verify that the farmer continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(farmer, flag0.getPosition());

        assertEquals(farmer.getPosition(), flag0.getPosition());

        // Verify that the farmer returns to the headquarters when it reaches the flag
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getPosition());
    }

    @Test
    public void testFarmerContinuesIfCurrentPartOfTheRoadIsRemoved() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place farm
        var point2 = new Point(14, 4);
        var farm0 = map.placeBuilding(new Farm(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, farm0.getFlag());

        // Wait for the farmer to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Farmer.class, 1, player0);

        var farmer = (Farmer) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Farmer) {
                farmer = (Farmer) worker;
            }
        }

        assertNotNull(farmer);
        assertEquals(farmer.getTarget(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getFlag().getPosition());

        map.stepTime();

        // See that the farmer has started walking
        assertFalse(farmer.isExactlyAtPoint());

        // Remove the current road
        map.removeRoad(road0);

        // Verify that the farmer continues walking to the flag
        Utils.fastForwardUntilWorkerReachesPoint(farmer, flag0.getPosition());

        assertEquals(farmer.getPosition(), flag0.getPosition());

        // Verify that the farmer continues to the final flag
        assertEquals(farmer.getTarget(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        // Verify that the farmer goes out to farmer instead of going directly back
        assertNotEquals(farmer.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testFarmerReturnsToStorageIfFarmIsDestroyed() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place first flag
        var point1 = new Point(10, 4);
        var flag0 = map.placeFlag(player0, point1);

        // Place farm
        var point2 = new Point(14, 4);
        var farm0 = map.placeBuilding(new Farm(player0), point2.upLeft());

        // Connect headquarters and first flag
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag0);

        // Connect the first flag with the second flag
        var road1 = map.placeAutoSelectedRoad(player0, flag0, farm0.getFlag());

        // Wait for the farmer to be on the second road on its way to the flag
        Utils.waitForWorkersOutsideBuilding(Farmer.class, 1, player0);

        var farmer = (Farmer) null;

        for (var worker : map.getWorkers()) {
            if (worker instanceof Farmer) {
                farmer = (Farmer) worker;
            }
        }

        assertNotNull(farmer);
        assertEquals(farmer.getTarget(), farm0.getPosition());

        // Wait for the farmer to reach the first flag
        Utils.fastForwardUntilWorkerReachesPoint(farmer, flag0.getPosition());

        map.stepTime();

        // See that the farmer has started walking
        assertFalse(farmer.isExactlyAtPoint());

        // Tear down the farm
        farm0.tearDown();

        // Verify that the farmer continues walking to the next flag
        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        assertEquals(farmer.getPosition(), farm0.getFlag().getPosition());

        // Verify that the farmer goes back to storage
        assertEquals(farmer.getTarget(), headquarter0.getPosition());
    }

    @Test
    public void testFarmerGoesOffroadBackToClosestStorageWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(17, 17);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Place a second storage closer to the farm
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        Utils.constructHouse(storehouse0);

        // Destroy the farm
        var farmer = farm0.getWorker();

        Utils.waitForWorkerToBeInside(farmer);

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), storehouse0.getPosition());

        var amount = storehouse0.getAmount(FARMER);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, storehouse0.getPosition());

        // Verify that the farmer is stored correctly in the headquarters
        assertEquals(storehouse0.getAmount(FARMER), amount + 1);
    }

    @Test
    public void testFarmerReturnsOffroadAndAvoidsBurningStorageWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(17, 17);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Place a second storage closer to the farm
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        Utils.constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Destroy the farm
        var farmer = farm0.getWorker();

        Utils.waitForWorkerToBeInside(farmer);

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(FARMER);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getPosition());

        // Verify that the farmer is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(FARMER), amount + 1);
    }

    @Test
    public void testFarmerReturnsOffroadAndAvoidsDestroyedStorageWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(17, 17);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Place a second storage closer to the farm
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Finish construction of the storage
        Utils.constructHouse(storehouse0);

        // Destroy the storage
        storehouse0.tearDown();

        // Wait for the storage to burn down
        Utils.waitForBuildingToBurnDown(storehouse0);

        // Destroy the farm
        var farmer = farm0.getWorker();

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(FARMER);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getPosition());

        // Verify that the farmer is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(FARMER), amount + 1);
    }

    @Test
    public void testFarmerReturnsOffroadAndAvoidsUnfinishedStorageWhenFarmIsDestroyed() throws Exception {

        // Creating new game map with size 40x40
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place farm
        var point26 = new Point(17, 17);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Occupy the farm
        Utils.occupyBuilding(new Farmer(player0, map), farm0);

        // Place a second storage closer to the farm
        var point2 = new Point(13, 13);
        var storehouse0 = map.placeBuilding(new Storehouse(player0), point2);

        // Destroy the farm
        var farmer = farm0.getWorker();

        assertTrue(farmer.isInsideBuilding());
        assertEquals(farmer.getPosition(), farm0.getPosition());

        farm0.tearDown();

        // Verify that the worker leaves the building and goes back to the headquarters
        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), headquarter0.getPosition());

        var amount = headquarter0.getAmount(FARMER);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getPosition());

        // Verify that the farmer is stored correctly in the headquarters
        assertEquals(headquarter0.getAmount(FARMER), amount + 1);
    }

    @Test
    public void testWorkerDoesNotEnterBurningBuilding() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point25 = new Point(9, 9);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point25);

        // Place fam
        var point26 = new Point(17, 17);
        var farm0 = map.placeBuilding(new Farm(player0), point26);

        // Place road to connect the headquarters and the farm
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), farm0.getFlag());

        // Finish construction of the farm
        Utils.constructHouse(farm0);

        // Wait for a worker to start walking to the building
        var worker = Utils.waitForWorkersOutsideBuilding(Farmer.class, 1, player0).getFirst();

        // Wait for the worker to get to the building's flag
        Utils.fastForwardUntilWorkerReachesPoint(worker, farm0.getFlag().getPosition());

        // Tear down the building
        farm0.tearDown();

        // Verify that the worker goes to the building and then returns to the headquarters instead of entering
        assertEquals(worker.getTarget(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, farm0.getPosition());

        assertEquals(worker.getTarget(), headquarter0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, headquarter0.getPosition());
    }

    @Test
    public void testFarmWithoutResourcesHasZeroProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Populate the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm);

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm);
        assertEquals(farm.getWorker(), farmer0);

        // Verify that the productivity is 0% when the farm doesn't produce anything
        for (int i = 0; i < 500; i++) {
            assertTrue(farm.getFlag().getStackedCargo().isEmpty());
            assertNull(farmer0.getCargo());
            assertEquals(farm.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testFarmWithAbundantResourcesHasFullProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Populate the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm);

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm);
        assertEquals(farm.getWorker(), farmer0);

        // Connect the farm with the headquarters
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), farm.getFlag());

        // Make the farm create some wheat with full resources available
        for (int i = 0; i < 3000; i++) {
            map.stepTime();
        }

        // Verify that the productivity is 100% and stays there
        assertEquals(farm.getProductivity(), 100);

        for (int i = 0; i < 1000; i++) {
            map.stepTime();

            assertEquals(farm.getProductivity(), 100);
        }
    }

    @Test
    public void testFarmLosesProductivityWhenResourcesRunOut() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Populate the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm);

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm);
        assertEquals(farm.getWorker(), farmer0);

        // Connect the farm with the headquarters
        map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), farm.getFlag());

        // Make the farm create some wheat with full space to plant on available
        for (int i = 0; i < 3000; i++) {
            map.stepTime();

            if (farm.getProductivity() == 100) {
                break;
            }
        }

        // Verify that the productivity goes down when there is no space to plant on
        assertEquals(farm.getProductivity(), 100);

        map.stepTime();

        // Put stones all over the map so there is nowhere to plant crops
        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point1)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point) || map.isStoneAtPoint(point)) {
                continue;
            }

            map.placeStone(point, Stone.StoneType.STONE_1, 7);
        }

        for (int i = 0; i < 5000; i++) {
            map.stepTime();

            if (farm.getProductivity() == 0) {
                break;
            }
        }

        assertEquals(farm.getProductivity(), 0);
    }

    @Test
    public void testUnoccupiedFarmHasNoProductivity() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(10, 10);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Verify that the unoccupied farm is unproductive
        for (int i = 0; i < 1000; i++) {
            assertEquals(farm.getProductivity(), 0);

            map.stepTime();
        }
    }

    @Test
    public void testFarmCanProduce() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(7, 9);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Finish construction of the farm
        Utils.constructHouse(farm);

        // Populate the farm
        var farmer0 = Utils.occupyBuilding(new Farmer(player0, map), farm);

        // Verify that the farm can produce
        assertTrue(farm.canProduce());
    }

    @Test
    public void testFarmReportsCorrectOutput() throws Exception {

        // Starting new game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(6, 12);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Construct the farm
        Utils.constructHouse(farm0);

        // Verify that the reported output is correct
        assertEquals(farm0.getProducedMaterial().length, 1);
        assertEquals(farm0.getProducedMaterial()[0], WHEAT);
    }

    @Test
    public void testFarmWaitsWhenFlagIsFull() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(14, 6);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Wait for the farm to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingToGetPopulated(farm);

        // Fill the flag with flour cargos
        Utils.placeCargos(FLOUR, 8, farm.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // Verify that the farm waits for the flag to get empty and produces nothing
        for (int i = 0; i < 800; i++) {
            assertEquals(farm.getFlag().getStackedCargo().size(), 8);
            assertNotEquals(farm.getWorker().getTarget(), farm.getFlag().getPosition());

            map.stepTime();
        }

        // Reconnect the farm with the headquarters
        assertTrue(map.isFlagAtPoint(farm.getFlag().getPosition()));
        assertTrue(map.isFlagAtPoint(headquarter.getFlag().getPosition()));

        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(courier.getCargo());
            assertEquals(farm.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(farm.getFlag().getStackedCargo().size(), 7);

        // Verify that the worker produces a cargo of flour and puts it on the flag
        Utils.fastForwardUntilWorkerCarriesCargo(farm.getWorker(), WHEAT);
    }

    @Test
    public void testFarmDeliversThenDoesNoMoreHarvestWhenFlagIsFullAgain() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(14, 6);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Wait for the farm to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingToGetPopulated(farm);

        // Fill the flag with cargos
        Utils.placeCargos(FLOUR, 8, farm.getFlag(), headquarter);

        // Remove the road
        map.removeRoad(road0);

        // The farm waits for the flag to get empty and produces nothing
        for (int i = 0; i < 300; i++) {
            assertEquals(farm.getFlag().getStackedCargo().size(), 8);
            assertNull(farm.getWorker().getCargo());

            map.stepTime();
        }

        // Reconnect the farm with the headquarters
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Wait for the courier to pick up one of the cargos
        var courier = Utils.waitForRoadToGetAssignedCourier(road1);

        for (int i = 0; i < 500; i++) {
            if (courier.getCargo() != null && courier.getCargo().getMaterial() == FLOUR) {
                break;
            }

            assertNull(farm.getWorker().getCargo());
            assertNull(courier.getCargo());
            assertEquals(farm.getFlag().getStackedCargo().size(), 8);

            map.stepTime();
        }

        assertEquals(farm.getFlag().getStackedCargo().size(), 7);

        // Remove the road
        map.removeRoad(road1);

        // The worker produces a cargo and puts it on the flag
        Utils.waitForWorkerToSetTarget(farm.getWorker(), farm.getFlag().getPosition());

        assertNotNull(farm.getWorker().getCargo());
        assertEquals(farm.getWorker().getCargo().getMaterial(), WHEAT);

        // Wait for the worker to put the cargo on the flag
        assertEquals(farm.getWorker().getTarget(), farm.getFlag().getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farm.getWorker(), farm.getFlag().getPosition());

        assertEquals(farm.getFlag().getStackedCargo().size(), 8);

        // Wait for the farmer to go inside the farm
        var farmer = (Farmer) farm.getWorker();

        assertEquals(farmer.getTarget(), farm.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm.getPosition());

        // Verify that the farmer stays inside because the flag is full
        for (int i = 0; i < 800; i++) {
            assertEquals(farm.getFlag().getStackedCargo().size(), 8);
            assertFalse(farmer.isHarvesting());

            map.stepTime();
        }
    }

    @Test
    public void testWhenWheatDeliveryAreBlockedFarmFillsUpFlagAndThenStops() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place Farm
        var point1 = new Point(7, 9);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Place road to connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        // Wait for the farm to get constructed and occupied
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        Utils.waitForBuildingToBeConstructed(farm0);

        var farmer0 = Utils.waitForNonMilitaryBuildingToGetPopulated(farm0);

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm0);
        assertEquals(farm0.getWorker(), farmer0);

        // Block storage of wheat
        headquarter0.blockDeliveryOfMaterial(WHEAT);

        // Verify that the farm puts eight wheats on the flag and then stops
        Utils.waitForFlagToGetStackedCargo(farm0.getFlag(), 8);

        Utils.fastForwardUntilWorkerReachesPoint(farmer0, farm0.getPosition());

        for (int i = 0; i < 300; i++) {
            map.stepTime();

            assertEquals(farm0.getFlag().getStackedCargo().size(), 8);

            if (road0.getCourier().getCargo() != null) {
                assertNotEquals(road0.getCourier().getCargo().getMaterial(), WHEAT);
            }
        }
    }

    @Test
    public void testWorkerGoesToOtherStorageWhereStorageIsBlockedAndFarmIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place farm
        var point2 = new Point(18, 4);
        var farm0 = map.placeBuilding(new Farm(player0), point2);

        // Place road to connect the storehouse with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarters with the farm
        var road1 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarters
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the farm and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, farm0);

        // Wait for the farm and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, farm0);

        var farmer0 = farm0.getWorker();

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm0);
        assertEquals(farm0.getWorker(), farmer0);

        // Verify that the worker goes to the storage when the farm is torn down
        headquarter0.blockDeliveryOfMaterial(FARMER);

        farm0.tearDown();

        map.stepTime();

        assertFalse(farmer0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(farmer0, farm0.getFlag().getPosition());

        assertEquals(farmer0.getTarget(), storehouse.getPosition());

        Utils.verifyWorkerWalksToTargetOnRoads(farmer0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(farmer0));
    }

    @Test
    public void testWorkerGoesToOtherStorageOffRoadWhereStorageIsBlockedAndFarmIsTornDown() throws Exception {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place storehouse
        var point1 = new Point(5, 5);
        var storehouse = map.placeBuilding(new Storehouse(player0), point1);

        // Place farm
        var point2 = new Point(18, 6);
        var farm0 = map.placeBuilding(new Farm(player0), point2);

        // Place road to connect the storehouse with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, storehouse.getFlag(), headquarter0.getFlag());

        // Place road to connect the headquarters with the farm
        var road1 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        // Add a lot of planks and stones to the headquarters
        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the farm and the storehouse to get constructed
        Utils.waitForBuildingsToBeConstructed(storehouse, farm0);

        // Wait for the farm and the storage to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(storehouse, farm0);

        var farmer0 = farm0.getWorker();

        assertTrue(farmer0.isInsideBuilding());
        assertEquals(farmer0.getHome(), farm0);
        assertEquals(farm0.getWorker(), farmer0);

        // Verify that the worker goes to the storage off-road when the farm is torn down
        headquarter0.blockDeliveryOfMaterial(FARMER);

        Utils.waitForWorkerToBeInside(farm0.getWorker());

        assertTrue(map.findWayOffroad(farm0.getPosition(), storehouse.getPosition(), null).size() >
                map.findWayOffroad(farm0.getPosition(), headquarter0.getPosition(), null).size());

        map.removeRoad(road0);

        farm0.tearDown();

        map.stepTime();

        assertFalse(farmer0.isInsideBuilding());

        Utils.fastForwardUntilWorkerReachesPoint(farmer0, farm0.getFlag().getPosition());

        assertEquals(farmer0.getTarget(), storehouse.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer0, storehouse.getPosition());

        assertFalse(map.getWorkers().contains(farmer0));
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
        Utils.adjustInventoryTo(headquarter0, FARMER, 1);

        assertEquals(headquarter0.getAmount(FARMER), 1);

        headquarter0.pushOutAll(FARMER);

        for (int i = 0; i < 10; i++) {
            var worker = Utils.waitForWorkerOutsideBuilding(Farmer.class, player0);

            assertEquals(headquarter0.getAmount(FARMER), 0);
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
        Utils.adjustInventoryTo(headquarter0, FARMER, 1);

        headquarter0.blockDeliveryOfMaterial(FARMER);
        headquarter0.pushOutAll(FARMER);

        var worker = Utils.waitForWorkerOutsideBuilding(Farmer.class, player0);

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

        // Place farm
        var point1 = new Point(7, 9);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Place road to connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the farm to get constructed and occupied
        Utils.waitForBuildingToBeConstructed(farm0);
        Utils.waitForNonMilitaryBuildingToGetPopulated(farm0);

        /* Verify that worker goes out and then walks away and dies when the building is torn down because delivery is
           blocked in the headquarters */

        headquarter0.blockDeliveryOfMaterial(FARMER);

        var worker = farm0.getWorker();

        farm0.tearDown();

        assertEquals(worker.getPosition(), farm0.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(worker, farm0.getFlag().getPosition());

        assertEquals(worker.getPosition(), farm0.getFlag().getPosition());
        assertNotNull(worker.getTarget());
        assertNotEquals(worker.getTarget(), farm0.getPosition());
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

        // Place farm
        var point1 = new Point(7, 9);
        var farm0 = map.placeBuilding(new Farm(player0), point1);

        // Place road to connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), headquarter0.getFlag());

        Utils.adjustInventoryTo(headquarter0, PLANK, 30);
        Utils.adjustInventoryTo(headquarter0, STONE, 30);

        // Wait for the farm to get constructed
        Utils.waitForBuildingToBeConstructed(farm0);

        // Wait for a farmer to start walking to the farm
        var farmer = Utils.waitForWorkerOutsideBuilding(Farmer.class, player0);

        // Wait for the farmer to go past the headquarters's flag
        Utils.fastForwardUntilWorkerReachesPoint(farmer, headquarter0.getFlag().getPosition());

        map.stepTime();

        // Verify that the farmer goes away and dies when the house has been torn down and storage is not possible
        assertEquals(farmer.getTarget(), farm0.getPosition());

        headquarter0.blockDeliveryOfMaterial(FARMER);

        farm0.tearDown();

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm0.getFlag().getPosition());

        assertEquals(farmer.getPosition(), farm0.getFlag().getPosition());
        assertNotEquals(farmer.getTarget(), headquarter0.getPosition());
        assertFalse(farmer.isInsideBuilding());
        assertNull(farm0.getWorker());
        assertNotNull(farmer.getTarget());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertTrue(farmer.isDead());
    }

    @Test
    public void testFarmerGoesBackWithoutPlantingIfOtherFarmerCameFirstAndStartedPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 0);
        Utils.adjustInventoryTo(headquarter0, SCYTHE, 0);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(12, 10);
        var point3 = new Point(16, 10);
        var farm0 = map.placeBuilding(new Farm(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), flag);
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), flag);

        // Wait for the farms to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(farm0, farm1);

        // Place trees all over the map except for one open point
        var point4 = new Point(14, 12);

        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        map.stepTime();

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 2);

        // Wait for the farms to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm0, farm1);

        // Wait for both the first farmer to go out
        var firstFarmer = Utils.waitForWorkerOutsideBuilding(Farmer.class, player0);

        assertFalse(firstFarmer.isInsideBuilding());
        assertTrue(farm0.getWorker().isInsideBuilding() || farm1.getWorker().isInsideBuilding());

        var secondFarmer = (Farmer) farm0.getWorker();

        if (Objects.equals(firstFarmer, secondFarmer)) {
            secondFarmer = (Farmer) farm1.getWorker();
        }

        // Wait for the first farmer to start planting
        Utils.waitForFarmerToStartPlanting(firstFarmer);

        assertTrue(firstFarmer.isPlanting());
        assertFalse(secondFarmer.isPlanting());
        assertEquals(secondFarmer.getTarget(), firstFarmer.getPosition());
        assertNotEquals(firstFarmer, secondFarmer);

        // Verify that the second farmer goes back to its farm again without planting anything
        Utils.fastForwardUntilWorkerReachesPoint(secondFarmer, firstFarmer.getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (secondFarmer.getPosition().equals(secondFarmer.getHome().getPosition())) {
                break;
            }

            assertEquals(secondFarmer.getTarget(), secondFarmer.getHome().getPosition());
            assertFalse(secondFarmer.isPlanting());

            map.stepTime();
        }

        assertTrue(secondFarmer.isInsideBuilding());
        assertFalse(secondFarmer.isPlanting());
    }

    @Test
    public void testFarmerDoesNotGoOutToPlantIfOtherFarmerIsAlreadyPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 0);
        Utils.adjustInventoryTo(headquarter0, SCYTHE, 0);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(12, 10);
        var point3 = new Point(16, 10);
        var farm0 = map.placeBuilding(new Farm(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, farm0.getFlag(), flag);
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), flag);

        // Wait for the farms to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(farm0, farm1);

        // Place trees all over the map except for one open point
        var point4 = new Point(14, 12);

        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        map.stepTime();

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 2);

        // Wait for the farms to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm0, farm1);

        // Let the first farmer go out and start planting. Cheat by only stepping the first farmer's time
        var firstFarmer = (Farmer) farm0.getWorker();
        var secondFarmer = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (firstFarmer.isPlanting()) {
                break;
            }

            firstFarmer.stepTime();
        }

        // Verify that the second farmer doesn't go out when the first farmer is planting on the only available point to plant
        for (int i = 0; i < 2_000; i++) {
            assertTrue(secondFarmer.isInsideBuilding());
            assertFalse(secondFarmer.isPlanting());
            assertTrue(firstFarmer.isPlanting());

            secondFarmer.stepTime();
        }
    }

    @Test
    public void testFarmerDoesNotGoOutToPlantIfForesterIsAlreadyPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 0);
        Utils.adjustInventoryTo(headquarter0, SCYTHE, 0);

        // Place a farm and a forester hut and connect them to the headquarters
        var point2 = new Point(12, 10);
        var point3 = new Point(16, 10);
        var foresterHut = map.placeBuilding(new ForesterHut(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, foresterHut.getFlag(), flag);
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), flag);

        // Wait for the houses to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(foresterHut, farm1);

        // Place trees all over the map except for one open point
        var point4 = new Point(14, 12);

        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        map.stepTime();

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 2);

        // Wait for the farms to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(foresterHut, farm1);

        // Let the first farmer go out and start planting. Cheat by only stepping the first farmer's time
        var forester = (Forester) foresterHut.getWorker();
        var farmer = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (forester.isPlanting()) {
                break;
            }

            forester.stepTime();
        }

        // Verify that the second farmer doesn't go out when the first farmer is planting on the only available point to plant
        for (int i = 0; i < 2_000; i++) {
            assertTrue(farmer.isInsideBuilding());
            assertFalse(farmer.isPlanting());
            assertTrue(forester.isPlanting());

            farmer.stepTime();
        }
    }

    @Test
    public void testFarmerDoesNotStartPlantingIfForesterIsAlreadyPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 0);
        Utils.adjustInventoryTo(headquarter0, SCYTHE, 0);

        // Place a farm and a forester hut and connect them to the headquarters
        var point2 = new Point(12, 10);
        var point3 = new Point(16, 10);
        var foresterHut = map.placeBuilding(new ForesterHut(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, foresterHut.getFlag(), flag);
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), flag);

        // Wait for the houses to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(foresterHut, farm1);

        // Place trees all over the map except for one open point
        var point4 = new Point(14, 12);

        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        map.stepTime();

        // Adjust the inventory so it's not possible to send out farmers
        Utils.adjustInventoryTo(headquarter0, FARMER, 2);

        // Wait for the houses to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(foresterHut, farm1);

        // Let the first farmer go out and start planting. Cheat by only stepping the first farmer's time
        var forester = (Forester) foresterHut.getWorker();
        var farmer = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (forester.isPlanting()) {
                break;
            }

            forester.stepTime();
        }

        // Verify that the second farmer doesn't go out when the forester is planting on the only available point to plant
        for (int i = 0; i < 2_000; i++) {
            assertTrue(farmer.isInsideBuilding());
            assertFalse(farmer.isPlanting());
            assertTrue(forester.isPlanting());

            farmer.stepTime();
        }
    }

    @Test
    public void testFarmerGoesBackWithoutPlantingIfForesterIsAlreadyPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(12, 10);
        var point3 = new Point(16, 10);
        var foresterHut = map.placeBuilding(new ForesterHut(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, foresterHut.getFlag(), flag);
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), flag);

        // Wait for the farms to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(foresterHut, farm1);

        // Place trees all over the map except for one open point
        var point4 = new Point(14, 12);

        for (var point : Utils.getAllPointsOnMap(map)) {
            if (point.equals(point4)) {
                continue;
            }

            if (map.isBuildingAtPoint(point) || map.isFlagAtPoint(point) || map.isRoadAtPoint(point)) {
                continue;
            }

            map.placeTree(point, Tree.TreeType.PINE, Tree.TreeSize.FULL_GROWN);
        }

        map.stepTime();

        // Wait for the farms to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(foresterHut, farm1);

        // Let the farmer go out to plant. Cheat by only stepping its time
        var farmer = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            farmer.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());

        // Let the forester go out and start planting. Cheat by only stepping its time
        var forester = (Forester) foresterHut.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (forester.isPlanting()) {
                break;
            }

            forester.stepTime();
        }

        assertTrue(forester.isPlanting());
        assertEquals(forester.getPosition(), point4);

        // Let the farmer reach the point to plant at. Cheat by only stepping its time
        for (int i = 0; i < 2_000; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            farmer.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());
        assertEquals(farmer.getTarget(), point4);

        for (int i = 0; i < 2_000; i++) {
            if (farmer.getPosition().equals(point4)) {
                break;
            }

            farmer.stepTime();
        }

        // Verify that the farmer goes home and doesn't plant
        assertFalse(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
        assertEquals(farmer.getTarget(), farmer.getHome().getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (farmer.getPosition().equals(farmer.getHome().getPosition())) {
                break;
            }

            assertEquals(farmer.getTarget(), farmer.getHome().getPosition());
            assertFalse(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }

    @Test
    public void testFarmerGoesBackWithoutPlantingIfFlagHasBeenPlaced() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(12, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), flag);

        // Wait for the farm to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(farm);

        // Wait for the farm to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm);

        // Wait for the farmer to go out to plant at a point where a flag can be placed
        var farmer = (Farmer) farm.getWorker();

        for (int i = 0; i < 20_000; i++) {
            if (!farmer.isInsideBuilding() && map.isAvailableFlagPoint(player0, farmer.getTarget())) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.isAvailableFlagPoint(player0, farmer.getTarget()));
        assertFalse(farmer.isInsideBuilding());

        // Place a flag on the point where the farmer is planning to plant
        map.placeFlag(player0, farmer.getTarget());

        // Verify that the farmer doesn't start planting and instead goes back to its home
        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertFalse(farmer.isPlanting());
        assertEquals(farmer.getTarget(), farmer.getHome().getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (farmer.getPosition().equals(farmer.getHome().getPosition())) {
                break;
            }

            assertEquals(farmer.getTarget(), farmer.getHome().getPosition());
            assertFalse(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }

    @Test
    @Ignore("For now there is no possibility to place a building where a farmer may go out to plant")
    public void testFarmerGoesBackWithoutPlantingIfHouseHasBeenPlaced() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(12, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), flag);

        // Wait for the farm to get constructed but not occupied
        Utils.waitForBuildingsToBeConstructed(farm);

        // Wait for the farm to get occupied
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm);

        // Wait for the farmer to go out to plant at a point where a flag can be placed
        var farmer = (Farmer) farm.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (!farmer.isInsideBuilding() && map.isAvailableHousePoint(player0, farmer.getTarget()) != null) {
                break;
            }

            map.stepTime();
        }

        assertNotNull(map.isAvailableHousePoint(player0, farmer.getTarget()));
        assertFalse(farmer.isInsideBuilding());

        // Place a house on the point where the farmer is planning to plant
        map.placeBuilding(new Woodcutter(player0), farmer.getTarget());

        // Verify that the farmer doesn't start planting and instead goes back to its home
        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertFalse(farmer.isPlanting());
        assertEquals(farmer.getTarget(), farmer.getHome().getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (farmer.getPosition().equals(farmer.getHome().getPosition())) {
                break;
            }

            assertEquals(farmer.getTarget(), farmer.getHome().getPosition());
            assertFalse(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }

    @Test
    public void testFarmerGoesBackWithoutPlantingIfRoadHasBeenPlaced() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Place a farm and connect it to the headquarters
        var point2 = new Point(12, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), flag);

        // Wait for the farm to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm);

        // Wait for the farmer to go out to plant at a point where a flag can be placed
        var farmer = (Farmer) farm.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (!farmer.isInsideBuilding()) {
                break;
            }

            map.stepTime();
        }

        assertFalse(farmer.isInsideBuilding());

        // Place a road that covers the point the farmer is going to
        var part0 = map.findAutoSelectedRoad(player0, headquarter0.getFlag().getPosition(), farmer.getTarget(), null);
        var part1 = map.findAutoSelectedRoad(player0, farmer.getTarget(), farm.getFlag().getPosition(), null);

        assertNotNull(part0);
        assertNotNull(part1);

        part1.removeFirst();
        part0.addAll(part1);

        var road2 = map.placeRoad(player0, part0);

        assertTrue(map.isRoadAtPoint(farmer.getTarget()));

        // Verify that the farmer doesn't start planting and instead goes back to its home
        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertFalse(farmer.isPlanting());
        assertEquals(farmer.getTarget(), farmer.getHome().getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (farmer.getPosition().equals(farmer.getHome().getPosition())) {
                break;
            }

            assertEquals(farmer.getTarget(), farmer.getHome().getPosition());
            assertFalse(farmer.isPlanting());

            map.stepTime();
        }

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }

    @Test
    public void testFlagIsPlacedDuringPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place a farm and connect it to the headquarters
        var point2 = new Point(12, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter0.getFlag());

        // Wait for the farm to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm);

        // Wait for the farmer to reach the target and start planting
        var farmer = (Farmer) farm.getWorker();

        Utils.waitForWorkerToBeOutside(farmer);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertTrue(farmer.isPlanting());

        // Place flag where the farmer is planting
        var flag1 = map.placeFlag(player0, farmer.getPosition());

        // Verify that the farmer doesn't plant and instead goes back to the farm when it's done planting
        for (int i = 0; i < 2_000; i++) {
            assertTrue(map.isFlagAtPoint(farmer.getPosition()));
            assertFalse(map.isCropAtPoint(farmer.getPosition()));

            if (!farmer.isPlanting()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.isFlagAtPoint(farmer.getPosition()));
        assertFalse(map.isCropAtPoint(farmer.getPosition()));
        assertEquals(farmer.getTarget(), farm.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm.getPosition());

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }


    @Test
    public void testRoadIsPlacedDuringPlanting() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place flag and connect it to the headquarters
        var point1 = new Point(15, 7);
        var flag = map.placeFlag(player0, point1);
        var road0 = map.placeAutoSelectedRoad(player0, headquarter0.getFlag(), flag);

        // Place a farm and connect it to the headquarters
        var point2 = new Point(12, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), flag);

        // Wait for the farm to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm);

        // Wait for the farmer to start planting at a point where a road can be placed
        var farmer = (Farmer) farm.getWorker();

        Utils.waitForWorkerToBeOutside(farmer);

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farmer.getTarget());

        assertTrue(farmer.isPlanting());

        // Place a road that covers the point the farmer is at
        var part0 = map.findAutoSelectedRoad(player0, headquarter0.getFlag().getPosition(), farmer.getPosition(), null);
        var part1 = map.findAutoSelectedRoad(player0, farmer.getPosition(), farm.getFlag().getPosition(), null);

        assertNotNull(part0);
        assertNotNull(part1);

        part1.removeFirst();
        part0.addAll(part1);

        var road2 = map.placeRoad(player0, part0);

        assertTrue(map.isRoadAtPoint(farmer.getPosition()));

        // Verify that the farmer doesn't plant and instead goes back to the farm when it's done planting
        for (int i = 0; i < 2_000; i++) {
            assertTrue(map.isRoadAtPoint(farmer.getPosition()));
            assertFalse(map.isCropAtPoint(farmer.getPosition()));

            if (!farmer.isPlanting()) {
                break;
            }

            map.stepTime();
        }

        assertTrue(map.isRoadAtPoint(farmer.getPosition()));
        assertFalse(map.isCropAtPoint(farmer.getPosition()));
        assertEquals(farmer.getTarget(), farm.getPosition());

        Utils.fastForwardUntilWorkerReachesPoint(farmer, farm.getPosition());

        assertTrue(farmer.isInsideBuilding());
        assertFalse(farmer.isPlanting());
    }

    @Test
    public void testFarmerDoesNotGoOutToHarvestCropThatIsAlreadyBeingHarvested() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(10, 10);
        var point3 = new Point(14, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter0.getFlag());
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), headquarter0.getFlag());

        // Fill the map with trees and leave one point to place crops on
        var point4 = new Point(12, 10);
        Utils.fillWithTrees(map, point4);

        // Wait for the farms to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(farm, farm1);
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm, farm1);

        // Wait for the first farmer to plant a crop
        var farmer = (Farmer) farm.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (map.isCropAtPoint(point4)) {
                break;
            }

            farmer.stepTime();
        }

        assertTrue(map.isCropAtPoint(point4));

        // Wait for the crop to grow. Cheat by only stepping its time
        var crop = map.getCropAtPoint(point4);

        for (int i = 0; i < 2_000; i++) {
            if (crop.getGrowthState() == FULL_GROWN) {
                break;
            }

            crop.stepTime();
        }

        assertEquals(crop.getGrowthState(), FULL_GROWN);

        // Wait for the first farmer to start harvesting the crop. Cheat by only stepping its time
        for (int i = 0; i < 2_000; i++) {
            if (farmer.isHarvesting()) {
                break;
            }

            farmer.stepTime();
        }

        assertTrue(farmer.isHarvesting());
        assertEquals(farmer.getPosition(), point4);

        // Verify that the second farmer doesn't go out to harvest
        var farmer1 = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            assertFalse(farmer1.isHarvesting());

            farmer1.stepTime();
        }
    }


    @Test
    public void testFarmerDoesNotHarvestCropThatIsAlreadyBeingHarvested() throws InvalidUserActionException {

        // Start new game with one player only
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 40, 41);

        // Place headquarters
        var point0 = new Point(12, 6);
        var headquarter0 = map.placeBuilding(new Headquarter(player0), point0);

        // Place two farms and connect them to the headquarters
        var point2 = new Point(10, 10);
        var point3 = new Point(14, 10);
        var farm = map.placeBuilding(new Farm(player0), point2);
        var farm1 = map.placeBuilding(new Farm(player0), point3);
        var road1 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter0.getFlag());
        var road2 = map.placeAutoSelectedRoad(player0, farm1.getFlag(), headquarter0.getFlag());

        // Fill the map with trees and leave one point to place crops on
        var point4 = new Point(12, 10);
        Utils.fillWithTrees(map, point4);

        // Wait for the farms to get constructed and occupied
        Utils.waitForBuildingsToBeConstructed(farm, farm1);
        Utils.waitForNonMilitaryBuildingsToGetPopulated(farm, farm1);

        // Wait for the first farmer to plant a crop
        var farmer = (Farmer) farm.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (map.isCropAtPoint(point4)) {
                break;
            }

            farmer.stepTime();
        }

        assertTrue(map.isCropAtPoint(point4));

        // Wait for the crop to grow. Cheat by only stepping its time
        var crop = map.getCropAtPoint(point4);

        for (int i = 0; i < 2_000; i++) {
            if (crop.getGrowthState() == FULL_GROWN) {
                break;
            }

            crop.stepTime();
        }

        assertEquals(crop.getGrowthState(), FULL_GROWN);

        // Wait for the second farmer to go out to harvest the crop. Cheat by only stepping its time
        var farmer1 = (Farmer) farm1.getWorker();

        for (int i = 0; i < 2_000; i++) {
            if (!farmer1.isInsideBuilding()) {
                break;
            }

            farmer1.stepTime();
        }

        assertFalse(farmer1.isInsideBuilding());
        assertEquals(farmer1.getTarget(), point4);

        // Wait for the first farmer to start harvesting the crop. Cheat by only stepping its time
        for (int i = 0; i < 2_000; i++) {
            if (farmer.isHarvesting()) {
                break;
            }

            farmer.stepTime();
        }

        assertTrue(farmer.isHarvesting());
        assertEquals(farmer.getPosition(), point4);

        // Verify that the second farmer doesn't start harvesting and instead goes back home. Cheat by only stepping its time
        for (int i = 0; i < 2_000; i++) {
            if (farmer1.getPosition().equals(point4)) {
                break;
            }

            assertEquals(farmer1.getTarget(), point4);

            farmer1.stepTime();
        }

        assertEquals(farmer.getPosition(), point4);
        assertEquals(farmer1.getPosition(), point4);
        assertFalse(farmer1.isHarvesting());
        assertEquals(farmer1.getTarget(), farm1.getPosition());

        for (int i = 0; i < 2_000; i++) {
            if (farmer1.isInsideBuilding()) {
                break;
            }

            assertFalse(farmer1.isHarvesting());
            assertEquals(farmer1.getTarget(), farm1.getPosition());

            farmer1.stepTime();
        }

        assertTrue(farmer1.isInsideBuilding());
        assertFalse(farmer1.isPlanting());
        assertEquals(farmer1.getPosition(), farm1.getPosition());
    }


    @Test
    public void testCannotEvacuateFarm() throws Exception {

        // Create single player game
        var player0 = new Player("Player 0", PlayerColor.BLUE, Nation.ROMANS, PlayerType.HUMAN);
        var map = new GameMap(List.of(player0), 20, 21);

        // Place headquarters
        var point0 = new Point(5, 5);
        var headquarter = map.placeBuilding(new Headquarter(player0), point0);

        // Place farm
        var point1 = new Point(14, 6);
        var farm = map.placeBuilding(new Farm(player0), point1);

        // Connect the farm with the headquarters
        var road0 = map.placeAutoSelectedRoad(player0, farm.getFlag(), headquarter.getFlag());

        // Wait for the farm to get constructed and assigned a worker
        Utils.waitForBuildingToBeConstructed(farm);
        Utils.waitForNonMilitaryBuildingToGetPopulated(farm);

        // Verify that the farm can't be evacuated
        try {
            farm.evacuate();

            fail();
        } catch (InvalidUserActionException e) { }
    }

        /**
         * When going out to plant:
         *  - Crop being planted (ok)
         *  - Tree being planted (ok)
         *  - All static checks: tree, crop, flag, building, stone, road, large-ish decoration
         * When reaching point to plant at:
         *  - Crop being planted (ok)
         *  - Tree being planted (ok)
         *  - Flag placed (ok)
         *  - Building placed (never seems to happen)
         *  - Road placed (ok)
         * When done planting:
         *  - Flag placed (ok)
         *  - Building placed (never seems to happen)
         *  - Road placed (ok)
         *  When going out to harvest/cut:
         *   - Crop/tree already being harvested (ok)
         *  When reaching point to harvest/cut at:
         *   - Crop/tree already being harvested
         *  When done harvesting/cutting:
         *   - n/a
         */

}

package org.appland.settlers.model.buildings;

import org.appland.settlers.model.BorderChangeCause;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.GameUtils;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.actors.Ship;
import org.appland.settlers.model.actors.Worker;
import org.appland.settlers.model.utils.InventoryUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.Size.MEDIUM;

@MilitaryBuilding(maxHostedSoldiers = 0, defenceRadius = 9, attackRadius = 20, discoveryRadius = 13)
@HouseSize(size = MEDIUM, material = {PLANK, PLANK, PLANK, PLANK, STONE, STONE, STONE, STONE, STONE, STONE})
@RequiresWorker(workerType = STOREHOUSE_WORKER)
public class Harbor extends Storehouse {
    private static final Map<Material, Integer> REQUIRED_FOR_EXPEDITION = Map.of(
            PLANK, 4,
            STONE, 6,
            BUILDER, 1
    );

    private final Map<Material, Integer> promisedMaterialForNextExpedition = new HashMap<>();
    private final Map<Material, Integer> materialForNextExpedition = new HashMap<>();

    private State expeditionState = State.NO_EXPEDITION_PLANNED;
    private boolean isOwnSettlement = false;
    private Ship promisedShip;
    private boolean needToShipMaterialToOtherHarbor;

    private enum State {
        NO_EXPEDITION_PLANNED,
        COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION,
        COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION
    }

    public Harbor(Player player0) {
        super(player0);
    }

    public boolean hasTaskForShip() {
        return needToShipMaterialToOtherHarbor ||
                (expeditionState == State.COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION && promisedShip == null);
    }

    public boolean isReadyForExpedition() {
        return expeditionState == State.COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION && promisedShip == null;
    }

    public void prepareForExpedition() {
        expeditionState = State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION;

        for (var entry : REQUIRED_FOR_EXPEDITION.entrySet()) {
            var material = entry.getKey();
            int requiredAmount = entry.getValue();

            int amountToUse = Math.min(getAmount(material), requiredAmount);

            InventoryUtils.retrieveCargos(this, material, amountToUse);
            materialForNextExpedition.put(material, amountToUse);
        }

        if (isAllExpeditionMaterialCollected()) {
            expeditionState = State.COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION;
        }
    }

    @Override
    public void promiseDelivery(Material material) {
        if (expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION && REQUIRED_FOR_EXPEDITION.containsKey(material)) {
            int current = materialForNextExpedition.getOrDefault(material, 0);
            int promised = promisedMaterialForNextExpedition.getOrDefault(material, 0);
            int needed = REQUIRED_FOR_EXPEDITION.getOrDefault(material, 0);

            if (current + promised < needed) {
                promisedMaterialForNextExpedition.merge(material, 1, Integer::sum);
            } else {
                super.promiseDelivery(material);
            }

        } else {
            super.promiseDelivery(material);
        }
    }

    @Override
    public boolean needsMaterial(Material material) {
        if (expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION && REQUIRED_FOR_EXPEDITION.containsKey(material)) {
            int current = materialForNextExpedition.getOrDefault(material, 0);
            int promised = promisedMaterialForNextExpedition.getOrDefault(material, 0);
            int needed = REQUIRED_FOR_EXPEDITION.getOrDefault(material, 0);

            return current + promised < needed || super.needsMaterial(material);
        } else {
            return super.needsMaterial(material);
        }
    }

    private boolean isAllExpeditionMaterialCollected() {
        return REQUIRED_FOR_EXPEDITION.entrySet().stream()
                .allMatch(entry -> {
                    var material = entry.getKey();
                    var requiredAmount = entry.getValue();

                    return (int) materialForNextExpedition.getOrDefault(material, 0) == requiredAmount;
                });
    }

    @Override
    public void putCargo(Cargo cargo) {
        var material = cargo.getMaterial();

        if (expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION && REQUIRED_FOR_EXPEDITION.containsKey(material)) {
            int promised = promisedMaterialForNextExpedition.getOrDefault(material, 0);

            if (promised > 0) {
                materialForNextExpedition.merge(material, 1, Integer::sum);
                promisedMaterialForNextExpedition.merge(material, -1, Integer::sum);

                if (isAllExpeditionMaterialCollected()) {
                    expeditionState = State.COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION;
                }
            } else {
                super.putCargo(cargo);
            }

        } else {
            super.putCargo(cargo);
        }
    }

    @Override
    public void depositWorker(Worker worker) {
        var material = Material.workerToMaterial(worker);

        if (expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION &&
                REQUIRED_FOR_EXPEDITION.containsKey(material) &&
                promisedMaterialForNextExpedition.getOrDefault(material, 0) > 0) {
            materialForNextExpedition.merge(material, 1, Integer::sum);
            promisedMaterialForNextExpedition.merge(material, -1, Integer::sum);
        } else {
            super.depositWorker(worker);
        }
    }

    public Map<Material, Integer> getMaterialForExpedition() {
        return materialForNextExpedition;
    }

    public void addShipReadyForTask(Ship ship) {
        if (expeditionState == State.COLLECTED_MATERIAL_FOR_NEXT_EXPEDITION) {
            materialForNextExpedition.forEach(ship::putCargos);
            materialForNextExpedition.clear();

            ship.setReadyForExpedition();
            expeditionState = State.NO_EXPEDITION_PLANNED;

            player.reportShipReadyForExpedition(ship);
        } else if (needToShipMaterialToOtherHarbor) {

            // What does each settlement need?
            // Go through materials in priority order
            // Create cargos
            // Put on ship
        }

        promisedShip = null;
    }

    public boolean isCollectingMaterialForExpedition() {
        return expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION;
    }

    @Override
    public boolean isHarbor() {
        return true;
    }

    @Override
    public void onConstructionFinished() {
        player.reportHarborReady(this);
    }

    public void setOwnSettlement() {
        isOwnSettlement = true;
    }

    @Override
    public boolean isMilitaryBuilding() {
        return true;
    }

    public boolean isOwnSettlement() {
        return isOwnSettlement;
    }

    @Override
    public void onBuildingOccupied() {
        getMap().updateBorder(this, BorderChangeCause.MILITARY_BUILDING_OCCUPIED);
    }

    public void promiseShip(Ship ship) {
        promisedShip = ship;
    }

    @Override
    public void onStepTime() {
        if (isOccupied()) {
            needToShipMaterialToOtherHarbor = player.getBuildings().stream()

                    // Find all harbors that aren't this one
                    .filter(building -> !Objects.equals(building, this))
                    .filter(Building::isHarbor)
                    .filter(Building::isReady)
                    .map(building -> (Harbor) building)

                    // Look for any material that needs shipping and that this harbor has in store
                    .anyMatch(harbor -> harbor.getMaterialNeedingShippingAsStream()
                            .anyMatch(material -> getAmount(material) > 0));
        }

        // Create a builder from a hammer if needed to prepare for the next expedition
        if (expeditionState == State.COLLECTING_MATERIAL_FOR_NEXT_EXPEDITION) {
            var projected = getAmount(BUILDER) + promisedDeliveries.getOrDefault(BUILDER, 0);

            if (projected < REQUIRED_FOR_EXPEDITION.get(BUILDER) && getAmount(HAMMER) > 0) {
                inventory.merge(HAMMER, -1, Integer::sum);
                inventory.merge(BUILDER, 1, Integer::sum);
            }
        }
    }

    private Stream<Material> getMaterialNeedingShippingAsStream() {
        var buildings = player.getBuildings();

        return Arrays.stream(Material.values())

                // Find materials needed
                .filter(material -> buildings.stream().anyMatch(building -> building.needsMaterial(material)))

                // Find materials that need shipping - i.e. that are not available locally
                .filter(material -> buildings.stream()
                        .filter(building -> !Objects.equals(this, building))
                        .filter(Building::isStorehouse)
                        .filter(Building::isReady)
                        .filter(storeHouse -> GameUtils.areBuildingsOrFlagsConnected(this, storeHouse, map))
                        .noneMatch(localStoreHouse -> localStoreHouse.getAmount(material) > 0));
    }

    public boolean needsToShipToOtherHarbors() {
        return needToShipMaterialToOtherHarbor;
    }

    /**
     * Answers the question - what do other harbors need from this harbor?
     *
     * @return Returns a nested map with information about how many resources each harbor needs
     */
    public Map<Harbor, Map<Material, Integer>> getNeededShipmentsFromThisHarbor() {
        return player.getBuildings().stream()
                .filter(Building::isReady)
                .filter(building -> building instanceof Harbor)
                .filter(building -> !this.equals(building))
                .map(Harbor.class::cast)
                .collect(Collectors.toMap(
                        harbor -> harbor,
                        Harbor::getShipmentNeededForSettlement
                ));
    }

    Map<Material, Integer> getShipmentNeededForSettlement() {
        var reachableBuildings = GameUtils.getBuildingsWithinReach(getFlag());
        reachableBuildings.remove(this);

        return reachableBuildings.stream()
                .flatMap(building -> building.getTypesOfMaterialNeeded().stream()
                        .map(material -> Map.entry(material, building.getCanHoldAmount(material) - getAmount(material))))
                .collect(Collectors.toMap(
                        Entry::getKey,
                        Entry::getValue,
                        Integer::sum
                ));
    }

    @Override
    public String toString() {
        return "Harbor at %s (%s, %s)".formatted(position, state, expeditionState);
    }

    @Override
    public void evacuate() throws InvalidUserActionException {
        throw new InvalidUserActionException("Can't evacuate harbor.");
    }
}

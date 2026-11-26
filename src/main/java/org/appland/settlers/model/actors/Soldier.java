package org.appland.settlers.model.actors;

import org.appland.settlers.model.BorderChangeCause;
import org.appland.settlers.model.Cargo;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.GameUtils;
import org.appland.settlers.model.InvalidGameLogicException;
import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.OffroadOption;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.WorkerAction;
import org.appland.settlers.model.buildings.Building;

import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.appland.settlers.model.Material.*;
import static org.appland.settlers.model.actors.Rank.*;
import static org.appland.settlers.model.actors.Soldier.State.*;

/**
 * @author johan
 */
@Walker(speed = 10)
public class Soldier extends Worker {
    private static final Random random = new Random(1);
    private static final int TIME_FOR_HIT = 10;
    private static final int TIME_TO_DIE = 10;
    private static final Random RANDOM = new Random(0);

    public int id = random.nextInt();

    private int countdown;

    public Soldier getOpponent() {
        return opponent;
    }

    enum FightState {
        HITTING,
        GETTING_HIT,
        JUMPING_BACK,
        STANDING_ASIDE,
        DYING,
        WAITING_TO_MAKE_FIRST_HIT,
        WAITING
    }

    protected enum State {
        WALKING_TO_TARGET,
        DEPLOYED,
        RETURNING_TO_STORAGE,
        IN_STORAGE,
        WALKING_TO_ATTACK,
        WALKING_TO_TAKE_OVER_BUILDING,
        WAITING_FOR_DEFENDING_OPPONENT,
        RESERVED_BY_DEFENDING_OPPONENT,
        WALKING_TO_FIGHT_TO_DEFEND,
        DEFENDING,
        ATTACKING,
        WALKING_HOME_AFTER_FIGHT,
        WAITING_TO_DEFEND,
        WALKING_APART_TO_DEFEND,
        WALKING_APART_TO_ATTACK,
        WALKING_TO_FIXED_POINT_AFTER_ATTACK,
        WALKING_TO_FIXED_POINT_AFTER_DEFENSE,
        WALKING_TO_DEFEND,
        WALKING_AROUND_AIMLESSLY_WAITING_FOR_STOREHOUSE,
        DEAD
    }

    private static final int PRIVATE_HEALTH = 3;
    private static final int PRIVATE_FIRST_CLASS_HEALTH = 4;
    private static final int SERGEANT_HEALTH = 5;
    private static final int OFFICER_HEALTH = 6;
    private static final int GENERAL_HEALTH = 7;

    private Soldier opponent;
    private Rank rank;
    public State state = WALKING_TO_TARGET;
    private int health;
    private Building buildingToAttack;
    private Building buildingToDefend;
    public FightState fightState;

    public Soldier(Player player, Rank rank, GameMap map) {
        super(player, map);

        this.rank = rank;
        this.health = getHealthForRank(rank);
    }

    public Rank getRank() {
        return rank;
    }

    public void promote() {
        rank = switch (rank) {
            case PRIVATE_RANK -> PRIVATE_FIRST_CLASS_RANK;
            case PRIVATE_FIRST_CLASS_RANK -> SERGEANT_RANK;
            case SERGEANT_RANK -> OFFICER_RANK;
            case OFFICER_RANK -> GENERAL_RANK;
            default -> rank;
        };
    }

    @Override
    public String toString() {
        var maxHealth = getMaxHealth();

        return isExactlyAtPoint() ?
                String.format("%s soldier %s (%s, health: %d/%d)", rank.getSimpleName(), position, state, health, maxHealth) :
                String.format("%s soldier %s - %s (%s, health: %d/%d)", rank.getSimpleName(), position, getNextPoint(), state, health, maxHealth);
    }

    @Override
    public void stepTime() throws InvalidUserActionException {
        super.stepTime();

        if (state == ATTACKING || state == DEFENDING) {
            switch (fightState) {
                case GETTING_HIT -> {
                    if (countdown == 0) {
                        health -= 1;

                        if (health == 0) {
                            fightState = FightState.DYING;

                            if (map.isFlagAtPoint(position)) {
                                map.getFlagAtPoint(position).setNoFightAtFlag();
                            }

                            map.reportWorkerStartedAction(this, WorkerAction.DIE);

                            countdown = TIME_TO_DIE;
                        } else {
                            fightState = FightState.WAITING;
                        }
                    } else {
                        countdown -= 1;
                    }
                }

                case WAITING_TO_MAKE_FIRST_HIT -> {
                    if (!opponent.isReadyToFight()) {
                        break;
                    }

                    fightState = FightState.HITTING;
                    opponent.setBeingHit();
                    countdown = TIME_FOR_HIT;

                    map.reportWorkerStartedAction(this, WorkerAction.HIT);
                }

                case WAITING -> {
                    if (opponent.isDead()) {
                        opponent = null;
                        fightState = null;

                        // Return to the fixed point
                        state = switch (state) {
                            case ATTACKING -> State.WALKING_TO_FIXED_POINT_AFTER_ATTACK;
                            case DEFENDING -> State.WALKING_TO_FIXED_POINT_AFTER_DEFENSE;
                            default -> state;
                        };

                        returnToFixedPoint();
                    } else if (opponent.isReadyToFight()) {

                        // Needed to prevent always getting defenders to make first hit
                        random.nextBoolean();

                        if (random.nextBoolean()) {
                            fightState = FightState.HITTING;
                            opponent.setBeingHit();
                            countdown = TIME_FOR_HIT;

                            map.reportWorkerStartedAction(this, WorkerAction.HIT);
                        }
                    }
                }

                case HITTING, JUMPING_BACK, STANDING_ASIDE -> {
                    if (countdown == 0) {
                        fightState = FightState.WAITING;
                    } else {
                        countdown -= 1;
                    }
                }

                case DYING -> {
                    if (countdown == 0) {

                        // Remove the soldier from the map (i.e. "die")
                        map.removeWorker(this);

                        // Remove this soldier from the list of the building's defenders
                        switch (state) {
                            case DEFENDING -> buildingToDefend.removeDefender(this);
                            case ATTACKING -> buildingToAttack.removeAttacker(this);
                        }

                        // Remember that this soldier is dead
                        state = State.DEAD;

                        map.getStatisticsManager().soldierDied(player, opponent.getPlayer(), map.getTime());

                        fightState = null;

                        setDead();
                    } else {
                        countdown -= 1;
                    }
                }
            }
        }
    }

    @Override
    protected void onIdle() {
        switch (state) {
            case WAITING_FOR_DEFENDING_OPPONENT -> {
                if (buildingToAttack.getPlayer().equals(player)) {
                    if (buildingToAttack.needsMilitaryManning()) {

                        // Enter the building if it has already been taken over and needs additional manning
                        buildingToAttack.promiseSoldier(this);

                        state = WALKING_TO_TAKE_OVER_BUILDING;
                        setOffroadTarget(buildingToAttack.getPosition(), buildingToAttack.getFlag().getPosition());
                    } else {

                        // Return home or to storage
                        returnAfterAttackIsOver();
                    }

                    // Leave if the building is destroyed
                } else if (!buildingToAttack.isReady()) {

                    // Return home or to storage
                    returnAfterAttackIsOver();

                    // Try to take the place as primary attacker
                } else if (buildingToAttack.getPrimaryAttacker() == null) {

                    // Become the primary attacker
                    buildingToAttack.setPrimaryAttacker(this);

                    // Walk to the flag
                    state = WALKING_TO_ATTACK;
                    setOffroadTarget(buildingToAttack.getFlag().getPosition());
                }
            }
            case WAITING_TO_DEFEND -> {

                // Go home or to storage if there are no more attackers
                if (buildingToDefend.getAttackers().isEmpty()) {
                    returnAfterAttackIsOver();

                    // Look for an attacker at the flag if this is the soldiers own building
                } else if (home.equals(buildingToDefend)) {

                    // Get the attacker at the flag
                    var attackerAtFlag = buildingToDefend.getPrimaryAttacker();

                    // Keep waiting if there is no primary attacker
                    if (attackerAtFlag == null) {
                        return;
                    }

                    // Keep waiting if the primary attacker is not at the flag
                    if (!attackerAtFlag.getPosition().equals(home.getFlag().getPosition()) || attackerAtFlag.isTraveling()) {
                        return;
                    }

                    // Keep waiting if the primary attacker is not waiting for a new fight
                    if (attackerAtFlag.isReservedForFight() || attackerAtFlag.isFighting()) {
                        return;
                    }

                    // Fight the attacker

                    // Remember the opponent
                    opponent = attackerAtFlag;

                    // Tell the attacker to take position for the fight
                    opponent.prepareForFight(this);

                    // Tell the attacked building that this defender is not waiting anymore
                    buildingToDefend.removeWaitingDefender(this);

                    // Walk apart from the attacker before starting the fight
                    state = State.WALKING_APART_TO_DEFEND;
                    walkHalfWayOffroadTo(position.right(), OffroadOption.CAN_END_ON_STONE);

                    // Fight the next attacker if this is a remote defender and there are attackers waiting
                } else if (!buildingToDefend.getWaitingSecondaryAttackers().isEmpty()) {

                    // Pick the next waiting attacker
                    opponent = buildingToDefend.pickWaitingSecondaryAttacker();
                    opponent.reserveForFight(this);

                    // Walk to the attacker
                    state = WALKING_TO_FIGHT_TO_DEFEND;
                    setOffroadTarget(opponent.getPosition());

                    // Go to the primary attacker if it exists and there is no-one in the attacked building to defend
                } else if (!buildingToDefend.hasOwnDefender() &&
                        buildingToDefend.getNumberOfHostedSoldiers() == 0 &&
                        buildingToDefend.getPrimaryAttacker() != null &&
                        buildingToDefend.getPrimaryAttacker().isWaitingForFight()) {
                    opponent = buildingToDefend.getPrimaryAttacker();
                    opponent.reserveForFight(this);

                    state = WALKING_TO_FIGHT_TO_DEFEND;
                    setOffroadTarget(buildingToDefend.getFlag().getPosition());
                }
            }
            case WALKING_TO_FIGHT_TO_DEFEND -> {
                if (!opponent.isTraveling()) {
                    opponent.prepareForFight(this);

                    state = State.WALKING_APART_TO_DEFEND;
                    walkHalfWayOffroadTo(position.right(), OffroadOption.CAN_END_ON_STONE);
                }
            }
        }
    }

    private boolean isReservedForFight() {
        return state == RESERVED_BY_DEFENDING_OPPONENT;
    }

    @Override
    protected void onArrival() throws InvalidUserActionException {
        switch (state) {
            case WALKING_TO_TARGET -> {

                // Deploy military in building
                var building = map.getBuildingAtPoint(position);
                enterBuilding(building);

                // The building may have sent us back immediately, otherwise become deployed
                if (state == WALKING_TO_TARGET) {
                    state = DEPLOYED;
                }
            }

            case RETURNING_TO_STORAGE -> {
                var storage = map.getBuildingAtPoint(position);

                enterBuilding(storage);

                if (storage.isHeadquarter()) {
                    storage.deploySoldier(this);
                } else {
                    storage.putCargo(new Cargo(rank.toMaterial(), map));
                }

                map.removeWorker(this);
                state = IN_STORAGE;
            }

            case WALKING_TO_ATTACK -> {
                buildingToAttack.registerWaitingAttacker(this);

                // Main attacker
                if (position.equals(buildingToAttack.getFlag().getPosition())) {

                    // Take over the building directly if it can not protect itself
                    if (buildingToAttack.isDefenseLess()) {

                        // Walk to capture the building
                        state = WALKING_TO_TAKE_OVER_BUILDING;
                        setOffroadTarget(buildingToAttack.getPosition(), buildingToAttack.getFlag().getPosition());

                        // Notify the building about the attacker and start waiting for an opponent
                    } else {
                        state = WAITING_FOR_DEFENDING_OPPONENT;
                    }

                    // Not main attacker
                } else {
                    state = WAITING_FOR_DEFENDING_OPPONENT;
                }
            }

            case WALKING_TO_TAKE_OVER_BUILDING -> {
                if (buildingToAttack.isReady()) {
                    var previousOwner = buildingToAttack.getPlayer();

                    // Capture the building
                    buildingToAttack.capture(player);

                    // Report the takeover
                    previousOwner.reportBuildingLost(buildingToAttack);
                    player.reportBuildingCaptured(buildingToAttack);

                    // Return home if it's a headquarters
                    if (buildingToAttack.isHeadquarter()) {

                        // Can't occupy headquarters so return home or to storage
                        returnAfterAttackIsOver();
                    } else {
                        enterBuilding(buildingToAttack);

                        map.updateBorder(buildingToAttack, BorderChangeCause.MILITARY_BUILDING_CAPTURED);
                        map.getStatisticsManager().militaryBuildingCaptured(buildingToAttack, previousOwner, map.getTime());

                        state = DEPLOYED;
                    }

                    // Return home if the building has been destroyed
                } else {

                    // Return home or to storage
                    returnAfterAttackIsOver();
                }
            }

            case WALKING_HOME_AFTER_FIGHT -> {
                enterBuilding(home);
                state = DEPLOYED;
            }

            case WALKING_TO_FIXED_POINT_AFTER_ATTACK -> {
                if (buildingToAttack.isReady()) {

                    // Take over the building if it's unprotected
                    if (buildingToAttack.isDefenseLess()) {
                        state = WALKING_TO_TAKE_OVER_BUILDING;
                        setOffroadTarget(buildingToAttack.getPosition());
                        buildingToAttack.openDoor();
                    } else {
                        state = WAITING_FOR_DEFENDING_OPPONENT;
                        buildingToAttack.registerWaitingAttacker(this);
                    }
                } else {

                    // Return home if the other player destroyed the building
                    returnAfterAttackIsOver();
                }
            }

            case WALKING_TO_FIXED_POINT_AFTER_DEFENSE -> {
                if (buildingToDefend.getAttackers().isEmpty()) {

                    // Go home or to storage if there are no more attackers
                    returnAfterAttackIsOver();
                    buildingToDefend.removeDefender(this);
                } else if (home.equals(buildingToDefend)) {

                    // Stay by the flag if the military is defending its own building and the attack isn't over
                    state = WAITING_TO_DEFEND;
                } else if (buildingToDefend.getWaitingAttackers().isEmpty()) {

                    // All attackers are busy so stand by and wait to see if there is a need to defend again
                    state = WAITING_TO_DEFEND;
                } else {

                    // Fight the next waiting attacker
                    opponent = buildingToDefend.pickWaitingAttacker();
                    opponent.reserveForFight(this);

                    // Walk to fight the opponent
                    state = WALKING_TO_FIGHT_TO_DEFEND;
                    setOffroadTarget(opponent.getPosition());
                }
            }

            case WALKING_TO_DEFEND -> state = WAITING_TO_DEFEND;

            case WALKING_AROUND_AIMLESSLY_WAITING_FOR_STOREHOUSE -> {
                var storage = GameUtils.getClosestStorageOffroadWhereDeliveryIsPossible(
                        position,
                        null,
                        player,
                        rank.toMaterial()
                );

                if (storage != null) {
                    state = RETURNING_TO_STORAGE;
                    setOffroadTarget(storage.getPosition());
                } else {
                    var offroadConnections = map.getPossibleAdjacentOffRoadConnections(position);
                    setOffroadTarget(offroadConnections.get(Math.abs(RANDOM.nextInt()) % offroadConnections.size()));
                }
            }
        }
    }

    @Override
    protected void onEnterBuilding(Building building) {
        if (state == WALKING_TO_TARGET ||
                state == WALKING_TO_TAKE_OVER_BUILDING ||
                state == WALKING_HOME_AFTER_FIGHT ||
                state == DEPLOYED) {
            building.deploySoldier(this);
        }
    }

    @Override
    protected void onReturnToStorage() {
        var connectedStorage = GameUtils.getClosestStorageConnectedByRoadsWhereDeliveryIsPossible(
                position,
                null,
                map,
                rank.toMaterial()
        );
        //var storage = player.getClosestStorage(position, home);

        if (connectedStorage != null) {
            state = RETURNING_TO_STORAGE;
            setTarget(connectedStorage.getPosition());

            return;
        }

        var offroadStorage = GameUtils.getClosestStorageOffroadWhereDeliveryIsPossible(
                position,
                null,
                player,
                rank.toMaterial()
        );

        if (offroadStorage != null) {
            state = RETURNING_TO_STORAGE;
            setOffroadTarget(offroadStorage.getPosition());

            return;
        }

        state = WALKING_AROUND_AIMLESSLY_WAITING_FOR_STOREHOUSE;
        var offroadConnections = map.getPossibleAdjacentOffRoadConnections(position);
        setOffroadTarget(offroadConnections.get(Math.abs(RANDOM.nextInt()) % offroadConnections.size()));
    }

    private Material rankToMaterial(Rank rank) {
        return switch (rank) {
            case PRIVATE_RANK -> PRIVATE;
            case PRIVATE_FIRST_CLASS_RANK -> PRIVATE_FIRST_CLASS;
            case SERGEANT_RANK -> SERGEANT;
            case OFFICER_RANK -> OFFICER;
            case GENERAL_RANK -> GENERAL;
        };
    }

    public void attack(Building building) {

        // Save the building to attack
        buildingToAttack = building;

        // Set state to walking to attack
        state = WALKING_TO_ATTACK;

        // Tell the building that we are an attacker
        building.registerAttacker(this);

        // Walk close to the fighting and wait for a defender to be free
        state = WALKING_TO_ATTACK;

        var taken = Stream.concat(
                        buildingToAttack.getAttackers().stream(),
                        buildingToAttack.getRemoteDefenders().stream()
                )
                .filter(worker -> !Objects.equals(worker, this))
                .filter(Worker::isSoldier)
                .filter(soldier -> !soldier.isInsideBuilding())
                .map(soldier -> soldier.isTraveling() ? soldier.getTarget() : soldier.getPosition())
                .collect(Collectors.toSet());

        var candidates = GameUtils.getHexagonAreaAroundPoint(buildingToAttack.getFlag().getPosition(), 6, map).stream()
                .filter(point -> !taken.contains(point))
                .filter(point -> !map.isBuildingAtPoint(point))
                .filter(point -> !map.isStoneAtPoint(point))
                .filter(point -> (map.isWithinMap(point.upLeft()) && map.getVegetationUpLeft(point).canWalkOn()) ||
                                        (map.isWithinMap(point.left()) && map.getVegetationDownLeft(point).canWalkOn()))
                .filter(point -> (map.isWithinMap(point.upRight()) && map.getVegetationUpRight(point).canWalkOn()) ||
                                        (map.isWithinMap(point.downRight()) && map.getVegetationDownRight(point).canWalkOn()))
                .filter(point -> map.findWayOffroad(position, point, null) != null)
                .sorted((point0, point1) -> {
                            var dist0 = GameUtils.distanceInGameSteps(point0, buildingToAttack.getFlag().getPosition());
                            var dist1 = GameUtils.distanceInGameSteps(point1, buildingToAttack.getFlag().getPosition());

                            if (dist0 == dist1) {
                                return 0;
                            }

                            var diff = dist0 - dist1;

                            return diff / Math.abs(diff);
                        }
                )
                .toList();

        var point = candidates.getFirst();

        // Walk to the attacked building
        setOffroadTarget(point, home.getFlag().getPosition());

        // Become the primary attacker if the meeting point is the building's flag
        if (buildingToAttack.getFlag().getPosition().equals(point)) {
            buildingToAttack.setPrimaryAttacker(this);
        }
    }

    public boolean isFighting() {
        return state == DEFENDING || state == ATTACKING;
    }

    private int getHealthForRank(Rank rank) {
        return switch (rank) {
            case PRIVATE_RANK -> PRIVATE_HEALTH;
            case PRIVATE_FIRST_CLASS_RANK -> PRIVATE_FIRST_CLASS_HEALTH;
            case SERGEANT_RANK -> SERGEANT_HEALTH;
            case OFFICER_RANK -> OFFICER_HEALTH;
            case GENERAL_RANK -> GENERAL_HEALTH;
        };
    }

    public void defendOwnBuilding(Building building) {
        buildingToDefend = building;

        // Register in the building's defense
        // TODO: this looks like a bug - this method is for defending the soldier's own building so it's not a remote defender
        building.registerRemoteDefender(this);

        // Get the primary attacker (the one that will walk to the building's flag and fight there)
        opponent = buildingToDefend.getPrimaryAttacker();

        // Make sure the primary attacker is not already fighting or reserved for a fight by another defender
        if (opponent.isWaitingForFight() || (!opponent.isFighting() && !opponent.isReservedForFight())) {
            buildingToDefend.removeWaitingAttacker(opponent);

            opponent.reserveForFight(this);

            // Fight the attacker
            state = WALKING_TO_FIGHT_TO_DEFEND;

            // Walk to the flag
            setOffroadTarget(buildingToDefend.getFlag().getPosition());
        } else {

            // Re-deploy the soldier if there is no one to defend against
            building.deploySoldier(this);
        }

        /* TODO:
              - If there is an attacker waiting at the flag, reserve it and walk to fight
              - Otherwise, if there is another attacker waiting, pick it and walk to fight
              - If there is a non-primary attacker walking to fight, reserve it and meet up to fight
              - Otherwise stay inside (?)
         */
    }

    public boolean isWaitingForFight() {
        return state == WAITING_FOR_DEFENDING_OPPONENT;
    }

    public void defendOtherBuilding(Building building) {
        buildingToDefend = building;

        // Register in the building's defense
        building.registerRemoteDefender(this);
        home.retrieveHostedSoldier(this);

        // Fight an attacker if there are attackers waiting for opponents
        if (!building.getWaitingAttackers().isEmpty()) {

            // If the building has its own defender, leave the primary attacker for it to handle
            if (building.hasOwnDefender() || building.getNumberOfHostedSoldiers() != 0) {
                var optionalOpponent = building.getWaitingAttackers().stream()
                        .filter(soldier -> !soldier.getPosition().equals(building.getFlag().getPosition()) &&
                                !soldier.getTarget().equals(building.getFlag().getPosition())
                        ).findFirst();

                optionalOpponent.ifPresent(soldier -> opponent = soldier);
            } else {
                opponent = building.getWaitingAttackers().iterator().next();
            }

            if (opponent != null) {
                building.removeWaitingAttacker(opponent);
                opponent.reserveForFight(this);

                // Fight the attacker
                state = WALKING_TO_FIGHT_TO_DEFEND;
                setOffroadTarget(opponent.getPosition());
            }

            // Walk to a point close to the building and wait for an attacker to fight
        } else {

            // Walk close to the fighting and wait for an attacker to be free
            state = WALKING_TO_DEFEND;

            Set<Point> taken = Stream.concat(
                            buildingToDefend.getRemoteDefenders().stream(),
                            buildingToDefend.getAttackers().stream())
                    .filter(Worker::isSoldier)
                    .filter(soldier -> !soldier.isInsideBuilding())
                    .map(soldier -> soldier.isTraveling() ? soldier.getTarget() : soldier.getPosition())
                    .collect(Collectors.toSet());

            var candidates = GameUtils.getHexagonAreaAroundPoint(buildingToDefend.getFlag().getPosition(), 6, map).stream()
                    .filter(point -> !taken.contains(point))
                    .filter(point -> !map.isBuildingAtPoint(point))
                    .filter(point -> !map.isStoneAtPoint(point))
                    .filter(point -> map.getVegetationUpLeft(point).canWalkOn() || map.getVegetationDownLeft(point).canWalkOn())
                    .filter(point -> map.getVegetationUpRight(point).canWalkOn() || map.getVegetationDownRight(point).canWalkOn())
                    .filter(point -> map.findWayOffroad(position, point, null) != null)
                    .sorted((point0, point1) -> {
                                var dist0 = GameUtils.distanceInGameSteps(point0, buildingToDefend.getFlag().getPosition());
                                var dist1 = GameUtils.distanceInGameSteps(point1, buildingToDefend.getFlag().getPosition());

                                if (dist0 == dist1) {
                                    return 0;
                                }

                                var diff = dist0 - dist1;

                                return diff / Math.abs(diff);
                            }
                    )
                    .toList();

            setOffroadTarget(candidates.getFirst(), home.getFlag().getPosition());
        }
    }

    @Override
    protected void onWalkingAndAtFixedPoint() {
        switch (state) {
            case WALKING_TO_TARGET -> {

                // Return to the storage if the target building changed owner
                if (!getTargetBuilding().getPlayer().equals(player)) {

                    // Set state to returning to storage
                    state = RETURNING_TO_STORAGE;
                    returnToStorage();

                    // Return to the storage if the target building is destroyed
                } else if (!getTargetBuilding().isReady()) {

                    // Set state to returning to storage
                    state = RETURNING_TO_STORAGE;
                    returnToStorage();
                }
            }

            // TODO: test below!
            case WALKING_HOME_AFTER_FIGHT ->  {
                var planned = getPlannedPath();

                if (!planned.isEmpty() && home.getFlag().getPosition().equals(planned.getFirst())) {
                    home.openDoor();
                }
            }
        }
    }

    @Override
    protected void onWalkedHalfWay() {
        if (state == State.WALKING_APART_TO_DEFEND) {
            state = DEFENDING;
            fightState = FightState.WAITING;
        } else if (state == WALKING_APART_TO_ATTACK) {
            state = ATTACKING;
            fightState = FightState.WAITING_TO_MAKE_FIRST_HIT;
        }
    }

    private void setBeingHit() {
        int attackerRoll = random.nextInt(opponent.rank.getMaxCombatRoll() + 1);
        int defenderRoll = random.nextInt(rank.getMaxCombatRoll() + 1);

        if (attackerRoll > defenderRoll) {
            fightState = FightState.GETTING_HIT;
        } else {
            fightState = random.nextBoolean()
                    ? FightState.JUMPING_BACK
                    : FightState.STANDING_ASIDE;
        }

        map.reportWorkerStartedAction(this, switch (fightState) {
            case GETTING_HIT -> WorkerAction.GET_HIT;
            case JUMPING_BACK -> WorkerAction.JUMP_BACK;
            case STANDING_ASIDE -> WorkerAction.STAND_ASIDE;
            default -> throw new InvalidGameLogicException("Unexpected fight state");
        });

        countdown = TIME_FOR_HIT;
    }

    private boolean isReadyToFight() {
        return (state == ATTACKING || state == DEFENDING) && fightState == FightState.WAITING;
    }

    private void prepareForFight(Soldier soldier) {

        // Tell the building that this soldier is not waiting anymore as the fight is starting
        if (state == WAITING_FOR_DEFENDING_OPPONENT || state == RESERVED_BY_DEFENDING_OPPONENT) {
            buildingToAttack.removeWaitingAttacker(this);
        } else if (state == WAITING_TO_DEFEND) {
            buildingToDefend.removeWaitingDefender(this);
        } else {
            throw new InvalidGameLogicException("OTHER STATE WHEN STARTING TO WALK APART TO FIGHT: " + state);
        }

        // Remember the opponent
        opponent = soldier;

        // Walk halfway to the next point to not stand on top of the defender
        walkHalfWayOffroadTo(position.left(), OffroadOption.CAN_END_ON_STONE);

        state = WALKING_APART_TO_ATTACK;

        // Tell the flag (if any) that a fight is taking place
        if (map.isFlagAtPoint(position)) {
            var flag = map.getFlagAtPoint(position);
            flag.setFightIsTakingPlace();
        }
    }

    private void reserveForFight(Soldier opponent) {
        buildingToAttack.removeWaitingAttacker(this);
        state = State.RESERVED_BY_DEFENDING_OPPONENT;
        this.opponent = opponent;
    }

    @Override
    void onSetTargetBuilding(Building building) {
        state = WALKING_TO_TARGET;
    }

    private void returnAfterAttackIsOver() {
        if (home.needsMilitaryManning() && home.getPlayer().equals(player)) {
            home.promiseSoldier(this);

            state = WALKING_HOME_AFTER_FIGHT;
            returnHomeOffroad();

            var planned = getPlannedPath();
            if (planned.getFirst().equals(home.getPosition())) {
                home.openDoor();
            }
        } else {
            state = RETURNING_TO_STORAGE;
            returnToStorage();
        }
    }

    @Override
    public boolean isSoldier() {
        return true;
    }

    public boolean isAttacking() {
        return state == ATTACKING;
    }

    public boolean isDefending() {
        return state == DEFENDING;
    }

    public boolean isJumpingBack() {
        return fightState == FightState.JUMPING_BACK;
    }

    public boolean isStandingAside() {
        return fightState == FightState.STANDING_ASIDE;
    }

    public boolean isGettingHit() {
        return fightState == FightState.GETTING_HIT;
    }

    public boolean isHitting() {
        return fightState == FightState.HITTING;
    }

    public boolean isDying() {
        return fightState == FightState.DYING;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return getHealthForRank(rank);
    }

    public boolean isWalkingApartToFight() {
        return state == WALKING_APART_TO_DEFEND || state == WALKING_APART_TO_ATTACK;
    }

    public boolean isWalkingBackToFixedPointAfterFight() {
        return state == WALKING_TO_FIXED_POINT_AFTER_ATTACK || state == WALKING_TO_FIXED_POINT_AFTER_DEFENSE;
    }

    public void recoverHealthOneStep() {
        health = Math.min(health + 1, getHealthForRank(rank));
    }

    public boolean isHurt() {
        return health != getMaxHealth();
    }
}

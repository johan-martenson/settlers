package org.appland.settlers.assets;

import org.appland.settlers.model.Direction;

import static org.appland.settlers.model.Direction.*;

/**
 * Enum representing compass directions used in settlers 2
 */
public enum CompassDirection {
    EAST,
    SOUTH_EAST,
    SOUTH_WEST,
    WEST,
    NORTH_WEST,
    NORTH_EAST;

    public Direction toSimpleDirection() {
        return switch (this) {
            case NORTH_WEST -> UP_LEFT;
            case NORTH_EAST -> UP_RIGHT;
            case EAST -> RIGHT;
            case SOUTH_EAST -> DOWN_RIGHT;
            case SOUTH_WEST -> DOWN_LEFT;
            case WEST -> LEFT;
        };
    }
}

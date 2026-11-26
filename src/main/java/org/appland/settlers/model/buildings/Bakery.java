package org.appland.settlers.model.buildings;

import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;

import static org.appland.settlers.model.Material.BAKER;
import static org.appland.settlers.model.Material.BREAD;
import static org.appland.settlers.model.Material.FLOUR;
import static org.appland.settlers.model.Material.PLANK;
import static org.appland.settlers.model.Material.STONE;
import static org.appland.settlers.model.Material.WATER;
import static org.appland.settlers.model.Size.MEDIUM;

/**
 *
 * @author johan
 */
@HouseSize(size = MEDIUM, material = {PLANK, PLANK, STONE, STONE})
@Production(requiredGoods = {WATER, WATER, WATER, WATER, WATER, WATER, FLOUR, FLOUR, FLOUR, FLOUR, FLOUR, FLOUR}, output = BREAD)
@RequiresWorker(workerType = BAKER)
public class Bakery extends Building {

    public Bakery(Player player0) {
        super(player0);
    }

    @Override
    public void evacuate() throws InvalidUserActionException {
        throw new InvalidUserActionException("Can't evacuate bakery.");
    }
}

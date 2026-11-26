/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

package org.appland.settlers.model.buildings;

import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;

import static org.appland.settlers.model.Material.BUTCHER;
import static org.appland.settlers.model.Material.MEAT;
import static org.appland.settlers.model.Material.PIG;
import static org.appland.settlers.model.Material.PLANK;
import static org.appland.settlers.model.Material.STONE;
import static org.appland.settlers.model.Size.MEDIUM;

/**
 *
 * @author johan
 */
@HouseSize(size = MEDIUM, material = {PLANK, PLANK, STONE, STONE})
@Production(requiredGoods = PIG, output = MEAT)
@RequiresWorker(workerType = BUTCHER)
public class SlaughterHouse extends Building {

    public SlaughterHouse(Player player0) {
        super(player0);
    }

    @Override
    public void evacuate() throws InvalidUserActionException {
        throw new InvalidUserActionException("Can't evacuate slaugher house.");
    }
}

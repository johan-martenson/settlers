/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

package org.appland.settlers.model.buildings;

import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.Size;

import static org.appland.settlers.model.Material.*;

/**
 *
 * @author johan
 */
@HouseSize(size = Size.SMALL, material = {PLANK, PLANK})
@RequiresWorker(workerType = FISHERMAN)
@Production(requiredGoods = {}, output = FISH)
public class Fishery extends Building {

    public Fishery(Player player0) {
        super(player0);
    }

    @Override
    public void evacuate() throws InvalidUserActionException {
        throw new InvalidUserActionException("Can't evacuate fishery.");
    }
}

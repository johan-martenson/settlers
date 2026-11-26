/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

package org.appland.settlers.model.buildings;

import org.appland.settlers.model.InvalidUserActionException;
import org.appland.settlers.model.Player;

import static org.appland.settlers.model.Material.COAL;
import static org.appland.settlers.model.Material.COIN;
import static org.appland.settlers.model.Material.GOLD;
import static org.appland.settlers.model.Material.MINTER;
import static org.appland.settlers.model.Material.PLANK;
import static org.appland.settlers.model.Material.STONE;
import static org.appland.settlers.model.Size.MEDIUM;

/**
 *
 * @author johan
 */
@HouseSize(size = MEDIUM, material = {PLANK, PLANK, STONE, STONE})
@Production(requiredGoods = {GOLD, GOLD, GOLD, GOLD, GOLD, GOLD, COAL, COAL, COAL, COAL, COAL, COAL}, output = COIN)
@RequiresWorker(workerType = MINTER)
public class Mint extends Building {

    public Mint(Player player0) {
        super(player0);
    }

    @Override
    public void evacuate() throws InvalidUserActionException {
        throw new InvalidUserActionException("Cant' evacuate mint.");
    }
}

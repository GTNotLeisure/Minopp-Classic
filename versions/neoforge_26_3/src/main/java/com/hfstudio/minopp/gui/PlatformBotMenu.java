package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;

public class PlatformBotMenu extends BotMenu {
    public PlatformBotMenu(int id, Inventory inventory, TableBotBase bot) {
        super(id, inventory, bot);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        // Configuration uses the versioned settings message.
    }
}

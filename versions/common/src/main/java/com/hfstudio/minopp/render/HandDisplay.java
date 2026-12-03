package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.CardModels;
import com.hfstudio.minopp.gui.PlatformCardModel;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public class HandDisplay extends SimpleContainer {

    public HandDisplay() {
        super(54);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        int base = PlatformCardModel.model(stack);
        if (base > 0) {
            stack = stack.copy();
            PlatformCardModel.apply(stack, CardModels.themedId(base, DisplayConfig.FILE.instance().cardTheme.ordinal()));
        }
        super.setItem(slot, stack);
    }
}

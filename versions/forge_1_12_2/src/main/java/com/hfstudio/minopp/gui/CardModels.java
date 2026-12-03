package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.game.CardFace;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class CardModels {
    private CardModels() {
    }

    public static ItemStack face(CardFace face) {
        ItemStack stack = new ItemStack(Mino.HAND);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("face", face.toTag());
        stack.setTagCompound(tag);
        return stack;
    }
}

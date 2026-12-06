package com.hfstudio.minopp.item;

import java.util.function.Consumer;

import com.hfstudio.minopp.render.TableItemRenderer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class TableItem extends BlockItem {
    public TableItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new TableItemRenderer());
    }
}

package com.hfstudio.minopp.render;

import com.hfstudio.minopp.block.MinoTableEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;

public class FabricTableRenderer extends TableRenderer {
    public FabricTableRenderer(Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(MinoTableEntity table) {
        return true;
    }
}

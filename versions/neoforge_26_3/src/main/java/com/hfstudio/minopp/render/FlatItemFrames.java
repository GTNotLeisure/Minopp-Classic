package com.hfstudio.minopp.render;

import com.google.common.reflect.TypeToken;
import com.hfstudio.minopp.Mino;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderItemInFrameEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

public class FlatItemFrames {
    private static final ContextKey<Boolean> FLAT_ICON = new ContextKey<>(Identifier.fromNamespaceAndPath("minopp", "flat_icon_frame"));

    public static void register(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<ItemFrameRenderer<ItemFrame>>() {
        }, FlatItemFrames::extract);
    }

    private static void extract(ItemFrame frame, ItemFrameRenderState state) {
        ItemStack item = frame.getItem();
        state.setRenderData(FLAT_ICON, item.is(Mino.HAND.get()) || item.is(Mino.COUPON.get()));
    }

    public static void render(RenderItemInFrameEvent event) {
        ItemFrameRenderState state = event.getItemFrameRenderState();
        if (!Boolean.TRUE.equals(state.getRenderData(FLAT_ICON))) return;
        event.getPoseStack().translate(TableFramePose.beforeX(state.rotation), TableFramePose.beforeY(state.rotation), 0);
    }
}

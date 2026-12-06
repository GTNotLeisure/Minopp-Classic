package com.hfstudio.minopp.render;

import com.hfstudio.minopp.Mino;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "minopp", value = Dist.CLIENT)
public class TableItemFrames {
    @SubscribeEvent
    public static void render(RenderItemInFrameEvent event) {
        ItemStack item = event.getItemStack();
        if (!item.is(Mino.TABLE_ITEM.get()) && !item.is(Mino.HAND.get()) && !item.is(Mino.COUPON.get())) return;
        int rotation = event.getItemFrameEntity().getRotation();
        event.getPoseStack().translate(TableFramePose.x(rotation), TableFramePose.y(rotation), 0);
        if (!item.is(Mino.TABLE_ITEM.get()) && FlatIconGraphics.isFast()) {
            var frame = event.getItemFrameEntity();
            var model = Minecraft.getInstance().getItemRenderer().getModel(item, frame.level(), null, frame.getId());
            int light = frame.getType() == EntityType.GLOW_ITEM_FRAME ? LightTexture.FULL_BRIGHT : event.getPackedLight();
            var pose = event.getPoseStack();
            pose.pushPose();
            pose.scale(.5f, .5f, .5f);
            FlatIconGraphics.draw(item, model, ItemDisplayContext.FIXED, pose, event.getMultiBufferSource(), light);
            pose.popPose();
            event.setCanceled(true);
        }
    }
}

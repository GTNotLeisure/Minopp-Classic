package com.hfstudio.minopp;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.entity.TableBot;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import com.hfstudio.minopp.gui.TableGui;
import com.hfstudio.minopp.gui.TableClick;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import com.hfstudio.minopp.block.TableCommand;
import com.hfstudio.minopp.block.TableItem;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = "minopp", name = "Mino++: Classic", useMetadata = true, acceptedMinecraftVersions = "[1.12.2]")
@Mod.EventBusSubscriber(modid = "minopp")
public class Mino {
    @Mod.Instance("minopp")
    public static Mino instance;
    public static final TableBlock TABLE = new TableBlock();
    public static final HandItem HAND = new HandItem();
    public static final Item COUPON = new Item().setRegistryName(id("coupon")).setTranslationKey("minopp.coupon").setCreativeTab(CreativeTabs.MISC);
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("minopp");

    public static ResourceLocation id(String path) {
        return new ResourceLocation("minopp", path);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new TableCommand());
    }

    @Mod.EventHandler
    public void init(FMLPreInitializationEvent event) {
        CardPack.init();
        EntityRegistry.registerModEntity(id("auto_player"), TableBot.class, "auto_player", 0, this, 64, 3, false);
        GameRegistry.registerTileEntity(BlockEntityMinoTable.class, id("mino_table"));
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new TableGui());
        NETWORK.registerMessage(TableClick.class, TableClick.class, 0, Side.SERVER);
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().register(TABLE);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(new TableItem(), HAND, COUPON);
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        for (String name : SOUND_NAMES) {
            ResourceLocation key = id(name);
            event.getRegistry().register(new SoundEvent(key).setRegistryName(key));
        }
    }

    private static final String[] SOUND_NAMES = {"game.play", "game.draw", "game.draw_multi", "game.pass", "game.turn_notice", "game.turn_notice_again", "game.turn_notice_continuous", "game.win", "game.mino_shout", "game.mino_shout_invalid", "game.doubt_success", "game.hand_change"};
}

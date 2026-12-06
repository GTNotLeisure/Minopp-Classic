package com.hfstudio.minopp;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.TaskScheduler;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.entity.TableBot;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import com.hfstudio.minopp.gui.TableGui;
import com.hfstudio.minopp.gui.TableClick;
import com.hfstudio.minopp.gui.TableSelection;
import com.hfstudio.minopp.gui.TableWorldAction;
import com.hfstudio.minopp.gui.TableDebug;
import com.hfstudio.minopp.gui.TableDoubt;
import com.hfstudio.minopp.gui.TableDecision;
import com.hfstudio.minopp.gui.TableColorHover;
import com.hfstudio.minopp.gui.TableWatch;
import com.hfstudio.minopp.gui.TableSnapshot;
import com.hfstudio.minopp.gui.TableNotice;
import com.hfstudio.minopp.gui.TableEffectList;
import com.hfstudio.minopp.gui.TableOpen;
import com.hfstudio.minopp.gui.SettingsClose;
import com.hfstudio.minopp.gui.ThemeSelection;
import com.hfstudio.minopp.gui.ThemeSnapshot;
import com.hfstudio.minopp.gui.ApplySettings;
import com.hfstudio.minopp.gui.BotSettings;
import com.hfstudio.minopp.gui.BotEditorOpen;
import com.hfstudio.minopp.gui.BotEditorSave;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.hfstudio.minopp.block.TableCommand;
import com.hfstudio.minopp.block.TableItem;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.FMLCommonHandler;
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
    public static final Logger LOGGER = LogManager.getLogger("minopp");
    @Mod.Instance("minopp")
    public static Mino instance;
    public static final CreativeTabs TAB = new CreativeTabs("minopp") {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(Mino.TABLE);
        }
    };
    public static final TableBlock TABLE = new TableBlock();
    public static final HandItem HAND = new HandItem();
    public static final Item COUPON = new Item().setRegistryName(id("coupon")).setTranslationKey("minopp.coupon").setCreativeTab(TAB);
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel("minopp");

    public static ResourceLocation id(String path) {
        return new ResourceLocation("minopp", path);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new TableCommand());
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        TaskScheduler.Holder.INSTANCE.clear();
        DevPreview.stop();
    }

    @SubscribeEvent
    public static void serverTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            TaskScheduler.Holder.INSTANCE.tick();
            DevPreview.tick(FMLCommonHandler.instance().getMinecraftServerInstance());
        }
    }

    @Mod.EventHandler
    public void init(FMLPreInitializationEvent event) {
        CardPack.init();
        EntityRegistry.registerModEntity(id("auto_player"), TableBot.class, "auto_player", 0, this, 64, 3, false);
        GameRegistry.registerTileEntity(BlockEntityMinoTable.class, id("mino_table"));
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new TableGui());
        NETWORK.registerMessage(BotEditorOpen.class, BotEditorOpen.class, 18, Side.CLIENT);
        NETWORK.registerMessage(BotEditorSave.class, BotEditorSave.class, 19, Side.SERVER);
        NETWORK.registerMessage(SettingsClose.class, SettingsClose.class, 17, Side.SERVER);
        NETWORK.registerMessage(TableOpen.class, TableOpen.class, 16, Side.SERVER);
        NETWORK.registerMessage(TableEffectList.class, TableEffectList.class, 15, Side.CLIENT);
        NETWORK.registerMessage(TableNotice.class, TableNotice.class, 14, Side.CLIENT);
        NETWORK.registerMessage(TableWorldAction.class, TableWorldAction.class, 12, Side.SERVER);
        NETWORK.registerMessage(TableClick.class, TableClick.class, 0, Side.SERVER);
        NETWORK.registerMessage(ApplySettings.class, ApplySettings.class, 1, Side.SERVER);
        NETWORK.registerMessage(BotSettings.class, BotSettings.class, 2, Side.SERVER);
        NETWORK.registerMessage(TableSelection.class, TableSelection.class, 3, Side.SERVER);
        NETWORK.registerMessage(TableDebug.class, TableDebug.class, 4, Side.SERVER);
        NETWORK.registerMessage(TableDoubt.class, TableDoubt.class, 5, Side.SERVER);
        NETWORK.registerMessage(TableWatch.class, TableWatch.class, 6, Side.SERVER);
        NETWORK.registerMessage(TableSnapshot.class, TableSnapshot.class, 7, Side.CLIENT);
        NETWORK.registerMessage(ThemeSelection.class, ThemeSelection.class, 8, Side.SERVER);
        NETWORK.registerMessage(ThemeSnapshot.class, ThemeSnapshot.class, 9, Side.CLIENT);
        NETWORK.registerMessage(TableDecision.class, TableDecision.class, 10, Side.SERVER);
        NETWORK.registerMessage(TableColorHover.class, TableColorHover.class, 11, Side.SERVER);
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

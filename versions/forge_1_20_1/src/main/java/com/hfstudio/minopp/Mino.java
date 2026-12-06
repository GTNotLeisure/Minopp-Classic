package com.hfstudio.minopp;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.server.ServerLifecycleHooks;

import com.hfstudio.minopp.block.MinoTableBlock;
import com.hfstudio.minopp.block.MinoTableEntity;
import com.hfstudio.minopp.block.TableBlock;
import com.hfstudio.minopp.block.TableCommands;
import com.hfstudio.minopp.config.GameplayConfig;
import com.hfstudio.minopp.entity.TableBot;
import com.hfstudio.minopp.game.CardPack;
import com.hfstudio.minopp.game.TaskScheduler;
import com.hfstudio.minopp.gui.SettingsNetwork;
import com.hfstudio.minopp.item.HandActions;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.item.TableItem;
import com.hfstudio.minopp.item.ItemTooltips;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import com.hfstudio.minopp.render.HandDisplay;

import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("minopp")
public class Mino {

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "minopp");

    private static final DeferredRegister<EntityType<?>> ACTORS = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "minopp");
    public static final RegistryObject<EntityType<TableBot>> BOT = ACTORS.register("auto_player",
            () -> EntityType.Builder.<TableBot>of(TableBot::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .build("minopp:auto_player"));

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(BOT.get(), TableBot.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "minopp");
    public static final RegistryObject<MenuType<ChestMenu>> TABLE_MENU = MENUS.register("table",
            () -> new MenuType<>(Mino::clientMenu, FeatureFlags.DEFAULT_FLAGS));

    private static ChestMenu clientMenu(int id, Inventory inventory) {
        return new ChestMenu(TABLE_MENU.get(), id, inventory, new HandDisplay(), 6);
    }

    private static void serverTick(ServerTickEvent event) {
        if (event.phase == Phase.END) {
            TaskScheduler.Holder.INSTANCE.tick();
            DevPreview.tick(ServerLifecycleHooks.getCurrentServer());
        }
    }

    private static void serverStopped(ServerStoppedEvent event) {
        TaskScheduler.Holder.INSTANCE.clear();
        DevPreview.stop();
    }

    private static void commands(RegisterCommandsEvent event) {
        TableCommands.register(event.getDispatcher());
    }

    private static void chat(ServerChatEvent event) {
        HandActions.chat(event.getPlayer(), event.getRawText());
    }

    private static void tooltip(ItemTooltipEvent event) {
        ItemTooltips.append(event.getItemStack(), event.getEntity(), event.getToolTip());
    }

    private static void breakTable(BreakEvent event) {
        if (!TableBlock.mayBreak(event.getPlayer(), event.getPos(), event.getState())) event.setCanceled(true);
    }

    private static void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && HandActions.attack(player, event.getTarget()))
            event.setCanceled(true);
    }

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "minopp");

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "minopp");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "minopp");
    public static final RegistryObject<MinoTableBlock> TABLE = BLOCKS.register("mino_table", () -> new MinoTableBlock(Properties.of()));
    public static final RegistryObject<BlockItem> TABLE_ITEM = ITEMS.register("mino_table", () -> new TableItem(TABLE.get(), new Item.Properties()));
    public static final RegistryObject<HandItem> HAND = ITEMS.register("hand_cards", () -> new HandItem(new Item.Properties()));
    public static final RegistryObject<Item> COUPON = ITEMS.register("coupon", () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockEntityType<MinoTableEntity>> TABLE_ENTITY = ENTITIES.register(
            "mino_table", () -> BlockEntityType.Builder.of(MinoTableEntity::new, TABLE.get()).build(null));

    public Mino(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        CardPack.init();
        GameplayConfig.FILE.load();
        ACTORS.register(bus);
        TABS.register("minopp", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.minopp"))
                .icon(() -> TABLE_ITEM.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(TABLE_ITEM.get());
                    output.accept(COUPON.get());
                }).build());
        TABS.register(bus);
        bus.addListener(Mino::attributes);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        SettingsNetwork.register();
        MinecraftForge.EVENT_BUS.addListener(Mino::serverTick);
        MinecraftForge.EVENT_BUS.addListener(Mino::serverStopped);
        MinecraftForge.EVENT_BUS.addListener(Mino::commands);
        MinecraftForge.EVENT_BUS.addListener(Mino::chat);
        MinecraftForge.EVENT_BUS.addListener(Mino::tooltip);
        MinecraftForge.EVENT_BUS.addListener(Mino::attack);
        MinecraftForge.EVENT_BUS.addListener(Mino::breakTable);
        bus.addListener(Mino::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(TABLE_ITEM.get());
            event.accept(COUPON.get());
        }
    }
}

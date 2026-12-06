package com.hfstudio.minopp;

import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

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
import com.hfstudio.minopp.item.ItemTooltips;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.hfstudio.minopp.render.HandDisplay;

import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("minopp")
public class Mino {

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "minopp");

    private static final DeferredRegister<EntityType<?>> ACTORS = DeferredRegister.create(Registries.ENTITY_TYPE, "minopp");
    public static final DeferredHolder<EntityType<?>, EntityType<TableBot>> BOT = ACTORS.register("auto_player",
            () -> EntityType.Builder.<TableBot>of(TableBot::new, MobCategory.MISC).sized(0.6F, 1.8F)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("minopp", "auto_player"))));

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(BOT.get(), TableBot.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build());
    }

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "minopp");
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> TABLE_MENU = MENUS.register("table",
            () -> new MenuType<>(Mino::clientMenu, FeatureFlags.DEFAULT_FLAGS));

    private static ChestMenu clientMenu(int id, Inventory inventory) {
        return new ChestMenu(TABLE_MENU.get(), id, inventory, new HandDisplay(), 6);
    }

    private static void serverTick(ServerTickEvent.Post event) {
        TaskScheduler.Holder.INSTANCE.tick();
        DevPreview.tick(event.getServer());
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

    private static void breakTable(BreakBlockEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !TableBlock.mayBreak(player, event.getPos(), event.getState())) {
            event.setCanceled(true);
            event.setNotifyClient(true);
        }
    }

    private static void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && HandActions.attack(player, event.getTarget()))
            event.setCanceled(true);
    }

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "minopp");

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("minopp");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("minopp");
    public static final DeferredBlock<MinoTableBlock> TABLE = BLOCKS.registerBlock("mino_table", MinoTableBlock::new);
    public static final DeferredItem<BlockItem> TABLE_ITEM = ITEMS.registerSimpleBlockItem(TABLE);
    public static final DeferredItem<HandItem> HAND = ITEMS.registerItem("hand_cards", HandItem::new);
    public static final DeferredItem<Item> COUPON = ITEMS.registerSimpleItem("coupon");

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MinoTableEntity>> TABLE_ENTITY = ENTITIES.register(
            "mino_table", () -> new BlockEntityType<>(MinoTableEntity::new, TABLE.get()));

    public Mino(IEventBus bus) {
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
        bus.addListener(SettingsNetwork::register);
        NeoForge.EVENT_BUS.addListener(Mino::serverTick);
        NeoForge.EVENT_BUS.addListener(Mino::serverStopped);
        NeoForge.EVENT_BUS.addListener(Mino::commands);
        NeoForge.EVENT_BUS.addListener(Mino::chat);
        NeoForge.EVENT_BUS.addListener(Mino::tooltip);
        NeoForge.EVENT_BUS.addListener(Mino::attack);
        NeoForge.EVENT_BUS.addListener(Mino::breakTable);
        bus.addListener(Mino::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(TABLE_ITEM.get());
            event.accept(COUPON.get());
        }
    }
}

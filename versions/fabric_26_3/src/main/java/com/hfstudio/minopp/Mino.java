package com.hfstudio.minopp;

import java.util.function.Supplier;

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
import com.hfstudio.minopp.render.HandDisplay;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class Mino implements ModInitializer {
    public static final Supplier<MinoTableBlock> TABLE = () -> Content.TABLE;
    public static final Supplier<BlockItem> TABLE_ITEM = () -> Content.TABLE_ITEM;
    public static final Supplier<HandItem> HAND = () -> Content.HAND;
    public static final Supplier<Item> COUPON = () -> Content.COUPON;
    public static final Supplier<EntityType<TableBot>> BOT = () -> Content.BOT;
    public static final Supplier<BlockEntityType<MinoTableEntity>> TABLE_ENTITY = () -> Content.TABLE_ENTITY;
    public static final Supplier<MenuType<ChestMenu>> TABLE_MENU = () -> Content.TABLE_MENU;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("minopp", path);
    }

    private static class Content {
        private static final MinoTableBlock TABLE = Registry.register(BuiltInRegistries.BLOCK, id("mino_table"), new MinoTableBlock(Properties.of().setId(ResourceKey.create(Registries.BLOCK, id("mino_table")))));
        private static final BlockItem TABLE_ITEM = Registry.register(BuiltInRegistries.ITEM, id("mino_table"), new BlockItem(TABLE, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("mino_table")))));
        private static final HandItem HAND = Registry.register(BuiltInRegistries.ITEM, id("hand_cards"), new HandItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("hand_cards")))));
        private static final Item COUPON = Registry.register(BuiltInRegistries.ITEM, id("coupon"), new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("coupon")))));
        private static final EntityType<TableBot> BOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("auto_player"),
                EntityType.Builder.<TableBot>of(TableBot::new, MobCategory.MISC).sized(.6f, 1.8f).build(ResourceKey.create(Registries.ENTITY_TYPE, id("auto_player"))));
        private static final BlockEntityType<MinoTableEntity> TABLE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mino_table"),
                FabricBlockEntityTypeBuilder.create(MinoTableEntity::new, TABLE).build());
        private static final MenuType<ChestMenu> TABLE_MENU = Registry.register(BuiltInRegistries.MENU, id("table"),
                new MenuType<>(Mino::clientMenu, FeatureFlags.DEFAULT_FLAGS));
    }

    private static ChestMenu clientMenu(int id, Inventory inventory) {
        return new ChestMenu(TABLE_MENU.get(), id, inventory, new HandDisplay(), 6);
    }

    @Override
    public void onInitialize() {
        CardPack.init();
        GameplayConfig.FILE.load();
        TABLE.get();
        FabricDefaultAttributeRegistry.register(BOT.get(), TableBot.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("minopp"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.minopp")).icon(() -> TABLE_ITEM.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(TABLE_ITEM.get());
                    output.accept(COUPON.get());
                }).build());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(TABLE_ITEM.get());
            entries.accept(COUPON.get());
        });
        SettingsNetwork.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> TableCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TaskScheduler.Holder.INSTANCE.tick();
            DevPreview.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TaskScheduler.Holder.INSTANCE.clear();
            DevPreview.stop();
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, parameters) -> HandActions.chat(sender, message.signedContent()));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> TableBlock.mayBreak(player, pos, state));
        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) ->
                player instanceof ServerPlayer server && HandActions.attack(server, target) ? InteractionResult.FAIL : InteractionResult.PASS);
    }
}

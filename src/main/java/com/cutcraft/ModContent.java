package com.cutcraft;

import com.cutcraft.block.MaskGlassBlock;
import com.cutcraft.item.*;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public final class ModContent {
    // No item form: players can never obtain it.
    public static final MaskGlassBlock MASK_GLASS = block("mask_glass");

    public static final SelectionItem SELECTION = item("selection_tool", p -> new SelectionItem(p.durability(250)));
    public static final PenItem PEN = item("pen_tool", p -> new PenItem(p.stacksTo(1)));
    public static final RectangleItem RECTANGLE = item("rectangle_tool", p -> new RectangleItem(p.durability(64)));
    public static final HandItem HAND = item("hand_tool", p -> new HandItem(p.durability(200)));
    public static final ZoomItem ZOOM = item("zoom_tool", p -> new ZoomItem(p.durability(96)));
    public static final RazorItem RAZOR = item("razor_tool", p -> new RazorItem(p.durability(300)));
    public static final TimeStretchItem TIME_STRETCH =
            item("time_stretch_tool", p -> new TimeStretchItem(p.durability(64)));

    private static MaskGlassBlock block(String name) {
        ResourceKey<net.minecraft.world.level.block.Block> key =
                ResourceKey.create(Registries.BLOCK, CutCraft.id(name));
        MaskGlassBlock block = new MaskGlassBlock(BlockBehaviour.Properties.of()
                .setId(key)
                .strength(-1.0F, 3_600_000.0F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noLootTable()
                .randomTicks()
                .pushReaction(PushReaction.BLOCK)
                .isViewBlocking((s, l, pos) -> false)
                .isSuffocating((s, l, pos) -> false));
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    private static <T extends Item> T item(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CutCraft.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CutCraft.id("tools"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.cutcraft"))
                .icon(() -> new ItemStack(RAZOR))
                .displayItems((params, out) -> {
                    out.accept(SELECTION);
                    out.accept(PEN);
                    out.accept(RECTANGLE);
                    out.accept(HAND);
                    out.accept(ZOOM);
                    out.accept(RAZOR);
                    out.accept(TIME_STRETCH);
                })
                .build());
    }
}

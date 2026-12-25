package com.caxar72.forestdrop;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.item.ItemUsageContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ForestAirdrop implements ModInitializer {
    public static final String MOD_ID = "forest_airdrop";
    private static final Identifier ITEM_ID = Identifier.of(MOD_ID, "forest_airdrop");

    public static final Item FOREST_AIRDROP = Registry.register(
        Registries.ITEM, ITEM_ID,
        new AirdropItem(new Item.Settings().maxCount(16)
            .registryKey(RegistryKey.of(RegistryKeys.ITEM, ITEM_ID)))
    );

    public static final ScreenHandlerType<ForestAirdropScreenHandler> BARREL_SCREEN =
        Registry.register(Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "forest_barrel"),
            new ScreenHandlerType<>(ForestAirdropScreenHandler::new, FeatureSet.empty()));

    private static final List<DropSite> ACTIVE_SITES = new ArrayList<>();
    private static final List<Item> BASE_LOOT = List.of(
        Items.DIAMOND, Items.DIAMOND, Items.DIAMOND, Items.EMERALD, Items.EMERALD,
        Items.GOLD_INGOT, Items.GOLD_INGOT, Items.DIAMOND_BLOCK,
        Items.ENCHANTED_GOLDEN_APPLE, Items.TOTEM_OF_UNDYING, Items.NETHERITE_INGOT,
        Items.ANCIENT_DEBRIS, Items.HEART_OF_THE_SEA, Items.ECHO_SHARD
    );

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(ForestAirdrop::tickSites);

        // Only forest airdrop barrels open this custom menu.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (!(world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) return ActionResult.PASS;
            if (!isAirdropBarrel(barrel)) return ActionResult.PASS;

            if (!world.isClient()) {
                player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, user) ->
                        new ForestAirdropScreenHandler(syncId, inventory, barrel, pos, world),
                    Text.literal("Лесная бочка")
                ));
            }
            return ActionResult.SUCCESS;
        });
    }

    private static final int UPGRADE_MARKER_SLOT = 26;
    private static final String UPGRADE_MARKER_PREFIX = "ForestAirdrop#";

    private static Text getUpgradeMarkerName(BarrelBlockEntity barrel) {
        ItemStack marker = barrel.getStack(UPGRADE_MARKER_SLOT);
        if (!marker.isOf(Items.PAPER)) return null;
        return marker.get(DataComponentTypes.CUSTOM_NAME);
    }

    public static boolean isAirdropBarrel(BarrelBlockEntity barrel) {
        Text name = getUpgradeMarkerName(barrel);
        return name != null && name.getString().startsWith(UPGRADE_MARKER_PREFIX);
    }

    public static int getUpgradeLevel(BarrelBlockEntity barrel) {
        Text name = getUpgradeMarkerName(barrel);
        if (name == null) return 0;
        try {
            return Math.max(0, Math.min(3,
                Integer.parseInt(name.getString().substring(UPGRADE_MARKER_PREFIX.length()))));
        } catch (Exception ignored) {
            return 0;
        }
    }

    public static void setUpgradeLevel(BarrelBlockEntity barrel, int level) {
        // Slot 26 is reserved and hidden from the player; its named paper stores the saved level.
        ItemStack marker = new ItemStack(Items.PAPER);
        marker.set(DataComponentTypes.CUSTOM_NAME,
            Text.literal(UPGRADE_MARKER_PREFIX + Math.max(0, Math.min(3, level))));
        barrel.setStack(UPGRADE_MARKER_SLOT, marker);
        barrel.markDirty();
    }

    private static List<Item> lootForLevel(int level) {
        List<Item> loot = new ArrayList<>(BASE_LOOT);
        if (level >= 1) {
            loot.add(Items.IRON_HELMET); loot.add(Items.IRON_CHESTPLATE);
            loot.add(Items.IRON_LEGGINGS); loot.add(Items.IRON_BOOTS);
        }
        if (level >= 2) {
            loot.add(Items.DIAMOND_HELMET); loot.add(Items.DIAMOND_CHESTPLATE);
            loot.add(Items.DIAMOND_LEGGINGS); loot.add(Items.DIAMOND_BOOTS);
        }
        if (level >= 3) {
            loot.add(Items.NETHERITE_HELMET); loot.add(Items.NETHERITE_CHESTPLATE);
            loot.add(Items.NETHERITE_LEGGINGS); loot.add(Items.NETHERITE_BOOTS);
        }
        return loot;
    }

    private static void tickSites(MinecraftServer server) {
        Iterator<DropSite> it = ACTIVE_SITES.iterator();
        while (it.hasNext()) {
            DropSite site = it.next();
            ServerWorld world = server.getWorld(site.dimension);
            if (world == null) { it.remove(); continue; }

            site.ticks++;
            if (site.ticks >= 200) {
                site.ticks = 0;
                if (world.getBlockEntity(site.barrelPos) instanceof BarrelBlockEntity barrel
                    && isAirdropBarrel(barrel)) {
                    List<Integer> emptySlots = new ArrayList<>();
                    for (int slot = 0; slot < UPGRADE_MARKER_SLOT; slot++) {
                        if (barrel.getStack(slot).isEmpty()) emptySlots.add(slot);
                    }
                    if (!emptySlots.isEmpty()) {
                        int slot = emptySlots.get(world.random.nextInt(emptySlots.size()));
                        List<Item> loot = lootForLevel(getUpgradeLevel(barrel));
                        Item item = loot.get(world.random.nextInt(loot.size()));
                        barrel.setStack(slot, new ItemStack(item, 1));
                        barrel.markDirty();
                        world.updateListeners(site.barrelPos, world.getBlockState(site.barrelPos),
                            world.getBlockState(site.barrelPos), Block.NOTIFY_ALL);
                    }
                } else {
                    it.remove();
                }
            }
        }
    }

    private static final class DropSite {
        final RegistryKey<World> dimension;
        final BlockPos barrelPos;
        int ticks;
        DropSite(RegistryKey<World> dimension, BlockPos barrelPos) {
            this.dimension = dimension;
            this.barrelPos = barrelPos.toImmutable();
        }
    }

    public static class AirdropItem extends Item {
        public AirdropItem(Settings settings) { super(settings); }

        @Override
        public ActionResult useOnBlock(ItemUsageContext context) {
            World world = context.getWorld();
            if (world.isClient()) return ActionResult.SUCCESS;
            BlockPos center = context.getBlockPos().offset(context.getSide());

            for (int x = -5; x < 5; x++) {
                for (int z = -5; z < 5; z++) {
                    BlockPos ground = center.add(x, -1, z);
                    BlockPos above = center.add(x, 0, z);
                    BlockPos above2 = center.add(x, 1, z);
                    if (world.getBlockState(ground).isSolidBlock(world, ground)) {
                        world.setBlockState(ground, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_ALL);
                        world.setBlockState(above, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        world.setBlockState(above2, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                        if (!(x == 0 && z == 0) && world.random.nextFloat() < 0.20f) {
                            Block flower = world.random.nextBoolean() ? Blocks.DANDELION : Blocks.POPPY;
                            world.setBlockState(above, flower.getDefaultState(), Block.NOTIFY_ALL);
                        }
                    }
                }
            }

            world.setBlockState(center, Blocks.BARREL.getDefaultState(), Block.NOTIFY_ALL);
            BlockPos[] mossPositions = {
                center.add(1, 0, 0), center.add(-1, 0, 0),
                center.add(0, 0, 1), center.add(0, 0, -1)
            };
            for (BlockPos mossPos : mossPositions) {
                BlockPos mossGround = mossPos.down();
                if (world.getBlockState(mossGround).isSolidBlock(world, mossGround)) {
                    world.setBlockState(mossPos, Blocks.MOSS_CARPET.getDefaultState(), Block.NOTIFY_ALL);
                }
            }

            if (world.getBlockEntity(center) instanceof BarrelBlockEntity barrel) {
                barrel.clear();
                setUpgradeLevel(barrel, 0);
                ACTIVE_SITES.add(new DropSite(world.getRegistryKey(), center));
                barrel.markDirty();
            }

            PlayerEntity player = context.getPlayer();
            if (player != null && !player.getAbilities().creativeMode) context.getStack().decrement(1);
            world.playSound(null, center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.BLOCKS, 1.0f, 1.2f);
            return ActionResult.SUCCESS;
        }
    }
}

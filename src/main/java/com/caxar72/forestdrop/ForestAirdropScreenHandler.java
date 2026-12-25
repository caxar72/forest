package com.caxar72.forestdrop;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ForestAirdropScreenHandler extends ScreenHandler {
    private final Inventory barrelInventory;
    private final PropertyDelegate properties;
    private final BlockPos pos;
    private final World world;

    public ForestAirdropScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(27), BlockPos.ORIGIN, null,
            new ArrayPropertyDelegate(1));
    }

    public ForestAirdropScreenHandler(int syncId, PlayerInventory playerInventory,
                                      BarrelBlockEntity barrel, BlockPos pos, World world) {
        this(syncId, playerInventory, barrel, pos, world, new ArrayPropertyDelegate(1));
        properties.set(0, ForestAirdrop.getUpgradeLevel(barrel));
    }

    private ForestAirdropScreenHandler(int syncId, PlayerInventory playerInventory,
                                       Inventory inventory, BlockPos pos, World world,
                                       PropertyDelegate properties) {
        super(ForestAirdrop.BARREL_SCREEN, syncId);
        this.barrelInventory = inventory;
        this.pos = pos.toImmutable();
        this.world = world;
        this.properties = properties;
        checkSize(inventory, 27);
        addProperties(properties);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }
        addPlayerSlots(playerInventory, 8, 126);
    }

    public int getLevel() { return properties.get(0); }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (world == null || !(world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)
            || !ForestAirdrop.isAirdropBarrel(barrel)) return false;

        int level = ForestAirdrop.getUpgradeLevel(barrel);
        int next = level + 1;
        if (id != next || next > 3 || player.squaredDistanceTo(
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) return false;

        Item costItem = next == 1 ? Items.IRON_INGOT : next == 2 ? Items.DIAMOND : Items.NETHERITE_INGOT;
        int cost = next == 1 ? 12 : next == 2 ? 8 : 4;
        if (!player.getAbilities().creativeMode && count(player.getInventory(), costItem) < cost) return false;
        if (!player.getAbilities().creativeMode) remove(player.getInventory(), costItem, cost);

        ForestAirdrop.setUpgradeLevel(barrel, next);
        properties.set(0, next);
        sendContentUpdates();
        return true;
    }

    private static int count(Inventory inv, Item item) {
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isOf(item)) total += stack.getCount();
        }
        return total;
    }

    private static void remove(Inventory inv, Item item, int amount) {
        for (int i = 0; i < inv.size() && amount > 0; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isOf(item)) continue;
            int take = Math.min(amount, stack.getCount());
            stack.decrement(take);
            amount -= take;
            if (stack.isEmpty()) inv.setStack(i, ItemStack.EMPTY);
        }
        inv.markDirty();
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack stack = slot.getStack();
            newStack = stack.copy();
            if (slotIndex < 27) {
                if (!insertItem(stack, 27, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (!insertItem(stack, 0, 27, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
            if (stack.getCount() == newStack.getCount()) return ItemStack.EMPTY;
            slot.onTakeItem(player, stack);
        }
        return newStack;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        if (world == null) return true;
        return world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel
            && ForestAirdrop.isAirdropBarrel(barrel)
            && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}

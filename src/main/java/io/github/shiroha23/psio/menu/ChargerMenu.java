package io.github.shiroha23.psio.menu;

import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Menu shared by every GUI-based Psi charger: one cell slot, an optional extra slot (e.g. a blood orb), the player
 * inventory, and the Psi and source-resource buffers.
 */
public class ChargerMenu extends AbstractContainerMenu {

    public static final int DATA_COUNT = 8;
    public static final int CELL_SLOT_X = 80;
    public static final int CELL_SLOT_Y = 35;

    /** Position of the optional extra slot; the layout matches the original mod's blood resonator GUI. */
    public static final int EXTRA_SLOT_X = 142;
    public static final int EXTRA_SLOT_Y = 62;

    private final ContainerData data;
    private final BlockPos pos;
    private final int machineSlots;

    /** Creates the menu type; {@code hasExtraSlot} must match what the server side passes. */
    public static MenuType<ChargerMenu> createType(Supplier<MenuType<ChargerMenu>> self, boolean hasExtraSlot) {
        return IMenuTypeExtension.create((id, inv, buf) -> client(self.get(), id, inv, buf, hasExtraSlot));
    }

    private static ChargerMenu client(MenuType<ChargerMenu> type, int id, Inventory inv, RegistryFriendlyByteBuf buf,
                                      boolean hasExtraSlot) {
        return new ChargerMenu(type, id, inv, buf.readBlockPos(), new ItemStackHandler(1),
                hasExtraSlot ? new ItemStackHandler(1) : null, new SimpleContainerData(DATA_COUNT));
    }

    /** Server constructor. */
    public ChargerMenu(MenuType<ChargerMenu> type, int id, Inventory inv, PsiChargerBlockEntity be,
                       @Nullable IItemHandler extraSlot) {
        this(type, id, inv, be.getBlockPos(), be.getInputSlot(), extraSlot, be.getContainerData());
    }

    private ChargerMenu(MenuType<ChargerMenu> type, int id, Inventory inv, BlockPos pos, IItemHandler input,
                        @Nullable IItemHandler extraSlot, ContainerData data) {
        super(type, id);
        checkContainerDataCount(data, DATA_COUNT);
        this.data = data;
        this.pos = pos;

        addSlot(new SlotItemHandler(input, 0, CELL_SLOT_X, CELL_SLOT_Y));
        if (extraSlot != null) {
            addSlot(new SlotItemHandler(extraSlot, 0, EXTRA_SLOT_X, EXTRA_SLOT_Y));
        }
        machineSlots = slots.size();

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    private int readInt(int index) {
        return (data.get(index) & 0xFFFF) | ((data.get(index + 1) & 0xFFFF) << 16);
    }

    public int getPsi() {
        return readInt(0);
    }

    public int getPsiMax() {
        return readInt(2);
    }

    public int getSource() {
        return readInt(4);
    }

    public int getSourceMax() {
        return readInt(6);
    }

    public ItemStack getInputStack() {
        return slots.getFirst().getItem();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
            boolean moved = cell != null && cell.canReceiveCharge() && moveItemStackTo(stack, 0, 1, false);
            if (!moved && machineSlots > 1) {
                moved = moveItemStackTo(stack, 1, machineSlots, false);
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos) instanceof PsiChargerBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64D;
    }
}

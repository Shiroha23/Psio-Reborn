package io.github.shiroha23.psio.util;

import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Finds every Psi cell a player is carrying: main inventory, armour, offhand, plus any registered
 * extra sources (e.g. Curios slots).
 */
public final class CellInventory {

    private static final List<BiConsumer<Player, Consumer<ItemStack>>> EXTRA_SOURCES = new ArrayList<>();

    public static void registerSource(BiConsumer<Player, Consumer<ItemStack>> source) {
        EXTRA_SOURCES.add(source);
    }

    /**
     * All carried cells, in the order they are drained: infinite cells first, then rechargeable cells, and
     * single-use stimulators last so they are kept for emergencies.
     */
    public static List<PsiCell> cells(Player player) {
        List<PsiCell> cells = new ArrayList<>();
        Consumer<ItemStack> collector = stack -> {
            if (!stack.isEmpty()) {
                PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
                if (cell != null) {
                    cells.add(cell);
                }
            }
        };
        Inventory inv = player.getInventory();
        inv.items.forEach(collector);
        inv.offhand.forEach(collector);
        inv.armor.forEach(collector);
        for (BiConsumer<Player, Consumer<ItemStack>> source : EXTRA_SOURCES) {
            source.accept(player, collector);
        }
        cells.sort(Comparator.comparingInt(CellInventory::drainPriority)); // stable: keeps inventory order within a group
        return cells;
    }

    private static int drainPriority(PsiCell cell) {
        if (cell.getMaxCharge() == Integer.MAX_VALUE && !cell.canReceiveCharge()) {
            return 0; // Star of Psi
        }
        return cell.canReceiveCharge() ? 1 : 2;
    }

    /**
     * Draws up to {@code amount} Psi from the player's cells.
     *
     * @return the amount drawn
     */
    public static int drain(Player player, int amount, boolean simulate) {
        int remaining = amount;
        for (PsiCell cell : cells(player)) {
            if (remaining <= 0) {
                break;
            }
            remaining -= cell.extractCharge(remaining, simulate);
        }
        return amount - remaining;
    }

    /**
     * Pushes up to {@code amount} Psi into the player's rechargeable cells.
     *
     * @return the amount inserted
     */
    public static int fill(Player player, int amount) {
        int remaining = amount;
        for (PsiCell cell : cells(player)) {
            if (remaining <= 0) {
                break;
            }
            if (cell.canReceiveCharge()) {
                remaining -= cell.injectCharge(remaining, false);
            }
        }
        return amount - remaining;
    }

    /** Total free space across all rechargeable cells, capped at {@link Integer#MAX_VALUE}. */
    public static int freeSpace(Player player) {
        long total = 0;
        for (PsiCell cell : cells(player)) {
            if (cell.canReceiveCharge()) {
                total += Math.max(0, cell.getMaxCharge() - cell.getStoredCharge());
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    private CellInventory() {
    }
}

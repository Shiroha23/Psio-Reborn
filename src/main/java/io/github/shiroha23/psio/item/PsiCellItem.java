package io.github.shiroha23.psio.item;

import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.registry.PsioDataComponents;
import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Rechargeable Psi cell. Its charge is stored in the {@code psio:charge} data component.
 */
public class PsiCellItem extends Item {

    public static final int BAR_COLOR = 0x01BFFE;

    private final CellTier tier;

    public PsiCellItem(CellTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public CellTier getTier() {
        return tier;
    }

    public PsiCell createCell(ItemStack stack) {
        return new Cell(stack, tier);
    }

    public ItemStack createFull() {
        ItemStack stack = new ItemStack(this);
        stack.set(PsioDataComponents.CHARGE.get(), tier.capacity());
        return stack;
    }

    /** Charge changes every tick while regenerating; don't replay the "pull out" animation for that. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * createCell(stack).getChargeFraction());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PsiCell cell = createCell(stack);
        tooltip.add(PsioText.psiEnergy(cell.getStoredCharge(), cell.getMaxCharge()));
        tooltip.add(PsioText.info("tooltip.psio.cell"));
    }

    private record Cell(ItemStack stack, CellTier tier) implements PsiCell {

        @Override
        public int getStoredCharge() {
            return Mth.clamp(stack.getOrDefault(PsioDataComponents.CHARGE.get(), 0), 0, getMaxCharge());
        }

        @Override
        public int getMaxCharge() {
            return tier.capacity();
        }

        @Override
        public int extractCharge(int amount, boolean simulate) {
            int stored = getStoredCharge();
            int moved = Math.min(Math.max(amount, 0), stored);
            if (!simulate && moved > 0) {
                stack.set(PsioDataComponents.CHARGE.get(), stored - moved);
            }
            return moved;
        }

        @Override
        public int injectCharge(int amount, boolean simulate) {
            int stored = getStoredCharge();
            int moved = Math.min(Math.max(amount, 0), getMaxCharge() - stored);
            if (!simulate && moved > 0) {
                stack.set(PsioDataComponents.CHARGE.get(), stored + moved);
            }
            return moved;
        }

        @Override
        public void setCharge(int amount) {
            stack.set(PsioDataComponents.CHARGE.get(), Mth.clamp(amount, 0, getMaxCharge()));
        }
    }
}

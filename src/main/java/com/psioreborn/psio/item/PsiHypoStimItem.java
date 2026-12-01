package com.psioreborn.psio.item;

import com.psioreborn.psio.PsioConfig;
import com.psioreborn.psio.api.PsiCell;
import com.psioreborn.psio.registry.PsioDataComponents;
import com.psioreborn.psio.util.PsioText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Single-use Psi cell. A freshly crafted stimulator has no charge component and counts as full;
 * once drained it is destroyed.
 */
public class PsiHypoStimItem extends Item {

    public PsiHypoStimItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int capacity() {
        return PsioConfig.SPEC.isLoaded() ? PsioConfig.PSI_STIM_CAPACITY.get() : PsioConfig.PSI_STIM_CAPACITY.getDefault();
    }

    public PsiCell createCell(ItemStack stack) {
        return new Stim(stack);
    }

    /** Charge changes every tick while regenerating; don't replay the "pull out" animation for that. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(PsioDataComponents.CHARGE.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * createCell(stack).getChargeFraction());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return PsiCellItem.BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PsiCell cell = createCell(stack);
        tooltip.add(PsioText.psiEnergy(cell.getStoredCharge(), cell.getMaxCharge()));
        tooltip.add(PsioText.info("tooltip.psio.hypostim"));
    }

    private record Stim(ItemStack stack) implements PsiCell {

        @Override
        public int getStoredCharge() {
            return Mth.clamp(stack.getOrDefault(PsioDataComponents.CHARGE.get(), getMaxCharge()), 0, getMaxCharge());
        }

        @Override
        public int getMaxCharge() {
            return capacity();
        }

        @Override
        public int extractCharge(int amount, boolean simulate) {
            int stored = getStoredCharge();
            int moved = Math.min(Math.max(amount, 0), stored);
            if (!simulate && moved > 0) {
                if (stored - moved <= 0) {
                    stack.shrink(1);
                } else {
                    stack.set(PsioDataComponents.CHARGE.get(), stored - moved);
                }
            }
            return moved;
        }

        @Override
        public boolean canReceiveCharge() {
            return false;
        }

        @Override
        public int injectCharge(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public void setCharge(int amount) {
            // NO-OP: stimulators cannot be recharged
        }
    }
}

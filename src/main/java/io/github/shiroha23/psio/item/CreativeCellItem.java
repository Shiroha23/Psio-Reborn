package io.github.shiroha23.psio.item;

import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * "Star of Psi": a creative-only cell with infinite charge.
 */
public class CreativeCellItem extends Item {

    public static final PsiCell INFINITE = new PsiCell() {
        @Override
        public int getStoredCharge() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int getMaxCharge() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int extractCharge(int amount, boolean simulate) {
            return Math.max(amount, 0);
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
            // NO-OP
        }
    };

    public CreativeCellItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PsioText.info("tooltip.psio.creative_cell"));
        tooltip.add(Component.translatable("tooltip.psio.creative_only").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}

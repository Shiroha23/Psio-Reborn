package io.github.shiroha23.psio.recipe;

import com.mojang.serialization.MapCodec;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.registry.PsioRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * A shaped recipe that carries the stored charge of the input cell over to the upgraded output cell.
 * Uses exactly the same JSON format as {@code minecraft:crafting_shaped}.
 */
public class CellUpgradeRecipe extends ShapedRecipe {

    public CellUpgradeRecipe(ShapedRecipe base) {
        // ShapedRecipe#getResultItem ignores its registry argument and just returns the stored result
        super(base.getGroup(), base.category(), base.pattern, base.getResultItem(null), base.showNotification());
    }

    private static ShapedRecipe toBase(CellUpgradeRecipe recipe) {
        return recipe;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        PsiCell resultCell = result.getCapability(PsioCapabilities.PSI_CELL);
        if (resultCell != null) {
            for (int i = 0; i < input.size(); i++) {
                PsiCell ingredientCell = input.getItem(i).getCapability(PsioCapabilities.PSI_CELL);
                if (ingredientCell != null) {
                    resultCell.setCharge(ingredientCell.getStoredCharge());
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return PsioRegistries.CELL_UPGRADE.get();
    }

    public static class Serializer implements RecipeSerializer<CellUpgradeRecipe> {

        private static final MapCodec<CellUpgradeRecipe> CODEC =
                RecipeSerializer.SHAPED_RECIPE.codec().xmap(CellUpgradeRecipe::new, CellUpgradeRecipe::toBase);
        private static final StreamCodec<RegistryFriendlyByteBuf, CellUpgradeRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPED_RECIPE.streamCodec().map(CellUpgradeRecipe::new, CellUpgradeRecipe::toBase);

        @Override
        public MapCodec<CellUpgradeRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CellUpgradeRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

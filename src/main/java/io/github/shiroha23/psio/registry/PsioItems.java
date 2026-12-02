package io.github.shiroha23.psio.registry;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.item.CreativeCellItem;
import io.github.shiroha23.psio.item.PsiCellItem;
import io.github.shiroha23.psio.item.PsiHypoStimItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class PsioItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Psio.MOD_ID);

    public static final Map<CellTier, DeferredItem<PsiCellItem>> PSI_CELLS = new EnumMap<>(CellTier.class);

    static {
        for (CellTier tier : CellTier.values()) {
            PSI_CELLS.put(tier, ITEMS.register(tier.id(), () -> new PsiCellItem(tier, new Item.Properties())));
        }
    }

    public static final DeferredItem<CreativeCellItem> CREATIVE_CELL =
            ITEMS.register("creative_cell", () -> new CreativeCellItem(new Item.Properties()));

    public static final DeferredItem<PsiHypoStimItem> PSI_HYPOSTIM =
            ITEMS.register("psi_hypostim", () -> new PsiHypoStimItem(new Item.Properties()));

    public static final DeferredItem<BlockItem> PSI_GLASS =
            ITEMS.registerSimpleBlockItem(PsioBlocks.PSI_GLASS);

    /** Only registered when the Flux Resonator is enabled in the startup config. */
    public static final DeferredRegister.Items FLUX_ITEMS = DeferredRegister.createItems(Psio.MOD_ID);

    public static final DeferredItem<BlockItem> FLUX_RESONATOR =
            FLUX_ITEMS.registerSimpleBlockItem(PsioBlocks.FLUX_RESONATOR);

    private PsioItems() {
    }
}

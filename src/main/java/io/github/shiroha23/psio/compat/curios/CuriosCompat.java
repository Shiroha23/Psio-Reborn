package io.github.shiroha23.psio.compat.curios;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.util.CellInventory;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Lets cells worn in Curios slots power Psi regeneration. Only class-loaded when Curios is present.
 * Which items fit which slot is data-driven: see {@code data/curios/tags/item/charm.json}.
 */
public final class CuriosCompat {

    public static void init() {
        Psio.LOGGER.info("Curios found, enabling Psi cells in curio slots.");
        CellInventory.registerSource((player, collector) ->
                CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
                    IItemHandlerModifiable equipped = handler.getEquippedCurios();
                    for (int i = 0; i < equipped.getSlots(); i++) {
                        collector.accept(equipped.getStackInSlot(i));
                    }
                }));
    }

    private CuriosCompat() {
    }
}

package io.github.shiroha23.psio.api;

import io.github.shiroha23.psio.Psio;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import org.jetbrains.annotations.Nullable;

public final class PsioCapabilities {

    public static final ItemCapability<PsiCell, Void> PSI_CELL =
            ItemCapability.createVoid(Psio.id("psi_cell"), PsiCell.class);

    public static final BlockCapability<PsiProvider, @Nullable Direction> PSI_PROVIDER =
            BlockCapability.createSided(Psio.id("psi_provider"), PsiProvider.class);

    private PsioCapabilities() {
    }
}

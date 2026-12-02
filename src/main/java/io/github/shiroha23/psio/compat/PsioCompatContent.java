package io.github.shiroha23.psio.compat;

import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.menu.ChargerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Handles to optional integration content, typed only with Psio's own classes so that client code can use them
 * without class-loading anything from the other mods. A field stays {@code null} when its mod is absent or the
 * generator is disabled.
 */
public final class PsioCompatContent {

    @Nullable
    public static Supplier<MenuType<ChargerMenu>> bloodMenu;
    @Nullable
    public static Supplier<MenuType<ChargerMenu>> essentiaMenu;

    /** Generators that render their cell and spell circle in the world. */
    @Nullable
    public static Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> starlightBlockEntity;
    @Nullable
    public static Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> emberBlockEntity;
    @Nullable
    public static Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> manaBlockEntity;

    private PsioCompatContent() {
    }
}

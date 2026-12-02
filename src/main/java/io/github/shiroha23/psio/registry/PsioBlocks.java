package io.github.shiroha23.psio.registry;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PsioBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Psio.MOD_ID);

    public static final DeferredBlock<TransparentBlock> PSI_GLASS = BLOCKS.register("psi_glass",
            () -> new TransparentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false)
                    .isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)));

    /** Only registered when the Flux Resonator is enabled in the startup config. */
    public static final DeferredRegister.Blocks FLUX_BLOCKS = DeferredRegister.createBlocks(Psio.MOD_ID);

    public static final DeferredBlock<PsiChargerBlock> FLUX_RESONATOR = FLUX_BLOCKS.register("flux_resonator",
            () -> new PsiChargerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4F, 6F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion(),
                    PsioRegistries.FLUX_RESONATOR_BE, PsiChargerBlock.Interaction.MENU, "tooltip.psio.charger.forge_energy"));

    private PsioBlocks() {
    }
}

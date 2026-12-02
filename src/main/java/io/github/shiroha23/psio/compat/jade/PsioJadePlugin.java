package io.github.shiroha23.psio.compat.jade;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Shows the Psi buffer of Psio machines. Jade already shows FE and item slots on its own.
 * Only loaded by Jade's annotation scan, so it never touches Jade classes when Jade is absent.
 */
@WailaPlugin
public class PsioJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PsiBufferProvider.INSTANCE, PsiChargerBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PsiBufferProvider.INSTANCE, PsiChargerBlock.class);
    }

    public enum PsiBufferProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = Psio.id("psi_buffer");
        private static final String TAG_PSI = "PsioPsi";
        private static final String TAG_MAX = "PsioPsiMax";

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(TAG_MAX)) {
                tooltip.add(PsioText.psiEnergy(data.getInt(TAG_PSI), data.getInt(TAG_MAX)));
            }
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof PsiChargerBlockEntity be) {
                data.putInt(TAG_PSI, be.getPsi());
                data.putInt(TAG_MAX, be.getPsiCapacity());
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}

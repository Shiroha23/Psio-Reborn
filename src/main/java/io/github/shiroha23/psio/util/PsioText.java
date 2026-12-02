package io.github.shiroha23.psio.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.text.NumberFormat;
import java.util.Locale;

public final class PsioText {

    private static final NumberFormat FORMAT = NumberFormat.getIntegerInstance(Locale.ROOT);

    public static String number(long value) {
        synchronized (FORMAT) {
            return FORMAT.format(value);
        }
    }

    public static MutableComponent psiEnergy(int stored, int max) {
        return Component.translatable("tooltip.psio.psi_energy", number(stored), number(max))
                .withStyle(ChatFormatting.AQUA);
    }

    public static MutableComponent fraction(long stored, long max, String unit) {
        return Component.literal(number(stored) + " / " + number(max) + " " + unit);
    }

    public static MutableComponent info(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }

    private PsioText() {
    }
}

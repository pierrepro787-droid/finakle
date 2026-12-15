package fr.contraintessmp.client;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Identité visuelle des cinq niveaux : couleur, ton, accroche et emblème (objet Minecraft). */
final class Levels {
    private Levels() {}

    private static final Map<Integer, ItemStack> EMBLEMS = new HashMap<>();

    /** Couleur principale : du jaune pâle au blanc éclatant ; le niveau Chaos pulse jaune / blanc. */
    static int color(int level) {
        return switch (clamp(level)) {
            case 1 -> 0xFFFFF59D;
            case 2 -> 0xFFFFEB00;
            case 3 -> 0xFFFFC107;
            case 4 -> 0xFFFFFFFF;
            default -> {
                float p = (float) (Math.sin(System.currentTimeMillis() / 260.0) + 1.0) / 2f;
                yield Gfx.lerp(0xFFFFFFFF, 0xFFFFEB00, p);
            }
        };
    }

    /** Fond sombre des pastilles / icônes (rose foncé de plus en plus profond). */
    static int dark(int level) {
        return switch (clamp(level)) {
            case 1 -> 0xFFB0136B;
            case 2 -> 0xFFA01062;
            case 3 -> 0xFF8E0D58;
            case 4 -> 0xFF7C0A4E;
            default -> 0xFF5E073C;
        };
    }

    static int light(int level) {
        return switch (clamp(level)) {
            case 1 -> 0xFFFFFDE7;
            case 2 -> 0xFFFFF9C4;
            case 3 -> 0xFFFFF59D;
            default -> 0xFFFFFFFF;
        };
    }

    static String tagline(int level) {
        return switch (clamp(level)) {
            case 1 -> "Tranquille, on s'échauffe";
            case 2 -> "Ça commence à se corser";
            case 3 -> "Aïe, ça va piquer !";
            case 4 -> "Danger : sortez les mouchoirs";
            default -> "C'EST LE CHAOS TOTAL !";
        };
    }

    static ItemStack emblem(int level) {
        return EMBLEMS.computeIfAbsent(clamp(level), l -> new ItemStack(emblemItem(l)));
    }

    private static Item emblemItem(int level) {
        return switch (level) {
            case 1 -> Items.EMERALD;
            case 2 -> Items.LIME_DYE;
            case 3 -> Items.BLAZE_POWDER;
            case 4 -> Items.TNT;
            default -> Items.WITHER_SKELETON_SKULL;
        };
    }

    private static int clamp(int level) { return Math.max(1, Math.min(5, level)); }
}

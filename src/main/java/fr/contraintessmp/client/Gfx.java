package fr.contraintessmp.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.Locale;

/** Palette Shine (rose + jaune), style cartoon à gros contours, et petits utilitaires de dessin. */
final class Gfx {
    private Gfx() {}

    static final int PINK = 0xFFFF1493;
    static final int PINK_LIGHT = 0xFFFFA6D5;
    static final int PINK_DARK = 0xFFC70E73;
    static final int YELLOW = 0xFFFFEB00;
    static final int YELLOW_DARK = 0xFFC9B000;
    /** Fond des panneaux : rose soutenu (nom conservé pour compatibilité). */
    static final int PLUM = 0xFFE5127F;
    static final int PLUM_LIGHT = 0xFFFF4DAA;
    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFFFFE3F1;
    /** Contour épais « bande dessinée ». */
    static final int OUTLINE = 0xFF3A0526;

    static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }

    static int alpha(int argb, float a) {
        int al = Math.round(((argb >>> 24) & 0xFF) * clamp01(a));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        t = clamp01(t);
        int a = (int) (((c1 >>> 24) & 0xFF) + ((((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t));
        int r = (int) (((c1 >> 16) & 0xFF) + ((((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t));
        int g = (int) (((c1 >> 8) & 0xFF) + ((((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t));
        int b = (int) ((c1 & 0xFF) + (((c2 & 0xFF) - (c1 & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Boîte aux coins coupés : fond + liseré. */
    static void box(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        c.fill(x + 1, y, x + w - 1, y + 1, border);
        c.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        c.fill(x, y + 1, x + 1, y + h - 1, border);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    /** Panneau cartoon : ombre portée dure, contour épais sombre, liseré de couleur et reflet. */
    static void cartoonBox(DrawContext c, int x, int y, int w, int h, int fill, int accent) {
        c.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x66000000);
        box(c, x, y, w, h, OUTLINE, OUTLINE);
        box(c, x + 2, y + 2, w - 4, h - 4, fill, accent);
        c.fill(x + 4, y + 3, x + w - 4, y + 4, alpha(WHITE, 0.22f));
    }

    /** Barre dégradée rose → jaune de gauche à droite. */
    static void gradientBar(DrawContext c, int x, int y, int w, int h, float alpha) {
        for (int i = 0; i < w; i++) {
            int col = alpha(lerp(PINK, YELLOW, w <= 1 ? 0f : i / (float) (w - 1)), alpha);
            c.fill(x + i, y, x + i + 1, y + h, col);
        }
    }

    static void text(DrawContext c, TextRenderer tr, String s, float x, float y, float scale, int color, boolean shadow) {
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        m.scale(scale, scale, 1f);
        c.drawText(tr, s, 0, 0, color, shadow);
        m.pop();
    }

    static void textCentered(DrawContext c, TextRenderer tr, String s, float cx, float y, float scale, int color, boolean shadow) {
        float w = tr.getWidth(s) * scale;
        text(c, tr, s, cx - w / 2f, y, scale, color, shadow);
    }

    static void textRight(DrawContext c, TextRenderer tr, String s, float right, float y, float scale, int color, boolean shadow) {
        float w = tr.getWidth(s) * scale;
        text(c, tr, s, right - w, y, scale, color, shadow);
    }

    /** Texte avec gros contour sombre (effet autocollant / titre de dessin animé). */
    static void outlined(DrawContext c, TextRenderer tr, String s, float x, float y, float scale, int color, int outline) {
        float d = Math.max(1f, scale * 0.5f);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) text(c, tr, s, x + dx * d, y + dy * d, scale, outline, false);
            }
        }
        text(c, tr, s, x, y, scale, color, false);
    }

    static void outlinedCentered(DrawContext c, TextRenderer tr, String s, float cx, float y, float scale, int color, int outline) {
        float w = tr.getWidth(s) * scale;
        outlined(c, tr, s, cx - w / 2f, y, scale, color, outline);
    }

    /** Dessine un objet Minecraft à la taille 'size' px GUI. */
    static void item(DrawContext c, ItemStack stack, float x, float y, float size) {
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(x, y, 0f);
        float s = size / 16f;
        m.scale(s, s, 1f);
        c.drawItem(stack, 0, 0);
        m.pop();
    }

    /** Expressions de la mascotte (fichiers textures/gui/mascot/<nom>_64.png et _128.png). */
    enum Mood {
        HAPPY("happy"), MISCHIEVOUS("mischievous"), SURPRISED("surprised"),
        SCARED("scared"), ANGRY("angry"), CHAOS("chaos");

        final Identifier tex64;
        final Identifier tex128;

        Mood(String name) {
            this.tex64 = Identifier.of("shine_roulettinette", "textures/gui/mascot/" + name + "_64.png");
            this.tex128 = Identifier.of("shine_roulettinette", "textures/gui/mascot/" + name + "_128.png");
        }

        /** Expression associée à un niveau de difficulté (1 à 5). */
        static Mood forLevel(int level) {
            return switch (level) {
                case 1 -> HAPPY;
                case 2 -> MISCHIEVOUS;
                case 3 -> SURPRISED;
                case 4 -> SCARED;
                default -> CHAOS;
            };
        }
    }

    /** Dessine la mascotte (expression par défaut : heureuse). */
    static void mascot(DrawContext c, int x, int y, int size, boolean big, float alpha) {
        mascot(c, x, y, size, Mood.HAPPY, big, alpha);
    }

    /** Dessine la mascotte avec une expression donnée, à la taille 'size' px GUI. */
    static void mascot(DrawContext c, int x, int y, int size, Mood mood, boolean big, float alpha) {
        if (alpha < 0.35f) return; // la texture n'est pas fondue : on l'affiche une fois le fond assez opaque
        int tex = big ? 128 : 64;
        Identifier id = big ? mood.tex128 : mood.tex64;
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate((float) x, (float) y, 0f);
        float s = size / (float) tex;
        m.scale(s, s, 1f);
        c.drawTexture(RenderLayer::getGuiTextured, id, 0, 0, 0f, 0f, tex, tex, tex, tex);
        m.pop();
    }

    /** Petits losanges de niveau (1 à 5), à la couleur du niveau. */
    static void levelPips(DrawContext c, int rightX, int y, int level, float alpha) {
        int on = Levels.color(level);
        for (int i = 0; i < 5; i++) {
            int x = rightX - (5 - i) * 8;
            boolean lit = i < level;
            c.fill(x - 1, y - 1, x + 7, y + 7, alpha(OUTLINE, alpha));
            c.fill(x, y, x + 6, y + 6, alpha(lit ? on : PLUM_LIGHT, alpha));
            if (lit) c.fill(x + 1, y + 1, x + 3, y + 3, alpha(WHITE, alpha * 0.8f));
        }
    }

    /** 75 → « 01:15 », 3725 → « 1:02:05 » (entrée en ticks à 20 TPS). */
    static String time(long ticks) {
        long s = Math.max(0, ticks) / 20;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
                     : String.format(Locale.ROOT, "%02d:%02d", m, sec);
    }
}

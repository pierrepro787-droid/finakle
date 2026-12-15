package fr.contraintessmp.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.contraintessmp.Rule;
import fr.contraintessmp.RuleCatalog;
import fr.contraintessmp.ShineSounds;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.List;

/**
 * Animation de roulette plein écran : deux rouleaux qui défilent puis ralentissent
 * (1. joueur sélectionné, 2. contrainte), puis révélation avec confettis, rayons et carte à la couleur du niveau.
 * Le résultat vient du serveur ; le client ne fait que l'afficher et jouer les sons.
 */
final class RouletteOverlay {
    private RouletteOverlay() {}

    // Chronologie (ms depuis la réception du paquet). REVEAL_MS doit rester ~ égal à ROULETTE_TICKS*50 côté serveur.
    private static final long FADE_IN_MS = 400;
    private static final long R1_START = 400, R1_DUR = 4200;
    private static final long R2_START = 5700, R2_DUR = 4200;
    static final long REVEAL_MS = R2_START + R2_DUR;      // 9900
    private static final long TOTAL_MS = 14500;
    private static final long FADE_OUT_MS = 700;
    private static final int FINAL_IDX = 34;

    static final class Run {
        final long start = System.currentTimeMillis();
        final long id;
        final String target;
        final String ruleId;
        final String ruleName;
        final String ruleDescription;
        final int level;
        final boolean preview;
        final List<String> players;
        final List<String> pool;      // noms affichés sur le rouleau 2
        final List<String> poolIds;   // identifiants correspondants (pour les icônes)
        int lastIdx1 = -1, lastIdx2 = -1;
        long lastClickMs;
        boolean startPlayed, slow1, slow2, selected, revealed;

        Run(long id, String target, String ruleId, int level, boolean preview, List<String> players, List<String> ids) {
            this.id = id;
            this.target = target;
            this.ruleId = ruleId;
            Rule rule = RuleCatalog.byId(ruleId);
            this.ruleName = rule != null ? rule.name() : ruleId;
            this.ruleDescription = rule != null ? rule.description() : "";
            this.level = level;
            this.preview = preview;
            this.players = players.isEmpty() ? List.of(target) : players;
            List<String> names = new ArrayList<>();
            List<String> keptIds = new ArrayList<>();
            for (String pid : ids) {
                Rule r = RuleCatalog.byId(pid);
                names.add(r != null ? r.name() : pid);
                keptIds.add(pid);
            }
            if (!names.contains(ruleName)) {
                names.add(ruleName);
                keptIds.add(ruleId);
            }
            this.pool = names;
            this.poolIds = keptIds;
        }
    }

    static void handle(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (o.has("cancel") && o.get("cancel").getAsBoolean()) {
                ClientState.roulette = null;
                return;
            }
            long id = o.has("id") ? o.get("id").getAsLong() : -1L;
            // Même tirage reçu deux fois : on ne relance pas l'animation (id -1 = aperçu, toujours rejoué)
            if (id >= 0 && id == ClientState.lastRunId) return;
            ClientState.lastRunId = id;

            List<String> players = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("players")) players.add(e.getAsString());
            List<String> pool = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("pool")) pool.add(e.getAsString());
            ClientState.roulette = new Run(id, o.get("target").getAsString(), o.get("rule").getAsString(),
                o.get("level").getAsInt(), o.get("preview").getAsBoolean(), players, pool);
        } catch (RuntimeException ignored) {
            ClientState.roulette = null;
        }
    }

    /** La mascotte réagit à chaque étape de l'animation puis à la difficulté de la contrainte révélée. */
    private static Gfx.Mood mascotMood(Run r, long t) {
        if (t < R1_START) return Gfx.Mood.HAPPY;
        if (t < R1_START + R1_DUR) return Gfx.Mood.MISCHIEVOUS;     // la roue du joueur tourne
        if (t < R2_START + R2_DUR) return Gfx.Mood.SURPRISED;       // joueur trouvé, suspense sur la contrainte
        return Gfx.Mood.forLevel(r.level);                          // révélation
    }

    static void render(DrawContext c, TextRenderer tr, int sw, int sh) {
        Run r = ClientState.roulette;
        if (r == null) return;
        long t = System.currentTimeMillis() - r.start;
        if (t > TOTAL_MS) {
            ClientState.roulette = null;
            return;
        }

        if (!r.startPlayed) {
            r.startPlayed = true;
            ShineAudio.play(ShineSounds.SFX_SPIN_START, 1.0f);
        }

        float alpha = Gfx.clamp01(t / (float) FADE_IN_MS);
        if (t > TOTAL_MS - FADE_OUT_MS) alpha = Gfx.clamp01((TOTAL_MS - t) / (float) FADE_OUT_MS);

        int lvlColor = Levels.color(r.level);
        boolean r1Landed = t >= R1_START + R1_DUR;
        boolean r2Landed = t >= R2_START + R2_DUR;
        long dtReveal = t - (R2_START + R2_DUR);

        MatrixStack m = c.getMatrices();
        m.push();
        if (r2Landed && r.level >= 5) {
            // Niveau Chaos : l'écran tremble
            m.translate((float) (Math.sin(t / 23.0) * 2.5), (float) (Math.cos(t / 19.0) * 2.0), 0f);
        }

        // Fond sombre prune, teinté à la couleur du niveau pendant la révélation
        c.fill(-4, -4, sw + 4, sh + 4, Gfx.alpha(0xFF7A0A45, 0.8f * alpha));
        if (r2Landed) {
            c.fill(-4, -4, sw + 4, sh + 4, Gfx.alpha(Levels.dark(r.level), 0.35f * Gfx.clamp01(dtReveal / 400f) * alpha));
            rays(c, sw / 2f, sh / 2f, t, Gfx.alpha(lvlColor, 0.16f * alpha));
        }

        int cx = sw / 2;
        int reelW = Math.min(sw - 30, 440);
        int reelX = cx - reelW / 2;
        int reelH = 40;
        int y0 = Math.max(4, (sh - 232) / 2);

        // --- Titre + mascotte
        String title = "SHINE ROULETTINETTE";
        float titleScale = 1.6f;
        float titleW = tr.getWidth(title) * titleScale;
        float rowW = 32 + 8 + titleW;
        float rowX = cx - rowW / 2f;
        int bob = (int) Math.round(Math.sin(t / 220.0) * 2.0);
        Gfx.mascot(c, (int) rowX, y0 + bob, 32, mascotMood(r, t), true, alpha);
        Gfx.outlined(c, tr, title, rowX + 40, y0 + 10, titleScale, Gfx.alpha(Gfx.YELLOW, alpha), Gfx.alpha(Gfx.OUTLINE, alpha));
        c.fill((int) rowX + 40, y0 + 27, (int) (rowX + 40 + titleW), y0 + 29, Gfx.alpha(Gfx.YELLOW, alpha));

        // --- Rouleau 1 : joueur
        int y1 = y0 + 38;
        if (!r1Landed) {
            Gfx.textCentered(c, tr, "LE JOUEUR SÉLECTIONNÉ EST…", cx, y1, 1f, Gfx.alpha(Gfx.PINK_LIGHT, alpha), true);
        } else {
            float pop = 1.15f + 0.25f * (float) Math.max(0, 1 - (t - (R1_START + R1_DUR)) / 400.0);
            Gfx.outlinedCentered(c, tr, "» " + r.target + " «", cx, y1 - 2, pop, Gfx.alpha(Gfx.YELLOW, alpha), Gfx.alpha(Gfx.OUTLINE, alpha));
        }
        int ry1 = y1 + 16;
        float p1 = Gfx.clamp01((t - R1_START) / (float) R1_DUR);
        int idx1 = drawReel(c, tr, r.players, r.target, null, 110, reelX, ry1, reelW, reelH, p1, alpha, t >= R1_START);
        soundTick(r, 1, idx1, p1, t >= R1_START && p1 < 1f);
        if (p1 > 0.55f && p1 < 1f && !r.slow1) {
            r.slow1 = true;
            ShineAudio.play(ShineSounds.SFX_SLOWDOWN, 1.0f);
        }
        if (r1Landed && !r.selected) {
            r.selected = true;
            ShineAudio.play(ShineSounds.SFX_SELECT, 1.0f);
        }
        if (r1Landed) flash(c, sw, sh, t - (R1_START + R1_DUR), Gfx.WHITE, 0.28f * alpha);

        // --- Rouleau 2 : contrainte
        int y2 = ry1 + reelH + 10;
        float a2 = Gfx.clamp01((t - (R2_START - 300)) / 300f);
        float labelAlpha = alpha * (0.35f + 0.65f * a2);
        Gfx.textCentered(c, tr, r2Landed ? "✦ NOUVELLE CONTRAINTE ✦" : "SA CONTRAINTE…", cx, y2, 1f,
            Gfx.alpha(r2Landed ? lvlColor : Gfx.PINK_LIGHT, labelAlpha), true);
        int ry2 = y2 + 14;
        float p2 = Gfx.clamp01((t - R2_START) / (float) R2_DUR);
        int idx2 = drawReel(c, tr, r.pool, r.ruleName, r.poolIds, 230, reelX, ry2, reelW, reelH, p2,
            alpha * (0.4f + 0.6f * a2), t >= R2_START);
        soundTick(r, 2, idx2, p2, t >= R2_START && p2 < 1f);
        if (p2 > 0.55f && p2 < 1f && !r.slow2) {
            r.slow2 = true;
            ShineAudio.play(ShineSounds.SFX_SLOWDOWN, 1.0f);
        }
        if (t < R2_START) {
            Gfx.textCentered(c, tr, "? ? ?", cx, ry2 + reelH / 2 - 4, 1f, Gfx.alpha(Gfx.PINK_DARK, alpha), false);
        }

        // --- Révélation
        if (r2Landed) {
            if (!r.revealed) {
                r.revealed = true;
                ShineAudio.play(ShineSounds.SFX_REVEAL, 1.0f);
                ShineAudio.play(ShineSounds.sfxLevel(r.level), 1.0f);
                if (r.level >= 5) ShineAudio.play(ShineSounds.SFX_CHAOS, 1.0f);
            }
            flash(c, sw, sh, dtReveal, lvlColor, 0.45f * alpha);

            int cardH = 58;
            int cardY = ry2 + reelH + 10;
            float pop = easeOutBack(Gfx.clamp01(dtReveal / 380f));
            float midY = cardY + cardH / 2f;
            m.push();
            m.translate((float) cx, midY, 0f);
            m.scale(pop, pop, 1f);
            m.translate((float) -cx, -midY, 0f);

            Gfx.cartoonBox(c, reelX, cardY, reelW, cardH, Gfx.alpha(Gfx.PLUM, 0.97f * alpha), lvlColor);
            c.fill(reelX + 8, cardY + 9, reelX + 48, cardY + 49, Gfx.OUTLINE);
            c.fill(reelX + 9, cardY + 10, reelX + 47, cardY + 48, Levels.dark(r.level));
            Gfx.item(c, RuleIcons.stack(r.ruleId), reelX + 12, cardY + 13, 32);

            float tx = reelX + 58;
            String name = tr.trimToWidth(r.ruleName, (int) ((reelW - 70) / 1.25f));
            Gfx.outlined(c, tr, name, tx, cardY + 9, 1.25f, Gfx.alpha(Levels.light(r.level), alpha), Gfx.alpha(Gfx.OUTLINE, alpha));
            String desc = tr.trimToWidth(r.ruleDescription, reelW - 70);
            Gfx.text(c, tr, desc, tx, cardY + 25, 0.9f, Gfx.alpha(Gfx.WHITE, alpha), true);
            Gfx.item(c, Levels.emblem(r.level), (int) tx, cardY + 38, 12);
            Gfx.text(c, tr, "NIVEAU " + r.level + "  •  " + RuleCatalog.levelName(r.level), tx + 16, cardY + 41, 0.85f,
                Gfx.alpha(lvlColor, alpha), true);
            Gfx.levelPips(c, reelX + reelW - 10, cardY + 40, r.level, alpha);
            m.pop();

            Gfx.textCentered(c, tr, r.target + " — " + Levels.tagline(r.level), cx, cardY + cardH + 8, 0.9f,
                Gfx.alpha(Levels.light(r.level), alpha), true);
            confetti(c, sw, sh, dtReveal, alpha, lvlColor);
        }

        if (r.preview) {
            Gfx.textCentered(c, tr, "APERÇU — aucune contrainte attribuée", cx, sh - 14, 0.9f, Gfx.alpha(Gfx.PINK_LIGHT, alpha), true);
        }
        m.pop();
    }

    /** Dessine un rouleau horizontal ; retourne l'index de la carte actuellement sous le repère. */
    private static int drawReel(DrawContext c, TextRenderer tr, List<String> items, String finalItem, List<String> ids,
                                int cardW, int x, int y, int w, int h, float p, float alpha, boolean spinning) {
        int n = items.size();
        int offset = Math.floorMod(items.indexOf(finalItem) - FINAL_IDX, n);
        float eased = 1f - (float) Math.pow(1f - p, 4);
        float scroll = eased * FINAL_IDX * cardW;
        float centerX = x + w / 2f;

        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM_LIGHT, 0.95f * alpha), Gfx.alpha(Gfx.YELLOW, alpha));

        if (spinning) {
            c.enableScissor(x + 3, y + 3, x + w - 3, y + h - 3);
            int iMin = Math.max(0, (int) Math.floor((scroll - w / 2f) / cardW) - 1);
            int iMax = Math.min(FINAL_IDX + 3, (int) Math.ceil((scroll + w / 2f) / cardW) + 1);
            for (int i = iMin; i <= iMax; i++) {
                float left = centerX - cardW / 2f + i * cardW - scroll;
                int itemIdx = Math.floorMod(i + offset, n);
                String s = items.get(itemIdx);
                boolean active = Math.abs(left + cardW / 2f - centerX) < cardW / 2f;
                int fill = active ? Gfx.alpha(Gfx.YELLOW, alpha)
                    : Gfx.alpha(i % 2 == 0 ? Gfx.PINK : Gfx.PINK_DARK, 0.9f * alpha);
                int l = Math.round(left);
                c.fill(l + 2, y + 4, l + cardW - 2, y + h - 4, Gfx.alpha(Gfx.OUTLINE, alpha));
                c.fill(l + 3, y + 5, l + cardW - 3, y + h - 5, fill);
                int textLeft = l;
                int textW = cardW - 12;
                if (ids != null) {
                    Gfx.item(c, RuleIcons.stack(ids.get(itemIdx)), l + 7, y + h / 2f - 7, 14);
                    textLeft = l + 18;
                    textW = cardW - 30;
                }
                String shown = tr.trimToWidth(s, textW);
                int col = active ? Gfx.alpha(Gfx.OUTLINE, alpha) : Gfx.alpha(Gfx.WHITE, alpha);
                Gfx.textCentered(c, tr, shown, textLeft + (cardW - (textLeft - l)) / 2f, y + h / 2f - 4, 1f, col, !active);
            }
            c.disableScissor();
        }

        // Repère jaune : liseré autour de la carte centrale + flèches haut/bas
        int fx = Math.round(centerX - cardW / 2f);
        c.drawBorder(fx, y + 1, cardW, h - 2, Gfx.alpha(Gfx.YELLOW, alpha));
        int cxi = Math.round(centerX);
        for (int k = 0; k < 5; k++) {
            c.fill(cxi - (5 - k), y - 6 + k, cxi + (5 - k) + 1, y - 5 + k, Gfx.alpha(Gfx.YELLOW, alpha));
            c.fill(cxi - (5 - k), y + h + 5 - k, cxi + (5 - k) + 1, y + h + 6 - k, Gfx.alpha(Gfx.YELLOW, alpha));
        }
        return (int) Math.floor((scroll + cardW / 2f) / cardW);
    }

    /** « Tic » à chaque carte qui passe : la hauteur monte avec l'avancement, la cadence s'espace avec le ralentissement. */
    private static void soundTick(Run r, int reel, int idx, float p, boolean active) {
        if (!active) return;
        int last = reel == 1 ? r.lastIdx1 : r.lastIdx2;
        if (idx == last) return;
        if (reel == 1) r.lastIdx1 = idx; else r.lastIdx2 = idx;
        long now = System.currentTimeMillis();
        if (now - r.lastClickMs < 45) return; // évite le « bourdonnement » quand ça défile très vite
        r.lastClickMs = now;
        ShineAudio.play(ShineSounds.SFX_TICK, 0.9f + p * 0.7f, 0.8f);
    }

    /** Flash plein écran qui s'estompe en ~350 ms. */
    private static void flash(DrawContext c, int sw, int sh, long dt, int color, float maxAlpha) {
        float k = 1f - Gfx.clamp01(dt / 350f);
        if (k <= 0f) return;
        c.fill(-4, -4, sw + 4, sh + 4, Gfx.alpha(color, maxAlpha * k));
    }

    /** Rayons qui tournent lentement derrière la carte de révélation. */
    private static void rays(DrawContext c, float cx, float cy, long t, int color) {
        MatrixStack m = c.getMatrices();
        m.push();
        m.translate(cx, cy, 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t / 40f));
        for (int k = 0; k < 12; k++) {
            m.push();
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(k * 30f));
            c.fill(10, -7, 420, 7, color);
            m.pop();
        }
        m.pop();
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float u = x - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    private static void confetti(DrawContext c, int sw, int sh, long dt, float alpha, int lvlColor) {
        int[] palette = {Gfx.PINK, Gfx.YELLOW, lvlColor};
        for (int k = 0; k < 54; k++) {
            double rx = frac(Math.sin(k * 12.9898) * 43758.5453);
            double ry = frac(Math.sin(k * 78.233) * 12345.6789);
            float x = (float) (rx * sw + Math.sin(dt / 300.0 + k) * 8.0);
            float y = (float) (-10 + dt * (0.05 + 0.09 * ry));
            if (y > sh) continue;
            int size = 3 + (k % 3);
            c.fill((int) x - 1, (int) y - 1, (int) x + size + 1, (int) y + size + 1, Gfx.alpha(Gfx.OUTLINE, alpha));
            c.fill((int) x, (int) y, (int) x + size, (int) y + size, Gfx.alpha(palette[k % 3], alpha));
        }
    }

    private static double frac(double v) { return v - Math.floor(v); }
}

package fr.contraintessmp.client;

import fr.contraintessmp.Rule;
import fr.contraintessmp.RuleCatalog;
import fr.contraintessmp.ShineSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * HUD graphique rose et jaune, style cartoon :
 * panneau chrono (timer + temps écoulé + niveau), joueurs et icônes de contraintes, historique des tirages,
 * liste des joueurs + onglet détaillé uniquement en maintenant la touche de liste des joueurs (Tab), annonce avant tirage, gros 3-2-1 et bannières.
 */
final class ShineHud {
    private ShineHud() {}

    private static final int PANEL_W = 224;
    private static final int PANEL_H = 60;
    private static final int LIST_W = 150;
    private static final int HIST_W = 150;

    /** Échelle du HUD : < 1 pour que les panneaux restent discrets. */
    static final float HUD_SCALE = 0.7f;

    static void render(DrawContext c, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer tr = mc.textRenderer;
        int realW = mc.getWindow().getScaledWidth();
        int realH = mc.getWindow().getScaledHeight();
        String me = mc.player.getName().getString();

        // Icônes des contraintes au-dessus de la tête des joueurs (taille réelle, sous les panneaux)
        if (ClientState.started && ClientState.showHud) OverheadIcons.render(c, mc, realW, realH);

        // Tout le HUD est dessiné en repère réduit : sw / sh sont les dimensions « virtuelles ».
        int sw = Math.round(realW / HUD_SCALE);
        int sh = Math.round(realH / HUD_SCALE);
        c.getMatrices().push();
        c.getMatrices().scale(HUD_SCALE, HUD_SCALE, 1f);

        if (ClientState.started) {
            boolean tab = mc.options.playerListKey.isPressed();
            audioCues();
            if (ClientState.showHud && !tab) {
                drawTimerPanel(c, tr, sw);
                drawPersonalTimers(c, tr, sw);
            }
            if (tab) {
                drawTabPanel(c, tr, sw, sh, me, mc);
                drawHistory(c, tr, sw); // l'historique n'apparaît qu'en maintenant Tab
            }
            boolean bannerShown = ClientState.banner != null && ClientState.banner.active();
            if (!bannerShown) drawPreDrawBanner(c, tr, sw);
        }
        drawEventBanner(c, tr, sw);
        c.getMatrices().pop();

        if (ClientState.started) drawCountdown(c, tr, realW, realH); // 3-2-1 : taille d'origine

        RouletteOverlay.render(c, tr, realW, realH);
    }

    // ------------------------------------------------------------------ sons synchronisés avec l'affichage

    /** Bips du 3-2-1 et alertes « tirage imminent » (à 30 s et à 10 s). Jouées côté client, une seule fois chacune. */
    private static void audioCues() {
        if (!ClientState.running) {
            ClientState.lastRemSec = -1;
            ClientState.lastCountdownN = 0;
            return;
        }
        if (ClientState.phase.equals("COUNTDOWN")) {
            int n = (int) Math.ceil(ClientState.countdownMs() / 1000.0);
            if (n > 0 && n != ClientState.lastCountdownN) {
                ClientState.lastCountdownN = n;
                ShineAudio.play(ShineSounds.SFX_COUNTDOWN, 0.85f + (3 - n) * 0.2f);
            }
            ClientState.lastRemSec = -1;
            return;
        }
        ClientState.lastCountdownN = 0;
        if (ClientState.phase.equals("WAITING")) {
            int cur = (int) (ClientState.remainingMs() / 1000);
            int prev = ClientState.lastRemSec;
            if (prev >= 0) {
                if (prev > 30 && cur <= 30) ShineAudio.play(ShineSounds.SFX_ANNOUNCE, 1.0f);
                else if (prev > 10 && cur <= 10) ShineAudio.play(ShineSounds.SFX_ANNOUNCE, 1.25f);
            }
            ClientState.lastRemSec = cur;
        } else {
            ClientState.lastRemSec = -1;
        }
    }

    // ------------------------------------------------------------------ panneau principal

    private static void drawTimerPanel(DrawContext c, TextRenderer tr, int sw) {
        int x = (sw - PANEL_W) / 2;
        int y = 4;
        int lvl = ClientState.level;
        int lc = Levels.color(lvl);
        Gfx.cartoonBox(c, x, y, PANEL_W, PANEL_H, Gfx.alpha(Gfx.PLUM, 0.92f), Gfx.YELLOW);
        c.fill(x + 4, y + 5, x + PANEL_W - 4, y + 7, Gfx.YELLOW); // liseré jaune du haut

        // Mascotte dans un cadre à la couleur du niveau
        Gfx.box(c, x + 6, y + 10, 38, 38, Gfx.PLUM_LIGHT, lc);
        Gfx.mascot(c, x + 9, y + 13, 32, panelMood(), false, 1f);

        Gfx.text(c, tr, "SHINE ROULETTINETTE", x + 50, y + 10, 0.8f, Gfx.YELLOW, true);

        // Niveau (emblème + nom + losanges)
        Gfx.item(c, Levels.emblem(lvl), x + PANEL_W - 20, y + 8, 12);
        Gfx.textRight(c, tr, RuleCatalog.levelName(lvl), x + PANEL_W - 22, y + 11, 0.75f, lc, true);
        Gfx.levelPips(c, x + PANEL_W - 8, y + 21, lvl, 1f);

        String label = "PROCHAIN TIRAGE";
        String main;
        int mainColor = Gfx.YELLOW;
        if (!ClientState.running) {
            main = "EN PAUSE";
            mainColor = Gfx.WHITE;
            label = "PARTIE SUSPENDUE";
        } else if (ClientState.phase.equals("COUNTDOWN")) {
            main = "TIRAGE !";
            label = "ÇA Y EST";
        } else if (ClientState.phase.equals("SWAP")) {
            main = "ÉCHANGE";
            mainColor = Gfx.WHITE;
            label = "CHOIX EN COURS";
        } else if (ClientState.phase.equals("ROULETTE")) {
            main = "ROULETTE";
            mainColor = Gfx.WHITE;
            label = "EN COURS";
        } else {
            long s = ClientState.remainingMs() / 1000;
            main = String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60);
        }
        Gfx.text(c, tr, label, x + 50, y + 21, 0.62f, Gfx.GRAY, false);
        Gfx.outlined(c, tr, main, x + 50, y + 29, 1.6f, mainColor, Gfx.OUTLINE);

        // Temps écoulé + prochain niveau, à droite
        Gfx.textRight(c, tr, "Partie  " + Gfx.time(ClientState.elapsedNowTicks()), x + PANEL_W - 8, y + 31, 0.75f, Gfx.WHITE, true);
        String next = ClientState.level >= 5 ? "NIVEAU MAXIMUM"
            : "Niveau suivant  " + Gfx.time(ClientState.ticksToNextLevel());
        Gfx.textRight(c, tr, next, x + PANEL_W - 8, y + 41, 0.62f, Gfx.GRAY, false);

        // Rappel de la cadence + barre de progression
        Gfx.text(c, tr, "Nouvelle contrainte toutes les " + ClientState.intervalMinutes() + " min", x + 50, y + 44, 0.62f,
            Gfx.WHITE, false);
        int bx = x + 50, by = y + PANEL_H - 9, bw = PANEL_W - 50 - 8;
        c.fill(bx - 1, by - 1, bx + bw + 1, by + 5, Gfx.OUTLINE);
        c.fill(bx, by, bx + bw, by + 4, Gfx.PLUM_LIGHT);
        float ratio;
        if (ClientState.running && ClientState.phase.equals("WAITING")) {
            ratio = 1f - ClientState.remainingMs() / (float) (ClientState.intervalTicks * 50L);
        } else if (!ClientState.running) {
            ratio = 1f - ClientState.ticksLeft / (float) ClientState.intervalTicks;
        } else {
            ratio = 1f;
        }
        int filled = Math.round(bw * Gfx.clamp01(ratio));
        if (filled > 0) Gfx.gradientBar(c, bx, by, filled, 4, 1f);
    }

    // ------------------------------------------------------------------ minuteurs personnels (accroupi / immobile)

    private static void drawPersonalTimers(DrawContext c, TextRenderer tr, int sw) {
        boolean sneak = ClientState.sneakLeft >= 0;
        boolean idle = ClientState.idleSec >= 0;
        if (!sneak && !idle) return;
        int w = 150;
        int x = 6;
        int y = (sw - PANEL_W) / 2 < x + w + 8 ? PANEL_H + 10 : 6;
        int h = 6 + (sneak ? 30 : 0) + (idle ? 24 : 0);
        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.9f), Gfx.YELLOW);
        int ry = y + 5;
        if (sneak) {
            int left = ClientState.sneakLeft;
            int cycle = ClientState.cycleLeft;
            boolean done = left <= 0;
            boolean danger = !done && cycle <= left + 10;
            int col = done ? 0xFF6BE675 : danger ? 0xFFFF3B3B : Gfx.YELLOW;
            Gfx.text(c, tr, "ACCROUPI", x + 7, ry, 0.8f, Gfx.YELLOW, true);
            Gfx.textRight(c, tr, done ? "OK !" : "reste " + left + " s", x + w - 7, ry, 0.8f, col, true);
            Gfx.text(c, tr, "prochain contrôle dans " + cycle + " s", x + 7, ry + 10, 0.58f, Gfx.GRAY, false);
            int bx = x + 7, by = ry + 19, bw = w - 14;
            c.fill(bx - 1, by - 1, bx + bw + 1, by + 5, Gfx.OUTLINE);
            c.fill(bx, by, bx + bw, by + 4, Gfx.PLUM_LIGHT);
            int fill = Math.round(bw * Gfx.clamp01(1f - left / (float) (TimedRulesView.SNEAK_NEED_SEC)));
            if (fill > 0) c.fill(bx, by, bx + fill, by + 4, col);
            ry += 30;
        }
        if (idle) {
            int s = ClientState.idleSec;
            int max = TimedRulesView.IDLE_MAX_SEC;
            int col = s >= max - 3 ? 0xFFFF3B3B : s >= max - 6 ? 0xFFFF9A1F : Gfx.WHITE;
            Gfx.text(c, tr, "BOUGE !", x + 7, ry, 0.8f, Gfx.YELLOW, true);
            Gfx.textRight(c, tr, "immobile " + s + " / " + max + " s", x + w - 7, ry, 0.7f, col, true);
            int bx = x + 7, by = ry + 11, bw = w - 14;
            c.fill(bx - 1, by - 1, bx + bw + 1, by + 5, Gfx.OUTLINE);
            c.fill(bx, by, bx + bw, by + 4, Gfx.PLUM_LIGHT);
            int fill = Math.round(bw * Gfx.clamp01(s / (float) max));
            if (fill > 0) c.fill(bx, by, bx + fill, by + 4, col);
        }
    }

    /** Durées des règles à minuteur (alignées sur TimedRules côté serveur). */
    private static final class TimedRulesView {
        static final int SNEAK_NEED_SEC = 30;
        static final int IDLE_MAX_SEC = 10;
    }

    /** Expression de la mascotte dans le panneau, selon l'état de la partie. */
    private static Gfx.Mood panelMood() {
        if (!ClientState.running) return Gfx.Mood.ANGRY;           // partie en pause : elle s'impatiente
        return switch (ClientState.phase) {
            case "COUNTDOWN" -> Gfx.Mood.MISCHIEVOUS;
            case "ROULETTE" -> Gfx.Mood.SURPRISED;
            default -> ClientState.level >= 5 ? Gfx.Mood.CHAOS : Gfx.Mood.HAPPY;
        };
    }

    // ------------------------------------------------------------------ liste des joueurs + icônes de contraintes

    private static final int STRIP_ROW_H = 14;
    private static final int STRIP_MAX_ROWS = 6;

    /** Hauteur de la bande « JOUEURS » (0 s'il n'y a personne), pour que le panneau Tab se place dessous. */
    private static int playerStripHeight() {
        if (ClientState.players.isEmpty()) return 0;
        int rows = Math.min(ClientState.players.size(), STRIP_MAX_ROWS);
        return 18 + rows * STRIP_ROW_H + 3 + (ClientState.players.size() > rows ? 9 : 0);
    }

    /** Bande « JOUEURS » (une ligne par joueur : pseudo, icônes, total), affichée en maintenant Tab, au-dessus de « Mes contraintes ». */
    private static void drawPlayerStrip(DrawContext c, TextRenderer tr, int x, int y, int w, String me) {
        if (ClientState.players.isEmpty()) return;
        int rows = Math.min(ClientState.players.size(), STRIP_MAX_ROWS);
        int h = playerStripHeight();

        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.92f), Gfx.YELLOW);
        Gfx.text(c, tr, "JOUEURS", x + 7, y + 6, 0.8f, Gfx.YELLOW, true);
        Gfx.textRight(c, tr, "[" + ShineClient.hudKeyLabel() + "] masquer le HUD", x + w - 6, y + 7, 0.55f, Gfx.GRAY, false);
        c.fill(x + 5, y + 15, x + w - 5, y + 16, Gfx.YELLOW_DARK);

        int nameW = 90;
        int ly = y + 19;
        for (int i = 0; i < rows; i++) {
            ClientState.PlayerEntry p = ClientState.players.get(i);
            boolean isMe = p.name().equals(me);
            if (isMe) c.fill(x + 3, ly - 1, x + 5, ly + STRIP_ROW_H - 3, Gfx.YELLOW);
            Gfx.text(c, tr, tr.trimToWidth(p.name(), (int) (nameW / 0.8f)), x + 8, ly + 1, 0.8f, isMe ? Gfx.YELLOW : Gfx.WHITE, true);
            String count = String.valueOf(p.rules().size());
            Gfx.textRight(c, tr, count, x + w - 7, ly + 1, 0.8f, Gfx.WHITE, true);
            if (p.rules().isEmpty()) {
                Gfx.text(c, tr, "Aucune contrainte", x + 8 + nameW + 4, ly + 2, 0.62f, Gfx.GRAY, false);
            } else {
                drawIconRow(c, tr, p.rules(), x + 8 + nameW + 4, ly, w - nameW - 36, 10);
            }
            ly += STRIP_ROW_H;
        }
        if (ClientState.players.size() > rows) {
            Gfx.text(c, tr, "+" + (ClientState.players.size() - rows) + " joueur(s)", x + 8, ly, 0.6f, Gfx.GRAY, false);
        }
    }

    /** Rangée d'icônes de contraintes : fond et base à la couleur du niveau ; « +n » si trop nombreuses. */
    private static void drawIconRow(DrawContext c, TextRenderer tr, List<String> ids, int x, int y, int maxW, int size) {
        int step = size + 3;
        int fit = Math.max(1, maxW / step);
        boolean overflow = ids.size() > fit;
        int shown = overflow ? fit - 1 : ids.size();
        for (int j = 0; j < shown; j++) {
            String id = ids.get(j);
            Rule rule = RuleCatalog.byId(id);
            int lvl = rule != null ? rule.level() : 1;
            int ix = x + j * step;
            c.fill(ix - 1, y - 1, ix + size + 1, y + size + 1, Gfx.OUTLINE);
            c.fill(ix, y, ix + size, y + size, Levels.dark(lvl));
            Gfx.item(c, RuleIcons.stack(id), ix, y, size);
            c.fill(ix, y + size - 1, ix + size, y + size + 1, Levels.color(lvl));
        }
        if (overflow) {
            Gfx.text(c, tr, "+" + (ids.size() - shown), x + shown * step + 1, y + 1, 0.8f, Gfx.YELLOW, true);
        }
    }

    // ------------------------------------------------------------------ historique des derniers tirages

    private static void drawHistory(DrawContext c, TextRenderer tr, int sw) {
        int w = HIST_W;
        int x = sw - w - 6;
        int y = (sw + PANEL_W) / 2 > x - 8 ? PANEL_H + 10 : 6;
        List<ClientState.HistoryEntry> hs = ClientState.history;
        int rows = Math.min(hs.size(), 5);
        int h = 18 + Math.max(1, rows) * 14 + 3;

        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.86f), Gfx.YELLOW);
        Gfx.text(c, tr, "DERNIERS TIRAGES", x + 7, y + 6, 0.8f, Gfx.YELLOW, true);
        c.fill(x + 5, y + 15, x + w - 5, y + 16, Gfx.YELLOW_DARK);

        int ly = y + 19;
        if (rows == 0) {
            Gfx.text(c, tr, "Aucun tirage pour l'instant", x + 8, ly + 2, 0.7f, Gfx.GRAY, false);
            return;
        }
        for (int i = 0; i < rows; i++) {
            ClientState.HistoryEntry e = hs.get(i);
            Rule rule = RuleCatalog.byId(e.ruleId());
            int lvl = rule != null ? rule.level() : e.level();
            c.fill(x + 6, ly - 1, x + 18, ly + 11, Gfx.OUTLINE);
            c.fill(x + 7, ly, x + 17, ly + 10, Levels.dark(lvl));
            Gfx.item(c, RuleIcons.stack(e.ruleId()), x + 7, ly, 10);
            String line = e.player() + " : " + (rule != null ? rule.name() : e.ruleId());
            Gfx.text(c, tr, tr.trimToWidth(line, (int) ((w - 30) / 0.7f)), x + 22, ly + 1, 0.7f, Levels.color(lvl), true);
            ly += 14;
        }
    }

    // ------------------------------------------------------------------ onglet détaillé (maintenir Tab)

    private static int chipW(TextRenderer tr, String id) {
        Rule r = RuleCatalog.byId(id);
        return 13 + Math.round(tr.getWidth(r != null ? r.name() : id) * 0.6f) + 6;
    }

    /** Nombre de lignes nécessaires pour afficher toutes les contraintes d'un joueur en pastilles. */
    private static int chipLines(TextRenderer tr, List<String> ids, int maxW) {
        int lines = 1, cur = 0;
        for (String id : ids) {
            int cw = chipW(tr, id);
            if (cur > 0 && cur + cw > maxW) { lines++; cur = 0; }
            cur += cw + 2;
        }
        return lines;
    }

    /** Pastilles « icône + nom » qui passent à la ligne ; retourne le nombre de lignes dessinées. */
    private static int drawChips(DrawContext c, TextRenderer tr, List<String> ids, int x, int y, int maxW) {
        int cur = 0, line = 0;
        for (String id : ids) {
            Rule rule = RuleCatalog.byId(id);
            int lvl = rule != null ? rule.level() : 1;
            int cw = chipW(tr, id);
            if (cur > 0 && cur + cw > maxW) { line++; cur = 0; }
            int cx = x + cur, cy = y + line * 11;
            c.fill(cx, cy, cx + cw, cy + 10, Gfx.OUTLINE);
            c.fill(cx + 1, cy + 1, cx + cw - 1, cy + 9, Levels.dark(lvl));
            Gfx.item(c, RuleIcons.stack(id), cx + 1, cy + 0.5f, 9);
            Gfx.text(c, tr, rule != null ? rule.name() : id, cx + 12, cy + 2.5f, 0.6f, Gfx.WHITE, true);
            c.fill(cx + 1, cy + 9, cx + cw - 1, cy + 10, Levels.color(lvl));
            cur += cw + 2;
        }
        return line + 1;
    }

    private static void drawTabPanel(DrawContext c, TextRenderer tr, int sw, int sh, String me, MinecraftClient mc) {
        int listed = mc.getNetworkHandler() != null ? mc.getNetworkHandler().getPlayerList().size() : 1;
        int w = Math.min(sw - 16, 360);
        int x = (sw - w) / 2;
        // Se place sous la liste des joueurs de Minecraft (qui s'affiche aussi en maintenant Tab)
        int stripH = playerStripHeight();
        int stripGap = stripH > 0 ? 4 : 0;
        int y0 = Math.max(8, Math.min(Math.round((16 + Math.min(listed, 20) * 9 + 10) / HUD_SCALE), sh - 130 - stripH - stripGap));
        drawPlayerStrip(c, tr, x, y0, w, me);
        int y = y0 + stripH + stripGap;

        List<String> mine = ClientState.rulesOf(me);
        List<ClientState.PlayerEntry> others = new ArrayList<>();
        int groupTotal = 0;
        for (ClientState.PlayerEntry p : ClientState.players) {
            groupTotal += p.rules().size();
            if (!p.name().equals(me)) others.add(p);
        }

        int innerW = w - 20;
        int avail = sh - y - 8;
        int rowH = 21;
        int mineShown = Math.min(mine.size(), others.isEmpty() ? Math.max(1, (avail - 46) / rowH) : 3);
        boolean cut = mine.size() > mineShown;
        int mineH = Math.max(1, mineShown) * rowH + (cut ? 10 : 0);

        // Autres joueurs : on en affiche autant que la hauteur disponible le permet
        int budget = avail - 38 - mineH - 20;
        int othersShown = 0, othersH = 0;
        for (ClientState.PlayerEntry p : others) {
            int ph = 12 + chipLines(tr, p.rules(), innerW) * 11 + 3;
            if (othersH + ph > budget) break;
            othersH += ph;
            othersShown++;
        }
        boolean moreOthers = othersShown < others.size();
        int blockH = others.isEmpty() ? 0 : 20 + othersH + (moreOthers ? 10 : 0);
        int h = 38 + mineH + blockH + 6;

        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.95f), Gfx.YELLOW);
        c.fill(x + 4, y + 5, x + w - 4, y + 7, Gfx.YELLOW);
        Gfx.text(c, tr, "MES CONTRAINTES", x + 9, y + 10, 1.0f, Gfx.YELLOW, true);
        Gfx.text(c, tr, "(" + mine.size() + "/" + fr.contraintessmp.GameState.MAX_RULES + " max)", x + 9 + tr.getWidth("MES CONTRAINTES") + 6, y + 11, 0.8f, Gfx.WHITE, true);
        int lc = Levels.color(ClientState.level);
        Gfx.item(c, Levels.emblem(ClientState.level), x + w - 20, y + 9, 12);
        Gfx.textRight(c, tr, "NIVEAU " + ClientState.level + "  " + RuleCatalog.levelName(ClientState.level), x + w - 22, y + 12, 0.75f, lc, true);

        String timer;
        if (!ClientState.running) {
            timer = "Partie en pause";
        } else if (ClientState.phase.equals("WAITING")) {
            long s = ClientState.remainingMs() / 1000;
            timer = "Prochain tirage dans " + String.format(Locale.ROOT, "%02d:%02d", s / 60, s % 60);
        } else {
            timer = "Tirage en cours";
        }
        Gfx.text(c, tr, timer + "   •   nouvelle contrainte toutes les " + ClientState.intervalMinutes() + " min   •   partie "
            + Gfx.time(ClientState.elapsedNowTicks()), x + 9, y + 24, 0.7f, Gfx.WHITE, true);
        c.fill(x + 5, y + 34, x + w - 5, y + 35, Gfx.YELLOW_DARK);

        int ry = y + 38;
        if (mine.isEmpty()) {
            Gfx.text(c, tr, "Aucune contrainte pour l'instant. Profites-en !", x + 12, ry + 6, 0.85f, Gfx.WHITE, false);
            ry += rowH;
        } else {
            for (int i = 0; i < mineShown; i++) {
                String id = mine.get(i);
                Rule rule = RuleCatalog.byId(id);
                int lvl = rule != null ? rule.level() : 1;
                int col = Levels.color(lvl);
                c.fill(x + 6, ry, x + 9, ry + rowH - 3, col);
                c.fill(x + 12, ry, x + 30, ry + 18, Gfx.OUTLINE);
                c.fill(x + 13, ry + 1, x + 29, ry + 17, Levels.dark(lvl));
                Gfx.item(c, RuleIcons.stack(id), x + 13, ry + 1, 16);
                String name = rule != null ? rule.name() : id;
                Gfx.text(c, tr, tr.trimToWidth(name, (int) ((w - 150) / 0.95f)), x + 35, ry + 1, 0.95f, Gfx.WHITE, true);
                boolean auto = rule != null && rule.enforcement() != Rule.Enforcement.MANUAL;
                Gfx.textRight(c, tr, "NIV." + lvl + "  " + (auto ? "AUTO" : "DÉFI"), x + w - 8, ry + 2, 0.68f, Levels.light(lvl), true);
                String desc = rule != null ? rule.description() : "";
                Gfx.text(c, tr, tr.trimToWidth(desc, (int) ((w - 45) / 0.7f)), x + 35, ry + 11, 0.7f, Gfx.GRAY, false);
                ry += rowH;
            }
            if (cut) {
                Gfx.text(c, tr, "… et " + (mine.size() - mineShown) + " autre(s) contrainte(s)", x + 12, ry, 0.7f, Gfx.YELLOW, true);
                ry += 10;
            }
        }

        if (!others.isEmpty()) {
            c.fill(x + 5, ry + 1, x + w - 5, ry + 2, Gfx.YELLOW_DARK);
            Gfx.text(c, tr, "LES AUTRES JOUEURS  •  groupe : " + groupTotal + " contrainte" + (groupTotal > 1 ? "s" : "") + " au total",
                x + 9, ry + 6, 0.75f, Gfx.YELLOW, true);
            int oy = ry + 18;
            for (int i = 0; i < othersShown; i++) {
                ClientState.PlayerEntry p = others.get(i);
                Gfx.text(c, tr, p.name() + "  (" + p.rules().size() + ")", x + 10, oy, 0.8f, Gfx.WHITE, true);
                int lines;
                if (p.rules().isEmpty()) {
                    Gfx.text(c, tr, "Aucune contrainte", x + 10, oy + 12, 0.6f, Gfx.GRAY, false);
                    lines = 1;
                } else {
                    lines = drawChips(c, tr, p.rules(), x + 10, oy + 11, innerW);
                }
                oy += 12 + lines * 11 + 3;
            }
            if (moreOthers) {
                Gfx.text(c, tr, "+" + (others.size() - othersShown) + " autre(s) joueur(s)", x + 10, oy, 0.7f, Gfx.YELLOW, true);
            }
        }
    }

    // ------------------------------------------------------------------ annonce avant tirage + 3-2-1

    /** Bandeau clignotant dans les 30 dernières secondes avant le tirage. */
    private static void drawPreDrawBanner(DrawContext c, TextRenderer tr, int sw) {
        if (!ClientState.running || !ClientState.phase.equals("WAITING")) return;
        long s = (long) Math.ceil(ClientState.remainingMs() / 1000.0);
        if (s > 30 || s <= 3) return; // à 3 s, le gros 3-2-1 plein écran prend le relais
        boolean urgent = s <= 10;
        int w = 220, h = 24;
        int x = (sw - w) / 2;
        int y = ClientState.showHud ? PANEL_H + 10 : 8;
        float p = (float) (Math.sin(System.currentTimeMillis() / (urgent ? 110.0 : 240.0)) + 1.0) / 2f;
        int accent = Gfx.lerp(Gfx.PINK_DARK, urgent ? 0xFFFF3B3B : Gfx.YELLOW, p);
        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.92f), accent);
        Gfx.mascot(c, x + 5, y + 3, 18, urgent ? Gfx.Mood.SCARED : Gfx.Mood.MISCHIEVOUS, false, 1f);
        String msg = urgent ? "PRÉPAREZ-VOUS !  " + s + "s" : "TIRAGE DANS " + s + " SECONDES";
        Gfx.textCentered(c, tr, msg, x + w / 2f + 10, y + 8, 1.0f, urgent ? Gfx.YELLOW : Gfx.WHITE, true);
    }

    /** Gros compte à rebours 3-2-1 plein écran avec contour, pulsation et onde de choc. */
    private static void drawCountdown(DrawContext c, TextRenderer tr, int sw, int sh) {
        if (!ClientState.running || !ClientState.phase.equals("COUNTDOWN")) return;
        long ms = ClientState.countdownMs();
        int n = (int) Math.ceil(ms / 1000.0);
        if (n <= 0) return;
        float frac = (ms % 1000) / 1000f; // 1 → 0 pendant chaque seconde
        if (ms % 1000 == 0) frac = 1f;

        c.fill(0, 0, sw, sh, Gfx.alpha(0xFF1A0715, 0.38f));

        int cx = sw / 2;
        int cy = sh / 2 - 36;
        int numColor = switch (n) {
            case 3 -> Gfx.YELLOW;
            case 2 -> 0xFFFF9A1F;
            default -> 0xFFFF4F7B;
        };

        // Onde de choc : un cadre qui grandit et s'efface à chaque seconde
        float grow = 1f - frac;
        int half = (int) (34 + grow * 120);
        int ringCol = Gfx.alpha(numColor, frac * 0.8f);
        c.drawBorder(cx - half, cy + 28 - half, half * 2, half * 2, ringCol);
        c.drawBorder(cx - half + 2, cy + 28 - half + 2, half * 2 - 4, half * 2 - 4, Gfx.alpha(ringCol, 0.6f));

        Gfx.outlinedCentered(c, tr, "NOUVELLE CONTRAINTE DANS", cx, cy - 30, 1.4f, Gfx.PINK_LIGHT, Gfx.OUTLINE);

        float scale = 6f + 4f * frac;
        String num = Integer.toString(n);
        float w = tr.getWidth(num) * scale;
        float h = 8f * scale;
        // ombre rose décalée puis chiffre contouré, centré en hauteur autour de cy + 28
        Gfx.text(c, tr, num, cx - w / 2f + scale * 0.6f, cy + 28 - h / 2f + scale * 0.6f, scale, Gfx.PINK_DARK, false);
        Gfx.outlinedCentered(c, tr, num, cx, cy + 28 - h / 2f, scale, numColor, Gfx.OUTLINE);

        Gfx.Mood mood = n == 1 ? Gfx.Mood.SURPRISED : Gfx.Mood.MISCHIEVOUS;
        int bob = (int) Math.round(Math.sin(System.currentTimeMillis() / 120.0) * 3.0);
        Gfx.mascot(c, cx + 70, cy + bob, 60, mood, true, 1f);
        Gfx.mascot(c, cx - 130, cy - bob, 60, mood, true, 1f);
    }

    // ------------------------------------------------------------------ bannière d'événement

    private static void drawEventBanner(DrawContext c, TextRenderer tr, int sw) {
        ClientState.Banner b = ClientState.banner;
        if (b == null) return;
        if (!b.active()) {
            ClientState.banner = null;
            return;
        }
        long t = System.currentTimeMillis() - b.start;
        float offset = 0f;
        if (t < 350) {
            float k = t / 350f;
            float eased = 1f - (float) Math.pow(1f - k, 3);
            offset = -(1f - eased) * 90f;
        } else if (t > b.durationMs - 400) {
            offset = -((t - (b.durationMs - 400)) / 400f) * 90f;
        }
        int w = 272, h = 58;
        int x = (sw - w) / 2;
        int y = (ClientState.showHud ? PANEL_H + 10 : 10) + Math.round(offset);
        if (b.shake) x += (int) Math.round(Math.sin(t / 28.0) * 2.0);

        Gfx.cartoonBox(c, x, y, w, h, Gfx.alpha(Gfx.PLUM, 0.96f), b.color);
        c.fill(x + 4, y + 5, x + w - 4, y + 7, b.color);
        Gfx.box(c, x + 8, y + 9, 42, 42, Gfx.PLUM_LIGHT, b.color);
        Gfx.mascot(c, x + 10, y + 11, 38, b.mood, true, 1f);
        float tx = x + 58;
        String title = tr.trimToWidth(b.title, (int) ((w - 66) / 1.1f));
        Gfx.outlined(c, tr, title, tx, y + 14, 1.1f, b.color, Gfx.OUTLINE);
        Gfx.text(c, tr, tr.trimToWidth(b.sub, (int) ((w - 66) / 0.85f)), tx, y + 32, 0.85f, Gfx.WHITE, true);
    }
}

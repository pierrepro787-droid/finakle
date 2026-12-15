package fr.contraintessmp.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.contraintessmp.RuleCatalog;
import fr.contraintessmp.ShineSounds;

import java.util.ArrayList;
import java.util.List;

/** État reçu du serveur, lu par le HUD. Uniquement accédé depuis le thread client. */
final class ClientState {
    private ClientState() {}

    record PlayerEntry(String name, List<String> rules) {}
    record HistoryEntry(String player, String ruleId, int level, long atTicks) {}

    /** Bannière d'événement (démarrage, pause, niveau débloqué…), affichée quelques secondes sous le panneau. */
    static final class Banner {
        final String title;
        final String sub;
        final int color;
        final Gfx.Mood mood;
        final long start = System.currentTimeMillis();
        final long durationMs;
        final boolean shake;

        Banner(String title, String sub, int color, Gfx.Mood mood, long durationMs, boolean shake) {
            this.title = title;
            this.sub = sub;
            this.color = color;
            this.mood = mood;
            this.durationMs = durationMs;
            this.shake = shake;
        }

        boolean active() { return System.currentTimeMillis() - start < durationMs; }
    }

    static boolean started;
    static boolean running;
    /** Affiche / masque tout le HUD (touche configurable). */
    static boolean showHud = true;
    static String phase = "WAITING";
    static int ticksLeft;
    static int countdownTicks;
    static int level = 1;
    static long draws;
    static long elapsedTicks;
    static int intervalTicks = 10 * 60 * 20;
    static long receivedMs;
    static List<PlayerEntry> players = List.of();
    static List<HistoryEntry> history = List.of();
    static RouletteOverlay.Run roulette;
    static Banner banner;

    /** Minuteurs personnels (−1 = pas de contrainte concernée) : accroupissement restant, fin de cycle, immobilité. */
    static int sneakLeft = -1;
    static int cycleLeft = -1;
    static int idleSec = -1;

    // Mémoire des repères sonores (évite de rejouer deux fois le même bip)
    static int lastCountdownN;
    static int lastRemSec = -1;
    static long lastRunId = Long.MIN_VALUE;

    static void applyHud(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            started = o.get("started").getAsBoolean();
            running = o.get("running").getAsBoolean();
            phase = o.get("phase").getAsString();
            ticksLeft = o.get("ticksLeft").getAsInt();
            countdownTicks = o.get("countdownTicks").getAsInt();
            level = o.get("level").getAsInt();
            draws = o.get("draws").getAsLong();
            if (o.has("elapsed")) elapsedTicks = o.get("elapsed").getAsLong();
            if (o.has("interval")) intervalTicks = Math.max(20, o.get("interval").getAsInt());
            List<PlayerEntry> list = new ArrayList<>();
            var self = net.minecraft.client.MinecraftClient.getInstance().player;
            String selfName = self != null ? self.getName().getString() : "";
            int sneak = -1, cycle = -1, idle = -1;
            for (JsonElement e : o.getAsJsonArray("players")) {
                JsonObject po = e.getAsJsonObject();
                if (po.get("name").getAsString().equals(selfName)) {
                    if (po.has("sneak")) { sneak = po.get("sneak").getAsInt(); cycle = po.get("cycle").getAsInt(); }
                    if (po.has("idle")) idle = po.get("idle").getAsInt();
                }
                List<String> rules = new ArrayList<>();
                for (JsonElement r : po.getAsJsonArray("rules")) rules.add(r.getAsString());
                list.add(new PlayerEntry(po.get("name").getAsString(), rules));
            }
            List<HistoryEntry> hist = new ArrayList<>();
            if (o.has("history")) {
                for (JsonElement e : o.getAsJsonArray("history")) {
                    JsonObject ho = e.getAsJsonObject();
                    hist.add(new HistoryEntry(ho.get("name").getAsString(), ho.get("rule").getAsString(),
                        ho.get("level").getAsInt(), ho.get("at").getAsLong()));
                }
            }
            players = list;
            sneakLeft = sneak;
            cycleLeft = cycle;
            idleSec = idle;
            history = hist;
            receivedMs = System.currentTimeMillis();
        } catch (RuntimeException ignored) {
            // paquet mal formé : on garde l'état précédent
        }
    }

    /** Événement serveur : bannière + son. */
    static void applyEvent(String json) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            String type = o.get("type").getAsString();
            int lvl = o.has("level") ? o.get("level").getAsInt() : 1;
            switch (type) {
                case "start" -> {
                    banner = new Banner("C'EST PARTI !", "Une contrainte toutes les " + intervalMinutes() + " minutes",
                        Gfx.YELLOW, Gfx.Mood.HAPPY, 4500, false);
                    ShineAudio.play(ShineSounds.SFX_START, 1.0f);
                }
                case "pause" -> {
                    banner = new Banner("PARTIE EN PAUSE", "Un opérateur doit refaire /shine start",
                        Gfx.WHITE, Gfx.Mood.ANGRY, 4500, false);
                    ShineAudio.play(ShineSounds.SFX_PAUSE, 1.0f);
                }
                case "exhausted" -> {
                    banner = new Banner("ROULETTE ÉPUISÉE", "Plus aucune contrainte disponible",
                        Gfx.WHITE, Gfx.Mood.ANGRY, 5000, false);
                    ShineAudio.play(ShineSounds.SFX_PAUSE, 0.8f);
                }
                case "levelup" -> {
                    banner = new Banner("NIVEAU " + lvl + " DÉBLOQUÉ : " + RuleCatalog.levelName(lvl), Levels.tagline(lvl),
                        Levels.color(lvl), Gfx.Mood.forLevel(lvl), 5500, lvl >= 5);
                    if (lvl >= 5) {
                        ShineAudio.play(ShineSounds.SFX_CHAOS, 1.0f);
                    } else {
                        ShineAudio.play(ShineSounds.SFX_LEVELUP, 1.0f);
                        ShineAudio.play(ShineSounds.sfxLevel(lvl), 1.0f, 0.7f);
                    }
                }
                default -> { /* événement inconnu (mod serveur plus récent) : on l'ignore */ }
            }
        } catch (RuntimeException ignored) {
            // événement mal formé
        }
    }

    static int intervalMinutes() { return Math.max(1, intervalTicks / (60 * 20)); }

    /** Contraintes cumulées du joueur donné (liste d'identifiants, dans l'ordre d'attribution). */
    static List<String> rulesOf(String playerName) {
        for (PlayerEntry p : players) {
            if (p.name().equals(playerName)) return p.rules();
        }
        return List.of();
    }

    /** Millisecondes restantes avant le tirage, extrapolées depuis le dernier paquet. */
    static long remainingMs() {
        long ms = ticksLeft * 50L;
        if (running && phase.equals("WAITING")) ms -= System.currentTimeMillis() - receivedMs;
        return Math.max(0, ms);
    }

    static long countdownMs() {
        long ms = countdownTicks * 50L - (System.currentTimeMillis() - receivedMs);
        return Math.max(0, ms);
    }

    /** Temps de partie écoulé, extrapolé entre deux paquets tant que la partie tourne. */
    static long elapsedNowTicks() {
        long extra = running ? (System.currentTimeMillis() - receivedMs) / 50L : 0L;
        return elapsedTicks + Math.max(0, Math.min(extra, 40));
    }

    /** Ticks avant le prochain niveau (0 si niveau maximum). Les niveaux se débloquent toutes les 20 min. */
    static long ticksToNextLevel() {
        if (level >= 5) return 0;
        return Math.max(0, level * 20L * 60L * 20L - elapsedNowTicks());
    }

    static void reset() {
        started = false;
        running = false;
        phase = "WAITING";
        players = List.of();
        history = List.of();
        roulette = null;
        banner = null;
        sneakLeft = -1;
        cycleLeft = -1;
        idleSec = -1;
        elapsedTicks = 0;
        lastCountdownN = 0;
        lastRemSec = -1;
        lastRunId = Long.MIN_VALUE;
    }
}

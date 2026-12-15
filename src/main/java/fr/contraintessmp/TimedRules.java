package fr.contraintessmp;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Contraintes « à durée » surveillées côté serveur, avec malus (−1 cœur) si elles ne sont pas respectées :
 * <ul>
 *   <li>« Marcher accroupi régulièrement » : 30 s accroupi cumulées par cycle de 2 min ;</li>
 *   <li>« Ne pas rester immobile » : plus de 10 s sans bouger.</li>
 * </ul>
 */
final class TimedRules {
    static final int TPS = 20;
    static final int SNEAK_NEED = 30 * TPS;
    static final int SNEAK_CYCLE = 120 * TPS;
    static final int IDLE_MAX = 10 * TPS;
    /** 2 PV = 1 cœur. */
    private static final float PENALTY = 2.0f;

    private static final class State {
        int sneak, cycle, idle;
        double x, y, z;
        boolean hasPos;
    }

    private final Map<UUID, State> states = new HashMap<>();

    void clear() { states.clear(); }

    /** À appeler à chaque tick serveur pour un joueur ; {@code paused} gèle les compteurs (tirage en cours). */
    void tick(ServerPlayerEntity player, boolean sneakRule, boolean idleRule, boolean paused) {
        if (!sneakRule && !idleRule) {
            states.remove(player.getUuid());
            return;
        }
        State s = states.computeIfAbsent(player.getUuid(), id -> new State());
        if (player.isSpectator() || player.isCreative()) return;

        double dx = player.getX() - s.x, dy = player.getY() - s.y, dz = player.getZ() - s.z;
        boolean moved = !s.hasPos || dx * dx + dy * dy + dz * dz > 0.0004;
        s.x = player.getX(); s.y = player.getY(); s.z = player.getZ();
        s.hasPos = true;
        if (paused) return;

        if (sneakRule) {
            s.cycle++;
            if (player.isSneaking()) s.sneak++;
            if (s.cycle >= SNEAK_CYCLE) {
                if (s.sneak < SNEAK_NEED) {
                    penalty(player, "Tu n'as pas été assez accroupi (" + (s.sneak / TPS) + "/" + (SNEAK_NEED / TPS) + " s) : −1 cœur !");
                }
                s.sneak = 0;
                s.cycle = 0;
            }
        } else {
            s.sneak = 0;
            s.cycle = 0;
        }

        if (idleRule) {
            if (moved || player.hasVehicle() || player.isSleeping()) {
                s.idle = 0;
            } else if (++s.idle >= IDLE_MAX) {
                penalty(player, "Tu es resté immobile plus de 10 secondes : −1 cœur !");
                s.idle = 0;
            }
        } else {
            s.idle = 0;
        }
    }

    static void penalty(ServerPlayerEntity player, String message) {
        ServerWorld world = (ServerWorld) player.getWorld();
        player.damage(world, world.getDamageSources().generic(), PENALTY);
        player.sendMessage(Text.literal("✖ " + message).formatted(Formatting.RED), true);
    }

    /** Secondes d'accroupissement qu'il reste à faire dans ce cycle (0 = objectif atteint). */
    int sneakLeftSec(UUID id) {
        State s = states.get(id);
        return s == null ? SNEAK_NEED / TPS : Math.max(0, (SNEAK_NEED - s.sneak + TPS - 1) / TPS);
    }

    /** Secondes restantes avant la fin du cycle d'accroupissement. */
    int cycleLeftSec(UUID id) {
        State s = states.get(id);
        return s == null ? SNEAK_CYCLE / TPS : Math.max(0, (SNEAK_CYCLE - s.cycle + TPS - 1) / TPS);
    }

    /** Secondes passées sans bouger. */
    int idleSec(UUID id) {
        State s = states.get(id);
        return s == null ? 0 : s.idle / TPS;
    }
}

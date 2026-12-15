package fr.contraintessmp;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Anciens « défis » désormais surveillés par le serveur : distance au groupe, armure, Nether, échelles,
 * barre rapide, nombre de types d'objets. Un manquement coûte 1 cœur (voir {@link TimedRules#penalty}).
 */
final class WatchRules {
    private static final int TPS = 20;
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private final Map<UUID, Map<String, Integer>> counters = new HashMap<>();

    void clear() { counters.clear(); }

    private int bump(UUID id, String key, boolean condition) {
        Map<String, Integer> m = counters.computeIfAbsent(id, k -> new HashMap<>());
        int v = condition ? m.getOrDefault(key, 0) + 1 : 0;
        m.put(key, v);
        return v;
    }

    private static void warn(ServerPlayerEntity p, String msg) {
        p.sendMessage(Text.literal("⚠ " + msg).formatted(Formatting.GOLD), true);
    }

    void tick(ServerPlayerEntity p, Set<String> ids, List<ServerPlayerEntity> all, boolean paused) {
        if (paused || p.isSpectator() || p.isCreative()) return;
        UUID id = p.getUuid();

        // --- distance au groupe (10 blocs l'emporte sur 20)
        boolean g10 = ids.contains("group_10"), g20 = ids.contains("group_20");
        if (g10 || g20) {
            double limit = g10 ? 10.0 : 20.0;
            double best = Double.MAX_VALUE;
            for (ServerPlayerEntity o : all) {
                if (o == p || o.isSpectator() || o.getWorld() != p.getWorld()) continue;
                best = Math.min(best, o.distanceTo(p));
            }
            boolean far = best != Double.MAX_VALUE && best > limit;
            int v = bump(id, "group", far);
            if (far && v % TPS == 0 && v < 10 * TPS) warn(p, "Reviens vers le groupe ! (" + (10 - v / TPS) + " s)");
            if (v >= 10 * TPS) {
                TimedRules.penalty(p, "Tu t'es trop éloigné du groupe (plus de " + (int) limit + " blocs) : −1 cœur !");
                bump(id, "group", false);
            }
        }

        // --- armure
        if (ids.contains("no_armor") || ids.contains("no_high_armor")) {
            for (EquipmentSlot slot : ARMOR) {
                ItemStack st = p.getEquippedStack(slot);
                if (st.isEmpty() || !st.isIn(ItemTags.TRIMMABLE_ARMOR)) continue;
                boolean leather = Registries.ITEM.getId(st.getItem()).getPath().startsWith("leather_");
                if (ids.contains("no_armor") || !leather) {
                    p.equipStack(slot, ItemStack.EMPTY);
                    p.getInventory().offerOrDrop(st);
                    p.sendMessage(Text.literal("✖ Cette armure t'est interdite !").formatted(Formatting.RED), true);
                }
            }
        }

        // --- Nether : −1 cœur à l'arrivée puis toutes les 10 s
        if (ids.contains("no_nether")) {
            int v = bump(id, "nether", p.getWorld().getRegistryKey() == World.NETHER);
            if (v > 0 && v % (10 * TPS) == 1) TimedRules.penalty(p, "Le Nether t'est interdit : −1 cœur !");
        }

        // --- échelles : −1 cœur, puis 3 s de répit
        if (ids.contains("no_ladders")) {
            Map<String, Integer> m = counters.computeIfAbsent(id, k -> new HashMap<>());
            int cd = Math.max(0, m.getOrDefault("ladder", 0) - 1);
            if (cd == 0 && p.isClimbing() && p.getBlockStateAtPos().isOf(Blocks.LADDER)) {
                TimedRules.penalty(p, "Les échelles te sont interdites : −1 cœur !");
                cd = 3 * TPS;
            }
            m.put("ladder", cd);
        }

        // --- barre rapide uniquement : objets dans l'inventaire principal plus de 5 s
        if (ids.contains("hotbar_only")) {
            boolean inMain = false;
            for (int i = 9; i < 36 && !inMain; i++) inMain = !p.getInventory().getStack(i).isEmpty();
            int v = bump(id, "hotbar", inMain);
            if (inMain && v % TPS == 0 && v < 5 * TPS) warn(p, "Range tout dans la barre rapide ! (" + (5 - v / TPS) + " s)");
            if (v >= 5 * TPS) {
                TimedRules.penalty(p, "Du matériel hors de la barre rapide : −1 cœur !");
                bump(id, "hotbar", false);
            }
        }

        // --- maximum 10 types d'objets (15 s de tolérance pour faire de la place)
        if (ids.contains("ten_item_types")) {
            Set<Item> types = new HashSet<>();
            for (int i = 0; i < 36; i++) {
                ItemStack st = p.getInventory().getStack(i);
                if (!st.isEmpty()) types.add(st.getItem());
            }
            boolean over = types.size() > 10;
            int v = bump(id, "types", over);
            if (over && v % TPS == 0 && v < 15 * TPS) warn(p, "Trop de types d'objets (" + types.size() + "/10) ! (" + (15 - v / TPS) + " s)");
            if (v >= 15 * TPS) {
                TimedRules.penalty(p, "Plus de 10 types d'objets : −1 cœur !");
                bump(id, "types", false);
            }
        }
    }
}

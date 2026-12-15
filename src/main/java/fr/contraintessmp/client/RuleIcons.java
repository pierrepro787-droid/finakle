package fr.contraintessmp.client;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.HashMap;
import java.util.Map;

/** Une icône (objet Minecraft) par contrainte, pour les repérer d'un coup d'œil dans le HUD. */
final class RuleIcons {
    private RuleIcons() {}

    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    static ItemStack stack(String ruleId) {
        return CACHE.computeIfAbsent(ruleId, id -> new ItemStack(item(id)));
    }

    private static Item item(String id) {
        return switch (id) {
            // Niveau 1
            case "walk_only" -> Items.LEATHER_BOOTS;
            case "no_jump" -> Items.RABBIT_FOOT;
            case "backwards" -> Items.COMPASS;
            case "no_swim" -> Items.WATER_BUCKET;
            case "group_20" -> Items.LEAD;
            case "no_ladders" -> Items.LADDER;
            case "no_sleep" -> Items.RED_BED;
            case "dont_stop" -> Items.CLOCK;
            case "no_boats" -> Items.OAK_BOAT;
            case "sneak_timer" -> Items.SCAFFOLDING;
            // Niveau 2
            case "no_meat" -> Items.BEEF;
            case "no_shield" -> Items.SHIELD;
            case "no_helmet" -> Items.IRON_HELMET;
            case "no_potions" -> Items.POTION;
            case "five_hearts" -> Items.APPLE;
            case "no_beds" -> Items.WHITE_BED;
            case "no_animals" -> Items.LEATHER;
            case "no_high_armor" -> Items.LEATHER_CHESTPLATE;
            case "no_golden_apple" -> Items.GOLDEN_APPLE;
            case "no_attack_after_hit" -> Items.IRON_SWORD;
            // Niveau 3
            case "no_iron_mine" -> Items.IRON_ORE;
            case "no_diamond_mine" -> Items.DIAMOND_ORE;
            case "no_chests" -> Items.CHEST;
            case "no_wood_tools" -> Items.WOODEN_AXE;
            case "no_furnace" -> Items.FURNACE;
            case "give_items" -> Items.EMERALD;
            case "no_pickaxe" -> Items.IRON_PICKAXE;
            case "height_limit" -> Items.BEDROCK;
            case "no_wood" -> Items.OAK_LOG;
            case "ten_item_types" -> Items.SHULKER_BOX;
            // Niveau 4
            case "reverse_controls" -> Items.REPEATER;
            case "slowness" -> Items.COBWEB;
            case "nausea" -> Items.PUFFERFISH;
            case "marked_player" -> Items.TARGET;
            case "swap_position" -> Items.ENDER_PEARL;
            case "drop_held" -> Items.DROPPER;
            case "group_teleport" -> Items.ENDER_EYE;
            case "blindness" -> Items.INK_SAC;
            case "team_swap" -> Items.NAME_TAG;
            case "silence" -> Items.NOTE_BLOCK;
            // Niveau 5
            case "no_torches" -> Items.TORCH;
            case "no_ranged" -> Items.BOW;
            case "three_hearts" -> Items.GLISTERING_MELON_SLICE;
            case "no_food_3m" -> Items.BREAD;
            case "group_10" -> Items.CHAIN;
            case "no_mobs" -> Items.ZOMBIE_HEAD;
            case "no_inventory" -> Items.ENDER_CHEST;
            case "drop_gear" -> Items.DIAMOND_CHESTPLATE;
            case "double_fall" -> Items.FEATHER;
            case "no_offhand" -> Items.TOTEM_OF_UNDYING;
            case "no_crafting_table" -> Items.CRAFTING_TABLE;
            case "no_fishing" -> Items.FISHING_ROD;
            case "no_doors" -> Items.OAK_DOOR;
            case "no_buckets" -> Items.BUCKET;
            case "no_swords" -> Items.STONE_SWORD;
            case "no_enchanting" -> Items.ENCHANTING_TABLE;
            case "no_trading" -> Items.VILLAGER_SPAWN_EGG;
            case "no_horses" -> Items.SADDLE;
            case "no_stone_mine" -> Items.STONE;
            case "no_coal_mine" -> Items.COAL_ORE;
            case "no_shovel" -> Items.IRON_SHOVEL;
            case "three_block_types" -> Items.BRICKS;
            case "no_armor" -> Items.IRON_CHESTPLATE;
            case "hotbar_only" -> Items.HOPPER;
            case "no_nether" -> Items.NETHERRACK;
            case "no_crafting" -> Items.CRAFTER;
            case "no_place_blocks" -> Items.GRASS_BLOCK;
            case "no_tools" -> Items.DIAMOND_AXE;
            case "no_fire" -> Items.FLINT_AND_STEEL;
            case "no_ender_pearl" -> Items.CHORUS_FRUIT;
            default -> Items.PAPER;
        };
    }
}

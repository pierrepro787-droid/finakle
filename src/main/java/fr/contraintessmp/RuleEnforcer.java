package fr.contraintessmp;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

import java.util.Set;

/**
 * Interdictions « physiques » : empêche l'action au moment où le joueur la tente
 * (monter en bateau, ouvrir un coffre, boire une potion, miner du fer…).
 * Tout est décidé côté serveur ; les contrôles à chaque tick (nage, casque…) sont dans GameState.
 */
public final class RuleEnforcer {
    private RuleEnforcer() {}

    private static final Set<Item> MEAT = Set.of(
        Items.BEEF, Items.COOKED_BEEF, Items.PORKCHOP, Items.COOKED_PORKCHOP, Items.CHICKEN, Items.COOKED_CHICKEN,
        Items.MUTTON, Items.COOKED_MUTTON, Items.RABBIT, Items.COOKED_RABBIT, Items.COD, Items.COOKED_COD,
        Items.SALMON, Items.COOKED_SALMON, Items.ROTTEN_FLESH);
    private static final Set<Item> WOOD_TOOLS = Set.of(
        Items.WOODEN_SWORD, Items.WOODEN_SHOVEL, Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_HOE);
    private static final Set<Item> TORCHES = Set.of(Items.TORCH, Items.SOUL_TORCH, Items.REDSTONE_TORCH);

    /** Vrai (côté serveur uniquement) si ce joueur a cette contrainte active. */
    private static boolean on(PlayerEntity player, String ruleId) {
        return !player.getWorld().isClient && GameState.get().hasRule(player.getUuid(), ruleId);
    }

    private static void deny(PlayerEntity player, String message) {
        player.sendMessage(Text.literal("✖ " + message).formatted(Formatting.RED), true);
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (entity instanceof AbstractBoatEntity && on(player, "no_boats")) {
                deny(player, "Les bateaux te sont interdits !");
                return ActionResult.FAIL;
            }
            if (entity instanceof MerchantEntity && on(player, "no_trading")) {
                deny(player, "Le commerce t'est interdit !");
                return ActionResult.FAIL;
            }
            if (entity instanceof AbstractHorseEntity && on(player, "no_horses")) {
                deny(player, "Les montures te sont interdites !");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockState state = world.getBlockState(hit.getBlockPos());
            Block block = state.getBlock();
            if (state.isIn(BlockTags.BEDS) && (on(player, "no_sleep") || on(player, "no_beds"))) {
                deny(player, "Les lits te sont interdits !");
                return ActionResult.FAIL;
            }
            boolean container = block instanceof ChestBlock || block instanceof EnderChestBlock
                || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock;
            if (container && on(player, "no_chests")) {
                deny(player, "Les coffres te sont interdits !");
                return ActionResult.FAIL;
            }
            if (block instanceof AbstractFurnaceBlock && on(player, "no_furnace")) {
                deny(player, "Les fours te sont interdits !");
                return ActionResult.FAIL;
            }
            if (block instanceof CraftingTableBlock && on(player, "no_crafting_table")) {
                deny(player, "L'établi t'est interdit !");
                return ActionResult.FAIL;
            }
            if ((block instanceof EnchantingTableBlock || block instanceof AnvilBlock) && on(player, "no_enchanting")) {
                deny(player, "L'enchantement t'est interdit !");
                return ActionResult.FAIL;
            }
            if ((state.isIn(BlockTags.DOORS) || state.isIn(BlockTags.TRAPDOORS) || state.isIn(BlockTags.FENCE_GATES))
                && on(player, "no_doors")) {
                deny(player, "Les portes te sont interdites !");
                return ActionResult.FAIL;
            }
            Item held = player.getStackInHand(hand).getItem();
            if (held instanceof BucketItem && on(player, "no_buckets")) {
                deny(player, "Les seaux te sont interdits !");
                return ActionResult.FAIL;
            }
            if ((held == Items.FLINT_AND_STEEL || held == Items.FIRE_CHARGE) && on(player, "no_fire")) {
                deny(player, "Le feu t'est interdit !");
                return ActionResult.FAIL;
            }
            if (TORCHES.contains(held) && on(player, "no_torches")) {
                deny(player, "Les torches te sont interdites !");
                return ActionResult.FAIL;
            }
            if (held instanceof BlockItem && on(player, "height_limit")
                && hit.getBlockPos().offset(hit.getSide()).getY() > 20) {
                deny(player, "Interdit de construire au-dessus de Y=20 !");
                return ActionResult.FAIL;
            }
            if (held instanceof BlockItem && on(player, "no_place_blocks")) {
                deny(player, "Tu ne peux plus poser de blocs !");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            Item item = stack.getItem();
            if ((item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION)
                && on(player, "no_potions")) {
                deny(player, "Les potions te sont interdites !");
                return ActionResult.FAIL;
            }
            if ((item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE) && on(player, "no_golden_apple")) {
                deny(player, "Les pommes dorées te sont interdites !");
                return ActionResult.FAIL;
            }
            if (MEAT.contains(item) && on(player, "no_meat")) {
                deny(player, "Pas de viande pour toi !");
                return ActionResult.FAIL;
            }
            if (item == Items.FISHING_ROD && on(player, "no_fishing")) {
                deny(player, "La pêche t'est interdite !");
                return ActionResult.FAIL;
            }
            if (item instanceof BucketItem && on(player, "no_buckets")) {
                deny(player, "Les seaux te sont interdits !");
                return ActionResult.FAIL;
            }
            if (item == Items.ENDER_PEARL && on(player, "no_ender_pearl")) {
                deny(player, "Les perles d'Ender te sont interdites !");
                return ActionResult.FAIL;
            }
            if ((item == Items.BOW || item == Items.CROSSBOW) && on(player, "no_ranged")) {
                deny(player, "Les armes à distance te sont interdites !");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player.getStackInHand(hand).isIn(ItemTags.SWORDS) && on(player, "no_swords")) {
                deny(player, "Les épées te sont interdites !");
                return ActionResult.FAIL;
            }
            if (entity instanceof AnimalEntity && on(player, "no_animals")) {
                deny(player, "Tu ne peux pas attaquer les animaux !");
                return ActionResult.FAIL;
            }
            if (entity instanceof MobEntity && on(player, "no_mobs")) {
                deny(player, "Tu ne peux pas attaquer les créatures !");
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (world.isClient) return true;
            if (state.isIn(BlockTags.IRON_ORES) && on(player, "no_iron_mine")) {
                deny(player, "Le fer t'est interdit !");
                return false;
            }
            if (state.isIn(BlockTags.DIAMOND_ORES) && on(player, "no_diamond_mine")) {
                deny(player, "Le diamant t'est interdit !");
                return false;
            }
            if (state.isIn(BlockTags.LOGS) && on(player, "no_wood")) {
                deny(player, "Tu ne peux pas récolter de bois !");
                return false;
            }
            if (state.isIn(BlockTags.BASE_STONE_OVERWORLD) && on(player, "no_stone_mine")) {
                deny(player, "La pierre t'est interdite !");
                return false;
            }
            if (state.isIn(BlockTags.COAL_ORES) && on(player, "no_coal_mine")) {
                deny(player, "Le charbon t'est interdit !");
                return false;
            }
            ItemStack held = player.getMainHandStack();
            if (held.isIn(ItemTags.SHOVELS) && on(player, "no_shovel")) {
                deny(player, "Les pelles te sont interdites !");
                return false;
            }
            if ((held.isIn(ItemTags.PICKAXES) || held.isIn(ItemTags.AXES) || held.isIn(ItemTags.SHOVELS)
                || held.isIn(ItemTags.HOES)) && on(player, "no_tools")) {
                deny(player, "Mains nues obligatoires !");
                return false;
            }
            if (held.isIn(ItemTags.PICKAXES) && on(player, "no_pickaxe")) {
                deny(player, "Les pioches te sont interdites !");
                return false;
            }
            if (WOOD_TOOLS.contains(held.getItem()) && on(player, "no_wood_tools")) {
                deny(player, "Les outils en bois te sont interdits !");
                return false;
            }
            return true;
        });
    }
}

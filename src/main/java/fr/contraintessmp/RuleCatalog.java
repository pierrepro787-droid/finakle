package fr.contraintessmp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fr.contraintessmp.Rule.Enforcement.*;

public final class RuleCatalog {
    private RuleCatalog() {}

    public static final List<Rule> ALL = List.of(
        new Rule("walk_only", "Interdiction de courir", 1, "Tu ne peux plus sprinter.", NO_SPRINT),
        new Rule("no_jump", "Interdiction de sauter", 1, "Tu dois garder les pieds au sol.", NO_JUMP),
        new Rule("backwards", "Marcher à reculons", 1, "Déplace-toi uniquement à reculons.", MANUAL),
        new Rule("no_swim", "Interdiction de nager", 1, "Nager ou être sous l'eau te fait perdre un demi-cœur par seconde.", BLOCK),
        new Rule("group_20", "Rester à 20 blocs du groupe", 1, "Reste à moins de 20 blocs d'un autre joueur (10 s de tolérance), sinon −1 cœur.", BLOCK),
        new Rule("no_ladders", "Interdiction d'utiliser les échelles", 1, "Les échelles sont interdites : −1 cœur si tu en escalades une.", BLOCK),
        new Rule("no_sleep", "Interdiction de dormir", 1, "Tu ne peux pas dormir dans un lit.", BLOCK),
        new Rule("dont_stop", "Ne pas rester immobile", 1, "Ne reste pas immobile plus de 10 s, sinon −1 cœur.", BLOCK),
        new Rule("no_boats", "Interdiction d'utiliser les bateaux", 1, "Impossible de monter dans un bateau.", BLOCK),
        new Rule("sneak_timer", "Marcher accroupi régulièrement", 1, "Accroupis-toi 30 s cumulées toutes les 2 min, sinon −1 cœur.", BLOCK),
        new Rule("no_crafting_table", "Interdiction d'utiliser l'établi", 1, "Tu ne peux pas utiliser d'établi.", BLOCK),
        new Rule("no_fishing", "Interdiction de pêcher", 1, "Tu ne peux pas utiliser de canne à pêche.", BLOCK),
        new Rule("no_doors", "Interdiction d'ouvrir les portes", 1, "Portes, trappes et portillons te sont interdits.", BLOCK),
        new Rule("no_buckets", "Interdiction d'utiliser les seaux", 1, "Tu ne peux utiliser aucun seau.", BLOCK),

        new Rule("no_meat", "Interdiction de manger de la viande", 2, "Tu ne peux manger aucune viande.", BLOCK),
        new Rule("no_shield", "Interdiction d'utiliser un bouclier", 2, "Tu ne peux pas utiliser de bouclier.", NO_SHIELD),
        new Rule("no_helmet", "Interdiction de porter un casque", 2, "Retire ton casque.", BLOCK),
        new Rule("no_potions", "Interdiction de boire des potions", 2, "Les potions sont interdites.", BLOCK),
        new Rule("five_hearts", "Maximum 5 cœurs", 2, "Tu ne peux pas dépasser 5 cœurs.", LOW_HEALTH),
        new Rule("no_beds", "Interdiction d'utiliser les lits", 2, "Les lits sont interdits.", BLOCK),
        new Rule("no_animals", "Interdiction de tuer les animaux", 2, "Ne tue aucun animal.", BLOCK),
        new Rule("no_high_armor", "Armure limitée au cuir", 2, "Cuir uniquement : le reste est retiré automatiquement.", BLOCK),
        new Rule("no_golden_apple", "Interdiction de manger des pommes dorées", 2, "Les pommes dorées sont interdites.", BLOCK),
        new Rule("no_attack_after_hit", "Pause après chaque dégât", 2, "Après un dégât, attends 10 secondes avant d'attaquer.", MANUAL),
        new Rule("no_swords", "Interdiction d'utiliser une épée", 2, "Tu ne peux pas frapper avec une épée.", BLOCK),
        new Rule("no_enchanting", "Interdiction d'enchanter", 2, "Table d'enchantement et enclume interdites.", BLOCK),
        new Rule("no_trading", "Interdiction de commercer", 2, "Tu ne peux pas échanger avec les villageois.", BLOCK),
        new Rule("no_horses", "Interdiction de monter à cheval", 2, "Les chevaux, ânes et mules sont interdits.", BLOCK),

        new Rule("no_iron_mine", "Interdiction de miner du fer", 3, "Tu ne peux pas miner de minerai de fer.", BLOCK),
        new Rule("no_diamond_mine", "Interdiction de miner du diamant", 3, "Tu ne peux pas miner de diamant.", BLOCK),
        new Rule("no_chests", "Interdiction d'utiliser les coffres", 3, "Tu ne peux ni ouvrir ni utiliser les coffres.", BLOCK),
        new Rule("no_wood_tools", "Interdiction des outils en bois", 3, "Les outils en bois sont interdits.", BLOCK),
        new Rule("no_furnace", "Interdiction d'utiliser les fours", 3, "Tu ne peux pas utiliser de four.", BLOCK),
        new Rule("give_items", "Donner 3 objets toutes les 5 minutes", 3, "Offre trois objets à un autre joueur.", MANUAL),
        new Rule("no_pickaxe", "Interdiction d'utiliser une pioche", 3, "Tu ne peux pas miner avec une pioche.", BLOCK),
        new Rule("height_limit", "Construire sous Y=20", 3, "Tu ne peux pas poser de bloc au-dessus de Y=20.", BLOCK),
        new Rule("no_wood", "Interdiction de récolter du bois", 3, "Tu ne peux pas casser de bûches.", BLOCK),
        new Rule("ten_item_types", "Maximum 10 types d'objets", 3, "Maximum 10 types d'objets (15 s de tolérance), sinon −1 cœur.", BLOCK),
        new Rule("no_stone_mine", "Interdiction de miner la pierre", 3, "Tu ne peux pas casser de pierre.", BLOCK),
        new Rule("no_coal_mine", "Interdiction de miner du charbon", 3, "Tu ne peux pas miner de charbon.", BLOCK),
        new Rule("no_shovel", "Interdiction d'utiliser une pelle", 3, "Tu ne peux pas miner avec une pelle.", BLOCK),
        new Rule("three_block_types", "Construire avec 3 types de blocs", 3, "Utilise seulement 3 types de blocs pour construire.", MANUAL),

        new Rule("reverse_controls", "Commandes inversées", 4, "Inverse mentalement tes déplacements.", MANUAL),
        new Rule("slowness", "Lenteur permanente", 4, "Tu subis un effet de lenteur.", SLOWNESS),
        new Rule("nausea", "Nausée régulière", 4, "Tu subis des épisodes de nausée.", MANUAL),
        new Rule("marked_player", "Joueur marqué", 4, "Les autres peuvent te prendre pour cible.", MANUAL),
        new Rule("swap_position", "Échange de position", 4, "Échange ta position avec un autre joueur.", MANUAL),
        new Rule("drop_held", "Lâcher l'objet en main", 4, "Lâche l'objet que tu tiens.", MANUAL),
        new Rule("group_teleport", "Regroupement forcé", 4, "Tout le monde se regroupe.", MANUAL),
        new Rule("blindness", "Cécité", 4, "Tu subis des épisodes de cécité.", BLINDNESS),
        new Rule("team_swap", "Changer de coéquipier", 4, "Les équipes doivent être recomposées.", MANUAL),
        new Rule("silence", "Interdiction de parler", 4, "Ne parle pas pendant 60 secondes.", MANUAL),
        new Rule("no_armor", "Interdiction de porter une armure", 4, "Toute armure est retirée automatiquement.", BLOCK),
        new Rule("hotbar_only", "Barre rapide uniquement", 4, "Garde tout dans la barre rapide, sinon −1 cœur après 5 s.", BLOCK),
        new Rule("no_nether", "Interdiction d'entrer dans le Nether", 4, "Le Nether est interdit : −1 cœur à l'arrivée puis toutes les 10 s.", BLOCK),
        new Rule("no_crafting", "Interdiction de crafter", 4, "Tu ne peux rien fabriquer.", MANUAL),

        new Rule("no_torches", "Interdiction de poser des torches", 5, "Tu ne peux plus poser de torches.", BLOCK),
        new Rule("no_ranged", "Interdiction des armes à distance", 5, "Arcs et arbalètes interdits.", BLOCK),
        new Rule("three_hearts", "Maximum 3 cœurs", 5, "Tu ne peux pas dépasser 3 cœurs.", LOW_HEALTH),
        new Rule("no_food_3m", "Interdiction de manger pendant 3 minutes", 5, "Tu ne peux rien manger pendant 3 minutes.", MANUAL),
        new Rule("group_10", "Rester à 10 blocs du groupe", 5, "Reste à moins de 10 blocs d'un autre joueur (10 s de tolérance), sinon −1 cœur.", BLOCK),
        new Rule("no_mobs", "Interdiction de tuer des créatures", 5, "Tu ne peux tuer aucun mob.", BLOCK),
        new Rule("no_inventory", "Inventaire bloqué pendant 30 secondes", 5, "N'ouvre pas ton inventaire pendant 30 secondes.", MANUAL),
        new Rule("drop_gear", "Abandonner son équipement principal", 5, "Dépose ton équipement principal.", MANUAL),
        new Rule("double_fall", "Dégâts de chute doublés", 5, "Les chutes sont deux fois plus dangereuses.", MANUAL),
        new Rule("no_offhand", "Interdiction de main secondaire", 5, "Tu ne peux rien utiliser en main secondaire.", BLOCK),
        new Rule("no_place_blocks", "Interdiction de poser des blocs", 5, "Tu ne peux plus poser de blocs.", BLOCK),
        new Rule("no_tools", "Mains nues obligatoires", 5, "Aucun outil pour miner : pioche, hache, pelle, houe.", BLOCK),
        new Rule("no_fire", "Interdiction d'utiliser du feu", 5, "Briquet et boules de feu interdits.", BLOCK),
        new Rule("no_ender_pearl", "Interdiction de lancer des perles", 5, "Les perles d'Ender sont interdites.", BLOCK)
    );

    private static final Map<String, Rule> BY_ID = new HashMap<>();
    static { for (Rule rule : ALL) BY_ID.put(rule.id(), rule); }

    /** @return la règle correspondante, ou null si l'identifiant est inconnu. */
    public static Rule byId(String id) { return BY_ID.get(id); }

    public static String levelName(int level) {
        return switch (level) {
            case 1 -> "FACILE";
            case 2 -> "MODÉRÉ";
            case 3 -> "DIFFICILE";
            case 4 -> "EXTRÊME";
            default -> "CHAOS";
        };
    }
}

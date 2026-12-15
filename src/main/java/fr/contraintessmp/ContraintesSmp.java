package fr.contraintessmp;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import fr.contraintessmp.net.ShineNet;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ContraintesSmp implements ModInitializer {
    public static final String MOD_ID = "shine_roulettinette";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ShineSounds.init();
        ShineNet.registerPayloads();
        RuleEnforcer.register();
        ServerPlayNetworking.registerGlobalReceiver(ShineNet.SwapChoicePayload.ID,
            (payload, context) -> GameState.get().onSwapChoice(context.player(), payload.index()));
        // Bulle de protection : aucun dégât aux joueurs pendant un tirage (sauf le vide et /kill).
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
            !(entity instanceof ServerPlayerEntity)
                || !GameState.get().isProtected()
                || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY));
        ServerTickEvents.END_SERVER_TICK.register(GameState.get()::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> GameState.get().load(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> GameState.get().onServerStopping(server));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> GameState.get().syncHud(server));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("shine")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("start").executes(context -> {
                    GameState.get().start(context.getSource().getServer());
                    context.getSource().sendFeedback(() -> Text.literal("Shine Roulettinette démarré !").formatted(Formatting.GREEN), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("stop").executes(context -> {
                    GameState.get().stop(context.getSource().getServer());
                    context.getSource().sendFeedback(() -> Text.literal("Shine Roulettinette mis en pause.").formatted(Formatting.RED), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("reset").executes(context -> {
                    GameState.get().reset(context.getSource().getServer());
                    context.getSource().sendFeedback(() -> Text.literal("Shine Roulettinette réinitialisé.").formatted(Formatting.YELLOW), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("status").executes(context -> {
                    String status = GameState.get().statusSummary();
                    context.getSource().sendFeedback(() -> Text.literal(status).formatted(Formatting.GOLD), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("draw").executes(context -> {
                    GameState.get().forceDraw(context.getSource().getServer());
                    context.getSource().sendFeedback(() -> Text.literal("Tirage manuel lancé.").formatted(Formatting.LIGHT_PURPLE), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("preview").executes(context -> {
                    GameState.get().preview(context.getSource().getServer(), context.getSource().getPlayerOrThrow());
                    context.getSource().sendFeedback(() -> Text.literal("Aperçu de la roulette (aucune contrainte attribuée).").formatted(Formatting.LIGHT_PURPLE), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("list").executes(context -> {
                    GameState.get().assignmentLines(context.getSource().getServer())
                        .forEach(line -> context.getSource().sendFeedback(() -> line, false));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("rules").executes(context -> {
                    context.getSource().sendFeedback(() -> Text.literal("✦ CATALOGUE DES CONTRAINTES — " + RuleCatalog.ALL.size() + " règles")
                        .formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
                    RuleCatalog.ALL.forEach(rule -> context.getSource().sendFeedback(() -> Text.literal(
                        "Niveau " + rule.level() + " — " + rule.name() + " : " + rule.description()
                    ).formatted(switch (rule.level()) {
                        case 1 -> Formatting.GREEN;
                        case 2 -> Formatting.YELLOW;
                        case 3 -> Formatting.GOLD;
                        case 4 -> Formatting.RED;
                        default -> Formatting.DARK_RED;
                    }), false));
                    return Command.SINGLE_SUCCESS;
                }))
            );
        });
    }
}

package fr.contraintessmp.client;

import fr.contraintessmp.Rule;
import fr.contraintessmp.RuleCatalog;
import fr.contraintessmp.net.ShineNet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ShineClient implements ClientModInitializer {
    private static KeyBinding toggleHudKey;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ShineNet.HudPayload.ID,
            (payload, context) -> ClientState.applyHud(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(ShineNet.RoulettePayload.ID,
            (payload, context) -> RouletteOverlay.handle(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(ShineNet.EventPayload.ID,
            (payload, context) -> ClientState.applyEvent(payload.json()));

        ClientPlayNetworking.registerGlobalReceiver(ShineNet.SwapPayload.ID, (payload, context) -> {
            try {
                var o = com.google.gson.JsonParser.parseString(payload.json()).getAsJsonObject();
                MinecraftClient mc = MinecraftClient.getInstance();
                if (o.has("cancel")) {
                    if (mc.currentScreen instanceof SwapScreen) mc.setScreen(null);
                    return;
                }
                java.util.List<String> ids = new java.util.ArrayList<>();
                for (var e : o.getAsJsonArray("rules")) ids.add(e.getAsString());
                mc.setScreen(new SwapScreen(o.get("new").getAsString(), ids, o.get("seconds").getAsInt()));
            } catch (RuntimeException ignored) {
                // paquet mal formé : on ignore, le serveur choisira au hasard
            }
        });

        // Touche configurable (Options > Contrôles > Shine Roulettinette) : afficher / masquer le HUD.
        // L'identifiant est conservé d'une version à l'autre pour ne pas perdre la touche choisie.
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.shine_roulettinette.toggle_list", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J,
            "key.categories.shine_roulettinette"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.wasPressed()) ClientState.showHud = !ClientState.showHud;
            OverheadIcons.onClientTick();
        });

        // Contraintes automatiques côté client (le client décide de ses propres mouvements :
        // le serveur seul ne peut pas empêcher de sauter ou de courir).
        ClientTickEvents.START_CLIENT_TICK.register(ShineClient::enforceMovement);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (hasEnforcement(client, Rule.Enforcement.NO_SPRINT)) client.player.setSprinting(false);
        });

        HudRenderCallback.EVENT.register(ShineHud::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
    }

    private static boolean hasEnforcement(MinecraftClient client, Rule.Enforcement enforcement) {
        if (client.player == null || !ClientState.started || !ClientState.running) return false;
        for (String id : ClientState.rulesOf(client.player.getName().getString())) {
            Rule rule = RuleCatalog.byId(id);
            if (rule != null && rule.enforcement() == enforcement) return true;
        }
        return false;
    }

    /** Avant chaque tick : relâche la touche de saut / sprint si une contrainte l'interdit. */
    private static void enforceMovement(MinecraftClient client) {
        if (hasEnforcement(client, Rule.Enforcement.NO_JUMP)
            && !client.player.isTouchingWater() && !client.player.isClimbing()) {
            client.options.jumpKey.setPressed(false); // dans l'eau / sur une échelle : autorisé, pour ne jamais rester coincé
        }
        if (hasEnforcement(client, Rule.Enforcement.NO_SPRINT)) {
            client.options.sprintKey.setPressed(false);
            client.player.setSprinting(false);
        }
    }

    /** Nom de la touche actuellement associée (pour l'afficher dans le HUD). */
    static String hudKeyLabel() {
        return toggleHudKey == null ? "J" : toggleHudKey.getBoundKeyLocalizedText().getString();
    }
}

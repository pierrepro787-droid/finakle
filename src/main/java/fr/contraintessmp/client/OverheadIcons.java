package fr.contraintessmp.client;

import fr.contraintessmp.Rule;
import fr.contraintessmp.RuleCatalog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Affiche en petit, juste au-dessus du pseudo, les icônes des contraintes de chaque joueur au-dessus de son pseudo.
 * La position 3D est projetée à l'écran à la main (caméra + champ de vision), puis dessinée comme le reste du HUD.
 */
final class OverheadIcons {
    private OverheadIcons() {}

    private static final int MAX_ICONS = 12;
    private static final int PER_ROW = 6;
    private static final double MAX_DISTANCE = 40.0;

    private static long lastTickNanos = System.nanoTime();

    /** Appelé à chaque tick client : sert à lisser le mouvement des joueurs entre deux ticks. */
    static void onClientTick() {
        lastTickNanos = System.nanoTime();
    }

    static void render(DrawContext c, MinecraftClient mc, int sw, int sh) {
        if (mc.world == null || mc.player == null) return;
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d cp = cam.getPos();

        double yaw = Math.toRadians(cam.getYaw());
        double pitch = Math.toRadians(cam.getPitch());
        double sinY = Math.sin(yaw), cosY = Math.cos(yaw), sinP = Math.sin(pitch), cosP = Math.cos(pitch);
        double fx = -sinY * cosP, fy = -sinP, fz = cosY * cosP;     // devant
        double rx = -cosY, ry = 0.0, rz = -sinY;                      // droite
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx; // haut

        double tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        double aspect = sw / (double) sh;
        float delta = (float) Math.max(0.0, Math.min(1.0, (System.nanoTime() - lastTickNanos) / 50_000_000.0));
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();

        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player && firstPerson) continue;
            List<String> ids = ClientState.rulesOf(p.getName().getString());
            if (ids.isEmpty()) continue;

            Vec3d pos = p.getLerpedPos(delta);
            // juste au-dessus du pseudo (le pseudo est affiché ~0,5 bloc au-dessus de la tête)
            double dx = pos.x - cp.x, dy = pos.y + p.getHeight() + 0.78 - cp.y, dz = pos.z - cp.z;
            double x = dx * rx + dy * ry + dz * rz;
            double y = dx * ux + dy * uy + dz * uz;
            double z = dx * fx + dy * fy + dz * fz;
            if (z < 0.3 || z > MAX_DISTANCE) continue;

            float screenX = (float) ((1.0 + x / (z * tanHalf * aspect)) / 2.0 * sw);
            float screenY = (float) ((1.0 - y / (z * tanHalf)) / 2.0 * sh);
            int size = (int) Math.max(5, Math.min(16, 0.2 / (z * tanHalf * 2.0) * sh));
            drawIcons(c, ids, screenX, screenY, size);
        }
    }

    /** Icônes en rangées de 6 centrées sur (cx, bottomY), qui montent vers le haut de l'écran. */
    private static void drawIcons(DrawContext c, List<String> ids, float cx, float bottomY, int size) {
        int n = Math.min(ids.size(), MAX_ICONS);
        int step = size + 2;
        int rows = (n + PER_ROW - 1) / PER_ROW;
        for (int i = 0; i < n; i++) {
            int row = i / PER_ROW;
            int inRow = Math.min(PER_ROW, n - row * PER_ROW);
            int col = i % PER_ROW;
            float x = cx - inRow * step / 2f + col * step + 1f;
            float y = bottomY - (row + 1) * step;
            Rule rule = RuleCatalog.byId(ids.get(i));
            int lvl = rule != null ? rule.level() : 1;
            c.fill(Math.round(x) - 2, Math.round(y) - 2, Math.round(x) + size + 2, Math.round(y) + size + 2, Gfx.OUTLINE);
            c.fill(Math.round(x) - 1, Math.round(y) - 1, Math.round(x) + size + 1, Math.round(y) + size + 1, Levels.dark(lvl));
            Gfx.item(c, RuleIcons.stack(ids.get(i)), x, y, size);
            c.fill(Math.round(x) - 1, Math.round(y) + size - 1, Math.round(x) + size + 1, Math.round(y) + size + 1, Levels.color(lvl));
        }
        if (ids.size() > MAX_ICONS) {
            var tr = MinecraftClient.getInstance().textRenderer;
            Gfx.outlinedCentered(c, tr, "+" + (ids.size() - MAX_ICONS), cx, bottomY - rows * step - 8, 0.8f, Gfx.YELLOW, Gfx.OUTLINE);
        }
    }
}

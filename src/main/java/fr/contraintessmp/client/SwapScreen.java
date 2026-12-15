package fr.contraintessmp.client;

import fr.contraintessmp.Rule;
import fr.contraintessmp.RuleCatalog;
import fr.contraintessmp.net.ShineNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Écran affiché au joueur tiré alors qu'il a déjà le maximum de contraintes : il choisit laquelle remplacer. */
final class SwapScreen extends Screen {
    private final String newId;
    private final List<String> ids;
    private final long endMs;
    private static final int BTN_W = 300, BTN_H = 22, GAP = 3;

    SwapScreen(String newId, List<String> ids, int seconds) {
        super(Text.literal("Échange de contrainte"));
        this.newId = newId;
        this.ids = ids;
        this.endMs = System.currentTimeMillis() + seconds * 1000L;
    }

    private int top() { return height / 2 - (ids.size() * (BTN_H + GAP)) / 2 + 22; }

    @Override
    protected void init() {
        int x = width / 2 - BTN_W / 2;
        for (int i = 0; i < ids.size(); i++) {
            final int index = i;
            Rule r = RuleCatalog.byId(ids.get(i));
            String name = r != null ? r.name() : ids.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal("      " + name + "   (niv. " + (r != null ? r.level() : 1) + ")"),
                b -> choose(index)).dimensions(x, top() + i * (BTN_H + GAP), BTN_W, BTN_H).build());
        }
    }

    private void choose(int index) {
        ClientPlayNetworking.send(new ShineNet.SwapChoicePayload(index));
        close();
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        Rule nr = RuleCatalog.byId(newId);
        int cx = width / 2;
        int y = top() - 46;
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Tu as déjà " + ids.size() + " contraintes !"), cx, y, 0xFFFFD84A);
        String nn = nr != null ? nr.name() : newId;
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Nouvelle : " + nn + "  — choisis celle à remplacer :"), cx, y + 12, 0xFFFFFFFF);
        long left = Math.max(0, (endMs - System.currentTimeMillis() + 999) / 1000);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Choix automatique dans " + left + " s"), cx,
            top() + ids.size() * (BTN_H + GAP) + 4, 0xFFAAAAAA);
        int x = width / 2 - BTN_W / 2;
        for (int i = 0; i < ids.size(); i++) {
            Gfx.item(c, RuleIcons.stack(ids.get(i)), x + 4, top() + i * (BTN_H + GAP) + 3, 16);
        }
        Gfx.item(c, RuleIcons.stack(newId), cx - textRenderer.getWidth("Nouvelle : " + nn + "  — choisis celle à remplacer :") / 2f - 20, y + 8, 14);
    }
}

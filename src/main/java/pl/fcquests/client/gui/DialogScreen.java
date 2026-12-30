package pl.fcquests.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import pl.fcquests.net.DialogChoicePacket;
import pl.fcquests.net.DialogPacket;
import pl.fcquests.net.Net;

import java.util.ArrayList;
import java.util.List;

/** Okno rozmowy na dole ekranu. Klik lub klawisze 1-9, Esc konczy rozmowe. */
public class DialogScreen extends Screen {
    private DialogPacket dialog;
    private final List<int[]> hitboxes = new ArrayList<>(); // {indeks, y1, y2}
    private int panelX, panelW;
    private int scroll;
    private int maxScroll;

    public DialogScreen(DialogPacket dialog) {
        super(Component.literal(dialog.title));
        this.dialog = dialog;
    }

    public void update(DialogPacket next) {
        dialog = next;
        scroll = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        panelW = Math.min(width - 16, 380);
        panelX = (width - panelW) / 2;
        int inner = panelW - 16;
        int lineH = font.lineHeight + 2;

        List<FormattedCharSequence> text = new ArrayList<>();
        for (String s : dialog.lines) {
            text.addAll(font.split(Component.literal(s), inner));
        }
        List<List<FormattedCharSequence>> options = new ArrayList<>();
        int optionsH = 0;
        int count = Math.max(1, dialog.choices.size());
        for (int i = 0; i < count; i++) {
            String label = dialog.choices.isEmpty() ? "Zakończ" : dialog.choices.get(i);
            List<FormattedCharSequence> rows = font.split(Component.literal((i + 1) + ". " + label), inner);
            options.add(rows);
            optionsH += rows.size() * lineH + 3;
        }

        int textH = Math.min(text.size() * lineH, Math.max(lineH, height - optionsH - 60));
        maxScroll = Math.max(0, text.size() * lineH - textH);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int panelH = 24 + textH + 8 + optionsH + 4;
        int top = height - panelH - 8;

        g.fill(panelX, top, panelX + panelW, top + panelH, 0xE0101010);
        g.fill(panelX, top, panelX + panelW, top + 1, 0xFFC8A45A);
        g.drawString(font, title, panelX + 8, top + 7, 0xFFC8A45A, false);

        int y = top + 22;
        g.enableScissor(panelX, y, panelX + panelW, y + textH);
        for (int i = 0; i < text.size(); i++) {
            g.drawString(font, text.get(i), panelX + 8, y + i * lineH - scroll, 0xFFEDEDED, false);
        }
        g.disableScissor();

        y += textH + 8;
        hitboxes.clear();
        for (int i = 0; i < options.size(); i++) {
            int h = options.get(i).size() * lineH;
            boolean hover = mouseX >= panelX && mouseX < panelX + panelW && mouseY >= y - 1 && mouseY < y + h + 1;
            if (hover) {
                g.fill(panelX + 4, y - 2, panelX + panelW - 4, y + h, 0x40FFFFFF);
            }
            for (int r = 0; r < options.get(i).size(); r++) {
                g.drawString(font, options.get(i).get(r), panelX + 8, y + r * lineH, hover ? 0xFFFFE08A : 0xFFB8B8B8, false);
            }
            hitboxes.add(new int[]{i, y - 1, y + h + 1});
            y += h + 3;
        }
    }

    private void pick(int i) {
        if (dialog.choices.isEmpty()) {
            onClose();
        } else if (i < dialog.choices.size()) {
            Net.CHANNEL.sendToServer(new DialogChoicePacket(dialog.id, i));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= panelX && mx < panelX + panelW) {
            for (int[] h : hitboxes) {
                if (my >= h[1] && my < h[2]) {
                    pick(h[0]);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (delta * 12)));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= '1' && keyCode <= '9') {
            pick(keyCode - '1');
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        Net.CHANNEL.sendToServer(new DialogChoicePacket(dialog.id, -1));
        super.onClose();
    }
}

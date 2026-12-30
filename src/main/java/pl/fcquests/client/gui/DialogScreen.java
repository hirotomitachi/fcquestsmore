package pl.fcquests.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;
import pl.fcquests.config.ClientConfig;
import pl.fcquests.net.DialogChoicePacket;
import pl.fcquests.net.DialogPacket;
import pl.fcquests.net.Net;

import java.util.ArrayList;
import java.util.List;

public class DialogScreen extends Screen {
    private DialogPacket dialog;
    private final List<int[]> hitboxes = new ArrayList<>(); // {indeks, y1, y2}
    private int panelX, panelW;
    private int scroll;
    private int maxScroll;

    // QTE
    private boolean qteActive;
    private int qteTicksRemaining;
    private int qteTotalTicks;
    private int qteDefaultChoice;

    // Dźwięk
    private SimpleSoundInstance currentSound;

    public DialogScreen(DialogPacket dialog) {
        super(Component.literal(dialog.title));
        this.dialog = dialog;
        startQteIfNeeded();
    }

    private void startQteIfNeeded() {
        if (dialog.hasQte && dialog.qteTicks > 0) {
            qteActive = true;
            qteTicksRemaining = dialog.qteTicks;
            qteTotalTicks = dialog.qteTicks;
            qteDefaultChoice = dialog.qteDefaultChoice;
        } else {
            qteActive = false;
        }
    }

    public void update(DialogPacket next) {
        this.dialog = next;
        this.scroll = 0;
        startQteIfNeeded();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (qteActive) {
            qteTicksRemaining--;
            if (qteTicksRemaining <= 0) {
                qteActive = false;
                // Automatyczny wybór domyślnej opcji
                if (qteDefaultChoice >= 0 && qteDefaultChoice < dialog.choices.size()) {
                    pick(qteDefaultChoice);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Kolory z configu
        int bg = parseColor(ClientConfig.INSTANCE.colorBackground.get());
        int border = parseColor(ClientConfig.INSTANCE.colorBorder.get());
        int titleColor = parseColor(ClientConfig.INSTANCE.colorTitle.get());
        int textColor = parseColor(ClientConfig.INSTANCE.colorText.get());
        int choiceColor = parseColor(ClientConfig.INSTANCE.colorChoice.get());
        int choiceHover = parseColor(ClientConfig.INSTANCE.colorChoiceHover.get());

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

        // Tło i ramka
        g.fill(panelX, top, panelX + panelW, top + panelH, bg);
        g.fill(panelX, top, panelX + panelW, top + 1, border);

        // Tytuł
        g.drawString(font, title, panelX + 8, top + 7, titleColor, false);

        // Tekst
        int y = top + 22;
        g.enableScissor(panelX, y, panelX + panelW, y + textH);
        for (int i = 0; i < text.size(); i++) {
            g.drawString(font, text.get(i), panelX + 8, y + i * lineH - scroll, textColor, false);
        }
        g.disableScissor();
        y += textH + 8;

        // Opcje
        hitboxes.clear();
        for (int i = 0; i < options.size(); i++) {
            int h = options.get(i).size() * lineH;
            boolean hover = mouseX >= panelX && mouseX < panelX + panelW
                    && mouseY >= y - 1 && mouseY < y + h + 1;
            if (hover) {
                g.fill(panelX + 4, y - 2, panelX + panelW - 4, y + h, 0x40FFFFFF);
            }
            int color = hover ? choiceHover : choiceColor;
            for (int r = 0; r < options.get(i).size(); r++) {
                g.drawString(font, options.get(i).get(r), panelX + 8, y + r * lineH, color, false);
            }
            hitboxes.add(new int[]{i, y - 1, y + h + 1});
            y += h + 3;
        }

        // Pasek QTE (nad dialogiem)
        if (qteActive) {
            int barWidth = panelW - 16;
            int barX = panelX + 8;
            int barY = top - 8;
            int barHeight = 4;
            float progress = (float) qteTicksRemaining / (float) qteTotalTicks;
            int filled = (int) (barWidth * progress);
            // Pasek "ucieka" od prawej do lewej: rysujemy tylko pozostałą część
            g.fill(barX + (barWidth - filled), barY, barX + barWidth, barY + barHeight, 0xFFFF4444);
        }
    }

    private void pick(int i) {
        if (dialog.choices.isEmpty()) {
            onClose();
        } else if (i < dialog.choices.size()) {
            // Odtwórz dźwięk dla tej opcji (jeśli istnieje)
            if (i < dialog.choiceSounds.size()) {
                String soundId = dialog.choiceSounds.get(i);
                if (soundId != null && !soundId.isEmpty()) {
                    playSound(soundId);
                }
            }
            Net.CHANNEL.sendToServer(new DialogChoicePacket(dialog.id, i));
        }
    }

    private void playSound(String soundId) {
        SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(soundId));
        if (event == null) return;
        float volume = ClientConfig.INSTANCE.dialogSoundVolume.get().floatValue();
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        SimpleSoundInstance instance = new SimpleSoundInstance(
                event, net.minecraft.sounds.SoundSource.MASTER, volume, 1.0f,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE,
                0, 0, 0, false
        );
        manager.play(instance);
        this.currentSound = instance;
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
        stopSound();
        Net.CHANNEL.sendToServer(new DialogChoicePacket(dialog.id, -1));
        super.onClose();
    }

    @Override
    public void removed() {
        stopSound();
        super.removed();
    }

    private void stopSound() {
        if (currentSound != null) {
            Minecraft.getInstance().getSoundManager().stop(currentSound);
            currentSound = null;
        }
    }

    private static int parseColor(String hex) {
        if (hex == null || hex.isEmpty()) return 0xFFFFFFFF;
        if (hex.startsWith("#")) hex = hex.substring(1);
        if (hex.length() == 6) hex = "FF" + hex; // dodaj alfa, jeśli brak
        return (int) Long.parseLong(hex, 16);
    }
}

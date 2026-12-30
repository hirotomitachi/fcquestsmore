package pl.fcquests.client;

import net.minecraft.client.Minecraft;
import pl.fcquests.client.gui.DialogScreen;
import pl.fcquests.net.DialogPacket;
import pl.fcquests.net.SyncMissionsPacket;
import pl.fcquests.net.TrackedPacket;

/** Wywolywane tylko na kliencie (przez DistExecutor). */
public final class ClientHandlers {
    private ClientHandlers() {
    }

    public static void onSync(SyncMissionsPacket p) {
        ClientJournalState.setSync(p.missions, p.whitelist, p.markerColor, p.markerSymbol);
    }

    public static void onTracked(TrackedPacket p) {
        ClientJournalState.tracked = p.state;
    }

    public static void onDialog(DialogPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DialogScreen screen) {
            if (p.close) {
                mc.setScreen(null);
            } else {
                screen.update(p);
            }
        } else if (!p.close) {
            mc.setScreen(new DialogScreen(p));
        }
    }
}

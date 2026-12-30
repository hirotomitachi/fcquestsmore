package pl.fcquests.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import pl.fcquests.story.StoryService;

import java.util.function.Supplier;

/** Klient -> serwer: wybrana opcja (-1 = zakoncz rozmowe). */
public final class DialogChoicePacket {
    public final int id;
    public final int index;

    public DialogChoicePacket(int id, int index) {
        this.id = id;
        this.index = index;
    }

    public static void encode(DialogChoicePacket p, FriendlyByteBuf b) {
        b.writeVarInt(p.id);
        b.writeInt(p.index);
    }

    public static DialogChoicePacket decode(FriendlyByteBuf b) {
        return new DialogChoicePacket(b.readVarInt(), b.readInt());
    }

    public static void handle(DialogChoicePacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                StoryService.choose(sender, p.id, p.index);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

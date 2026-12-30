package pl.fcquests.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import pl.fcquests.client.ClientHandlers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class DialogPacket {
    public final int id;
    public final String title;
    public final List<String> lines;
    public final List<String> choices;
    public final List<String> choiceSounds; // ResourceLocation jako string, np. "fcquests:dialog_choice"
    public final boolean hasQte;
    public final int qteTicks;
    public final int qteDefaultChoice;
    public final boolean close;

    public DialogPacket(int id, String title, List<String> lines, List<String> choices,
                        List<String> choiceSounds, boolean hasQte, int qteTicks,
                        int qteDefaultChoice, boolean close) {
        this.id = id;
        this.title = title;
        this.lines = lines;
        this.choices = choices;
        this.choiceSounds = choiceSounds;
        this.hasQte = hasQte;
        this.qteTicks = qteTicks;
        this.qteDefaultChoice = qteDefaultChoice;
        this.close = close;
    }

    public static void encode(DialogPacket p, FriendlyByteBuf b) {
        b.writeVarInt(p.id);
        b.writeUtf(p.title);
        write(b, p.lines);
        write(b, p.choices);
        write(b, p.choiceSounds);
        b.writeBoolean(p.hasQte);
        b.writeVarInt(p.qteTicks);
        b.writeVarInt(p.qteDefaultChoice);
        b.writeBoolean(p.close);
    }

    public static DialogPacket decode(FriendlyByteBuf b) {
        return new DialogPacket(
                b.readVarInt(),
                b.readUtf(),
                read(b),
                read(b),
                read(b),
                b.readBoolean(),
                b.readVarInt(),
                b.readVarInt(),
                b.readBoolean()
        );
    }

    private static void write(FriendlyByteBuf b, List<String> list) {
        b.writeVarInt(list.size());
        for (String s : list) {
            b.writeUtf(s);
        }
    }

    private static List<String> read(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(b.readUtf());
        }
        return out;
    }

    public static void handle(DialogPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onDialog(p)));
        ctx.get().setPacketHandled(true);
    }
}

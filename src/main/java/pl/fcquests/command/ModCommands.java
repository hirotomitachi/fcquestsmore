package pl.fcquests.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.fcquests.FCQuests;
import pl.fcquests.story.StoryService;

@Mod.EventBusSubscriber(modid = FCQuests.MODID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("fc")
                .then(Commands.literal("test")
                    .then(Commands.literal("quest")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                            .executes(ctx -> {
                                boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
                                StoryService.setTestQuestEnabled(enabled);
                                ctx.getSource().sendSuccess(
                                    () -> Component.literal("[FCQuests] Test quest " +
                                            (enabled ? "WŁĄCZONY" : "WYŁĄCZONY")),
                                    true
                                );
                                return 1;
                            })
                        )
                    )
                )
        );
    }
}

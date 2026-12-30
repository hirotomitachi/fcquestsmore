package pl.fcquests.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import pl.fcquests.story.NpcBinding;
import pl.fcquests.story.StoryService;

import java.util.LinkedHashMap;
import java.util.Map;

/** /fcq bind | unbind | fakty | reset | ustaw */
public final class StoryCommands {
    private static final SuggestionProvider<CommandSourceStack> QUESTS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(StoryService.quests(), builder);

    private StoryCommands() {
    }

    public static void register(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fcq")
                .then(Commands.literal("bind").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("cel", EntityArgument.entity())
                                .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS)
                                        .then(Commands.argument("wezel", StringArgumentType.word())
                                                .executes(ctx -> bind(ctx, StringArgumentType.getString(ctx, "wezel")))
                                                .then(Commands.argument("grupa", StringArgumentType.word())
                                                        .executes(ctx -> bind(ctx, StringArgumentType.getString(ctx, "grupa"))))))))
                .then(Commands.literal("unbind").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("cel", EntityArgument.entity()).executes(ctx -> {
                            NpcBinding.remove(EntityArgument.getEntity(ctx, "cel"));
                            say(ctx, "Odpieto NPC.");
                            return 1;
                        })))
                .then(Commands.literal("fakty").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS).executes(ctx -> {
                            String quest = StringArgumentType.getString(ctx, "quest");
                            say(ctx, quest + " (zmienione): " + StoryService.facts(ctx.getSource().getPlayerOrException(), quest));
                            return 1;
                        })))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS).executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String quest = StringArgumentType.getString(ctx, "quest");
                            StoryService.close(p);
                            StoryService.saveFacts(p, quest, Map.of());
                            say(ctx, "Wyczyszczono fakty questa " + quest);
                            return 1;
                        })))
                .then(Commands.literal("ustaw").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("quest", StringArgumentType.word()).suggests(QUESTS)
                                .then(Commands.argument("zmienna", StringArgumentType.word())
                                        .then(Commands.argument("wartosc", StringArgumentType.word()).executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String quest = StringArgumentType.getString(ctx, "quest");
                                            String raw = StringArgumentType.getString(ctx, "wartosc");
                                            Object value = raw.equals("true") || raw.equals("false") ? (Object) Boolean.parseBoolean(raw)
                                                    : raw.matches("-?\\d{1,9}") ? (Object) Integer.parseInt(raw) : raw;
                                            Map<String, Object> facts = new LinkedHashMap<>(StoryService.facts(p, quest));
                                            facts.put(StringArgumentType.getString(ctx, "zmienna"), value);
                                            StoryService.close(p);
                                            StoryService.saveFacts(p, quest, facts);
                                            say(ctx, "Zapisano.");
                                            return 1;
                                        }))))));
    }

    private static int bind(CommandContext<CommandSourceStack> ctx, String group) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(ctx, "cel");
        String quest = StringArgumentType.getString(ctx, "quest");
        String knot = StringArgumentType.getString(ctx, "wezel");
        if (target instanceof ServerPlayer || !StoryService.hasKnot(quest, knot)) {
            ctx.getSource().sendFailure(Component.literal("Nie ma wezla '" + knot + "' w " + quest + ".ink (albo cel to gracz)."));
            return 0;
        }
        new NpcBinding(quest, knot, group).apply(target);
        say(ctx, "Przypieto " + target.getName().getString() + " do " + quest + " / " + knot + " (grupa " + group + ")");
        return 1;
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }
}

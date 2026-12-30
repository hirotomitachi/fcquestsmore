package pl.fcquests.story;

import dev.ftb.mods.ftbquests.api.FTBQuestsAPI;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import pl.fcquests.FCQuests;
import pl.fcquests.net.DialogPacket;
import pl.fcquests.net.Net;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Serwer: wczytuje pliki .ink, pamieta fakty graczy i prowadzi rozmowy. */
public final class StoryService {
    private static final String FACTS = "fcquests_story";

    private static final Map<String, QuestStory> stories = new TreeMap<>();
    private static final List<String> problems = new ArrayList<>();
    private static final Map<UUID, Talk> talks = new HashMap<>();
    private static final Map<String, String> modeCache = new HashMap<>();
    private static int nextId = 1;

    private record Talk(int id, QuestStory.Session session, String quest, Entity npc) {
    }

    private StoryService() {
    }

    // ------------------------------------------------------------------ pliki
    public static void reload() {
        stories.clear();
        problems.clear();
        talks.clear();
        modeCache.clear();
        Path dir = FCQuests.configDir().resolve("dialogs");
        try {
            installExample(dir);
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.ink")) {
                for (Path p : ds) {
                    String file = p.getFileName().toString();
                    String quest = file.substring(0, file.length() - 4);
                    try {
                        stories.put(quest, QuestStory.compile(file, Files.readString(p, StandardCharsets.UTF_8)));
                    } catch (Exception e) {
                        problems.add(file + ": " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            problems.add("dialogs: " + e.getMessage());
        }
        problems.forEach(p -> FCQuests.LOGGER.warn("[FCQuests] {}", p));
        FCQuests.LOGGER.info("[FCQuests] Wczytano {} plikow dialogow.", stories.size());
    }

    /** Przy pierwszym uruchomieniu (brak folderu dialogs) kopiuje przykladowy quest. */
    private static void installExample(Path dir) throws IOException {
        if (Files.exists(dir)) {
            return;
        }
        Files.createDirectories(dir);
        copy("zaginiony_kupiec.ink", dir.resolve("zaginiony_kupiec.ink"));
        Path missions = FCQuests.configDir().resolve("missions");
        Files.createDirectories(missions);
        copy("zaginiony_kupiec.json", missions.resolve("zaginiony_kupiec.json"));
    }

    private static void copy(String name, Path target) throws IOException {
        if (Files.exists(target)) {
            return;
        }
        try (InputStream in = FCQuests.class.getResourceAsStream("/assets/fcquests/examples/" + name)) {
            if (in != null) {
                Files.copy(in, target);
            }
        }
    }

    public static List<String> problems() {
        return problems;
    }

    public static Iterable<String> quests() {
        return stories.keySet();
    }

    public static boolean hasKnot(String quest, String knot) {
        QuestStory story = stories.get(quest);
        if (story == null) {
            return false;
        }
        try {
            return story.open(Map.of(), NO_WORLD).hasKnot(knot);
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ fakty gracza
    private static CompoundTag allFacts(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(FACTS);
    }

    public static Map<String, Object> facts(ServerPlayer player, String quest) {
        CompoundTag t = allFacts(player).getCompound(quest);
        Map<String, Object> out = new LinkedHashMap<>();
        for (String key : t.getAllKeys()) {
            Tag v = t.get(key);
            if (v instanceof ByteTag b) {
                out.put(key, b.getAsByte() != 0);
            } else if (v instanceof IntTag i) {
                out.put(key, i.getAsInt());
            } else if (v instanceof FloatTag f) {
                out.put(key, f.getAsFloat());
            } else if (v instanceof StringTag s) {
                out.put(key, s.getAsString());
            }
        }
        return out;
    }

    /** Zapisany fakt, a gdy go nie ma - wartosc domyslna z pliku .ink. */
    public static Object fact(ServerPlayer player, String quest, String variable) {
        Object v = facts(player, quest).get(variable);
        if (v != null) {
            return v;
        }
        QuestStory story = stories.get(quest);
        return story == null ? null : story.defaults().get(variable);
    }

    public static void saveFacts(ServerPlayer player, String quest, Map<String, Object> facts) {
        CompoundTag t = new CompoundTag();
        facts.forEach((key, v) -> {
            if (v instanceof Boolean b) {
                t.putBoolean(key, b);
            } else if (v instanceof Integer i) {
                t.putInt(key, i);
            } else if (v instanceof Float f) {
                t.putFloat(key, f);
            } else {
                t.putString(key, String.valueOf(v));
            }
        });
        CompoundTag all = allFacts(player);
        all.put(quest, t);
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(FACTS, all);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        modeCache.keySet().removeIf(k -> k.startsWith(player.getUUID().toString()));
    }

    // ------------------------------------------------------------------ rozmowa
    public static void talk(ServerPlayer player, Entity npc) {
        NpcBinding bind = NpcBinding.of(npc);
        if (bind == null) {
            return;
        }
        Talk current = talks.get(player.getUUID());
        if (current != null && current.npc == npc) {
            return;
        }
        QuestStory story = stories.get(bind.quest());
        if (story == null) {
            player.sendSystemMessage(Component.literal("[FCQuests] Brak lub blad pliku " + bind.quest() + ".ink (/fcq validate)"));
            return;
        }
        try {
            QuestStory.Session session = story.open(facts(player, bind.quest()), world(player, bind.quest(), npc));
            Talk talk = new Talk(nextId++, session, bind.quest(), npc);
            talks.put(player.getUUID(), talk);
            show(player, talk, session.start(bind.knot()));
        } catch (Exception e) {
            fail(player, bind.quest(), e);
        }
    }

    public static void choose(ServerPlayer player, int id, int index) {
        Talk talk = talks.get(player.getUUID());
        if (talk == null || talk.id != id) {
            return;
        }
        if (index < 0 || tooFar(player, talk.npc)) {
            close(player);
            return;
        }
        try {
            if (index < talk.session.choices().size()) {
                show(player, talk, talk.session.choose(index));
            }
        } catch (Exception e) {
            fail(player, talk.quest, e);
        }
    }

    private static void show(ServerPlayer player, Talk talk, List<String> lines) {
        saveFacts(player, talk.quest, talk.session.facts());
        List<String> choices = talk.session.choices();
        if (lines.isEmpty() && choices.isEmpty()) {
            close(player);
            return;
        }
        Net.sendTo(player, new DialogPacket(talk.id, talk.npc.getDisplayName().getString(), lines, choices, false));
    }

    public static boolean isTalking(ServerPlayer player) {
        Talk talk = talks.get(player.getUUID());
        if (talk != null && tooFar(player, talk.npc)) {
            close(player);
            return false;
        }
        return talk != null;
    }

    private static boolean tooFar(ServerPlayer player, Entity npc) {
        return !npc.isAlive() || npc.level() != player.level() || player.distanceToSqr(npc) > 64;
    }

    public static void close(ServerPlayer player) {
        if (talks.remove(player.getUUID()) != null) {
            Net.sendTo(player, new DialogPacket(0, "", List.of(), List.of(), true));
        }
    }

    /** Wywolywane co sekunde, gdyby tryb() zalezal np. od przedmiotow w ekwipunku. */
    public static void refreshModes(UUID player) {
        modeCache.keySet().removeIf(k -> k.startsWith(player.toString()));
    }

    public static void forget(UUID player) {
        talks.remove(player);
        modeCache.keySet().removeIf(k -> k.startsWith(player.toString()));
    }

    private static void fail(ServerPlayer player, String quest, Exception e) {
        FCQuests.LOGGER.error("[FCQuests] Blad w {}.ink", quest, e);
        player.sendSystemMessage(Component.literal("[FCQuests] Blad w " + quest + ".ink: " + e.getMessage()));
        close(player);
    }

    // ------------------------------------------------------------------ reguly NPC
    public static String mode(ServerPlayer player, Entity npc, NpcBinding bind) {
        String key = player.getUUID() + "/" + bind.quest() + "/" + bind.group();
        String cached = modeCache.get(key);
        if (cached != null) {
            return cached;
        }
        String mode = "chronieni";
        QuestStory story = stories.get(bind.quest());
        if (story != null) {
            try {
                mode = story.open(facts(player, bind.quest()), world(player, bind.quest(), npc)).tryb(bind.group());
            } catch (Exception e) {
                FCQuests.LOGGER.error("[FCQuests] Blad funkcji tryb() w {}.ink", bind.quest(), e);
            }
        }
        modeCache.put(key, mode);
        return mode;
    }

    public static void event(ServerPlayer player, Entity npc, NpcBinding bind, String function) {
        QuestStory story = stories.get(bind.quest());
        if (story == null) {
            return;
        }
        // Otwarta rozmowa trzyma stare fakty - zamykamy, zeby nie nadpisala nowych.
        close(player);
        try {
            QuestStory.Session session = story.open(facts(player, bind.quest()), world(player, bind.quest(), npc));
            session.event(function, bind.group());
            saveFacts(player, bind.quest(), session.facts());
        } catch (Exception e) {
            fail(player, bind.quest(), e);
        }
    }

    // ------------------------------------------------------------------ swiat
    private static World world(ServerPlayer player, String quest, Entity npc) {
        return new World() {
            @Override
            public boolean maItem(String id, int count) {
                Item item = item(id);
                int found = 0;
                for (ItemStack s : player.getInventory().items) {
                    if (s.is(item)) {
                        found += s.getCount();
                    }
                }
                for (ItemStack s : player.getInventory().offhand) {
                    if (s.is(item)) {
                        found += s.getCount();
                    }
                }
                return item != Items.AIR && found >= count;
            }

            @Override
            public boolean zabierzItem(String id, int count) {
                if (!maItem(id, count)) {
                    return false;
                }
                Item item = item(id);
                int left = count;
                List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
                stacks.addAll(player.getInventory().offhand);
                for (ItemStack s : stacks) {
                    if (left > 0 && s.is(item)) {
                        int take = Math.min(left, s.getCount());
                        s.shrink(take);
                        left -= take;
                    }
                }
                return true;
            }

            @Override
            public void dajItem(String id, int count) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(item(id), count));
            }

            @Override
            public void upuscItem(String id, int count, String name) {
                ItemStack stack = new ItemStack(item(id), count);
                if (!name.isEmpty()) {
                    stack.setHoverName(Component.literal(name));
                }
                ItemEntity drop = new ItemEntity(npc.level(), npc.getX(), npc.getY() + 0.5, npc.getZ(), stack);
                drop.setDefaultPickUpDelay();
                drop.setUnlimitedLifetime();
                npc.level().addFreshEntity(drop);
            }

            @Override
            public boolean ftbZrobione(String questHex) {
                try {
                    BaseQuestFile file = FTBQuestsAPI.api().getQuestFile(false);
                    Quest q = file.getQuest(Long.parseUnsignedLong(questHex, 16));
                    TeamData data = TeamData.get(player);
                    return q != null && data.isCompleted(q);
                } catch (Exception e) {
                    return false;
                }
            }

            @Override
            public void ftbZalicz(String questHex) {
                if (questHex.matches("[0-9A-Fa-f]{1,16}")) {
                    run("ftbquests change_progress " + player.getGameProfile().getName() + " complete " + questHex);
                }
            }

            @Override
            public Object fakt(String otherQuest, String variable) {
                Object v = fact(player, otherQuest, variable);
                return v == null ? false : v;
            }

            @Override
            public int zywi(String group) {
                return npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(64), e -> {
                    NpcBinding b = NpcBinding.of(e);
                    return e.isAlive() && b != null && b.quest().equals(quest) && b.group().equals(group);
                }).size();
            }

            @Override
            public void komenda(String command) {
                run(command.replace("{gracz}", player.getGameProfile().getName()));
            }

            private void run(String command) {
                MinecraftServer server = player.getServer();
                if (server != null) {
                    server.getCommands().performPrefixedCommand(
                            server.createCommandSourceStack().withSuppressedOutput(), command);
                }
            }

            private Item item(String id) {
                ResourceLocation rl = ResourceLocation.tryParse(id);
                Item item = rl == null ? null : ForgeRegistries.ITEMS.getValue(rl);
                if (item == null || item == Items.AIR) {
                    FCQuests.LOGGER.warn("[FCQuests] {}.ink: nieznany przedmiot '{}'", quest, id);
                    return Items.AIR;
                }
                return item;
            }
        };
    }

    private static final World NO_WORLD = new World() {
        public boolean maItem(String id, int count) {
            return false;
        }

        public boolean zabierzItem(String id, int count) {
            return false;
        }

        public void dajItem(String id, int count) {
        }

        public void upuscItem(String id, int count, String name) {
        }

        public boolean ftbZrobione(String questHex) {
            return false;
        }

        public void ftbZalicz(String questHex) {
        }

        public Object fakt(String quest, String variable) {
            return false;
        }

        public int zywi(String group) {
            return 0;
        }

        public void komenda(String command) {
        }
    };
}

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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import pl.fcquests.FCQuests;
import pl.fcquests.attribute.ModAttributes;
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

public final class StoryService {
    private static final String FACTS = "fcquests_story";
    private static final String TEST_FLAG = ".test_quest_enabled";

    private static final Map<String, QuestStory> storiesPl = new TreeMap<>();
    private static final Map<String, QuestStory> storiesEn = new TreeMap<>();

    private static final List<String> problems = new ArrayList<>();
    private static final Map<UUID, Talk> talks = new HashMap<>();
    private static final Map<String, String> modeCache = new HashMap<>();
    private static int nextId = 1;
    private static String defaultLanguage = "pl";
    private static boolean testQuestEnabled = false;

    private record Talk(int id, QuestStory.Session session, String quest, Entity npc) {}

    private StoryService() {}

    // ------------------------------------------------------------------ test flag

    private static Path testFlagPath() {
        return FCQuests.configDir().resolve(TEST_FLAG);
    }

    public static boolean isTestQuestEnabled() {
        return Files.exists(testFlagPath());
    }

    public static void setTestQuestEnabled(boolean enabled) {
        try {
            Path flag = testFlagPath();
            if (enabled) {
                Files.createDirectories(flag.getParent());
                Files.writeString(flag, "true");
            } else {
                Files.deleteIfExists(flag);
            }
        } catch (IOException e) {
            FCQuests.LOGGER.warn("[FCQuests] Nie udało się zapisać flagi test questa", e);
        }
        reload();
    }

    // ------------------------------------------------------------------ pliki

    public static void reload() {
        storiesPl.clear();
        storiesEn.clear();
        problems.clear();
        talks.clear();
        modeCache.clear();
        testQuestEnabled = isTestQuestEnabled();

        Path dir = FCQuests.configDir().resolve("dialogs");
        try {
            installExample(dir);
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.ink")) {
                for (Path p : ds) {
                    String fileName = p.getFileName().toString();
                    // Pomiń pliki test_quest_* jeśli test wyłączony
                    if (fileName.startsWith("test_quest_") && !testQuestEnabled) {
                        continue;
                    }
                    String quest;
                    if (fileName.endsWith("_pl.ink")) {
                        quest = fileName.substring(0, fileName.length() - 7);
                        loadStory(p, quest, storiesPl);
                    } else if (fileName.endsWith("_en.ink")) {
                        quest = fileName.substring(0, fileName.length() - 7);
                        loadStory(p, quest, storiesEn);
                    } else {
                        quest = fileName.substring(0, fileName.length() - 4);
                        loadStory(p, quest, storiesPl);
                    }
                }
            }
        } catch (IOException e) {
            problems.add("dialogs: " + e.getMessage());
        }

        problems.forEach(p -> FCQuests.LOGGER.warn("[FCQuests] {}", p));
        FCQuests.LOGGER.info("[FCQuests] Wczytano {} plików dialogów (PL) i {} (EN). Test quest: {}",
                storiesPl.size(), storiesEn.size(), testQuestEnabled ? "ON" : "OFF");
    }

    private static void loadStory(Path path, String quest, Map<String, QuestStory> target) {
        try {
            target.put(quest, QuestStory.compile(path.getFileName().toString(),
                    Files.readString(path, StandardCharsets.UTF_8)));
        } catch (Exception e) {
            problems.add(path.getFileName() + ": " + e.getMessage());
        }
    }

    private static void installExample(Path dir) throws IOException {
        Files.createDirectories(dir);
        copy("zaginiony_kupiec_pl.ink", dir.resolve("zaginiony_kupiec_pl.ink"));
        copy("zaginiony_kupiec_en.ink", dir.resolve("zaginiony_kupiec_en.ink"));
        Path missions = FCQuests.configDir().resolve("missions");
        Files.createDirectories(missions);
        copy("zaginiony_kupiec.json", missions.resolve("zaginiony_kupiec.json"));

        // Pliki testowe tylko jeśli test włączony
        if (testQuestEnabled) {
            copy("test_quest_pl.ink", dir.resolve("test_quest_pl.ink"));
            copy("test_quest_en.ink", dir.resolve("test_quest_en.ink"));
        }
    }

    private static void copy(String name, Path target) throws IOException {
        if (Files.exists(target)) return;
        try (InputStream in = FCQuests.class.getResourceAsStream("/assets/fcquests/examples/" + name)) {
            if (in != null) Files.copy(in, target);
        }
    }

    public static List<String> problems() {
        return problems;
    }

    public static Iterable<String> quests() {
        return storiesPl.keySet();
    }

    public static boolean hasKnot(String quest, String knot) {
        QuestStory story = getStory(quest, defaultLanguage);
        if (story == null) return false;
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
            if (v instanceof ByteTag b) out.put(key, b.getAsByte() != 0);
            else if (v instanceof IntTag i) out.put(key, i.getAsInt());
            else if (v instanceof FloatTag f) out.put(key, f.getAsFloat());
            else if (v instanceof StringTag s) out.put(key, s.getAsString());
        }
        return out;
    }

    public static Object fact(ServerPlayer player, String quest, String variable) {
        Object v = facts(player, quest).get(variable);
        if (v != null) return v;
        QuestStory story = getStory(quest, defaultLanguage);
        return story == null ? null : story.defaults().get(variable);
    }

    public static void saveFacts(ServerPlayer player, String quest, Map<String, Object> facts) {
        CompoundTag t = new CompoundTag();
        facts.forEach((key, v) -> {
            if (v instanceof Boolean b) t.putBoolean(key, b);
            else if (v instanceof Integer i) t.putInt(key, i);
            else if (v instanceof Float f) t.putFloat(key, f);
            else t.putString(key, String.valueOf(v));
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
        if (bind == null) return;
        Talk current = talks.get(player.getUUID());
        if (current != null && current.npc == npc) return;
        String lang = getPlayerLanguage(player);
        QuestStory story = getStory(bind.quest(), lang);
        if (story == null) {
            player.sendSystemMessage(Component.literal("[FCQuests] Brak lub błąd pliku " + bind.quest() + ".ink (/fc validate)"));
            return;
        }
        try {
            QuestStory.Session session = story.open(facts(player, bind.quest()),
                    world(player, bind.quest(), npc));
            Talk talk = new Talk(nextId++, session, bind.quest(), npc);
            talks.put(player.getUUID(), talk);
            List<String> lines = session.start(bind.knot());
            show(player, talk, lines, session.choices());
        } catch (Exception e) {
            fail(player, bind.quest(), e);
        }
    }

    public static void choose(ServerPlayer player, int id, int index) {
        Talk talk = talks.get(player.getUUID());
        if (talk == null || talk.id != id) return;
        if (tooFar(player, talk.npc)) {
            close(player);
            return;
        }
        try {
            QuestStory.Session session = talk.session;
            if (index < 0) {
                talks.remove(player.getUUID());
                Net.sendTo(player, new DialogPacket(0, "", List.of(), List.of(),
                        List.of(), false, 0, -1, true));
                return;
            }
            List<String> choices = session.choices();
            if (index >= choices.size()) return;
            List<String> lines = session.choose(index);
            saveFacts(player, talk.quest, session.facts());
            List<String> newChoices = session.choices();
            if (lines.isEmpty() && newChoices.isEmpty()) {
                talks.remove(player.getUUID());
                Net.sendTo(player, new DialogPacket(0, "", List.of(), List.of(),
                        List.of(), false, 0, -1, true));
            } else {
                show(player, talk, lines, newChoices);
            }
        } catch (Exception e) {
            fail(player, talk.quest, e);
        }
    }

    private static void show(ServerPlayer player, Talk talk, List<String> lines, List<String> choices) {
        List<String> choiceSounds = new ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            choiceSounds.add("");
        }
        boolean hasQte = false;
        int qteTicks = 0;
        int qteDefaultChoice = -1;

        if (lines.isEmpty() && choices.isEmpty()) {
            close(player);
            return;
        }

        Net.sendTo(player, new DialogPacket(talk.id,
                talk.npc.getDisplayName().getString(),
                lines, choices, choiceSounds,
                hasQte, qteTicks, qteDefaultChoice, false));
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
            Net.sendTo(player, new DialogPacket(0, "", List.of(), List.of(),
                    List.of(), false, 0, -1, true));
        }
    }

    public static void refreshModes(UUID player) {
        modeCache.keySet().removeIf(k -> k.startsWith(player.toString()));
    }

    public static void forget(UUID player) {
        talks.remove(player);
        modeCache.keySet().removeIf(k -> k.startsWith(player.toString()));
    }

    private static void fail(ServerPlayer player, String quest, Exception e) {
        FCQuests.LOGGER.error("[FCQuests] Błąd w {}.ink", quest, e);
        player.sendSystemMessage(Component.literal("[FCQuests] Błąd w " + quest + ".ink: " + e.getMessage()));
        close(player);
    }

    // ------------------------------------------------------------------ reguły NPC

    public static String mode(ServerPlayer player, Entity npc, NpcBinding bind) {
        String key = player.getUUID() + "/" + bind.quest() + "/" + bind.group();
        String cached = modeCache.get(key);
        if (cached != null) return cached;
        String mode = "chronieni";
        QuestStory story = getStory(bind.quest(), getPlayerLanguage(player));
        if (story != null) {
            try {
                mode = story.open(facts(player, bind.quest()),
                        world(player, bind.quest(), npc)).tryb(bind.group());
            } catch (Exception e) {
                FCQuests.LOGGER.error("[FCQuests] Błąd funkcji tryb() w {}.ink", bind.quest(), e);
            }
        }
        modeCache.put(key, mode);
        return mode;
    }

    public static void event(ServerPlayer player, Entity npc, NpcBinding bind, String function) {
        QuestStory story = getStory(bind.quest(), getPlayerLanguage(player));
        if (story == null) return;
        close(player);
        try {
            QuestStory.Session session = story.open(facts(player, bind.quest()),
                    world(player, bind.quest(), npc));
            session.event(function, bind.group());
            saveFacts(player, bind.quest(), session.facts());
        } catch (Exception e) {
            fail(player, bind.quest(), e);
        }
    }

    // ------------------------------------------------------------------ świat

    private static World world(ServerPlayer player, String quest, Entity npc) {
        return new World() {
            @Override public boolean maItem(String id, int count) {
                Item item = item(id);
                int found = 0;
                for (ItemStack s : player.getInventory().items) if (s.is(item)) found += s.getCount();
                for (ItemStack s : player.getInventory().offhand) if (s.is(item)) found += s.getCount();
                return item != Items.AIR && found >= count;
            }

            @Override public boolean zabierzItem(String id, int count) {
                if (!maItem(id, count)) return false;
                Item item = item(id);
                int left = count;
                List<ItemStack> stacks = new ArrayList<>(player.getInventory().items);
                stacks.addAll(player.getInventory().offhand);
                for (ItemStack s : stacks) {
                    if (s.is(item)) {
                        int take = Math.min(left, s.getCount());
                        s.shrink(take);
                        left -= take;
                        if (left <= 0) break;
                    }
                }
                return true;
            }

            @Override public void dajItem(String id, int count) {
                Item item = item(id);
                if (item != Items.AIR) ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(item, count));
            }

            @Override public void upuscItem(String id, int count, String name) {
                Item item = item(id);
                if (item == Items.AIR) return;
                ItemStack stack = new ItemStack(item, count);
                if (!name.isEmpty()) stack.setHoverName(Component.literal(name));
                ItemEntity drop = new ItemEntity(npc.level(), npc.getX(), npc.getY() + 0.5, npc.getZ(), stack);
                drop.setDefaultPickUpDelay();
                drop.setUnlimitedLifetime();
                npc.level().addFreshEntity(drop);
            }

            @Override public boolean ftbZrobione(String questHex) {
                try {
                    BaseQuestFile file = FTBQuestsAPI.api().getQuestFile(false);
                    Quest q = file.getQuest(Long.parseUnsignedLong(questHex, 16));
                    TeamData data = TeamData.get(player);
                    return q != null && data.isCompleted(q);
                } catch (Exception e) { return false; }
            }

            @Override public void ftbZalicz(String questHex) {
                if (questHex.matches("[0-9A-Fa-f]{1,16}")) {
                    run("ftbquests change_progress " + player.getGameProfile().getName() + " complete " + questHex);
                }
            }

            @Override public Object fakt(String otherQuest, String variable) {
                Object v = fact(player, otherQuest, variable);
                return v == null ? false : v;
            }

            @Override public int zywi(String group) {
                return npc.level().getEntitiesOfClass(LivingEntity.class,
                        npc.getBoundingBox().inflate(64), e -> {
                            NpcBinding b = NpcBinding.of(e);
                            return e.isAlive() && b != null && b.quest().equals(quest) && b.group().equals(group);
                        }).size();
            }

            @Override public void komenda(String command) {
                String cmd = command.replace("{gracz}", player.getGameProfile().getName());
                MinecraftServer server = player.getServer();
                if (server == null) return;
                var source = player.createCommandSourceStack().withPermission(4);
                server.getCommands().performPrefixedCommand(source, cmd);
            }

            @Override public boolean maAtrybut(String attributeName, float minValue) {
                Attribute attr = switch (attributeName.toLowerCase()) {
                    case "insight" -> ModAttributes.INSIGHT.get();
                    case "body" -> ModAttributes.BODY.get();
                    case "reflex" -> ModAttributes.REFLEX.get();
                    case "chaos_knowledge" -> ModAttributes.CHAOS_KNOWLEDGE.get();
                    case "cool" -> ModAttributes.COOL.get();
                    default -> null;
                };
                if (attr == null || player.getAttribute(attr) == null) return false;
                return player.getAttributeValue(attr) >= minValue;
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
        public boolean maItem(String id, int count) { return false; }
        public boolean zabierzItem(String id, int count) { return false; }
        public void dajItem(String id, int count) {}
        public void upuscItem(String id, int count, String name) {}
        public boolean ftbZrobione(String questHex) { return false; }
        public void ftbZalicz(String questHex) {}
        public Object fakt(String quest, String variable) { return false; }
        public int zywi(String group) { return 0; }
        public void komenda(String command) {}
        public boolean maAtrybut(String attributeName, float minValue) { return false; }
    };

    // ------------------------------------------------------------------ pomocnicze

    private static QuestStory getStory(String quest, String language) {
        if ("en".equalsIgnoreCase(language)) {
            QuestStory s = storiesEn.get(quest);
            if (s != null) return s;
        }
        return storiesPl.get(quest);
    }

    private static String getPlayerLanguage(ServerPlayer player) {
        return defaultLanguage;
    }

    public static void setDefaultLanguage(String lang) {
        defaultLanguage = lang;
    }
}

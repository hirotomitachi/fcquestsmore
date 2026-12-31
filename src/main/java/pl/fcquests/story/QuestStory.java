package pl.fcquests.story;

import pl.fcquests.ink.compiler.Compiler;
import pl.fcquests.ink.runtime.Choice;
import pl.fcquests.ink.runtime.Story;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Jeden quest = jeden plik .ink. Ta klasa nie zalezy od Minecrafta.
 * Pamiecia questa sa zmienne globalne (VAR) pliku; zapisujemy tylko te,
 * ktore roznia sie od domyslnych.
 */
public final class QuestStory {
    private static final String IN_GAME = "w_grze";

    private final String json;
    private final Map<String, Object> defaults;

    private QuestStory(String json, Map<String, Object> defaults) {
        this.json = json;
        this.defaults = defaults;
    }

    /** Kompiluje zrodlo .ink. Bledy skladni trafiaja do wyjatku (z numerami linii). */
    public static QuestStory compile(String fileName, String source) throws Exception {
        List<String> errors = new ArrayList<>();
        Compiler.Options options = new Compiler.Options();
        options.sourceFilename = fileName;
        options.countAllVisits = true;
        options.errorHandler = (message, type) -> {
            if (type == pl.fcquests.ink.runtime.Error.ErrorType.Error) {
                errors.add(message);
            }
        };

        Story story = null;
        try {
            // Usuwamy BOM, ktory dodaje np. Notatnik Windows.
            String text = source.startsWith("\uFEFF") ? source.substring(1) : source;
            story = new Compiler(text, options).compile();
        } catch (Exception e) {
            errors.add(String.valueOf(e.getMessage()));
        }

        if (story == null || !errors.isEmpty()) {
            throw new IllegalArgumentException(errors.isEmpty()
                    ? "nie udalo sie skompilowac"
                    : String.join("; ", errors));
        }

        String json = story.toJson();
        Story fresh = new Story(json);
        Map<String, Object> defaults = new LinkedHashMap<>();
        // VariablesState implementuje Iterable<String> - nie ma metody keySet().
        for (String name : fresh.getVariablesState()) {
            defaults.put(name, fresh.getVariablesState().get(name));
        }
        return new QuestStory(json, defaults);
    }

    public Map<String, Object> defaults() {
        return defaults;
    }

    /** Nowa rozmowa: swieza historia z wczytanymi faktami gracza. */
    public Session open(Map<String, Object> facts, World world) throws Exception {
        Story story = new Story(json);
        for (Map.Entry<String, Object> e : facts.entrySet()) {
            if (defaults.containsKey(e.getKey())) {
                story.getVariablesState().set(e.getKey(), e.getValue());
            }
        }
        if (defaults.containsKey(IN_GAME)) {
            story.getVariablesState().set(IN_GAME, true);
        }
        bind(story, world);
        return new Session(story);
    }

    private static int num(Object o) {
        return o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o));
    }

    private static void bind(Story s, World w) throws Exception {
        // Funkcje tylko odczytujace sa "lookahead safe", zmieniajace swiat - nie.
        s.bindExternalFunction("ma_item", a -> w.maItem(String.valueOf(a[0]), num(a[1])), true);
        s.bindExternalFunction("ftb_zrobione", a -> w.ftbZrobione(String.valueOf(a[0])), true);
        s.bindExternalFunction("fakt", a -> w.fakt(String.valueOf(a[0]), String.valueOf(a[1])), true);
        s.bindExternalFunction("zywi", a -> w.zywi(String.valueOf(a[0])), true);
        s.bindExternalFunction("ma_atrybut", a -> w.maAtrybut(String.valueOf(a[0]), ((Number) a[1]).floatValue()), true);
        s.bindExternalFunction("maAtrybut", a -> w.maAtrybut(String.valueOf(a[0]), ((Number) a[1]).floatValue()), true);
        s.bindExternalFunction("zabierz_item", a -> w.zabierzItem(String.valueOf(a[0]), num(a[1])), false);
        s.bindExternalFunction("daj_item", a -> {
            w.dajItem(String.valueOf(a[0]), num(a[1]));
            return null;
        }, false);
        s.bindExternalFunction("upusc_item", a -> {
            w.upuscItem(String.valueOf(a[0]), num(a[1]), String.valueOf(a[2]));
            return null;
        }, false);
        s.bindExternalFunction("ftb_zalicz", a -> {
            w.ftbZalicz(String.valueOf(a[0]));
            return null;
        }, false);
        s.bindExternalFunction("komenda", a -> {
            w.komenda(String.valueOf(a[0]));
            return null;
        }, false);
        // Plik moze nie deklarowac wszystkich funkcji - to nie jest blad.
        s.setAllowExternalFunctionFallbacks(true);
    }

    /** Trwajaca rozmowa. */
    public final class Session {
        private final Story story;

        private Session(Story story) {
            this.story = story;
        }

        public boolean hasKnot(String knot) {
            return story.hasFunction(knot);
        }

        /** Przechodzi do wezla i zwraca linie tekstu. */
        public List<String> start(String knot) throws Exception {
            story.choosePathString(knot);
            return advance();
        }

        public List<String> choose(int index) throws Exception {
            story.chooseChoiceIndex(index);
            return advance();
        }

        private List<String> advance() throws Exception {
            List<String> lines = new ArrayList<>();
            int guard = 0;
            while (story.canContinue()) {
                String line = story.Continue().trim();
                if (!line.isEmpty()) {
                    lines.add(line);
                }
                if (++guard > 200) {
                    throw new IllegalStateException("petla w dialogu (ponad 200 linii bez wyboru)");
                }
            }
            return lines;
        }

        public List<String> choices() {
            List<String> out = new ArrayList<>();
            for (Choice c : story.getCurrentChoices()) {
                out.add(c.getText().trim());
            }
            return out;
        }

        /** Tryb NPC z grupy: "chronieni", "neutralni" albo "wrodzy". Brak funkcji tryb() = chronieni. */
        public String tryb(String group) throws Exception {
            if (!story.hasFunction("tryb")) {
                return "chronieni";
            }
            Object r = story.evaluateFunction("tryb", new Object[]{group});
            return r == null ? "chronieni" : String.valueOf(r);
        }

        /** Wywoluje opcjonalna funkcje ink (po_ataku / po_zabiciu). */
        public void event(String function, String group) throws Exception {
            if (story.hasFunction(function)) {
                story.evaluateFunction(function, new Object[]{group});
            }
        }

        /** Fakty do zapisania. */
        public Map<String, Object> facts() {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<String, Object> d : defaults.entrySet()) {
                Object v = story.getVariablesState().get(d.getKey());
                if (!d.getKey().equals(IN_GAME)
                        && !Objects.equals(v, d.getValue())
                        && (v instanceof Boolean || v instanceof Integer
                        || v instanceof Float || v instanceof String)) {
                    out.put(d.getKey(), v);
                }
            }
            return out;
        }
    }
}

package pl.fcquests.story;

/** To, o co plik .ink moze zapytac gre i co moze w niej zrobic (funkcje EXTERNAL). */
public interface World {
    boolean maItem(String id, int count);

    boolean zabierzItem(String id, int count);

    void dajItem(String id, int count);

    void upuscItem(String id, int count, String name);

    boolean ftbZrobione(String questHex);

    void ftbZalicz(String questHex);

    /** Zmienna innego questa (dla zaleznosci miedzy questami). */
    Object fakt(String quest, String variable);

    /** Ile zywych NPC z danej grupy jest w poblizu. */
    int zywi(String group);

    void komenda(String command);
    boolean maAtrybut(String attributeName, float minValue);
}

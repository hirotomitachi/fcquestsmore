package pl.fcquests.data;

/** Wspolna logika dziennika na widoku misji przygotowanym przez serwer. */
public final class MissionLogic {
    private MissionLogic() {
    }

    /** Indeks pierwszego nieukonczonego podquesta, albo -1 gdy misja ukonczona. */
    public static int currentIndex(MissionDef m) {
        if (m.complete) {
            return -1;
        }
        for (int i = 0; i < m.subs.size(); i++) {
            if (!m.subs.get(i).done) {
                return i;
            }
        }
        return -1;
    }
}

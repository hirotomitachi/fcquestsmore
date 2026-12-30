# Od zera do działającego questa

## 1. Repo i kompilacja (tylko przeglądarka + GitHub Desktop)

1. Zainstaluj [GitHub Desktop](https://desktop.github.com/) i zaloguj się.
2. Rozpakuj zip. W środku jest folder `fcquests`.
3. W GitHub Desktop: **File → Add local repository** → wskaż folder `fcquests` → **create a repository** → **Create repository**.
4. **Publish repository** i zostaw zaznaczone **Keep this code private** (w `libs/` są JAR-y modów, których nie wolno rozpowszechniać).
5. Na github.com otwórz repo → zakładka **Actions** → **Build mod**. Poczekaj na zielony ptaszek.
6. Wejdź w ten przebieg → na dole **Artifacts** → `fcquests-jar`. W środku jest `fcquests-2.0.0.jar`.

Nie używaj „upload files” na stronie GitHuba: łatwo wtedy zgubić folder `.github`, a bez niego nic się nie zbuduje.

**Czerwony krzyżyk?** Kliknij przebieg → krok z błędem → skopiuj log i wklej go na czacie.

## 2. Instalacja

Usuń stary `fcquests-1.1.0.jar` z `mods` i wrzuć nowy (na serwerze: u serwera i u graczy). Najpierw testuj na **kopii świata**.
Easy NPC nie jest potrzebny do kompilacji, tylko w grze.

Przy pierwszym wejściu do świata pojawią się:
- `config/fcquests/dialogs/zaginiony_kupiec.ink` – cała fabuła,
- `config/fcquests/missions/zaginiony_kupiec.json` – wpis w dzienniku (klawisz J).

## 3. Ustawienie questa w świecie (tryb kreatywny, z cheatami)

1. Postaw trzy rodzaje NPC: **siostrę**, **kupca** (Easy NPC w pozie leżącej, na dnie jeziora) i **2–3 bandytów** (Twoje moby albo Easy NPC).
2. Przypnij każdego. Patrz na niego i wpisz komendę; w miejscu `<cel>` naciśnij Tab, wstawi się jego UUID.

```
/fcq bind <cel> zaginiony_kupiec siostra
/fcq bind <cel> zaginiony_kupiec kupiec
/fcq bind <cel> zaginiony_kupiec bandyci
```
(ostatnią dla każdego bandyty)

3. **Lista towarów** (w jaskini, w ramce na przedmiot): `/give @s fcquests:lista_kupca`
4. **Skrzynia bandytów**: włóż do niej `/give @s fcquests:towary_kupca`, potem zamknij ją na klucz:
   `/data merge block X Y Z {Lock:"Klucz bandytów"}` (X Y Z to współrzędne skrzyni).
5. Klucz wypada sam po śmierci ostatniego bandyty.

Bandyci z Easy NPC muszą mieć w edytorze cel **ataku wręcz** (melee), ale **nie** „atakuj graczy” – o tym decyduje quest.

**Edytor NPC:** w kreatywnym **Shift + prawy klik** omija dialog questa.

## 4. Testowanie

| Komenda | Działanie |
|---|---|
| `/fcq reset zaginiony_kupiec` | zacznij questa od nowa (zabitych NPC i przedmiotów nie przywraca) |
| `/fcq fakty zaginiony_kupiec` | co gra o Tobie zapamiętała |
| `/fcq ustaw zaginiony_kupiec cialo_zbadane true` | przeskocz do wybranego etapu |
| `/fcq reload` | wczytaj zmienione pliki bez restartu |
| `/fcq validate` | pokaż błędy w plikach (z numerem linii) |

Walkę i nietykalność testuj w **survivalu** – w kreatywnym są pomijane.

Sprawdź po kolei: (1) bandyci przed znalezieniem ciała nie dają się zranić, (2) po „Nie wierzę wam” atakują,
(3) po łapówce nie da się ich bić, (4) klucz wypada po ostatnim, (5) kupiec nie tonie.

## 5. Ink i Inky

**Ink** to prosty język do pisania rozgałęzionych dialogów, a **Inky** to jego darmowy edytor:
[pobierz z GitHuba](https://github.com/inkle/inky/releases). Otwórz w nim `zaginiony_kupiec.ink`: po lewej tekst,
po prawej od razu grasz i klikasz wybory. Zapisujesz plik, w grze `/fcq reload`. Nic nie trzeba eksportować.

| Zapis | Znaczenie |
|---|---|
| `=== bandyci ===` | węzeł (tu zaczyna się rozmowa) |
| `+ [Tekst]` | opcja do wyboru |
| `+ {warunek} [Tekst]` | opcja ukryta, dopóki warunek nie jest spełniony |
| `++ [Tekst]` | opcja zagnieżdżona |
| `~ cialo_zbadane = true` | zapamiętaj fakt |
| `VAR nazwa = false` | deklaracja faktu (na górze pliku) |
| `-> koniec` | zamknij rozmowę |

Używaj `+`, a nie `*`, gdy opcja ma wracać: pamięcią między rozmowami są **tylko zmienne VAR**.

## 6. Łączenie z FTB Quests

Zadania (zabij, obejrzyj blok, przynieś, dojdź) ustawiasz w GUI FTB Quests, a dialog je sprawdza.
W FTB: prawy klik na queście → **Copy ID**.

W pliku `.ink` (przykład: zabij 5 wilków):

```ink
EXTERNAL ftb_zrobione(id)
EXTERNAL ftb_zalicz(id)

=== mysliwy ===
+ {ftb_zrobione("1A2B3C4D5E6F7A8B")} [Wilki nie żyją.]
    -> koniec
+ [Bywaj.]
    -> koniec

=== function ftb_zrobione(id) ===
~ return true

=== function ftb_zalicz(id) ===
~ return
```
(dwie ostatnie funkcje to zastępniki dla Inky)

W dzienniku ten sam quest FTB wpisujesz jako podquest: `"ftbQuest": "1A2B3C4D5E6F7A8B"`.
Żeby zabicia liczyły się dopiero po przyjęciu zlecenia: zrób w FTB quest „przyjęte” (checkmark), uzależnij od niego
quest z wilkami i w dialogu dodaj `~ ftb_zalicz("ID_questa_przyjete")`.

### Podquesty w dzienniku
- `"ftbQuest"` – zaliczany przez FTB Quests,
- `"doneIf": "quest.zmienna"` – zaliczany przez fakt z dialogu,
- `"showIf": "quest.zmienna"` – widoczny tylko przy spełnionym warunku (rozgałęzienia),
- działają też `!`, `&&`, `==`, `!=`; dla całej misji: `startIf`, `completeIf`.

## 7. Funkcje dostępne w .ink

`ma_item(id, ile)`, `zabierz_item(id, ile)`, `daj_item(id, ile)`, `upusc_item(id, ile, nazwa)`,
`ftb_zrobione(id)`, `ftb_zalicz(id)`, `fakt(quest, zmienna)` (z innego questa), `zywi(grupa)`,
`komenda(tekst)` (z uprawnieniami serwera, `{gracz}` = nick).

Funkcje, które mod wywołuje sam: `tryb(grupa)` (`"chronieni"`, `"neutralni"`, `"wrodzy"`), `po_ataku(grupa)`, `po_zabiciu(grupa)`.
Bez `tryb()` przypięci NPC są nietykalni.

## 8. Ograniczenia na multiplayerze

Fakty, wybory i dziennik są osobne dla każdego gracza. **Świat jest wspólny**: zabity bandyta, zabrana lista
i opróżniona skrzynia znikają dla wszystkich. Postęp FTB Quests jest wspólny dla drużyny (FTB Teams).

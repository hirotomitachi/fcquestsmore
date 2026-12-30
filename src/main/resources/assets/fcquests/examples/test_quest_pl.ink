// ============================================================
// PRZYKŁADOWY QUEST TESTOWY – DOKUMENTACJA WSZYSTKICH FUNKCJI
// Aktywny tylko po /fc test quest true
// ============================================================

// --- ZMIENNE ---
// Deklarujesz zmienne przez VAR. Domyślne wartości są w pliku .ink,
// ale możesz je też ustawiać dynamicznie przez ~.
VAR czy_ma_item = false
VAR czy_ukonczyl_quest = false
VAR czy_ma_atrybut = false
VAR zakonczenie = ""

// --- WĘZEŁ STARTOWY ---
=== start ===
To jest przykładowy quest testowy.

// Sprawdzenie, czy gracz ma przedmiot (np. 1x chleb)
~ czy_ma_item = maItem("minecraft:bread", 1)
{czy_ma_item: Masz chleb! Możesz kontynuować.|Nie masz chleba.}

// Sprawdzenie, czy gracz ukończył quest FTB Quests (hex ID questa)
~ czy_ukonczyl_quest = ftbZrobione("0123456789ABCDEF")
{czy_ukonczyl_quest: Quest FTB jest ukończony.|Quest FTB nie jest ukończony.}

// Sprawdzenie atrybutu gracza (Wnikliwość >= 5.0)
~ czy_ma_atrybut = maAtrybut("insight", 5.0)
{czy_ma_atrybut: Masz wysoką Wnikliwość!|Masz zbyt niską Wnikliwość.}

// Sprawdzenie faktu z innego questa
// fakt(quest, zmienna) zwraca wartość zmiennej z innego questa
~ zakonczenie = fakt("zaginiony_kupiec", "zakonczenie")
{z zakonczenie == "zabity": Kupiec został zabity.|Zakończenie jest inne.}

+ [Sprawdź przedmiot] -> sprawdz_item
+ [Sprawdź quest FTB] -> sprawdz_quest
+ [Sprawdź atrybut] -> sprawdz_atrybut
+ [Daj przedmiot] -> daj_item
+ [Zabierz przedmiot] -> zabierz_item
+ [Upuść przedmiot] -> upusc_item
+ [Wykonaj komendę] -> wykonaj_komende
+ [Zakończ] -> END

// --- SPRAWDZENIE PRZEDMIOTU ---
=== sprawdz_item ===
Sprawdzam przedmiot...
// maItem(id, count) – zwraca true/false
~ czy_ma_item = maItem("minecraft:bread", 1)
{czy_ma_item: Masz chleb!|Nie masz chleba.}
-> start

// --- SPRAWDZENIE QUESTA FTB ---
=== sprawdz_quest ===
Sprawdzam quest FTB...
// ftbZrobione(questHex) – zwraca true/false
~ czy_ukonczyl_quest = ftbZrobione("0123456789ABCDEF")
{czy_ukonczyl_quest: Quest ukończony!|Quest nieukończony.}
-> start

// --- SPRAWDZENIE ATRYBUTU ---
=== sprawdz_atrybut ===
Sprawdzam atrybut...
// maAtrybut(nazwa, minWartość) – nazwy: insight, body, reflex, chaos_knowledge, cool
~ czy_ma_atrybut = maAtrybut("insight", 5.0)
{czy_ma_atrybut: Wnikliwość >= 5!|Wnikliwość < 5.}
-> start

// --- DANIE PRZEDMIOTU ---
=== daj_item ===
Daję ci chleb.
// dajItem(id, count) – dodaje przedmiot do ekwipunku gracza
~ dajItem("minecraft:bread", 1)
-> start

// --- ZABRANIE PRZEDMIOTU ---
=== zabierz_item ===
Zabieram chleb.
// zabierzItem(id, count) – zwraca true, jeśli udało się zabrać
~ czy_ma_item = zabierzItem("minecraft:bread", 1)
{czy_ma_item: Zabrano chleb.|Nie miałeś chleba.}
-> start

// --- UPUSZCZENIE PRZEDMIOTU ---
=== upusc_item ===
Upuszczam przedmiot.
// upuscItem(id, count, nazwa) – upuszcza przedmiot na ziemię
// nazwa może być pusta: ""
~ upuscItem("minecraft:bread", 1, "Chleb kupca")
-> start

// --- WYKONANIE KOMENDY ---
=== wykonaj_komende ===
Wykonuję komendę...
// komenda(cmd) – wykonuje komendę jako gracz z uprawnieniami poziomu 4
// {gracz} zostanie zastąpione nazwą gracza
// Przykład: otwarcie GUI sklepu u zielarki
~ komenda("fc gui {gracz} zielarka")
-> start

// --- FUNKCJE DODATKOWE ---
// ftbZalicz(questHex) – zalicza quest FTB Quests
// zywi(group) – zwraca liczbę żywych NPC w grupie
// fakt(quest, zmienna) – zwraca wartość zmiennej z innego questa

// --- ZAKOŃCZENIE ---
=== end ===
Koniec testowego questa.
-> END
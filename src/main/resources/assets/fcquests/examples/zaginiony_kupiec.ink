// QUEST: Zaginiony kupiec
// NPC w grze: siostra, kupiec (cialo), bandyci. Podpinasz je komenda:
//   /fcq bind <cel> zaginiony_kupiec siostra
//   /fcq bind <cel> zaginiony_kupiec kupiec
//   /fcq bind <cel> zaginiony_kupiec bandyci

// ---------------- PAMIEC QUESTA (zapisywana osobno dla kazdego gracza) ----------------
VAR zadanie_przyjete = false
VAR cialo_zbadane = false
VAR slyszal_klamstwo = false
VAR bandyci_wrodzy = false
VAR bandyci_zabici = false
VAR przyznali_sie = false
VAR lapowka = false
VAR klucz_wypadl = false
VAR zakonczenie = ""

// ---------------- TYLKO DO TESTOW W INKY (w grze nie maja znaczenia) ----------------
VAR w_grze = false   // mod sam ustawia na true
VAR TEST_mam_liste = true
VAR TEST_mam_towary = true

EXTERNAL ma_item(id, ile)
EXTERNAL zabierz_item(id, ile)
EXTERNAL daj_item(id, ile)
EXTERNAL upusc_item(id, ile, nazwa)
EXTERNAL zywi(grupa)

-> menu_testowe

// W grze ten wezel nie jest uzywany - to spis postaci do testowania w Inky.
=== menu_testowe ===
Z kim rozmawiasz?
+ [Siostra] -> siostra
+ [Ciało kupca] -> kupiec
+ [Bandyci] -> bandyci
+ [(test) Zaatakuj bandytów]
    ~ po_ataku("bandyci")
    Tryb bandytów: {tryb("bandyci")}
    -> menu_testowe
+ [(test) Zabij ostatniego bandytę]
    ~ po_zabiciu("bandyci")
    -> menu_testowe

// Kazda rozmowa konczy sie "-> koniec": w grze zamyka okno, w Inky wraca do menu.
=== koniec ===
{ w_grze:
    -> END
- else:
    -> menu_testowe
}

// ======================================================================
=== siostra ===
{ zakonczenie != "": -> po_quescie }
{ not zadanie_przyjete: -> prosba }
Siostra: Masz jakieś wieści o moim bracie?
+ {cialo_zbadane} [Twój brat nie żyje. To był nieszczęśliwy wypadek.]
    ~ zakonczenie = "wypadek"
    Siostra: Utonął... Zawsze mówiłam mu, żeby nie chodził tą drogą sam.
    -> koniec
+ {cialo_zbadane and dowod()} [Zabili go bandyci. Mam dowód.]
    -> z_dowodem
+ {cialo_zbadane and bandyci_zabici and not dowod()} [Zabili go bandyci. Już nie żyją.]
    ~ zakonczenie = "bez_dowodu"
    Siostra: Skąd to wiesz? Masz cokolwiek? Zabiłeś ludzi na słowo... Odejdź.
    -> koniec
+ [Jeszcze nic pewnego.]
    Siostra: Proszę, szukaj dalej.
    -> koniec

= prosba
Siostra: Mój brat jest kupcem. Miał wrócić z towarem kilka dni temu.
+ [Poszukam go.]
    ~ zadanie_przyjete = true
    Siostra: Dziękuję. Szedł traktem na północ, koło jeziora.
    -> koniec
+ [Nie teraz.]
    -> koniec

= z_dowodem
Siostra: Więc to prawda... A jego rzeczy?
+ {ma_item("fcquests:towary_kupca", 1)} [Oto jego towary.]
    ~ zabierz_item("fcquests:towary_kupca", 1)
    ~ zakonczenie = "pelne"
    Siostra: Dziękuję ci. Jestem zielarką - zawsze znajdę coś dla ciebie.
    -> koniec
+ [Nie mam ich dla ciebie.]
    ~ zakonczenie = "z_dowodem"
    Siostra: Przynajmniej znam prawdę.
    -> koniec

= po_quescie
{ zakonczenie == "pelne": -> sklep }
{ zakonczenie == "bez_dowodu":
    Siostra: Nie mam ci nic do powiedzenia.
- else:
    Siostra: Dziękuję, że go szukałeś.
}
-> koniec

= sklep
Siostra: Potrzebujesz ziół?
+ {ma_item("minecraft:emerald", 2)} [Kup złote jabłko od zielarki (2 szmaragdy).]
    ~ zabierz_item("minecraft:emerald", 2)
    ~ daj_item("minecraft:golden_apple", 1)
    Siostra: Proszę bardzo.
    -> sklep
+ [Nie, dzięki.]
    -> koniec

// ======================================================================
=== kupiec ===
Ciało młodego mężczyzny leży nieruchomo na dnie.
~ cialo_zbadane = true
-> ogledziny

= ogledziny
* [Obejrzyj rękę.]
    Ręka jest złamana. To nie wygląda na uraz od upadku.
    -> ogledziny
* [Przeszukaj kieszenie.]
    Nie ma przy sobie żadnych rzeczy.
    -> ogledziny
+ [Zostaw ciało.]
    -> koniec

// ======================================================================
=== bandyci ===
{ not cialo_zbadane:
    Bandyta: Spadaj stąd. Nie mamy o czym gadać.
    -> koniec
}
{ lapowka:
    Bandyta: Mieliśmy umowę. Idź swoją drogą.
    -> koniec
}
{ bandyci_wrodzy:
    Bandyta: Już po tobie!
    -> koniec
}
Bandyta: Czego tu szukasz?
+ {not przyznali_sie} [Niedaleko leżą zwłoki. Wiecie coś o tym?]
    ~ slyszal_klamstwo = true
    Bandyta: Nic nie wiemy. Pewnie ktoś się utopił.
    ++ [Nie wierzę wam.]
        ~ bandyci_wrodzy = true
        Bandyta: To szkoda. Dla ciebie.
        -> koniec
    ++ [Wierzę wam.]
        Bandyta: I bardzo dobrze.
        -> koniec
+ {ma_item("fcquests:lista_kupca", 1)} [Wiem, że go zabiliście. Znalazłem u was jego listę towarów - suchą.]
    -> przyznanie
+ [Bywajcie.]
    -> koniec

= przyznanie
~ przyznali_sie = true
Bandyta: ...Dobra. Stało się. Weź te szmaragdy i zapomnij, że nas widziałeś.
+ [Biorę.]
    ~ lapowka = true
    ~ daj_item("minecraft:emerald", 10)
    Bandyta: Mądry wybór.
    -> koniec
+ [Nie ma mowy.]
    ~ bandyci_wrodzy = true
    Bandyta: Sam tego chciałeś!
    -> koniec

// ================= REGULY DLA NPC (mod wywoluje te funkcje sam) =================

// "chronieni" = nie da sie ich zranic, "neutralni" = mozna zaatakowac, "wrodzy" = atakuja gracza
=== function tryb(grupa) ===
{ grupa != "bandyci":
    ~ return "chronieni"
}
{ not cialo_zbadane or lapowka:
    ~ return "chronieni"
}
{ bandyci_wrodzy:
    ~ return "wrodzy"
}
~ return "neutralni"

=== function po_ataku(grupa) ===
{ grupa == "bandyci":
    ~ bandyci_wrodzy = true
}

=== function po_zabiciu(grupa) ===
{ grupa == "bandyci" and zywi(grupa) == 0:
    ~ bandyci_zabici = true
    { not klucz_wypadl:
        ~ klucz_wypadl = true
        ~ upusc_item("fcquests:klucz_bandytow", 1, "Klucz bandytów")
    }
}

// Co liczy sie jako dowod: przyznanie, lista kupca albo odzyskane towary.
=== function dowod() ===
~ return przyznali_sie or ma_item("fcquests:lista_kupca", 1) or ma_item("fcquests:towary_kupca", 1)

// ================= ZASTEPNIKI DLA INKY =================
=== function ma_item(id, ile) ===
{ id == "fcquests:lista_kupca":
    ~ return TEST_mam_liste
}
{ id == "fcquests:towary_kupca":
    ~ return TEST_mam_towary
}
~ return true

=== function zabierz_item(id, ile) ===
[zabrano: {id} x{ile}]
~ return true

=== function daj_item(id, ile) ===
[otrzymano: {id} x{ile}]

=== function upusc_item(id, ile, nazwa) ===
[wypada: {nazwa}]

=== function zywi(grupa) ===
~ return 0

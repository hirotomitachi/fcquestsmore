// ================================================================
// EXAMPLE TEST QUEST – DOCUMENTATION OF ALL FUNCTIONS
// Enabled only by typing: /fc test quest true
// To disable:             /fc test quest false
//
// To test, bind any NPC to quest "test_quest".
// ================================================================

VAR test_var = false
VAR number = 0
VAR text = ""

=== start ===
Welcome to FCQuests test! Pick an option to see a function in action.

+ [maItem – check item] -> check_item
+ [dajItem – give item] -> give_item
+ [zabierzItem – remove item] -> remove_item
+ [upuscItem – drop item] -> drop_item
+ [ftbZrobione – check FTB quest] -> check_ftb
+ [ftbZalicz – complete FTB quest] -> complete_ftb
+ [maAtrybut – check attribute] -> check_attribute
+ [komenda – run command] -> run_command
+ [fakt – read fact from other quest] -> check_fact
+ [zywi – count NPCs in group] -> count_npc
+ [End] -> END

=== check_item ===
~ test_var = maItem("minecraft:bread", 1)
{test_var: You have bread!|You don't have bread.}
-> start

=== give_item ===
~ dajItem("minecraft:bread", 1)
Gave you 1x bread.
-> start

=== remove_item ===
~ test_var = zabierzItem("minecraft:bread", 1)
{test_var: Removed bread.|You didn't have bread.}
-> start

=== drop_item ===
~ upuscItem("minecraft:bread", 1, "Merchant's bread")
Dropping bread.
-> start

=== check_ftb ===
~ test_var = ftbZrobione("0123456789ABCDEF")
{test_var: FTB quest completed!|FTB quest not completed.}
-> start

=== complete_ftb ===
~ ftbZalicz("0123456789ABCDEF")
Completing FTB quest.
-> start

=== check_attribute ===
~ test_var = maAtrybut("insight", 5.0)
{test_var: Insight >= 5|Insight < 5}
~ test_var = maAtrybut("body", 5.0)
{test_var: Body >= 5|Body < 5}
~ test_var = maAtrybut("reflex", 5.0)
{test_var: Reflex >= 5|Reflex < 5}
~ test_var = maAtrybut("chaos_knowledge", 5.0)
{test_var: Chaos knowledge >= 5|Chaos knowledge < 5}
~ test_var = maAtrybut("cool", 5.0)
{test_var: Cool >= 5|Cool < 5}
-> start

=== run_command ===
~ komenda("fc gui {gracz} zielarka")
Running shop command.
-> start

=== check_fact ===
~ text = fakt("zaginiony_kupiec", "zakonczenie")
{text == "zabity": Merchant was killed!|Other ending (or missing).}
-> start

=== count_npc ===
~ number = zywi("kupcy")
Living NPCs in group "kupcy": {number}
-> start

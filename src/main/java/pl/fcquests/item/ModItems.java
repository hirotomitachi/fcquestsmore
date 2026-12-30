package pl.fcquests.item;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import pl.fcquests.FCQuests;

/** Przedmioty fabularne przykladowego questa. */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FCQuests.MODID);

    public static final RegistryObject<Item> LISTA_KUPCA = quest("lista_kupca");
    public static final RegistryObject<Item> KLUCZ_BANDYTOW = quest("klucz_bandytow");
    public static final RegistryObject<Item> TOWARY_KUPCA = quest("towary_kupca");

    private ModItems() {
    }

    private static RegistryObject<Item> quest(String name) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1)));
    }
}

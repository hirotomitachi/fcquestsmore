package pl.fcquests.attribute;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import pl.fcquests.FCQuests;

public class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, FCQuests.MODID);

    public static final RegistryObject<Attribute> INSIGHT = ATTRIBUTES.register("insight",
            () -> new RangedAttribute("attribute.fcquests.insight", 0.0, 0.0, 20.0).setSyncable(true));
    public static final RegistryObject<Attribute> BODY = ATTRIBUTES.register("body",
            () -> new RangedAttribute("attribute.fcquests.body", 0.0, 0.0, 20.0).setSyncable(true));
    public static final RegistryObject<Attribute> REFLEX = ATTRIBUTES.register("reflex",
            () -> new RangedAttribute("attribute.fcquests.reflex", 0.0, 0.0, 20.0).setSyncable(true));
    public static final RegistryObject<Attribute> CHAOS_KNOWLEDGE = ATTRIBUTES.register("chaos_knowledge",
            () -> new RangedAttribute("attribute.fcquests.chaos_knowledge", 0.0, 0.0, 20.0).setSyncable(true));
    public static final RegistryObject<Attribute> COOL = ATTRIBUTES.register("cool",
            () -> new RangedAttribute("attribute.fcquests.cool", 0.0, 0.0, 20.0).setSyncable(true));
}

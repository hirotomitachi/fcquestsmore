package pl.fcquests.attribute;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.fcquests.FCQuests;

@Mod.EventBusSubscriber(modid = FCQuests.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class AttributeEvents {
    @SubscribeEvent
    public static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, ModAttributes.INSIGHT.get());
        event.add(EntityType.PLAYER, ModAttributes.BODY.get());
        event.add(EntityType.PLAYER, ModAttributes.REFLEX.get());
        event.add(EntityType.PLAYER, ModAttributes.CHAOS_KNOWLEDGE.get());
        event.add(EntityType.PLAYER, ModAttributes.COOL.get());
    }
}

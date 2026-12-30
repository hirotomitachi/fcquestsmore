package pl.fcquests.sound;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import pl.fcquests.FCQuests;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, FCQuests.MODID);

    public static final RegistryObject<SoundEvent> DIALOG_CHOICE = SOUNDS.register("dialog_choice",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(FCQuests.MODID, "dialog_choice")));
}

package pl.fcquests;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import pl.fcquests.attribute.ModAttributes;
import pl.fcquests.config.ClientConfig;
import pl.fcquests.config.JournalConfig;
import pl.fcquests.item.ModItems;
import pl.fcquests.net.Net;
import pl.fcquests.sound.ModSounds;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod(FCQuests.MODID)
public class FCQuests {
    public static final String MODID = "fcquests";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FCQuests() {
        try {
            Files.createDirectories(configDir().resolve("missions"));
        } catch (IOException e) {
            LOGGER.error("Could not create config directory", e);
        }

        // Konfiguracja
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, JournalConfig.SPEC, MODID + "/fcquests.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, MODID + "/fcquests-client.toml");

        // Rejestracja przedmiotów
        ModItems.ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());

        // Rejestracja atrybutów
        ModAttributes.ATTRIBUTES.register(FMLJavaModLoadingContext.get().getModEventBus());

        // Rejestracja dźwięków
        ModSounds.SOUNDS.register(FMLJavaModLoadingContext.get().getModEventBus());

        // Sieć
        Net.register();
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get().resolve(MODID);
    }
}

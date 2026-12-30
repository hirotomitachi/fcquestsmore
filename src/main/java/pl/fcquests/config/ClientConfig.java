package pl.fcquests.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ClientConfig INSTANCE;

    public final ForgeConfigSpec.DoubleValue dialogSoundVolume;
    public final ForgeConfigSpec.ConfigValue<String> colorBackground;
    public final ForgeConfigSpec.ConfigValue<String> colorBorder;
    public final ForgeConfigSpec.ConfigValue<String> colorTitle;
    public final ForgeConfigSpec.ConfigValue<String> colorText;
    public final ForgeConfigSpec.ConfigValue<String> colorChoice;
    public final ForgeConfigSpec.ConfigValue<String> colorChoiceHover;
    public final ForgeConfigSpec.ConfigValue<String> colorChoiceDisabled;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        INSTANCE = new ClientConfig(builder);
        SPEC = builder.build();
    }

    private ClientConfig(ForgeConfigSpec.Builder builder) {
        builder.push("dialog");
        dialogSoundVolume = builder.comment("Głośność dźwięków dialogowych (0.0 - 1.0)")
                .defineInRange("soundVolume", 1.0, 0.0, 1.0);
        builder.push("colors");
        colorBackground = builder.define("background", "#E0101010");
        colorBorder = builder.define("border", "#FFC8A45A");
        colorTitle = builder.define("title", "#FFC8A45A");
        colorText = builder.define("text", "#FFEDEDED");
        colorChoice = builder.define("choice", "#FFB8B8B8");
        colorChoiceHover = builder.define("choiceHover", "#FFFFE08A");
        colorChoiceDisabled = builder.define("choiceDisabled", "#80B8B8B8");
        builder.pop();
        builder.pop();
    }
}

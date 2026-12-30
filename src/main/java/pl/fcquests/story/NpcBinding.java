package pl.fcquests.story;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/** Przypiecie dowolnej istoty (Easy NPC, mob z innego moda, villager...) do wezla dialogu. */
public record NpcBinding(String quest, String knot, String group) {
    private static final String KEY = "fcquestsBind";

    public static NpcBinding of(Entity entity) {
        CompoundTag t = entity.getPersistentData().getCompound(KEY);
        String quest = t.getString("Quest");
        return quest.isEmpty() ? null : new NpcBinding(quest, t.getString("Knot"), t.getString("Group"));
    }

    public void apply(Entity entity) {
        CompoundTag t = new CompoundTag();
        t.putString("Quest", quest);
        t.putString("Knot", knot);
        t.putString("Group", group);
        entity.getPersistentData().put(KEY, t);
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
    }

    public static void remove(Entity entity) {
        entity.getPersistentData().remove(KEY);
    }
}

package pl.fcquests.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import pl.fcquests.FCQuests;
import pl.fcquests.story.NpcBinding;
import pl.fcquests.story.StoryService;

/** Zachowanie przypietych NPC: rozmowa, nietykalnosc i wrogosc (osobno dla kazdego gracza). */
@Mod.EventBusSubscriber(modid = FCQuests.MODID)
public final class NpcEvents {
    private NpcEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (interact(event.getEntity(), event.getTarget(), event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (interact(event.getEntity(), event.getTarget(), event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean interact(Entity who, Entity target, InteractionHand hand) {
        if (!(who instanceof ServerPlayer player) || NpcBinding.of(target) == null) {
            return false;
        }
        // Tryb kreatywny + Shift = zwykle zachowanie moba (np. edytor Easy NPC).
        if (player.isCreative() && player.isShiftKeyDown()) {
            return false;
        }
        if (hand == InteractionHand.MAIN_HAND) {
            StoryService.talk(player, target);
        }
        return true;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        Entity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        Entity attacker = event.getSource().getEntity();

        NpcBinding bind = NpcBinding.of(victim);
        if (bind != null) {
            if (attacker instanceof ServerPlayer player) {
                if (player.isCreative()) {
                    return;
                }
                String mode = StoryService.mode(player, victim, bind);
                if (mode.equals("chronieni")) {
                    event.setCanceled(true);
                } else if (mode.equals("neutralni")) {
                    StoryService.event(player, victim, bind, "po_ataku");
                }
            } else if (!event.getSource().is(DamageTypes.GENERIC_KILL) && !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                // Fabularni NPC nie gina od otoczenia (np. "kupiec" nie utonie).
                event.setCanceled(true);
            }
        }

        if (attacker != null && victim instanceof ServerPlayer player) {
            NpcBinding attackerBind = NpcBinding.of(attacker);
            if (attackerBind != null && !StoryService.mode(player, attacker, attackerBind).equals("wrodzy")) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        NpcBinding bind = NpcBinding.of(event.getEntity());
        if (bind != null && event.getNewTarget() instanceof ServerPlayer player
                && !StoryService.mode(player, event.getEntity(), bind).equals("wrodzy")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        NpcBinding bind = NpcBinding.of(event.getEntity());
        if (bind != null && event.getSource().getEntity() instanceof ServerPlayer player) {
            StoryService.event(player, event.getEntity(), bind, "po_zabiciu");
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        StoryService.refreshModes(player.getUUID());
        // Dopoki trwa rozmowa, nikt nie rzuca sie na gracza.
        if (StoryService.isTalking(player) || player.isCreative() || player.isSpectator()) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16),
                m -> NpcBinding.of(m) != null)) {
            boolean hostile = StoryService.mode(player, mob, NpcBinding.of(mob)).equals("wrodzy");
            if (hostile && mob.getTarget() == null && mob.hasLineOfSight(player)) {
                mob.setTarget(player);
            } else if (!hostile && mob.getTarget() == player) {
                mob.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        StoryService.forget(event.getEntity().getUUID());
    }
}

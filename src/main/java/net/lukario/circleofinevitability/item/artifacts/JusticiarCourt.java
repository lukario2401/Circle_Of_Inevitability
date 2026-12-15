package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.JurisdictionBoon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Justiciar's court: who stands Charged before whom, who is innocent, and the ledger of harm the Scales keep.
 *
 *  Charged  whoever hurt the wielder (Charged boon), was Summoned, or was named a Convict (The Docket). It lasts a set
 *           time; while it lasts the offender glows and may be struck (Due Process lets it through).
 *  Innocent not a monster, not Charged, and not hunting the wielder: Due Process and Contempt of Court protect it.
 *  Ledger   every point of damage a Justiciar bearer deals is written down here; The Scales Must Balance collects.
 *
 * Kept in memory only: a restart clears every charge and the ledger (both are short-lived by design).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JusticiarCourt {
    /** wielder -> offender -> game time the charge lapses. */
    private static final Map<UUID, Map<UUID, Long>> CHARGES = new HashMap<>();
    /** wielder -> damage dealt since the Scales last balanced. */
    private static final Map<UUID, Float> LEDGER = new HashMap<>();

    private JusticiarCourt() {}

    /** 'offender' stands Charged before 'wielder' for 'ticks' (a fresh charge never shortens an older one). */
    public static void charge(ServerLevel sl, ServerPlayer wielder, LivingEntity offender, int ticks) {
        if (offender == wielder || !offender.isAlive() || offender instanceof ArmorStand || Spells.isFriend(wielder, offender)) return;
        Map<UUID, Long> mine = CHARGES.computeIfAbsent(wielder.getUUID(), id -> new HashMap<>());
        long now = sl.getGameTime();
        Long until = mine.get(offender.getUUID());
        boolean fresh = until == null || until < now;
        mine.put(offender.getUUID(), Math.max(until == null ? 0L : until, now + ticks));
        offender.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
        if (fresh) HandOfOrderFx.speak(sl, offender, HandOfOrderFx.Word.GUILTY, 0.5f, false);
    }

    /** True while 'who' stands Charged before 'wielder'. */
    public static boolean charged(Player wielder, LivingEntity who) {
        Map<UUID, Long> mine = CHARGES.get(wielder.getUUID());
        if (mine == null) return false;
        Long until = mine.get(who.getUUID());
        if (until == null) return false;
        if (until >= wielder.level().getGameTime()) return true;
        mine.remove(who.getUUID());
        return false;
    }

    /** The charge against 'who' is dropped (it was sentenced, or let go). */
    public static void acquit(Player wielder, LivingEntity who) {
        Map<UUID, Long> mine = CHARGES.get(wielder.getUUID());
        if (mine != null) mine.remove(who.getUUID());
    }

    /** Hunting the wielder right now: a mob with them as its target. */
    public static boolean hunting(Player wielder, LivingEntity who) {
        return who instanceof Mob mob && mob.getTarget() == wielder;
    }

    /** Guilty in the eyes of the court: a monster, Charged, or hunting the wielder. */
    public static boolean guilty(Player wielder, LivingEntity who) {
        return who instanceof Enemy || charged(wielder, who) || hunting(wielder, who);
    }

    /** Innocent: a living thing that is none of the above, and not the wielder's own. */
    public static boolean innocent(Player wielder, LivingEntity who) {
        if (who == wielder || who instanceof ArmorStand || Spells.isFriend(wielder, who)) return false;
        return !guilty(wielder, who);
    }

    /** What the Scales are owed: the damage dealt since they last balanced, and the ledger starts over. */
    public static float collect(Player wielder) {
        Float owed = LEDGER.remove(wielder.getUUID());
        return owed == null ? 0f : owed;
    }

    /** Clears this wielder's ledger without collecting (put away, died). */
    public static void forgive(Player wielder) {
        LEDGER.remove(wielder.getUUID());
    }

    // ---------- events

    /** Every point a Justiciar bearer deals is written in the ledger (capped at what the victim had left). */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onJusticiarLedger(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer wielder) || wielder == event.getEntity()) return;
        if (event.getAmount() <= 0 || !Uniquenesses.bears(wielder, Justiciar.UNIQUENESS)) return;
        LivingEntity victim = event.getEntity();
        float landed = Math.min(event.getAmount(), victim.getHealth() + victim.getAbsorptionAmount());
        LEDGER.merge(wielder.getUUID(), landed, Float::sum);
    }

    /** Jurisdiction: no one but the wielder's own slips away by teleporting near them (commands still work). */
    @SubscribeEvent
    public static boolean onJusticiarTeleport(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand) return false;
        if (!(event.getEntity() instanceof LivingEntity one) || !(one.level() instanceof ServerLevel sl)) return false;
        for (ServerPlayer wielder : sl.players()) {
            if (wielder == one || Spells.isFriend(wielder, one)) continue;
            for (var boon : Uniquenesses.boons(wielder)) {
                if (!(boon.getValue() instanceof JurisdictionBoon jurisdiction)) continue;
                double r = jurisdiction.radius();
                if (wielder.distanceToSqr(one) > r * r && wielder.distanceToSqr(event.getTarget()) > r * r) continue;
                HandOfOrderFx.refused(sl, one);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onJusticiarLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHARGES.remove(event.getEntity().getUUID());
        LEDGER.remove(event.getEntity().getUUID());
    }
}

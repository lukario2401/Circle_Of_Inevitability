package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Betrayal: what someone owns turns against them (the Dark Angel's Degeneration, usable by any Pathway).
 *
 *   Betrayal.ownerOf(mob)                       // who a creature serves: a tamer, a Marionette master, a Legion owner (or null)
 *   Betrayal.turnOnOwner(mob, 300)              // it attacks that owner for 15 s; false if it has none or cannot
 *   Betrayal.servantsAround(sl, center, 12)     // every owned creature near a point
 *   Betrayal.weapon(target, 3, 200)             // its weapon betrays it: its next 3 hits within 10 s hurt itself instead
 *   Betrayal.weaponCharges(target)              // hits it has left
 *
 * Nothing is saved: a betrayed weapon is forgotten on death and on a restart.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Betrayal {

    private static final String WEAPON_CHARGES = "circle_of_inevitability_betrayed_weapon";
    private static final String WEAPON_UNTIL = "circle_of_inevitability_betrayed_weapon_until";
    private static boolean turning;                                    // true while a betrayed hit is dealt back

    private Betrayal() {}

    /** The one this creature serves, or null: a tamer, a Marionette master, a Legion owner. */
    public static LivingEntity ownerOf(Mob mob) {
        if (!(mob.level() instanceof ServerLevel sl)) return null;
        if (mob instanceof OwnableEntity owned && owned.getOwnerReference() != null
                && sl.getEntity(owned.getOwnerReference().getUUID()) instanceof LivingEntity owner) return owner;
        if (Marionette.isMarionette(mob) && Marionette.masterId(mob) != null
                && sl.getEntity(Marionette.masterId(mob)) instanceof LivingEntity master) return master;
        for (Player player : sl.players()) {
            if (Legion.isServantOf(mob, player)) return player;
        }
        return null;
    }

    /** It attacks its owner for 'ticks'. False if it has no owner or cannot be turned. */
    public static boolean turnOnOwner(Mob mob, int ticks) {
        LivingEntity owner = ownerOf(mob);
        if (owner == null || !owner.isAlive()) return false;
        if (Legion.isServant(mob)) return Legion.rebel(mob, ticks);
        if (Marionette.isMarionette(mob)) return Marionette.turnOn(mob, ticks);
        return Taunt.apply(mob, owner, ticks);
    }

    /** Every owned creature within 'radius' of 'center'. */
    public static List<Mob> servantsAround(ServerLevel sl, net.minecraft.world.phys.Vec3 center, double radius) {
        List<Mob> found = new ArrayList<>();
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(center, center).inflate(radius),
                m -> m.isAlive() && m.position().distanceTo(center) <= radius)) {
            if (ownerOf(mob) != null) found.add(mob);
        }
        return found;
    }

    /** Its weapon betrays it: its next 'charges' hits within 'ticks' land on itself instead. */
    public static void weapon(LivingEntity target, int charges, int ticks) {
        target.getPersistentData().putInt(WEAPON_CHARGES, charges);
        target.getPersistentData().putLong(WEAPON_UNTIL, target.level().getGameTime() + ticks);
    }

    public static int weaponCharges(Entity entity) {
        if (entity.getPersistentData().getLongOr(WEAPON_UNTIL, 0L) <= entity.level().getGameTime()) return 0;
        return entity.getPersistentData().getIntOr(WEAPON_CHARGES, 0);
    }

    @SubscribeEvent
    public static void onBetrayalHurt(LivingHurtEvent event) {
        if (turning || event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == event.getEntity()) return;
        if (event.getSource().getDirectEntity() != attacker) return;                 // its own blow, not a shot or a spell
        int left = weaponCharges(attacker);
        if (left <= 0) return;
        float amount = event.getAmount();
        event.setAmount(0f);
        attacker.getPersistentData().putInt(WEAPON_CHARGES, left - 1);
        turning = true;
        try {
            if (attacker.level() instanceof ServerLevel sl) attacker.hurtServer(sl, sl.damageSources().magic(), amount);
        } finally {
            turning = false;
        }
    }

    @SubscribeEvent
    public static void onBetrayalDeath(LivingDeathEvent event) {
        event.getEntity().getPersistentData().remove(WEAPON_CHARGES);
        event.getEntity().getPersistentData().remove(WEAPON_UNTIL);
    }
}

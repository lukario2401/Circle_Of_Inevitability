package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * The Ferry Man's abilities (the old Death Pathway) for the Death servant: every Beyonder-mob ability of the Ferry Man
 * (ferry_man/FerryManMobs: Underworld Chain, Door of the Dead, Bone Serpent, Spear Skull, Bone Spikes, Wings of Death,
 * Wraiths) is lent to the servant as it is, through the mob kit's own cast. Their ids start with "ferry_man_".
 *
 * A Ferry Man mob ability added later is picked up by itself. Damage is the mob kit's own (by Sequence); the servant's
 * might from corruption does not scale it.
 */
public final class ServantAbilitiesFerryMan {
    public static final String PATHWAY = "Ferry Man", PREFIX = "ferry_man_";

    private ServantAbilitiesFerryMan() {}

    /** One Ferry Man mob ability, cast by the servant. */
    record Ferry(MobAbility mob, String id, Role role) implements ServantAbility {
        @Override public int sequence() { return mob.sequence(); }
        @Override public int cooldownTicks() { return Math.max(20, mob.cooldown()); }
        @Override public boolean requiresAwake() { return false; }

        @Override
        public boolean canUse(DeathServant servant, Player owner, @Nullable LivingEntity target) {
            if (target == null || !target.isAlive() || mob.cast() == null || servant.power() <= 0f) return false;
            if (!(servant.level() instanceof ServerLevel sl)) return false;
            if (mob.range() > 0 && servant.distanceTo(target) > mob.range()) return false;
            if (mob.needsSight() && !servant.hasLineOfSight(target)) return false;
            return mob.when() == null || mob.when().test(servant, target, sl);
        }

        @Override
        public void use(DeathServant servant, Player owner, @Nullable LivingEntity target) {
            if (target == null || !(servant.level() instanceof ServerLevel sl)) return;
            mob.cast().run(servant, target, sl);
        }
    }

    public static void registerAll() {
        int count = 0;
        for (MobAbility mob : MobAbilities.of(PATHWAY)) {
            if (mob.isSupport() || mob.sneak()) continue;            // sneak forms are generic mob-kit copies                       // helps an ally: the servant's own SUPPORT casts do that
            ServantAbilities.register(new Ferry(mob, id(mob.name()), role(mob)));
            count++;
        }
        CircleOfInevitability.LOGGER.info("Death servant: {} Ferry Man abilities", count);
    }

    static String id(String name) {
        return PREFIX + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }

    private static ServantAbility.Role role(MobAbility mob) {
        if (mob.range() == 0) return ServantAbility.Role.SUPPORT;            // on itself (Wings of Death)
        if (mob.range() <= 12) return ServantAbility.Role.CONTROL;            // Underworld Chain: holds what is near
        return ServantAbility.Role.RANGED;
    }

    /** The mob ability's own name (the server has no translation for "ferry_man_" ids). */
    static @Nullable String name(String id) {
        if (!id.startsWith(PREFIX)) return null;
        for (MobAbility mob : MobAbilities.of(PATHWAY)) if (id(mob.name()).equals(id)) return mob.name();
        return null;
    }

    static @Nullable String description(String id) {
        if (!id.startsWith(PREFIX)) return null;
        for (MobAbility mob : MobAbilities.of(PATHWAY)) if (id(mob.name()).equals(id)) return mob.description();
        return null;
    }
}

package net.lukario.circleofinevitability.item.artifacts.death;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * One thing the Death servant can do on its own (docs: Death Uniqueness). The servant picks among every registered
 * ability by situation: its role, its cooldown, whether the lantern is awake, and canUse. Register with
 * ServantAbilities.register during common setup.
 */
public interface ServantAbility {
    /** What the ability is for; the servant weighs roles by what is happening around it and its owner. */
    enum Role { MELEE, RANGED, GUARD, CONTROL, SUPPORT, ULTIMATE }

    /** snake_case, also the lang key suffix: ability.circle_of_inevitability.death_servant.<id> and .<id>.desc */
    String id();

    /** 9..0 = the Death pathway sequence it comes from; -1 = an extra only the servant has. */
    int sequence();

    Role role();

    /** Ticks before the servant may use it again (half again as long while the lantern is sealed). */
    int cooldownTicks();

    /** True = never used while the lantern is sealed. */
    boolean requiresAwake();

    /** Whether it makes sense right now. target is the servant's current enemy, if any. */
    boolean canUse(DeathServant servant, Player owner, @Nullable LivingEntity target);

    /** Does it. Scale damage and radius by servant.power(). Called on the server only. */
    void use(DeathServant servant, Player owner, @Nullable LivingEntity target);
}

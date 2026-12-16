package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Who the Death servant's Sequence 9 to 5 abilities may touch (ServantAbilitiesLower). Narrower than a player's own
 * Spells.isEnemy, which counts every cow and villager: the servant goes only for what is in the fight. That is its
 * own target, monsters, whatever hunts it or its owner, and whatever its owner struck or was struck by. Never its
 * owner, the owner's side (Spells.isFriend: pets, marionettes, summons, team mates, friends) or itself.
 */
final class LowerFoes {

    private LowerFoes() {}

    static boolean isFoe(DeathServant servant, Player owner, LivingEntity other) {
        if (other == null || other == servant || other == owner || !other.isAlive() || other.isSpectator()) return false;
        if (owner != null) {
            if (Spells.isFriend(owner, other)) return false;
            if (!Spells.isEnemy(owner, other)) return false;                       // hidden, set apart, on their side
        }
        if (other instanceof DeathServant) {
            Player theirs = ((DeathServant) other).owner();
            if (theirs == null || owner == null || Spells.isFriend(owner, theirs)) return false;
        }
        if (other == servant.getTarget() || other == servant.getLastHurtByMob()) return true;
        if (other instanceof Mob hunter && (hunter.getTarget() == servant || owner != null && hunter.getTarget() == owner)) return true;
        if (owner != null && (other == owner.getLastHurtMob() || other == owner.getLastHurtByMob())) return true;
        return other instanceof Enemy && !(other instanceof Player);
    }

    static Predicate<LivingEntity> of(DeathServant servant, Player owner) {
        return other -> isFoe(servant, owner, other);
    }

    static List<LivingEntity> around(DeathServant servant, Player owner, Vec3 center, double radius) {
        List<LivingEntity> foes = new ArrayList<>();
        if (!(servant.level() instanceof ServerLevel sl)) return foes;
        for (LivingEntity one : Spells.livingAround(servant, sl, center, radius)) {
            if (isFoe(servant, owner, one)) foes.add(one);
        }
        return foes;
    }

    /** A target the servant can cast at: a foe, alive, within 'range' of it and in its sight. */
    static boolean aimable(DeathServant servant, Player owner, LivingEntity target, double range) {
        return target != null && isFoe(servant, owner, target) && servant.distanceTo(target) <= range
                && servant.hasLineOfSight(target);
    }

    /** The servant turns on what it casts at, so the pathway's own enemy checks (Gate, Ray) count it too. */
    static void focus(DeathServant servant, LivingEntity target) {
        if (target != null && servant.getTarget() != target) servant.setTarget(target);
        if (target != null) servant.getLookControl().setLookAt(target, 30f, 30f);
    }

    /** True for a monster near the owner that is hunting them. */
    static boolean huntsOwner(LivingEntity one, Player owner) {
        return owner != null && one instanceof Mob mob && mob.getTarget() == owner;
    }
}

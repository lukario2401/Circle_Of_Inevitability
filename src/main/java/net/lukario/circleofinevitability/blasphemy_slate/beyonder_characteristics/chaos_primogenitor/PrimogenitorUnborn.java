package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Unborn;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Chaos Primogenitor, key 7: Unborn (status/Unborn). For ten seconds the enemy they look at grows younger, a sixth smaller and a Sequence
 * weaker every two, until it has not been born yet. An ordinary creature is an egg then, for whoever picks it up (PrimogenitorEggItem). A
 * player is one for three seconds and then has the years back, one step a second. A boss stops halfway, hurt and weak. It breaks off when
 * whoever does it is hurt for 40 meanwhile, or when the target gets 48 blocks away from them. PrimogenitorSin hands the events on.
 */
final class PrimogenitorUnborn {

    static final double RANGE = 32, AWAY = 48;
    static final int STEPS = 5, STEP_TICKS = 40;
    static final float SMALLER = 1 / 6f, WEAKER = 0.15f;
    /** So much damage to the caster breaks it off. */
    static final float BREAKS_AT = 40;
    /** A player: an egg for so long, then so much of their health is missing, and a step comes back every so often. */
    static final int EGG_TICKS = 60, BACK_EVERY = 20;
    static final float PLAYER_LOSES = 0.25f;
    /** A boss, halfway. */
    static final float BOSS_LOSES = 0.1f, BOSS_WEAKER = 0.4f;
    static final int BOSS_WEAK_TICKS = 300;
    private static final String BOSS_WEAK = "chaos_primogenitor_unborn";
    private static final int EGG_SHOWN = 20;

    /** One that is under way, and how much its caster has been hurt since. */
    private static final class Undoing {
        final LivingEntity caster, target;
        float hurt;

        Undoing(LivingEntity caster, LivingEntity target) {
            this.caster = caster;
            this.target = target;
        }

        boolean holds() {
            return caster.isAlive() && !caster.isRemoved() && caster.level() == target.level() && hurt < BREAKS_AT && caster.distanceToSqr(target) <= AWAY * AWAY;
        }
    }

    private static final List<Undoing> UNDER_WAY = new ArrayList<>();

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, RANGE);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Look at an enemy within 32 blocks.");
        if (Unborn.isGoing(target)) return ChaosPrimogenitor.refuse(player, "It is growing younger already.");
        return undo(player, target, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "Nothing takes the years from that one.");
    }

    /** The same on that one, for anyone. False: it is growing younger already. */
    static boolean undo(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Undoing undoing = new Undoing(caster, target);
        boolean began = Unborn.steps(STEPS, STEP_TICKS).smaller(SMALLER).weaker(WEAKER)
                .asLong(one -> undoing.holds())
                .comesBack(EGG_TICKS, BACK_EVERY)
                .onStep((one, step) -> PrimogenitorFxHighest.younger(one, sl, step))
                .onBroken(one -> broken(undoing, sl))
                .onHalfway(one -> halfway(undoing, sl))
                .onUnborn(one -> unborn(undoing, sl))
                .begin(target);
        if (!began) return false;
        UNDER_WAY.add(undoing);
        PrimogenitorFxHighest.unborn(caster, target, sl, STEPS * STEP_TICKS);
        Spells.tell(target, Component.literal("You are growing younger. Hurt " + caster.getName().getString() + " or get 48 blocks away."));
        return true;
    }

    private static void broken(Undoing undoing, ServerLevel sl) {
        UNDER_WAY.remove(undoing);
        PrimogenitorFxHighest.unbornBreaks(undoing.target, sl);
        Spells.tell(undoing.caster, Component.literal("The years come back to " + undoing.target.getName().getString() + "."));
    }

    /** A boss is too old for all of it. */
    private static void halfway(Undoing undoing, ServerLevel sl) {
        UNDER_WAY.remove(undoing);
        LivingEntity boss = undoing.target;
        PrimogenitorFxHighest.unbornBreaks(boss, sl);
        Enfeebled.apply(boss, BOSS_WEAK, BOSS_WEAKER, BOSS_WEAK_TICKS);
        takes(undoing.caster, boss, boss.getMaxHealth() * BOSS_LOSES);
    }

    private static void unborn(Undoing undoing, ServerLevel sl) {
        UNDER_WAY.remove(undoing);
        if (undoing.target instanceof Mob mob) becomesEgg(mob, sl);
        else if (undoing.target instanceof Player player) hides(player, sl);
    }

    /** What was only called up is gone. Everything else lies there as an egg. */
    static void becomesEgg(Mob mob, ServerLevel sl) {
        Vec3 at = mob.position();
        Unborn.end(mob);
        mob.stopRiding();
        mob.ejectPassengers();
        if (Dispel.isConjured(mob)) {
            Dispel.unmake(mob);
            return;
        }
        if (Marionette.isMarionette(mob)) Marionette.release(mob);
        if (MobFriends.isFriendMob(mob)) MobFriends.unfriend(mob);
        ItemStack egg = PrimogenitorEggItem.of(mob);
        if (egg == null) return;
        if (mob.isLeashed()) mob.dropLeash();
        mob.discard();
        PrimogenitorFxHighest.unbornEgg(sl, at, EGG_SHOWN);
        ItemEntity lies = new ItemEntity(sl, at.x, at.y + 0.2, at.z, egg, 0, 0.1, 0);
        lies.setUnlimitedLifetime();
        lies.setDefaultPickUpDelay();
        sl.addFreshEntity(lies);
    }

    /** Three seconds in the shell: nobody reaches them, and they reach nobody. */
    private static void hides(Player player, ServerLevel sl) {
        PrimogenitorFxHighest.unbornEgg(sl, player.position(), EGG_TICKS);
        if (!Exile.banish(player, EGG_TICKS)) return;
        Later.run(sl, EGG_TICKS + 1, () -> {
            if (!player.isAlive() || player.isRemoved()) return;
            player.setHealth(Math.max(1, player.getHealth() - player.getMaxHealth() * PLAYER_LOSES));
            Spells.tell(player, Component.literal("You are born again. The years come back."));
        });
    }

    /** That much of its health is gone, whatever it wears. A third of it is Life, and it is nobody's deed. */
    static void takes(LivingEntity caster, LivingEntity target, float health) {
        float before = target.getHealth();
        Deeds.quietly(() -> Spells.strikeWhole(caster, target, health));
        PrimogenitorLife.taken(caster, target, before - Math.max(0, target.getHealth()));
    }

    /** Somebody was hurt: it counts if they are doing this to anybody. */
    static void hurt(LivingEntity one, float amount) {
        for (Undoing undoing : UNDER_WAY) if (undoing.caster == one) undoing.hurt += amount;
    }

    /** What ended without a word (a death, a logout) is off the list. */
    static void second() {
        UNDER_WAY.removeIf(undoing -> !Unborn.isGoing(undoing.target));
    }

    static void stops() { UNDER_WAY.clear(); }

    private PrimogenitorUnborn() {}
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Disordered;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Worm of Spirit: a piece of you in a puppet. It can use your abilities (PuppetPowers). When it dies, you feel it. */
final class WormOfSpirit {

    static final int GONE = 1200, MAD = 200, MANY = 6;
    static final double REACH = 24;
    static final float HURTS = 1 / 20f;

    /** When worms of somebody died. */
    private static final Map<UUID, Deque<Long>> DEAD = new HashMap<>();

    private WormOfSpirit() {}

    static boolean has(@Nullable LivingEntity puppet) { return puppet instanceof Mob mob && Puppets.is(mob) && mob.getPersistentData().getBooleanOr(Puppets.WORM, false); }

    static int all(LivingEntity you) {
        int sequence = FoolPathway.sequenceOf(you);
        return sequence > 4 ? 0 : sequence == 4 ? 4 : sequence == 3 ? 8 : 20;
    }

    static int free(LivingEntity you) {
        int out = (int) Puppets.of(you).stream().filter(WormOfSpirit::has).count();
        return Math.max(0, all(you) - out - dead(you).size());
    }

    private static Deque<Long> dead(LivingEntity you) {
        Deque<Long> all = DEAD.computeIfAbsent(you.getUUID(), id -> new ArrayDeque<>());
        long now = you.level().getServer().getTickCount();
        while (!all.isEmpty() && now - all.peekFirst() >= GONE) all.removeFirst();
        return all;
    }

    /** Into the puppet you look at, or the nearest that has none. One that has a worm gives it back. */
    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Mob puppet = Puppets.aimed(player, sl, REACH);
        if (has(puppet)) {
            puppet.getPersistentData().remove(Puppets.WORM);
            Eyes.only(player).clear(puppet, FoolPathway.tag("worm", puppet));
            Puppets.strong(player, puppet);
            shows(player);
            return AbilityWheel.Result.FREE;
        }
        if (puppet == null) for (Mob one : Puppets.near(player, REACH)) if (!has(one)) {
            puppet = one;
            break;
        }
        if (puppet == null) return FoolPathway.refuse(player, "No puppet near you needs a worm");
        if (free(player) <= 0) return FoolPathway.refuse(player, "All your worms are out");
        gives(player, sl, puppet);
        return AbilityWheel.Result.DONE;
    }

    static void gives(LivingEntity you, ServerLevel sl, Mob puppet) {
        ThreadsFx.wormGoesIn(Eyes.all(sl), you, puppet);
        puppet.getPersistentData().putBoolean(Puppets.WORM, true);
        Later.run(sl, ThreadsFx.WORM_IN, () -> {
            if (puppet.isAlive()) Puppets.strong(you, puppet);
            if (you instanceof ServerPlayer player) shows(player);
        });
    }

    static void shows(ServerPlayer you) {
        if (all(you) > 0 && Puppets.count(you) > 0) FoolHud.worms(you, free(you), all(you));
        else FoolHud.hideWorms(you);
    }

    /** From Sequence 2 on a puppet that has one gets up again, once. */
    static boolean getsUp(Mob puppet) {
        LivingEntity you = Puppets.master(puppet);
        if (you == null || !has(puppet) || FoolPathway.sequenceOf(you) > 2 || puppet.getPersistentData().getBooleanOr("fool_got_up", false)) return false;
        puppet.getPersistentData().putBoolean("fool_got_up", true);
        puppet.setHealth(puppet.getMaxHealth() / 2);
        puppet.clearFire();
        ThreadsFx.rises(Eyes.all((ServerLevel) puppet.level()), puppet, FoolPathway.tag("rises", puppet));
        return true;
    }

    /** The puppet is dead, and the worm with it. */
    static void died(LivingEntity you, Mob puppet, ServerLevel sl) {
        if (!has(puppet)) return;
        puppet.getPersistentData().remove(Puppets.WORM);
        ThreadsFx.wormDies(Eyes.all(sl), puppet.position());
        Deque<Long> dead = dead(you);
        dead.addLast((long) you.level().getServer().getTickCount());
        if (you.isAlive() && !(you instanceof Player player && player.isCreative())) you.setHealth(Math.max(1, you.getHealth() - you.getMaxHealth() * HURTS));
        if (dead.size() == MANY + 1) Disordered.apply(you, null, MAD, "fool_worms");
        if (you instanceof ServerPlayer player) shows(player);
    }

    static void tick(ServerPlayer you) { if (you.tickCount % 40 == 0 && FoolPathway.isFool(you, 4)) shows(you); }

    static void stops() { DEAD.clear(); }
}

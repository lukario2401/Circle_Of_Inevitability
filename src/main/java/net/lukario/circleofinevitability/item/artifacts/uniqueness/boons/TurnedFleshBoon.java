package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

import java.util.Comparator;

/**
 * Turned Flesh (from mode 'fromMode'): a hostile mob within 'radius' that the wielder has put to sleep (status/Slumber,
 * All Things Rest) or drowsed to 'drowse' stacks (EternalSlumberBoon) grows tentacles of its own for 'ticks'. Every
 * second they lash the nearest other hostile mob within 'reach' of it for 'damage', as its blow, so its allies turn on
 * it. Not bosses. The same mob is turned again only 'againTicks' after its tentacles are gone.
 */
public final class TurnedFleshBoon implements UniquenessBoon {
    static final String UNTIL = "circle_of_inevitability_turned_until", BY = "circle_of_inevitability_turned_by",
            TAG = "circle_of_inevitability_turned_tag", AGAIN = "circle_of_inevitability_turned_again";

    private final int fromMode, ticks, drowse, againTicks;
    private final double radius, reach;
    private final float damage;

    public TurnedFleshBoon(int fromMode, int drowse, double radius, int ticks, double reach, float damage, int againTicks) {
        this.fromMode = fromMode;
        this.drowse = drowse;
        this.radius = radius;
        this.ticks = ticks;
        this.reach = reach;
        this.damage = damage;
        this.againTicks = againTicks;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Turned Flesh: a hostile mob you have put to sleep, or drowsed " + drowse + " times, grows tentacles of its own "
                + "and whips its allies for " + ticks / 20 + " s (" + NightTendrilsBoon.hearts(damage) + " hearts a lash). Not bosses.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        long now = level.getGameTime();
        String owner = player.getStringUUID();
        // the turned ones lash, or their time is up
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius * 2),
                m -> owner.equals(m.getPersistentData().getStringOr(BY, "")))) {
            if (!Timers.of(mob.getPersistentData(), now).active(UNTIL)) end(level, mob, now);
            else whip(level, player, mob);
        }
        // new ones
        for (LivingEntity e : Spells.enemiesAround(player, level, player.position(), radius)) {
            if (!(e instanceof Mob mob) || !(mob instanceof Enemy) || Spells.isBoss(mob)) continue;
            CompoundTag data = mob.getPersistentData();
            if (!data.getStringOr(BY, "").isEmpty() || data.getLongOr(AGAIN, 0L) > now) continue;
            boolean drowsy = data.getIntOr(EternalSlumberBoon.STACKS, 0) >= drowse
                    && now - data.getLongOr(EternalSlumberBoon.AT, 0L) <= 20 * 10;
            if (!Slumber.isAsleep(mob) && !drowsy) continue;
            String tag = "unlit_turned_" + mob.getId() + "_" + now;
            data.putString(BY, owner);
            data.putString(TAG, tag);
            Timers.of(data, now).start(UNTIL, ticks);
            Tentacles.grow(level, mob, 4, ticks + 10, tag, .45f * Math.max(.6f, mob.getBbHeight() / 1.8f));
        }
    }

    /** One lash at the nearest other hostile mob within reach that it can see. */
    private void whip(ServerLevel level, ServerPlayer player, Mob mob) {
        LivingEntity target = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(reach),
                        other -> other != mob && other.isAlive() && other instanceof Enemy && !Spells.isFriend(player, other)
                                && mob.distanceToSqr(other) <= reach * reach && mob.hasLineOfSight(other))
                .stream().min(Comparator.<Mob>comparingDouble(mob::distanceToSqr).thenComparingInt(Entity::getId)).orElse(null);
        if (target == null) return;
        Tentacles.lash(level, mob, target, damage, mob.getRandom().nextInt(4));
    }

    private void end(ServerLevel level, Mob mob, long now) {
        CompoundTag data = mob.getPersistentData();
        Tentacles.retract(level, mob, data.getStringOr(TAG, ""));
        data.remove(BY);
        data.remove(TAG);
        Timers.of(data, now).clear(UNTIL);
        data.putLong(AGAIN, now + againTicks);
    }
}

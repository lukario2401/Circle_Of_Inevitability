package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Comparator;
import java.util.List;

/**
 * Night's Tendrils: in the dark (Tentacles.inDark) 'count' shadow tentacles (by mode) grow out of the wielder's back
 * and stay there, and every second they lash the nearest hostile mobs within 'range': one lash a second for two
 * tentacles, two for four. Each lash is the wielder's own blow of 'damage' (their might counts). In the light, hidden
 * (Concealment) or put away, the tentacles sink back in.
 */
public final class NightTendrilsBoon implements UniquenessBoon {
    static final String TAG = "tendrils_tag", UNTIL = "tendrils_until", COUNT = "tendrils_count";
    /** How long one growth of the tentacles is shown; they are grown again a second before it ends. */
    private static final int SHOWN = 20 * 60;
    /** Ticks between the lashes of one second. */
    private static final int STAGGER = 8;

    private final int[] count;
    private final float[] damage;
    private final double[] range;

    public NightTendrilsBoon(int[] count, float[] damage, double[] range) {
        this.count = count;
        this.damage = damage;
        this.range = range;
    }

    @Override
    public Component describe() {
        return Component.literal("Night's Tendrils: in the dark " + count[0] + " shadow tentacles (Active " + count[count.length - 1]
                + ") grow from your back and lash the nearest hostile mobs within " + (int) range[0] + " blocks (Active "
                + (int) range[range.length - 1] + "), " + lashes(count[0]) + " lash a second (Active " + lashes(count[count.length - 1])
                + ") of " + hearts(damage[0]) + " hearts (Active " + hearts(damage[damage.length - 1]) + "), as your own blow.");
    }

    static int lashes(int tentacles) {
        return Math.max(1, tentacles / 2);
    }

    static String hearts(float damage) {
        float h = damage / 2;
        return h == Math.round(h) ? String.valueOf(Math.round(h)) : String.valueOf(h);
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        if (!Tentacles.inDark(player) || Concealment.isHidden(player)) {
            putAway(w);
            return;
        }
        int tentacles = w.at(count);
        show(w, tentacles);
        double reach = w.at(range);
        List<LivingEntity> targets = w.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach),
                        e -> TentacleCombat.hostile(player, e) && player.distanceToSqr(e) <= reach * reach && player.hasLineOfSight(e))
                .stream().sorted(Comparator.<LivingEntity>comparingDouble(player::distanceToSqr).thenComparingInt(Entity::getId)).toList();
        int lashes = Math.min(lashes(tentacles), targets.size());
        float hit = w.at(damage);
        for (int i = 0; i < lashes; i++) {
            LivingEntity target = targets.get(i);
            int index = i % Math.max(1, tentacles);
            Later.run(w.level(), 2 + i * STAGGER, () -> {
                if (!player.isAlive() || !target.isAlive() || target.level() != player.level() || Concealment.isHidden(player)
                        || player.distanceToSqr(target) > (reach + 1) * (reach + 1)) return;
                Tentacles.lash(w, target, hit, index, true);
            });
        }
    }

    @Override
    public void idle(Wielder w) {
        putAway(w);
    }

    /** The tentacles stand out of the back: grown again when their time is nearly up or their number changed. */
    private static void show(Wielder w, int tentacles) {
        CompoundTag state = w.state();
        ServerLevel level = w.level();
        long now = level.getGameTime();
        String tag = state.getStringOr(TAG, "");
        if (!tag.isEmpty() && now < state.getLongOr(UNTIL, 0L) - 20 && state.getIntOr(COUNT, 0) == tentacles) return;
        if (!tag.isEmpty()) Tentacles.retract(level, w.player(), tag);
        tag = "unlit_tendrils_" + w.player().getId() + "_" + now;
        Tentacles.grow(level, w.player(), tentacles, SHOWN, tag, .5f);
        state.putString(TAG, tag);
        state.putLong(UNTIL, now + SHOWN);
        state.putInt(COUNT, tentacles);
    }

    private static void putAway(Wielder w) {
        CompoundTag state = w.state();
        String tag = state.getStringOr(TAG, "");
        if (tag.isEmpty()) return;
        Tentacles.retract(w.level(), w.player(), tag);
        state.remove(TAG);
        state.remove(UNTIL);
        state.remove(COUNT);
    }
}

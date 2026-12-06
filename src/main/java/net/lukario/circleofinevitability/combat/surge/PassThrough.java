package net.lukario.circleofinevitability.combat.surge;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Damage to whatever a fast body passes through: everything whose box the mover's box swept over between two spots
 * this tick, each victim at most once per 'cooldown' ticks. Keep one PassThrough per mover (it remembers who it hit).
 *
 *   PassThrough hits = new PassThrough(10);                              // a victim is hit at most every 0.5 s
 *   List<LivingEntity> hit = hits.sweep(player, from, player.position(), 6f, .3);   // 6 damage, box grown by 0.3
 *
 * Only enemies (Spells.isEnemy) are hit; the damage counts as the mover's attack (so their damage bonuses apply).
 */
public final class PassThrough {
    private final int cooldown;
    private final Map<UUID, Long> lastHit = new HashMap<>();

    public PassThrough(int cooldownTicks) {
        this.cooldown = Math.max(1, cooldownTicks);
    }

    /** Hits everything 'mover' passed through going from 'from' to 'to'. Returns who was hit. */
    public List<LivingEntity> sweep(LivingEntity mover, Vec3 from, Vec3 to, float damage, double grow) {
        List<LivingEntity> hit = new ArrayList<>();
        if (!(mover.level() instanceof ServerLevel level) || damage <= 0) return hit;
        Vec3 offset = to.subtract(mover.position());               // the box where it stands now, moved along the path
        AABB now = mover.getBoundingBox().move(offset).inflate(grow);
        AABB before = now.move(from.subtract(to));
        AABB swept = now.minmax(before);
        long time = level.getGameTime();
        lastHit.values().removeIf(t -> time - t > cooldown * 4L);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, swept,
                e -> e != mover && e.isAlive() && Spells.isEnemy(mover, e))) {
            if (!crosses(victim.getBoundingBox(), from, to, mover, grow)) continue;
            Long last = lastHit.get(victim.getUUID());
            if (last != null && time - last < cooldown) continue;
            lastHit.put(victim.getUUID(), time);
            var source = mover instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().mobAttack(mover);
            int invulnerable = victim.invulnerableTime;
            victim.invulnerableTime = 0;                          // a fresh blow, even right after another one
            if (victim.hurtServer(level, source, damage)) hit.add(victim);
            else victim.invulnerableTime = invulnerable;
        }
        return hit;
    }

    /** True when the mover's box, carried along from..to, touches 'box' (checked at a few spots along the path). */
    private static boolean crosses(AABB box, Vec3 from, Vec3 to, LivingEntity mover, double grow) {
        double half = mover.getBbWidth() / 2 + grow;
        double height = mover.getBbHeight();
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) / Math.max(.25, half)));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            AABB body = new AABB(at.x - half, at.y - grow, at.z - half, at.x + half, at.y + height + grow, at.z + half);
            if (body.intersects(box)) return true;
        }
        return false;
    }

    /** Forget everyone hit (a new run). */
    public void clear() {
        lastHit.clear();
    }
}

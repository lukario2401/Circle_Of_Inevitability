package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.DragUnder;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Comparator;

/**
 * Grasping Dark: every second, tentacles rise out of the dark ground under up to 'perSecond' hostile mobs within
 * 'radius' (by mode) and hold them where they stand for 'holdTicks'. Slumbering, only ground of light 6 or less gives
 * them up; from mode 'dragFrom' the wielder carries the night with them, so any ground will do, and the tentacles drag
 * what they seize under the ground and crush it there (combat/DragUnder, 'dragDamage' in all, the wielder's kill).
 * The same mob is seized again only after 'againTicks' (by mode).
 */
public final class GraspingDarkBoon implements UniquenessBoon {
    /** On the mob: the game time from which it can be seized again. */
    public static final String READY = "circle_of_inevitability_grasp_ready";

    private final double[] radius;
    private final int holdTicks, dragFrom, perSecond;
    private final int[] againTicks;
    private final DragUnder drag;

    public GraspingDarkBoon(double[] radius, int holdTicks, int[] againTicks, int perSecond, int dragFrom, float dragDamage) {
        this.radius = radius;
        this.holdTicks = holdTicks;
        this.againTicks = againTicks;
        this.perSecond = perSecond;
        this.dragFrom = dragFrom;
        this.drag = DragUnder.of(dragDamage).arms(0).sink(12).hold(30);
    }

    @Override
    public Component describe() {
        return Component.literal("Grasping Dark: tentacles rise from the dark ground under hostile mobs within " + (int) radius[0]
                + " blocks (Active " + (int) radius[radius.length - 1] + ") and hold them " + holdTicks / 20 + " s. Active: any ground "
                + "will do, and they drag what they seize under and crush it (" + NightTendrilsBoon.hearts(drag.damage()) + " hearts).");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        long now = level.getGameTime();
        boolean dragging = w.corruptionLevel() >= dragFrom;
        double r = w.at(radius);
        var targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(r),
                        e -> TentacleCombat.hostile(player, e) && player.distanceToSqr(e) <= r * r
                                && e.getPersistentData().getLongOr(READY, 0L) <= now && !DragUnder.isDragging(e))
                .stream().sorted(Comparator.<LivingEntity>comparingDouble(player::distanceToSqr).thenComparingInt(Entity::getId)).toList();
        int seized = 0;
        for (LivingEntity target : targets) {
            if (seized >= perSecond) break;
            if (!dragging && !Tentacles.darkGround(level, target)) continue;
            seized++;
            target.getPersistentData().putLong(READY, now + w.at(againTicks));
            double ring = target.getBbWidth() / 2 + .45;
            if (dragging && drag.drag(player, target)) {
                Tentacles.fromGround(level, target.position(), ring, 5, drag.totalTicks());
                continue;
            }
            Root.apply(target, holdTicks, RootRestriction.MOVE, RootRestriction.JUMP);
            Tentacles.fromGround(level, target.position(), ring, 4, holdTicks);
        }
    }
}

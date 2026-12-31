package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Air Bullet: a snap of the fingers. From a small one to coastal artillery, and nobody can see air. */
final class AirBullet {

    static final int NOTICES = 4;
    static final double BURST = 3, WIDE = 2.5, STEP = 2.5;

    /** How strong, from Sequence 3 on: its part of the damage and of the price, and how hard it pushes. */
    record Strength(String id, String name, String says, float damage, double price, double push) {}

    static final List<Strength> STRENGTHS = List.of(new Strength("push", "A push", "It hurts nobody and throws them 8 blocks back. Half the price.", 0, .5, 1.6),
            new Strength("light", "Light", "Half of the damage for half of the price.", .5f, .5, .4),
            new Strength("full", "Full", "As it is.", 1, 1, .6),
            new Strength("heavy", "Everything", "Half as much damage again for twice the price.", 1.5f, 2, .9));

    private AirBullet() {}

    static Strength strength(LivingEntity you) {
        if (you instanceof Player player && FoolPathway.sequenceOf(you) <= 3) for (Strength one : STRENGTHS) if (one.id.equals(Kept.chosen(player, "air_bullet", "full"))) return one;
        return STRENGTHS.get(2);
    }

    static void choose(ServerPlayer player) {
        boolean may = FoolPathway.sequenceOf(player) <= 3;
        AbilityList list = AbilityList.create("fool_bullet").title("How strong?").hint(may ? "" : "From Sequence 3 on");
        for (Strength one : STRENGTHS) list.row(FoolPathway.icon("air_bullet"), one.name, may ? "" : "Sequence 3").description(one.says).locked(!may).marked(one == strength(player));
        list.onPick((you, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0) Kept.choose(you, "air_bullet", STRENGTHS.get(picks.getFirst()).id); }).open(player);
    }

    static int price(Player player, double price) { return (int) Math.round(FoolPathway.price(player, "air_bullet", price) * strength(player).price); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        snaps(player, sl, strength(player));
        return AbilityWheel.Result.DONE;
    }

    static double reach(LivingEntity you) { return FoolGrowth.BULLET_REACH.at(FoolPathway.sequenceOf(you)); }

    static void snaps(LivingEntity you, ServerLevel sl, Strength strength) {
        int sequence = FoolPathway.sequenceOf(you);
        Vec3 from = you.getEyePosition().add(Spells.rightOf(you).scale(.3)).add(0, -.2, 0);
        if (sequence == 0) {                                                                            // one snap, and everybody in sight gets one of their own
            List<LivingEntity> seen = Spells.enemiesInSight(you, sl, reach(you), 80);
            seen.removeIf(one -> FoolPathway.onlyLivesHere(you, one));
            if (!seen.isEmpty()) {
                for (LivingEntity one : seen) beside(you, sl, one, strength, sequence);
                return;
            }
        } else if (sequence == 1 && Spells.aimEnemy(you, sl, reach(you)) instanceof LivingEntity target) {
            beside(you, sl, target, strength, sequence);
            return;
        }
        GraftFx.snap(Eyes.all(sl), from, you.getLookAngle());
        Later.run(sl, NOTICES - 3, () -> flies(you, sl, from, Spells.aimFrom(you, sl, from, reach(you)), reach(you), strength, sequence, 0, new HashSet<>()));
    }

    /** It starts one step away from its target, on the side it is not looking at. */
    static void at(LivingEntity you, ServerLevel sl, LivingEntity target) { beside(you, sl, target, STRENGTHS.get(2), FoolPathway.sequenceOf(you)); }

    private static void beside(LivingEntity you, ServerLevel sl, LivingEntity target, Strength strength, int sequence) {
        Vec3 body = target.getBoundingBox().getCenter(), from = body.subtract(Spells.flatLook(target).scale(STEP));
        GraftFx.snap(Eyes.all(sl), from, body.subtract(from).normalize());
        Later.run(sl, 1, () -> flies(you, sl, from, body.subtract(from).normalize(), 24, strength, sequence, 0, new HashSet<>()));
    }

    private static void flies(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 way, double left, Strength strength, int sequence, int bounced, Set<LivingEntity> met) {
        if (!you.isAlive() || you.level() != sl) return;
        Eyes all = Eyes.all(sl);
        GraftFx.Shot shot = GraftFx.Shot.of(sequence);
        BlockHitResult wall = sl.clip(new ClipContext(from, from.add(way.scale(left)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you));
        Vec3 end = wall.getLocation();
        double wide = sequence <= 3 ? WIDE : .35, blocks = Math.max(.5, from.distanceTo(end));
        List<LivingEntity> hit = new ArrayList<>(Spells.enemiesOnLine(you, sl, from, end, wide));
        hit.removeAll(met);
        hit.sort(Comparator.comparingDouble(one -> one.distanceToSqr(from)));
        int most = sequence <= 3 ? 99 : sequence <= 6 && sequence != 4 ? 2 : 1;                         // through the first into the next
        if (hit.size() > most) hit = hit.subList(0, most);
        if (hit.size() == most) blocks = Math.min(blocks, from.distanceTo(hit.getLast().getBoundingBox().getCenter()));
        GraftFx.shoots(all, from, way, blocks, shot);
        for (LivingEntity one : hit) {
            met.add(one);
            Later.run(sl, shot.ticks(from.distanceTo(one.getBoundingBox().getCenter())), () -> lands(you, sl, one, way, strength, sequence, shot, met));
        }
        double flown = blocks, rest = left - flown;
        if (hit.size() == most && sequence > 2) return;
        if (wall.getType() == HitResult.Type.MISS) return;
        Later.run(sl, shot.ticks(flown), () -> {
            if (sequence > 2 || bounced >= 2) {
                GraftFx.hits(all, end, way, shot);
                if (sequence == 4) bursts(you, sl, end, null, strength, sequence, met);
                return;
            }
            Vec3 out = Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()), back = end.add(out.scale(.4));
            GraftFx.bounces(all, end, out);
            List<LivingEntity> others = FoolPathway.foes(you, sl, back, 32);                             // and each time it finds another enemy
            others.removeAll(met);
            others.removeIf(one -> !Spells.clearLine(you, sl, back, one.getBoundingBox().getCenter()));
            LivingEntity next = Spells.nearest(others, back);
            Vec3 turned = next != null ? next.getBoundingBox().getCenter().subtract(back).normalize() : way.subtract(out.scale(2 * way.dot(out)));
            flies(you, sl, back, turned, Math.max(24, rest), strength, sequence, bounced + 1, met);
        });
    }

    private static void lands(LivingEntity you, ServerLevel sl, LivingEntity one, Vec3 way, Strength strength, int sequence, GraftFx.Shot shot, Set<LivingEntity> met) {
        if (!one.isAlive() || one.level() != sl) return;
        GraftFx.hits(Eyes.all(sl), one.getBoundingBox().getCenter(), way, shot);
        if (sequence <= 5 && one.isBlocking()) {
            ItemStack shield = one.getUseItem();
            one.stopUsingItem();
            if (one instanceof Player player) player.getCooldowns().addCooldown(shield, 100);
        }
        FoolPathway.strike(you, one, FoolGrowth.BULLET.floatAt(sequence) * strength.damage, FoolPathway.How.PLAIN);
        if (strength.damage == 0 || sequence <= 5) Spells.push(one, one.position().subtract(way), Math.max(sequence <= 5 ? .8 : 0, strength.push), .25);
        if (sequence == 4) bursts(you, sl, one.position(), one, strength, sequence, met);
    }

    private static void bursts(LivingEntity you, ServerLevel sl, Vec3 at, @Nullable LivingEntity not, Strength strength, int sequence, Set<LivingEntity> met) {
        for (LivingEntity one : FoolPathway.foes(you, sl, at, BURST)) if (one != not && met.add(one)) FoolPathway.strike(you, one, FoolGrowth.BULLET.floatAt(sequence) * strength.damage, FoolPathway.How.PLAIN);
    }
}

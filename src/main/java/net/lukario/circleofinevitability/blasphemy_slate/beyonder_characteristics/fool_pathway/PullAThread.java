package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Pull a Thread: the direct attack of Puppetry. Its own arm strikes it, and no armour helps. What a Sequence adds is one line in hits(...). */
final class PullAThread {

    static final double REACH = 24, KNOT = 6, APART = 4, HANDFUL = 10;
    static final int KNOTTED = 80, NO_ARMS = 40, MANY = 8, BREAKS = 10;
    static final double THROWS = 1.45;

    private PullAThread() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FoolPathway.grownReach(player, 5, REACH));
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        pulls(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    static void pulls(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = FoolPathway.sequenceOf(you);
        List<LivingEntity> all = new ArrayList<>(List.of(target));
        if (sequence <= 2) for (LivingEntity one : FoolPathway.foes(you, sl, target.position(), HANDFUL)) if (!all.contains(one) && all.size() < MANY) all.add(one);
        LivingEntity knot = sequence <= 4 ? FoolPathway.nextTo(you, target, sl, KNOT) : null;
        if (knot != null) {
            ThreadsFx.knots(Eyes.all(sl), target, knot);
            if (!all.contains(knot)) all.add(knot);
        }
        float yaw = you.getYRot();
        Vec3 way = you.getLookAngle();
        for (LivingEntity one : all) {
            if (one != knot) ThreadsFx.pulls(Eyes.all(sl), one, you);
            if (sequence == 0) ThreadsFx.cuts(Eyes.all(sl), one);
            else if (sequence <= 3) ThreadsFx.throwsThem(Eyes.all(sl), one, yaw);
            Later.run(sl, ThreadsFx.PULLED, () -> { if (one.isAlive() && you.isAlive() && one.level() == sl) hits(you, sl, one, sequence); });
            if (sequence <= 3) Later.run(sl, ThreadsFx.THROWN, () -> {                                    // it flies where you look
                if (one.isAlive() && !Spells.cannotBeMoved(one)) {
                    one.setDeltaMovement(way.x * THROWS, Math.max(.35, way.y * THROWS), way.z * THROWS);
                    one.hurtMarked = true;
                }
            });
        }
        if (knot != null) Later.repeat(sl, 2, KNOTTED, tick -> ties(target, knot));
    }

    private static void hits(LivingEntity you, ServerLevel sl, LivingEntity target, int sequence) {
        float damage = FoolGrowth.PULLS.floatAt(sequence);
        if (sequence <= 1 && deadThreads(target)) damage *= 4 / 3f;                                      // its own boots, bow and shield turn on it
        boolean before = TakeThreads.pulling;
        TakeThreads.pulling = true;
        try {
            FoolPathway.strike(you, target, damage, FoolPathway.How.TRUE);
        } finally {
            TakeThreads.pulling = before;
        }
        target.stopUsingItem();
        Intentions.breakOff(target, sl, BREAKS);
        if (sequence > 0 || !target.isAlive()) return;
        if (FoolPathway.great(target)) {                                                                  // cut: nobody lifts an arm that hangs on nothing
            int ticks = FoolPathway.holdFor(target, "cut", NO_ARMS);
            if (ticks > 0) Root.applyOwned(target, "fool_cut", ticks, Set.of(RootRestriction.ATTACK));
        } else if (target instanceof Mob) Spells.execute(you, target);
    }

    /** Leather, wood, bone and string were alive once. */
    static boolean wasAlive(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof ShieldItem || stack.getItem() instanceof FishingRodItem
                || name(stack).startsWith("leather_") || name(stack).startsWith("wooden_") || name(stack).startsWith("bone") || name(stack).equals("stick"));
    }

    private static String name(ItemStack stack) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(); }

    static boolean deadThreads(LivingEntity who) {
        for (EquipmentSlot slot : EquipmentSlot.values()) if (wasAlive(who.getItemBySlot(slot))) return true;
        return false;
    }

    /** The two cannot get more than four blocks apart. */
    private static boolean ties(LivingEntity one, LivingEntity other) {
        if (!one.isAlive() || !other.isAlive() || one.level() != other.level()) return false;
        Vec3 between = other.position().subtract(one.position());
        if (between.length() > APART) {
            Vec3 pull = between.normalize().scale(Math.min(.8, (between.length() - APART) * .35));
            if (!Spells.cannotBeMoved(one)) one.push(pull);
            if (!Spells.cannotBeMoved(other)) other.push(pull.reverse());
            one.hurtMarked = other.hurtMarked = true;
        }
        return true;
    }
}

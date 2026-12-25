package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HeldShield;
import net.lukario.circleofinevitability.combat.MobLoot;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Key 1, Villain (Sequence 9): Intimidate, Merciless, Human Shield, Shakedown, Exit. All of it turns on one word, Cowed: whoever is afraid
 * of a villain does a quarter less damage to them, and this key does more to it.
 * Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
final class PrimogenitorVillain implements PrimogenitorPart {

    // Cowed
    static final int COWED_TICKS = 160;
    /** What a Cowed one's damage to its villain is multiplied by. */
    static final float COWED_DAMAGE = 0.75f;
    private static final String COWED = "chaos_primogenitor_cowed";

    // Plants know a Gardener
    static final double PLANTS_SEE = 24;
    private static final int STILL_TICKS = 30;
    private static final Identifier STILL_ID = Physique.id("chaos_primogenitor_still");
    /** Creatures born of trees and plants. One line here adds another. */
    static final List<Predicate<LivingEntity>> PLANTS = new ArrayList<>(List.of(one -> one instanceof Creaking));

    // Intimidate
    static final double INTIMIDATE_RANGE = 10, INTIMIDATE_ANGLE = 60;
    static final int RUN_TICKS = 60;
    /** Whoever has less than this share of the villain's health runs. */
    static final float WEAK = 0.5f;
    private static final double STEP_BACK = 0.45;

    // Merciless
    static final double ARM = 3, LUNGE = 4, WITNESSES = 12;
    static final float MERCILESS = 4, MERCILESS_HARD = 8;
    static final int DOWN_TICKS = 20;

    // Human Shield
    static final double GRAB = 3, GRAB_ANGLE = 35, THROWN = 8;
    static final int SHIELD_TICKS = 80, PLAYER_TEARS_FREE = 40;
    static final float THROWN_DAMAGE = 5;

    // Shakedown
    static final double SHAKEDOWN_RANGE = 5;
    static final long SHAKEDOWN_WAIT = 24000, SHAKEDOWN_PLAYER_WAIT = 1200;
    static final int EMERALDS_LEAST = 2, EMERALDS_MOST = 5;
    private static final String SHAKEN = "chaos_primogenitor_shaken";

    // Exit
    static final int EXIT_BLOCKS = 8, EXIT_UNSEEN = 40, EXIT_BONUS = 100;
    private static final int EXIT_FALL_GUARD = 40;
    /** It never leads further down than this. */
    private static final double EXIT_DROP = 3, DROP_STEP = 0.25;

    /** Who has just made an exit, and until when their next Merciless is a hard one. */
    private static final Map<UUID, Long> EXITED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Creakings that stand still before a Gardener, and until when. */
    private static final Map<LivingEntity, Long> STILL = new HashMap<>();

    // =========================
    // Cowed
    // =========================

    /** Is this one afraid of them? Then it does a quarter less damage to them. Plants (Creakings) are at the sight of a Gardener. */
    static boolean isCowed(LivingEntity target, LivingEntity villain) {
        return Marks.count(target, villain, COWED) > 0 || knowsGardener(target, villain);
    }

    /** Afraid for so long; a boss for half of it. Never makes it shorter. */
    static void cow(LivingEntity villain, LivingEntity target, ServerLevel sl, int ticks) {
        int lasts = Spells.isBoss(target) ? ticks / 2 : ticks;
        if (lasts <= 0 || !target.isAlive() || Marks.ticksLeft(target, villain, COWED) >= lasts) return;
        Marks.add(target, villain, COWED, 1, lasts);
        PrimogenitorFx.cowed(target, sl, lasts);
    }

    static boolean isPlant(LivingEntity one) {
        for (Predicate<LivingEntity> plant : PLANTS) if (plant.test(one)) return true;
        return false;
    }

    /** A creature of wood and leaves, and a Gardener it can see. */
    private static boolean knowsGardener(LivingEntity target, LivingEntity villain) {
        return isPlant(target) && target.level() == villain.level() && target.distanceToSqr(villain) <= PLANTS_SEE * PLANTS_SEE
                && ChaosPrimogenitor.isPrimogenitor(villain, ChaosPrimogenitor.GARDENER) && target.hasLineOfSight(villain);
    }

    /** Whoever is afraid of you hits you with a quarter less behind it. */
    @Override public void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity by && by != event.getEntity() && isCowed(by, event.getEntity()))
            event.setAmount(event.getAmount() * COWED_DAMAGE);
    }

    /** A Creaking stands still before a Gardener. */
    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (!ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.GARDENER) || player.isSpectator()) return;
        for (Creaking one : sl.getEntitiesOfClass(Creaking.class, player.getBoundingBox().inflate(PLANTS_SEE), one -> knowsGardener(one, player))) {
            Physique.keep(one, Attributes.MOVEMENT_SPEED, STILL_ID, -1, Operation.ADD_MULTIPLIED_TOTAL, true);
            one.getNavigation().stop();
            STILL.put(one, sl.getGameTime() + STILL_TICKS);
        }
    }

    @Override public void serverTick(long time) {
        if (STILL.isEmpty() || time % 5 != 0) return;
        STILL.entrySet().removeIf(entry -> {
            if (entry.getValue() > entry.getKey().level().getGameTime() && !entry.getKey().isRemoved()) return false;
            Physique.remove(entry.getKey(), Attributes.MOVEMENT_SPEED, STILL_ID);
            return true;
        });
    }

    // =========================
    // Intimidate
    // =========================

    static AbilityWheel.Result intimidate(ServerPlayer player, ServerLevel sl) {
        return frighten(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "There is nobody to glare at.");
    }

    /** Intimidate, for anyone who can cast it: a mob too. False: there was nobody. */
    static boolean frighten(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> seen = Spells.enemiesInSight(caster, sl, INTIMIDATE_RANGE, INTIMIDATE_ANGLE);
        if (seen.isEmpty()) return false;
        PrimogenitorFx.intimidate(caster, sl, INTIMIDATE_RANGE);
        for (LivingEntity one : seen) {
            cow(caster, one, sl, COWED_TICKS);
            Spells.push(one, caster.position(), STEP_BACK, 0.05);
            if (!Spells.isGreat(one) && one.getHealth() < caster.getHealth() * WEAK) Fear.apply(one, caster, RUN_TICKS);
        }
        return true;
    }

    // =========================
    // Merciless
    // =========================

    static AbilityWheel.Result merciless(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ARM + lunge(player));
        if (target == null) target = nearest(player, sl, ARM);
        return target != null && strikeAt(player, target, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "Nobody is close enough.");
    }

    /** Merciless on that target, who is near enough already or within the lunge. */
    static boolean strikeAt(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Spells.distanceToBody(target, caster.getEyePosition()) > ARM + lunge(caster) + 0.5) return false;
        Long exited = EXITED.remove(caster.getUUID());
        boolean hard = isCowed(target, caster) || exited != null && exited >= sl.getGameTime();
        Concealment.reveal(caster);
        closeIn(caster, target);
        PrimogenitorFx.merciless(caster, target, sl, hard);
        ChaosPrimogenitor.strike(caster, target, (hard ? MERCILESS_HARD : MERCILESS) * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.VILLAIN));
        if (!target.isAlive()) everyoneSaw(caster, target, sl);
        else if (hard) Root.apply(target, Spells.holdLength(target, DOWN_TICKS), RootRestriction.EVERYTHING);
        return true;
    }

    /** How far they can lunge: not at all while something holds them. */
    private static double lunge(LivingEntity caster) {
        return Root.has(caster, RootRestriction.MOVE) || Spells.cannotBeMoved(caster) ? 0 : LUNGE;
    }

    private static void closeIn(LivingEntity caster, LivingEntity target) {
        Vec3 way = target.position().subtract(caster.position()).multiply(1, 0, 1);
        double gap = Math.min(lunge(caster), way.length() - (caster.getBbWidth() + target.getBbWidth()) / 2 - 0.6);
        if (gap <= 0.3) return;
        caster.setDeltaMovement(way.normalize().scale(Math.min(1.6, 0.25 + gap * 0.27)).add(0, 0.18, 0));
        caster.hurtMarked = true;
    }

    /** A kill in cold blood: every enemy that saw it is Cowed. */
    private static void everyoneSaw(LivingEntity caster, LivingEntity dead, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesAround(caster, sl, dead.position(), WITNESSES))
            if (one != dead && (one.hasLineOfSight(dead) || one.hasLineOfSight(caster))) cow(caster, one, sl, COWED_TICKS);
    }

    /** The enemy nearest to where they look, close by: a hand needs no crosshair. */
    private static @Nullable LivingEntity nearest(LivingEntity caster, ServerLevel sl, double range) {
        List<LivingEntity> near = Spells.enemiesInSight(caster, sl, range, GRAB_ANGLE);
        return near.isEmpty() ? null : near.getFirst();
    }

    // =========================
    // Human Shield
    // =========================

    /** Grabs, and pressed again throws (that costs nothing more). */
    static AbilityWheel.Result humanShield(ServerPlayer player, ServerLevel sl) {
        if (throwShield(player, sl)) return AbilityWheel.Result.FREE;
        LivingEntity target = Spells.aimEnemy(player, sl, GRAB);
        if (target == null) target = nearest(player, sl, GRAB);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Nobody is within reach of your hand.");
        return grab(player, target, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "You cannot hold on to that one.");
    }

    /** Takes it by the collar, for anyone. False: a boss, or something nobody can move. */
    static boolean grab(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        int ticks = target instanceof Player ? PLAYER_TEARS_FREE : SHIELD_TICKS;
        boolean holds = HeldShield.of(target).lasts(SHIELD_TICKS).tearsFree(target instanceof Player ? PLAYER_TEARS_FREE : Integer.MAX_VALUE)
                .onTake((held, from) -> PrimogenitorFx.shieldTakes(held, sl, from))
                .hold(caster, sl);
        if (!holds) return false;
        Concealment.reveal(caster);
        PrimogenitorFx.shieldHeld(caster, target, sl, ticks);
        return true;
    }

    /** Throws whoever they hold. False: they hold nobody. */
    static boolean throwShield(LivingEntity caster, ServerLevel sl) {
        LivingEntity held = HeldShield.heldBy(caster);
        if (held == null) return false;
        PrimogenitorFx.shieldThrown(caster, held, sl);
        float damage = THROWN_DAMAGE * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.VILLAIN);
        return HeldShield.throwHeld(caster, THROWN, (body, struck, at) -> {
            PrimogenitorFx.shieldLands(sl, at);
            ChaosPrimogenitor.strike(caster, body, damage);
            if (struck != null) ChaosPrimogenitor.strike(caster, struck, damage);
        });
    }

    // =========================
    // Shakedown
    // =========================

    static AbilityWheel.Result shakedown(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SHAKEDOWN_RANGE);
        if (target == null) target = nearest(player, sl, SHAKEDOWN_RANGE);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Nobody is close enough to hear you.");
        String why = shakeDown(player, target, sl);
        return why.isEmpty() ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, why);
    }

    /** It hands over what it has. Why it does not, or "". */
    static String shakeDown(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Spells.isBoss(target)) return "That one hands over nothing.";
        if (!isCowed(target, caster)) return "It is not afraid of you.";
        boolean player = target instanceof Player;
        long now = sl.getGameTime(), last = target.getPersistentData().getLongOr(SHAKEN, Long.MIN_VALUE / 2);
        if (now - last < (player ? SHAKEDOWN_PLAYER_WAIT : SHAKEDOWN_WAIT)) return player ? "Give them a minute." : "It has nothing left today.";
        if (target instanceof ServerPlayer victim) {
            if (victim.getMainHandItem().isEmpty()) return "Their hand is empty.";
            victim.drop(true);
            victim.containerMenu.sendAllDataToRemote();
            Spells.tell(victim, Component.literal("You drop it before you know what you are doing."));
        } else {
            ItemStack loot = target instanceof AbstractVillager ? new ItemStack(Items.EMERALD, target.getRandom().nextIntBetweenInclusive(EMERALDS_LEAST, EMERALDS_MOST))
                    : target instanceof Mob mob ? MobLoot.one(mob, sl, caster) : ItemStack.EMPTY;
            if (loot.isEmpty()) return "It has nothing on it.";
            handOver(target, caster, loot, sl);
        }
        target.getPersistentData().putLong(SHAKEN, now);
        PrimogenitorFx.shakedown(caster, target, sl);
        return "";
    }

    /** Thrown at the feet of whoever asked. */
    private static void handOver(LivingEntity from, LivingEntity to, ItemStack loot, ServerLevel sl) {
        Vec3 hands = from.position().add(0, from.getBbHeight() * 0.6, 0), way = to.position().subtract(from.position()).multiply(0.12, 0, 0.12);
        ItemEntity item = new ItemEntity(sl, hands.x, hands.y, hands.z, loot);
        item.setDeltaMovement(way.x, 0.2, way.z);
        sl.addFreshEntity(item);
    }

    // =========================
    // Exit
    // =========================

    static AbilityWheel.Result exit(ServerPlayer player, ServerLevel sl) {
        return leave(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "There is no way out behind you.");
    }

    /** Smoke, and they are 8 blocks back and unseen, for anyone. False: no room behind them, or something keeps them here. */
    static boolean leave(LivingEntity caster, ServerLevel sl) {
        Vec3 from = caster.position(), to = wayOut(caster, sl);
        if (to == null || !Teleport.of(caster).fallGuard(EXIT_FALL_GUARD).go(sl, to)) return false;
        HeldShield.release(caster);
        Concealment.hide(caster, EXIT_UNSEEN);
        EXITED.put(caster.getUUID(), sl.getGameTime() + EXIT_BONUS);
        PrimogenitorFx.exit(caster, sl, from, to);
        return true;
    }

    /** As far behind them as they fit, over steps and gaps but not through walls and not down a cliff. Null: at most a block away. */
    private static @Nullable Vec3 wayOut(LivingEntity caster, ServerLevel sl) {
        boolean floats = caster.isNoGravity() || caster instanceof Player player && player.getAbilities().flying;
        Vec3 back = Spells.flatLook(caster).scale(-1), at = caster.position(), best = null;
        for (int block = 1; block <= EXIT_BLOCKS; block++) {
            at = at.add(back);
            if (!Teleport.fits(caster, sl, at)) at = at.add(0, 1, 0);
            if (!Teleport.fits(caster, sl, at)) break;
            double down = floats ? 0 : drop(caster, sl, at);
            if (down >= EXIT_DROP) continue;
            at = at.add(0, -down, 0);
            if (block > 1) best = at;
        }
        return best;
    }

    /** How far they would fall there, EXIT_DROP at most. */
    private static double drop(LivingEntity caster, ServerLevel sl, Vec3 at) {
        double down = 0;
        while (down < EXIT_DROP && Teleport.fits(caster, sl, at.add(0, -down - DROP_STEP, 0))) down += DROP_STEP;
        return down;
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        EXITED.remove(player.getUUID());
        HeldShield.release(player);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        EXITED.clear();
        STILL.clear();
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7, Sequence 0.
 *
 *   Convergence                every enemy within 96 blocks (no villager, no farm animal) drifts to one spot, through walls and out of holds, and the enemies among it
 *                              are one body (status/DamageLink): 60% of what is done to one is done to all
 *   Hunger                     mobs eat each other, players' food bars run empty, and whoever starves feeds the caster
 *   Swallow Your Own Tail      six seconds as a ring that nothing can stop, all that was inside bursts out, and they stand up whole;
 *                              the first time each day with one more heart. Starts by itself at a killing blow that no head can take
 *
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerZero implements TailDevourerPart {

    static final int CONVERGENCE_COST = 62000;
    static final int HUNGER_COST = 58000;
    static final int TAIL_COST = 30000;

    // Convergence
    static final double CONVERGENCE_RADIUS = 96, CONVERGENCE_RANGE = 64;
    static final int CONVERGENCE_TICKS = 400;
    static final float ONE_BODY = 0.60f;
    /** Every blow is dealt to each of them: no more than so many are one body, the nearest to the middle first. */
    static final int BODIES = 60;
    /** Blocks a tick: from the very edge it takes almost all of the 20 seconds. */
    private static final double DRIFTS = 0.28, ARRIVED = 2.5;
    /** How far through rock somebody is carried who is stopped by it, and how many things come to the caster in a second. */
    private static final int THROUGH = 48, THINGS = 64;

    // Hunger
    static final double HUNGER_RADIUS = 96;
    static final int HUNGER_TICKS = 600, EMPTIES_IN = 5;
    static final float STARVES = 2, STARVED_FEEDS = 1, STARVED_HEALS = 1;
    /** Whoever has eaten or bitten something is left alone for so long. */
    static final int FED = 100;
    private static final double PREYS_WITHIN = 24;

    // Swallow Your Own Tail
    static final int RING_TICKS = 120;
    /** From here on what was inside bursts out, until just before the end. */
    static final int BURSTS_FROM = 40, BURSTS_FOR = 70;
    static final float BURST = 20;
    /** (Not final: the game tests stand side by side and make it small.) */
    static double burstRadius = 24;
    /** What strikes the ring goes in with it: at most so many, and one for so many ticks. */
    static final int STRUCK_MOST = 10, STRUCK_EVERY = 5;
    static final int BY_ITSELF_EVERY = 12000, GRACE = 20;
    /** One heart for the first time each day (24000 ticks of the world), up to 10. */
    static final int HEARTS_MOST = 10;
    private static final long DAY = 24000;

    private static final String HEARTS = "TailDevourerHearts", LAST_DAY = "TailDevourerHeartsDay", BY_ITSELF = "TailDevourerTailBySelf";
    private static final String RING_HOLD = "tail_devourer_ring", CONVERGENCE = "tail_devourer_convergence", HUNGER = "tail_devourer_everyone_hungers";
    private static final Identifier HEARTS_ID = Physique.id("tail_devourer_days");

    /** Somebody who eats themselves right now. */
    private static final class Ring {
        final long since;
        int struck;
        long lastStruck;

        Ring(long since) {
            this.since = since;
        }
    }

    /** One creature in somebody's Hunger. */
    static final class Belly {
        /** The food bar as it was left, and until when it is left alone. */
        int food = -1;
        long fedUntil;
        int seconds;
    }

    private static final Map<UUID, Ring> RINGS = PlayerMap.untilLogout();
    /** Whose Convergence or Hunger is open: a number that says which one (a new one ends the old). */
    private static final Map<UUID, Integer> CONVERGES = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH), HUNGERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who is on their way through the rock, and until when it does not hurt them. */
    private static final Map<UUID, Long> CARRIED = new HashMap<>();
    private static int count;

    // =========================
    // Convergence
    // =========================

    static AbilityWheel.Result convergence(ServerPlayer player, ServerLevel sl) {
        convergence(player, sl, Spells.aimGround(player, sl, TailDevourer.reach(player, CONVERGENCE_RANGE)));
        HudTimer.show(player, CONVERGENCE, "Convergence", CONVERGENCE_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        return AbilityWheel.Result.DONE;
    }

    static void convergence(LivingEntity caster, ServerLevel sl, Vec3 at) {
        int mine = ++count;
        CONVERGES.put(caster.getUUID(), mine);
        TailDevourerFxHighest.convergence(caster, sl, at, CONVERGENCE_RADIUS, CONVERGENCE_TICKS);
        List<LivingEntity> body = new ArrayList<>();
        Later.repeat(sl, 1, CONVERGENCE_TICKS, tick -> {
            if (!Spells.casterStillHere(caster, sl) || CONVERGES.getOrDefault(caster.getUUID(), 0) != mine) return false;
            if (tick % 20 == 0) {
                body.forEach(DamageLink::unshare);
                body.clear();
                body.addAll(becomeOne(caster, sl, at, CONVERGENCE_RADIUS, CONVERGENCE_TICKS - tick));
                thingsCome(caster, sl, at);
            }
            if (tick % 2 == 0) for (LivingEntity one : TailDevourerDevouring.foes(caster, sl, at, CONVERGENCE_RADIUS)) drifts(one, sl, at, tick);
            return true;
        }, () -> body.forEach(DamageLink::unshare));
    }

    /** The enemies in there are one body now, for so long. Who. */
    static List<LivingEntity> becomeOne(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        List<LivingEntity> all = new ArrayList<>(TailDevourerDevouring.foes(caster, sl, at, radius));
        all.sort(Comparator.comparingDouble(one -> one.distanceToSqr(at)));
        if (all.size() > BODIES) all = new ArrayList<>(all.subList(0, BODIES));
        DamageLink.share(all, ONE_BODY, ticks, caster);
        return all;
    }

    /** One step nearer. No root and no wall keeps it: it comes out on the other side. */
    private static void drifts(LivingEntity one, ServerLevel sl, Vec3 at, int tick) {
        Vec3 way = at.subtract(one.position());
        double far = way.length();
        if (far <= ARRIVED || Spells.cannotBeMoved(one)) return;
        if (tick % 40 == 0) TailDevourerFxHighest.drawn(one, sl, at);
        boolean held = Root.has(one, RootRestriction.MOVE);
        if (held || one.horizontalCollision && tick % 10 == 0) {
            carriedOn(one, sl, way.scale(1 / far), held ? DRIFTS * 2 : 1, far);
            return;
        }
        double lift = one.onGround() ? 0.02 : Math.clamp(way.y * 0.05, -0.3, 0.3);
        Spells.pull(one, at, DRIFTS, lift);
    }

    /** To the first place on its way where it fits. */
    private static void carriedOn(LivingEntity one, ServerLevel sl, Vec3 way, double step, double far) {
        for (int i = 0; i < THROUGH; i++) {
            double along = Math.min(far, step + i);
            Vec3 to = one.position().add(way.scale(along));
            for (int up = 0; up < 3; up++) {
                Vec3 spot = to.add(0, up, 0);
                if (!sl.isLoaded(BlockPos.containing(spot))) return;
                if (!sl.noCollision(one, one.getBoundingBox().move(spot.subtract(one.position())))) continue;
                CARRIED.put(one.getUUID(), sl.getServer().overworld().getGameTime() + 20);
                one.fallDistance = 0;
                if (one instanceof Player) one.teleportTo(spot.x, spot.y, spot.z);
                else one.setPos(spot);
                return;
            }
            if (along >= far) return;
        }
    }

    /** Items, experience and characteristics that lie about in there come to the caster. */
    static void thingsCome(LivingEntity caster, ServerLevel sl, Vec3 at) {
        List<Entity> things = sl.getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(CONVERGENCE_RADIUS), thing -> thing.isAlive() && thing.distanceToSqr(caster) > 4
                && (thing instanceof ExperienceOrb || thing instanceof ItemEntity item && !item.hasPickUpDelay()));
        for (Entity thing : things.subList(0, Math.min(THINGS, things.size()))) {
            thing.setPos(caster.position().add(0, 0.3, 0));
            thing.setDeltaMovement(Vec3.ZERO);
        }
    }

    // =========================
    // Hunger
    // =========================

    static AbilityWheel.Result hunger(ServerPlayer player, ServerLevel sl) {
        hunger((LivingEntity) player, sl);
        HudTimer.show(player, HUNGER, "Hunger", HUNGER_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        return AbilityWheel.Result.DONE;
    }

    static void hunger(LivingEntity caster, ServerLevel sl) {
        int mine = ++count;
        HUNGERS.put(caster.getUUID(), mine);
        Map<UUID, Belly> bellies = new HashMap<>();
        TailDevourerFxHighest.hungerFalls(caster, sl, HUNGER_RADIUS, HUNGER_TICKS);
        Later.repeat(sl, 20, HUNGER_TICKS, tick -> {
            if (!Spells.casterStillHere(caster, sl) || HUNGERS.getOrDefault(caster.getUUID(), 0) != mine) return false;
            everyoneHungers(caster, sl, TailDevourerDevouring.foes(caster, sl, caster.position(), HUNGER_RADIUS), bellies);
            return true;
        });
    }

    /** One second for all of these. bellies: what is remembered of each one, keyed by UUID. */
    static void everyoneHungers(LivingEntity caster, ServerLevel sl, List<LivingEntity> all, Map<UUID, Belly> bellies) {
        List<Mob> mobs = new ArrayList<>();
        for (LivingEntity one : all) if (one instanceof Mob mob && !SequenceGap.stronger(mob, caster)) mobs.add(mob);
        for (LivingEntity one : all) {
            if (TailDevourer.isTailDevourer(one, TailDevourer.TRAMP)) continue;             // it knows this already
            Belly belly = bellies.computeIfAbsent(one.getUUID(), id -> new Belly());
            if (one instanceof Mob mob && mobs.contains(mob)) hunts(mob, mobs);
            if (starves(one, belly, sl.getGameTime())) feedsOn(caster, one, sl);
        }
    }

    /** It goes for whatever is nearest and not itself. */
    private static void hunts(Mob mob, List<Mob> mobs) {
        if (Taunt.isTaunted(mob) || Feud.of(mob) != null) return;
        Mob nearest = null;
        double least = PREYS_WITHIN * PREYS_WITHIN;
        for (Mob other : mobs) if (other != mob && other.isAlive() && other.distanceToSqr(mob) < least) {
            least = other.distanceToSqr(mob);
            nearest = other;
        }
        if (nearest != null) Taunt.apply(mob, nearest, HUNGER_TICKS / 5);
    }

    /** One second of this one's hunger. True: its belly is empty, and it has neither eaten nor bitten anything lately. */
    private static boolean starves(LivingEntity one, Belly belly, long now) {
        if (hasBitten(one) || one instanceof Player player && belly.food >= 0 && player.getFoodData().getFoodLevel() > belly.food) belly.fedUntil = now + FED;
        belly.seconds++;
        if (now < belly.fedUntil) {
            if (one instanceof Player player) belly.food = player.getFoodData().getFoodLevel();
            return false;
        }
        return one instanceof Player player ? empties(player, belly) : belly.seconds > EMPTIES_IN;
    }

    private static boolean hasBitten(LivingEntity one) {
        return one.getLastHurtMob() != null && one.tickCount - one.getLastHurtMobTimestamp() < 20;
    }

    /** A fifth of the bar is gone, and no Saturation helps. True: there was nothing left. */
    private static boolean empties(Player player, Belly belly) {
        player.removeEffect(MobEffects.SATURATION);
        FoodData food = player.getFoodData();
        boolean empty = food.getFoodLevel() <= 0;
        food.setSaturation(0);
        food.setFoodLevel(Math.max(0, food.getFoodLevel() - 20 / EMPTIES_IN));
        belly.food = food.getFoodLevel();
        return empty;
    }

    private static void feedsOn(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        Spells.strikeTrue(caster, one, STARVES);
        TailDevourerHunger.feed(caster, STARVED_FEEDS);
        caster.heal(STARVED_HEALS);
        TailDevourerFxHighest.starves(one, caster, sl);
    }

    // =========================
    // Swallow Your Own Tail
    // =========================

    static AbilityWheel.Result swallowYourOwnTail(ServerPlayer player, ServerLevel sl) {
        if (!becomeRing(player, sl)) return TailDevourer.refuse(player, "You are eating yourself already.");
        Spells.tell(player, Component.literal("You have found your own tail. You bite."));
        return AbilityWheel.Result.DONE;
    }

    /** Is this one a ring that eats itself right now? Nothing reaches it, and nothing is taken from it. */
    static boolean isRing(LivingEntity one) {
        return !RINGS.isEmpty() && RINGS.containsKey(one.getUUID());
    }

    /** Six seconds: first themselves, then everything that was in them, then they are new. False: they are one already. */
    static boolean becomeRing(ServerPlayer player, ServerLevel sl) {
        if (isRing(player)) return false;
        RINGS.put(player.getUUID(), new Ring(sl.getGameTime()));
        player.stopRiding();
        player.stopUsingItem();
        Root.applyOwned(player, RING_HOLD, RING_TICKS + 5, EnumSet.complementOf(EnumSet.of(RootRestriction.ATTACK)));          // their hands are held in attacked(): what bursts out of them must hit
        HudTimer.show(player, RING_HOLD, "Your own tail", RING_TICKS, TailDevourerFx.WINE & 0xFFFFFF);
        TailDevourerFxHighest.ownTail(player, sl, RING_TICKS);
        float whole = player.getHealth();
        Later.repeat(sl, 1, RING_TICKS, tick -> {
            if (!isRing(player) || !Spells.casterStillHere(player, sl)) return false;
            player.setHealth(Math.max(1, whole * (1 - (tick + 1f) / RING_TICKS)));
            if (tick == BURSTS_FROM) burstsOut(player, sl);
            return true;
        }, () -> {
            if (!isRing(player)) return;
            RINGS.remove(player.getUUID());
            Root.removeOwned(player, RING_HOLD);
            if (Spells.casterStillHere(player, sl)) standsUpNew(player, sl);
        });
        return true;
    }

    /** Everything in them and on them goes the same way, and each of it bursts out. */
    private static void burstsOut(ServerPlayer player, ServerLevel sl) {
        int pieces = Stomach.of(player).size() + Spells.harmfulEffects(player).size() + 1
                + (int) TailDevourerHydra.heads(player).stream().filter(head -> head.fallenFor() == 0).count();        // their own head is always there
        Stomach.empty(player);
        TailDevourerPassives.cleanser(player);
        int[] burst = {0};
        Later.repeat(sl, 2, BURSTS_FOR, tick -> {
            Ring ring = RINGS.get(player.getUUID());
            if (ring == null || !Spells.casterStillHere(player, sl)) return false;
            int due = (int) Math.ceil((pieces + ring.struck) * (tick + 2.0) / BURSTS_FOR);
            while (burst[0] < due) bursts(player, sl, burst[0]++);
            return true;
        });
    }

    static void bursts(LivingEntity one, ServerLevel sl, int piece) {
        TailDevourerFxHighest.ownTailBursts(one, sl, piece);
        for (LivingEntity enemy : Spells.enemiesAround(one, sl, one.position(), burstRadius)) Spells.strike(one, enemy, BURST * TailDevourer.might(one, TailDevourer.TAIL_DEVOURER));
    }

    static void standsUpNew(ServerPlayer player, ServerLevel sl) {
        Stomach.empty(player);
        TailDevourerPassives.cleanser(player);
        Unbound.free(player, 1, true);
        player.clearFire();
        TailDevourerHydra.regrow(player);
        boolean grew = growsHeart(player);
        player.setHealth(player.getMaxHealth());
        DeathSaves.grace(player, GRACE);
        HudTimer.hide(player, RING_HOLD);
        TailDevourerFxHighest.anew(player, sl);
        Spells.tell(player, Component.literal(grew ? "You have grown yourself anew, with one more heart." : "You have grown yourself anew."));
    }

    // =========================
    // A heart for good
    // =========================

    /** The first time each day, up to ten. */
    static boolean growsHeart(ServerPlayer player) {
        CompoundTag kept = kept(player);
        long today = player.level().getGameTime() / DAY;
        int hearts = kept.getIntOr(HEARTS, 0);
        if (hearts >= HEARTS_MOST || kept.getLongOr(LAST_DAY, -1) == today) return false;
        kept.putInt(HEARTS, hearts + 1);
        kept.putLong(LAST_DAY, today);
        keep(player, kept);
        keepHearts(player);
        return true;
    }

    static int hearts(Player player) {
        return kept(player).getIntOr(HEARTS, 0);
    }

    private static void keepHearts(ServerPlayer player) {
        int hearts = TailDevourer.PATHWAY.equals(SoulCore.getPathway(player)) ? hearts(player) : 0;
        Physique.keep(player, Attributes.MAX_HEALTH, HEARTS_ID, hearts * 2, Operation.ADD_VALUE, hearts > 0);
    }

    private static CompoundTag kept(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    private static void keep(Player player, CompoundTag kept) {
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // =========================
    // Moments
    // =========================

    /** What strikes the ring goes in and comes out again with the rest. Nobody chokes on the rock they are drawn through. */
    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity one = event.getEntity();
        if (!CARRIED.isEmpty() && event.getSource().is(DamageTypes.IN_WALL) && CARRIED.containsKey(one.getUUID())) return true;
        if (event.getSource().getEntity() instanceof LivingEntity by && by != one && isRing(by) && !Spells.isSpellHit(one)) return true;      // a ring has no fists
        Ring ring = RINGS.isEmpty() ? null : RINGS.get(one.getUUID());
        if (ring == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        long now = one.level().getGameTime();
        if (event.getSource().getDirectEntity() instanceof Projectile shot) Maw.takeOut(shot);
        if (event.getSource().getEntity() == null || ring.struck >= STRUCK_MOST || now - ring.lastStruck < STRUCK_EVERY) return true;
        ring.struck++;
        ring.lastStruck = now;
        Vec3 from = event.getSource().getSourcePosition();
        if (one.level() instanceof ServerLevel sl) TailDevourerFxHigher.swallowed(one, sl, from == null ? one.position() : from, TailDevourerFx.WINE);
        return true;
    }

    /** No head can take it: then they eat themselves before the blow can, once every ten minutes. */
    @Override public boolean dying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return false;
        if (isRing(player)) {
            if (!DeathSaves.check(player, event.getSource()).ok()) return false;
            player.setHealth(1);
            return true;
        }
        return startsByItself(player, sl, event);
    }

    private static boolean startsByItself(ServerPlayer player, ServerLevel sl, LivingDeathEvent event) {
        if (!TailDevourer.isTailDevourer(player, TailDevourer.TAIL_DEVOURER) || TailDevourerHydra.headCanFall(player)) return false;
        CompoundTag kept = kept(player);
        long now = sl.getServer().overworld().getGameTime(), last = kept.getLongOr(BY_ITSELF, -BY_ITSELF_EVERY);
        if (now - last < BY_ITSELF_EVERY || !DeathSaves.check(player, event.getSource()).rules(Decree.Rule.STAND_INS).claim()) return false;
        kept.putLong(BY_ITSELF, now);
        keep(player, kept);
        DeathSaves.undoBlow(player);
        player.setHealth(Math.max(1, player.getHealth()));
        becomeRing(player, sl);
        Spells.tell(player, Component.literal("Before the end can have you, you eat yourself."));
        return true;
    }

    /** The hearts, for every player: they must also go when somebody leaves the Pathway. */
    @Override public void serverTick(long time) {
        if (!CARRIED.isEmpty()) CARRIED.values().removeIf(until -> time > until);
        if (time % 20 != 0 || ServerLifecycleHooks.getCurrentServer() == null) return;
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) keepHearts(player);
    }

    @Override public void clearState(Player player) {
        RINGS.remove(player.getUUID());
        Root.removeOwned(player, RING_HOLD);
        CONVERGES.remove(player.getUUID());
        HUNGERS.remove(player.getUUID());
        for (String timer : List.of(RING_HOLD, CONVERGENCE, HUNGER)) HudTimer.hide(player, timer);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        RINGS.clear();
        CONVERGES.clear();
        HUNGERS.clear();
        CARRIED.clear();
    }
}

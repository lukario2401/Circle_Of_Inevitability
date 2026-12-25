package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.LuckUse;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Key 5 of the Eternal Edict Pathway, False Death (Deceased, Sequence 5): a body of theirs (combat/FalseBody) that is
 * hunted, cursed and killed instead of them, a killing blow arranged in advance, the way back into the body, and an
 * enemy the world takes for dead (status/DeclaredDead).
 */
public final class EternalEdictDeath {

    static final int FALSE_COST = 3500;
    static final int BODY_TICKS = 1200;
    static final float BODY_HEALTH = 40;
    static final double BODY_DRAWS = 32;
    static final int WALK_TICKS = 200;                          // unseen and quick after a False Death
    static final int FORGET_TICKS = 600;                        // whoever destroyed the body believes it this long

    static final int PREPARED_COST = 4000;
    static final int PREPARED_TICKS = 6000;
    static final float PREPARED_HEALTH = 1f / 3;                // of max health, after the arranged death
    static final double PREPARED_RANGE = 10;
    static final int PREPARED_UNSEEN = 120;

    static final int RISE_COST = 500;
    static final double RISE_RANGE = 64, RISE_RADIUS = 6;
    static final float RISE_DAMAGE = 20;
    static final int RISE_FEAR = 100;

    static final int DECLARED_COST = 3000;
    static final double DECLARED_RANGE = 24;
    static final int DECLARED_TICKS = 300;

    static final String PREPARED_TIMER = "blade_of_fate_prepared_death", UNSEEN_TIMER = "blade_of_fate_unseen",
            BODY_TIMER = "blade_of_fate_false_body", DECLARED_TIMER = "blade_of_fate_declared_dead";
    /** Where status/Marks keeps what is counted on a creature: "name@owner" to a count. */
    private static final String MARKS = "circle_of_inevitability_marks";
    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF, BLUE = EternalEdictFx.RIVER & 0xFFFFFF;

    /** Until when their next death is arranged. */
    private static final PlayerMap<Long> PREPARED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Who walks away unseen, and for how many ticks they were made quick for it (0: they were not). */
    private static final PlayerMap<Integer> UNSEEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Players who destroyed a false body: whom they believe dead, and until when. */
    private static final PlayerMap<Map<UUID, Long>> BELIEVERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);

    static {
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && believesDead(chooser, target));
        DeclaredDead.addListener((target, begins) -> {
            if (!begins && target.level() instanceof ServerLevel sl) EternalEdictFxHigher.declaredOver(sl, target);
        });
    }

    private EternalEdictDeath() {}

    // =========================
    // False Death
    // =========================

    static AbilityWheel.Result falseDeath(ServerPlayer player, ServerLevel sl) {
        Vec3 at = player.position();
        LivingEntity body = feignDeath(player, sl, WALK_TICKS, () -> EternalEdictFxHigher.falseDeath(sl, player, at));
        return body == null ? EternalEdict.refuse(player, "There is no room for your body here.") : AbilityWheel.Result.DONE;
    }

    /**
     * False Death for any player, of this Pathway or not (The Fate Spindle): their body lies where they stand and is hunted instead
     * of them, all that is harmful falls onto it, and they walk away unseen and quick for so long, or until they strike. 'look' runs
     * once the body lies there. Returns the body; null, and nothing has happened, when there is no room for it.
     */
    public static @Nullable LivingEntity feignDeath(ServerPlayer player, ServerLevel sl, int unseenTicks, Runnable look) {
        LivingEntity body = body(player, sl, player.position());
        if (body == null) return null;
        look.run();
        shed(player, body, sl);
        walkAway(player, unseenTicks, true);
        return body;
    }

    /** Whoever walks away unseen is seen again now. */
    public static void showAgain(ServerPlayer player) {
        Unnoticed.end(player);
        seenAgain(player);
    }

    /** Their false body, lying at 'at' and hunted instead of them. A new one takes the place of an old one. */
    static @Nullable LivingEntity body(ServerPlayer player, ServerLevel sl, Vec3 at) {
        LivingEntity body = FalseBody.leave(player).lasts(BODY_TICKS).health(BODY_HEALTH).draws(BODY_DRAWS)
                .onBeat(one -> EternalEdictFxHigher.bodyBeat(sl, one))
                .onDestroyed(killer -> believe(player, killer))
                .onEnd((one, why) -> {
                    EternalEdictFxHigher.bodyGone(sl, one.position());
                    if (why != FalseBody.End.REPLACED && why != FalseBody.End.OWNER_GONE) HudTimer.hide(player, BODY_TIMER);
                })
                .at(sl, at);
        if (body != null) HudTimer.show(player, BODY_TIMER, "Your false body", BODY_TICKS, RGB);
        return body;
    }

    /** Whoever destroyed the body believes them dead, until they strike it. */
    private static void believe(ServerPlayer player, @Nullable LivingEntity killer) {
        if (killer instanceof Mob mob) {
            LoseTrack.forget(mob, player);
            LoseTrack.ignore(mob, player, FORGET_TICKS, 0);
        } else if (killer instanceof ServerPlayer other) {
            Map<UUID, Long> dead = BELIEVERS.get(other);
            if (dead == null) BELIEVERS.put(other, dead = new HashMap<>());
            dead.put(player.getUUID(), other.level().getGameTime() + FORGET_TICKS);
        }
        Spells.tell(player, Component.literal(killer == null ? "Your false body is destroyed."
                : killer.getDisplayName().getString() + " destroyed your false body, and believes you dead."));
    }

    static boolean believesDead(Player chooser, LivingEntity target) {
        Map<UUID, Long> dead = BELIEVERS.get(chooser);
        return dead != null && dead.getOrDefault(target.getUUID(), 0L) > chooser.level().getGameTime();
    }

    /** Unseen until they strike or it runs out. */
    private static void walkAway(ServerPlayer player, int ticks, boolean quick) {
        Unnoticed.hide(player, ticks);
        HiddenBody.hide(player, ticks);
        if (quick) player.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 1, false, false, true));
        UNSEEN.put(player, quick ? ticks : 0);
        HudTimer.show(player, UNSEEN_TIMER, "Unseen", ticks, BLUE);
    }

    private static void walkTick(ServerPlayer player) {
        if (UNSEEN.has(player) && !Unnoticed.isUnnoticed(player)) seenAgain(player);
    }

    private static void seenAgain(ServerPlayer player) {
        Integer quick = UNSEEN.remove(player);
        if (quick == null) return;
        if (quick > 0 && player.getEffect(MobEffects.SPEED) instanceof MobEffectInstance speed && speed.getAmplifier() == 1 && speed.getDuration() <= quick)
            player.removeEffect(MobEffects.SPEED);
        if (!EternalEdictForm.isInForm(player)) HiddenBody.show(player);         // that form hides it for itself
        HudTimer.hide(player, UNSEEN_TIMER);
    }

    // =========================
    // What falls onto the body
    // =========================

    /** Everything harmful that clings to them falls onto the body: effects, ill luck, marks, links and curses. */
    static void shed(LivingEntity who, LivingEntity body, ServerLevel sl) {
        for (MobEffectInstance effect : Spells.harmfulEffects(who)) {
            who.removeEffect(effect.getEffect());
            body.addEffect(new MobEffectInstance(effect));
        }
        who.clearFire();
        shedLuck(who, body, sl);
        shedMarks(who, body, sl);
        shedLinks(who, sl);
        shedCurses(who, body);
    }

    private static void shedLuck(LivingEntity who, LivingEntity body, ServerLevel sl) {
        int level = Misfortune.level(who);
        UUID source = Misfortune.sourceId(who);
        boolean catastrophe = Misfortune.isCatastrophe(who);
        double hex = FortuneBars.get(who, FortuneBars.Bar.HEX);
        LuckUse.purify(who);
        if (level > 0) Misfortune.add(body, source == null ? (Player) null : sl.getPlayerByUUID(source), level, Math.max(level, 1), BODY_TICKS, catastrophe);
        if (hex > 0) FortuneBars.set(body, FortuneBars.Bar.HEX, hex);
    }

    /** The marks others made on them. Their own counters, those of friends, and marks that name nobody stay. */
    private static void shedMarks(LivingEntity who, LivingEntity body, ServerLevel sl) {
        int madness = Madness.get(who);
        Madness.clear(who);
        if (madness > 0) Madness.add(who, body, madness);
        CompoundTag marks = who.getPersistentData().getCompoundOrEmpty(MARKS), fallen = body.getPersistentData().getCompoundOrEmpty(MARKS);
        for (String key : Set.copyOf(marks.keySet())) {
            int at = key.lastIndexOf('@');
            if (at < 0 || key.endsWith("@" + who.getUUID()) || isFriends(who, key.substring(at + 1), sl)) continue;
            fallen.put(key, marks.getCompoundOrEmpty(key).copy());
            marks.remove(key);
        }
        if (!fallen.isEmpty()) body.getPersistentData().put(MARKS, fallen);
        FateThreads.cut(who);
    }

    private static boolean isFriends(LivingEntity who, String id, ServerLevel sl) {
        try {
            return sl.getEntity(UUID.fromString(id)) instanceof LivingEntity maker && Spells.isFriend(who, maker);
        } catch (IllegalArgumentException e) {
            return true;                                        // no owner in that name: leave it
        }
    }

    /** Pain shared with, or sent on by, anyone who is no friend. */
    private static void shedLinks(LivingEntity who, ServerLevel sl) {
        if (DamageLink.sharedWith(who).stream().anyMatch(one -> !Spells.isFriend(who, one))) DamageLink.unshare(who);
        DamageWeb.Web web = DamageWeb.of(who);
        if (web != null && web.members(sl).stream().anyMatch(one -> !Spells.isFriend(who, one))) web.remove(who);
        for (LivingEntity one : Spells.livingAround(who, sl, who.position(), 64))
            if (one != who && !Spells.isFriend(who, one) && DamageLink.redirectTarget(one) == who) DamageLink.clearRedirect(one);
    }

    private static void shedCurses(LivingEntity who, LivingEntity body) {
        if (Bleeding.isBleeding(who)) Bleeding.apply(body, (LivingEntity) null, Bleeding.ticksLeft(who), Bleeding.perSecond(who));
        Bleeding.remove(who);
        float open = Vulnerable.extra(who);
        if (open > 0) Vulnerable.add(body, open, open, Vulnerable.ticksLeft(who));
        Vulnerable.remove(who);
        Cleansing.cleanseStatuses(who);
        Fear.end(who);
        Blind.remove(who);
        Falter.clear(who);
        Exposed.end(who);
        Enfeebled.clear(who);
        NoHeal.remove(who);
        Decay.cure(who);
        Weight.end(who);
        Disordered.clear(who);
        DeclaredDead.end(who);
    }

    // =========================
    // Prepared Death
    // =========================

    static AbilityWheel.Result preparedDeath(ServerPlayer player, ServerLevel sl) {
        int left = preparedTicks(player);
        if (left > 0) return EternalEdict.refuse(player, "Your death is already arranged, for " + time(left) + ".");
        if (Decree.forbids(player, Decree.Rule.RESURRECTION) || Decree.forbids(player, Decree.Rule.STAND_INS))
            return EternalEdict.refuse(player, "A Decree holds here: nobody may cheat death.");
        PREPARED.put(player, sl.getGameTime() + PREPARED_TICKS);
        HudTimer.show(player, PREPARED_TIMER, "Prepared Death", PREPARED_TICKS, RED);
        EternalEdictFxHigher.preparedDeath(sl, player, PREPARED_TICKS);
        return AbilityWheel.Result.DONE;
    }

    private static String time(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    /** How long their next death is still arranged (0: it is not). */
    static int preparedTicks(Player player) {
        Long until = PREPARED.get(player);
        return until == null ? 0 : (int) Math.max(0, until - player.level().getGameTime());
    }

    /**
     * The killing blow has landed: a false them dies of it, and they stand elsewhere. True when it did. You Will Live
     * and every other Death Ward are asked first (status/DeathWard, HIGHEST), so a short ward is used up before this.
     */
    static boolean dieFalsely(ServerPlayer player, DamageSource source) {
        if (preparedTicks(player) <= 0 || !(player.level() instanceof ServerLevel sl) || !DeathSaves.check(player, source).ok()) return false;
        PREPARED.remove(player);
        HudTimer.hide(player, PREPARED_TIMER);
        if (!DeathSaves.check(player, source).rules(Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS).claim()) {
            Spells.tell(player, Component.literal("A Decree holds here. The death you arranged is void."));
            return false;
        }
        dieInstead(player, sl, source.getEntity(), PREPARED_HEALTH, PREPARED_UNSEEN, (died, stands) -> EternalEdictFxHigher.deathArranged(sl, player, died, stands));
        Spells.tell(player, Component.literal("The death you arranged has happened. You live."));
        return true;
    }

    /**
     * The arranged death itself, for any player, of this Pathway or not (The Fate Spindle): a false them dies where they stand with all
     * that is harmful, and they stand up to 10 blocks away with this share of their health, unseen for so long. The caller has asked
     * whether they may be saved (DeathSaves.check with RESURRECTION and STAND_INS). 'look' is told where they died and where they stand. Returns the false body, or
     * null when there was no room for one.
     */
    public static @Nullable LivingEntity dieInstead(ServerPlayer player, ServerLevel sl, @Nullable Entity killer, float healthShare, int unseenTicks, BiConsumer<Vec3, Vec3> look) {
        Vec3 died = player.position();
        player.setHealth(Math.max(1, player.getMaxHealth() * healthShare));
        player.stopRiding();
        player.resetFallDistance();
        player.setAirSupply(player.getMaxAirSupply());
        DeathSaves.grace(player, DeathSaves.GRACE);
        LivingEntity body = body(player, sl, died);
        if (body != null) shed(player, body, sl);
        else Spells.cleanse(player);
        Vec3 stands = standsAt(player, sl, died, body, killer);
        if (stands != null && Teleport.of(player).ignoringTeleportRoots().fallGuard(40).go(sl, stands)) {
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
        }
        walkAway(player, unseenTicks, false);
        look.accept(died, player.position());
        return body;
    }

    /** The safe place within PREPARED_RANGE furthest from the body and from everyone who means them harm. */
    private static @Nullable Vec3 standsAt(ServerPlayer player, ServerLevel sl, Vec3 died, @Nullable Entity body, @Nullable Entity killer) {
        List<Entity> away = new ArrayList<>(Spells.enemiesAround(player, sl, died, PREPARED_RANGE * 2));
        if (body != null) away.add(body);
        if (killer != null && killer != player) away.add(killer);
        return SafeSpots.safest(player, sl, died, PREPARED_RANGE, away);
    }

    // =========================
    // Rise Again
    // =========================

    static AbilityWheel.Result riseAgain(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> bodies = FalseBody.of(player);
        if (bodies.isEmpty()) return EternalEdict.refuse(player, "No false body of yours lies anywhere.");
        LivingEntity body = bodies.getLast();
        if (body.level() != sl || body.distanceTo(player) > RISE_RANGE) return EternalEdict.refuse(player, "Your false body lies too far away.");
        Vec3 from = player.position(), spot = StandBack.spotNear(player, body.position());
        if (spot == null) return EternalEdict.refuse(player, "There is no room to rise where your body lies.");
        player.stopRiding();
        if (!Teleport.of(player).fallGuard(40).go(sl, spot)) return EternalEdict.refuse(player, "Something holds you here.");
        FalseBody.end(body);
        showAgain(player);
        Spells.cleanse(player);
        EternalEdictFxHigher.riseAgain(sl, player, from, spot, RISE_RADIUS);
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, spot, RISE_RADIUS)) {
            Spells.strike(player, enemy, RISE_DAMAGE * EternalEdict.growth(player, EternalEdict.DECEASED) * EternalEdict.grip(player, enemy));
            if (enemy.isAlive()) Fear.apply(enemy, player, Spells.holdLength(enemy, RISE_FEAR));
        }
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Declared Dead
    // =========================

    static AbilityWheel.Result declaredDead(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, DECLARED_RANGE);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy the world should take for dead.");
        if (!DeclaredDead.apply(player, target, DECLARED_TICKS)) return EternalEdict.refuse(player, "The world does not believe that this one could die.");
        int ticks = DeclaredDead.ticksLeft(target);
        EternalEdictFxHigher.declaredDead(sl, player, target, ticks);
        HudTimer.show(player, DECLARED_TIMER, target.getDisplayName().getString() + " is dead to the world", ticks, RED);
        if (target instanceof ServerPlayer victim) {
            HudTimer.show(victim, DECLARED_TIMER, "Dead to the world", ticks, RED);
            Spells.tell(victim, Component.literal("You are declared dead. Nothing heals you, and nobody can help you."));
        }
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        walkTick(player);
        if (PREPARED.has(player) && preparedTicks(player) <= 0) {
            PREPARED.remove(player);
            Spells.tell(player, Component.literal("The death you arranged fades unused."));
        }
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    /** One who is struck by the dead knows that they live. */
    static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer struck) || !(event.getSource().getEntity() instanceof ServerPlayer striker)) return;
        Map<UUID, Long> dead = BELIEVERS.get(struck);
        if (dead != null) dead.remove(striker.getUUID());
    }

    static void clearState(Player player) {
        PREPARED.remove(player);
        FalseBody.endAll(player);
        if (player instanceof ServerPlayer one) seenAgain(one);
        for (String timer : List.of(PREPARED_TIMER, BODY_TIMER)) HudTimer.hide(player, timer);
    }

    /** What only this key listens to. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class DeathEvents {

        private DeathEvents() {}

        /** HIGH, with the mod's other saves: after Death Wards (HIGHEST), before anything that acts on a death. */
        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onPreparedDeath(LivingDeathEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !PREPARED.has(player)) return false;
            try {
                return dieFalsely(player, event.getSource());
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A prepared death failed", e);
                return player.getHealth() > 0;
            }
        }
    }
}

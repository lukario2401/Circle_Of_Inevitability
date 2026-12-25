package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Prediction;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.SoulPact;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Two of the cuts of key 7 of the Eternal Edict Pathway (Blade of Fate, Sequence 1): the silver-black blade itself, a
 * weapon that is no item (status/ConjuredWeapon), each blow of which cuts one branch from the target's fate; and Sever,
 * which cuts one whole thing out of a creature with every thread held of it.
 */
public final class EternalEdictBlade {

    static final int COST = 35000;
    static final int BLADE_TICKS = 1200;
    static final float BLADE_DAMAGE = 25;
    static final float PAST_ARMOUR = 0.5f;                      // this share of a blow no armour softens
    static final float ENDS_BELOW = 0.1f, ENDS_BOSS_BELOW = 0.04f;
    static final String NAME = "blade_of_fate_blade";

    static final int SEVER_COST = 40000;
    static final double SEVER_RANGE = 32;
    static final int FUTURE_TICKS = 20, FUTURE_PER_THREAD = 10;
    static final int POWER_TICKS = 600, POWER_THREADS = 3;      // one Sequence lower for each three threads
    static final float POWER_WEAKER = 0.05f;                    // per thread
    static final int FORTUNE_TICKS = 1200;
    static final int BONDS_TICKS = 400;
    static final double BONDS_REACH = 64;
    static final float LIFE_DAMAGE = 60, LIFE_PER_THREAD = 25;
    static final float LIFE_ENDS = 0.1f, LIFE_ENDS_PER_THREAD = 0.02f, LIFE_ENDS_BOSS = 0.04f;

    private static final String POWER = "blade_of_fate_severed_power", SEVERED = "blade_of_fate_severed", MINE = "blade_of_fate_sever_done";
    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF, RED = EternalEdictFx.CUT & 0xFFFFFF;

    /** What Sever can cut out of someone. */
    enum Cut {
        FUTURE("future"), POWER("power"), FORTUNE("fortune"), BONDS("bonds"), LIFE("life");

        final String id;

        Cut(String id) {
            this.id = id;
        }
    }

    /** A blow that partly goes past armour: when it lands, how much of it, and what it came to before armour (-1: not known yet). */
    private record Past(long tick, float share, float whole) {}

    private static final Map<UUID, Past> PAST = new HashMap<>();
    /** The world the drawn blade was last shown in. */
    private static final PlayerMap<ResourceKey<Level>> SHOWN_IN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final PlayerMap<EternalEdictBending.Chosen> CHOSEN =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** Whose bonds are cut, until when. */
    private static final Map<UUID, Long> ALONE = new HashMap<>();

    static {
        Support.addBlocker((provider, receiver) -> provider != receiver && isAlone(receiver));
    }

    private EternalEdictBlade() {}

    // =========================
    // The Blade of Fate
    // =========================

    static AbilityWheel.Result theBlade(ServerPlayer player, ServerLevel sl) {
        if (isDrawn(player)) {
            ConjuredWeapon.putAway(player, NAME);
            return AbilityWheel.Result.FREE;
        }
        draw(player, sl);
        HudTimer.show(player, NAME, "The Blade of Fate", BLADE_TICKS, RGB);
        return AbilityWheel.Result.DONE;
    }

    static void draw(LivingEntity who, ServerLevel sl) {
        ConjuredWeapon.of(NAME).lasts(BLADE_TICKS).onHit(EternalEdictBlade::blow)
                .onEnd((wielder, why) -> {
                    if (wielder instanceof Player player) HudTimer.hide(player, NAME);
                    SHOWN_IN.remove(wielder);
                    if (wielder.level() instanceof ServerLevel now) EternalEdictFxHighest.bladeSheathed(now, wielder);
                })
                .draw(who);
        SHOWN_IN.put(who, sl.dimension());
        EternalEdictFxHighest.bladeDrawn(sl, who, BLADE_TICKS);
    }

    /** They have the Pathway's own blade in hand (another blade, The Fate Spindle's, stands aside for it). */
    public static boolean isDrawn(LivingEntity who) {
        return ConjuredWeapon.isDrawn(who, NAME);
    }

    /** One blow with it: what it does to 'amount', and what it cuts. */
    static float blow(LivingEntity who, LivingEntity target, float amount, float charge, ServerLevel sl) {
        if (Spells.isFriend(who, target)) return amount;
        float dealt = amount + BLADE_DAMAGE * Math.clamp(charge, 0.2f, 1f) * EternalEdict.growth(who, EternalEdict.BLADE) * EternalEdict.grip(who, target);
        pastArmour(target, PAST_ARMOUR);
        if (!(who instanceof Player)) EternalEdictFxHighest.bladeSwing(sl, who);         // a player's swings show in tick
        EternalEdictFxHighest.branchCut(sl, who, target);
        cutBranch(target);
        EternalEdict.gather(who, target, 1);
        endsBelow(who, target, ENDS_BELOW, ENDS_BOSS_BELOW, sl);
        return dealt;
    }

    /** One ward of the target ends, or else its longest blessing. False: it had none. */
    public static boolean cutBranch(LivingEntity target) {
        if (Substitute.isArmed(target)) Substitute.disarm(target);
        else if (DeathWard.isArmed(target) && !DeathWard.isSealed(target)) DeathWard.disarm(target);
        else if (DamageLink.redirectTarget(target) != null) DamageLink.clearRedirect(target);
        else if (Unnoticed.isUnnoticed(target)) Unnoticed.end(target);
        else if (BentFate.isRight(target)) BentFate.end(target);
        else {
            MobEffectInstance longest = null;
            for (MobEffectInstance effect : target.getActiveEffects()) {
                if (effect.getEffect().value().isBeneficial() && (longest == null || longer(effect, longest))) longest = effect;
            }
            return longest != null && target.removeEffect(longest.getEffect());
        }
        return true;
    }

    private static boolean longer(MobEffectInstance one, MobEffectInstance other) {
        return !other.isInfiniteDuration() && (one.isInfiniteDuration() || one.getDuration() > other.getDuration());
    }

    /** Once the blow has landed: what is left below this share of its health ends. */
    static void endsBelow(LivingEntity who, LivingEntity target, float share, float bossShare, ServerLevel sl) {
        Later.run(sl, 1, () -> {
            if (target.isAlive() && target.level() == sl && Spells.casterStillHere(who, sl) && !Spells.isFriend(who, target)
                    && isBelow(target, share, bossShare)) Spells.execute(who, target);
        });
    }

    static boolean isBelow(LivingEntity one, float share, float bossShare) {
        return one.getHealth() < one.getMaxHealth() * (Spells.isBoss(one) ? bossShare : share);
    }

    /**
     * Call it while a blow is landing (LivingHurtEvent): this share of it is not softened by armour or Resistance. Two who say so
     * of one blow (a severing blow with The Fate Spindle's blade in hand) do not add up: the greater share counts.
     */
    public static void pastArmour(LivingEntity target, float share) {
        long now = target.level().getGameTime();
        PAST.values().removeIf(past -> past.tick != now);       // blows that never landed
        Past landing = PAST.get(target.getUUID());
        if (landing != null && landing.whole < 0 && landing.share > share) return;
        PAST.put(target.getUUID(), new Past(now, share, -1));
    }

    // =========================
    // Sever
    // =========================

    private static final AbilityMenu SEVER_MENU = AbilityMenu.create("blade_of_fate_sever").title("Sever").iconSize(40).ring(70)
            .option(EternalEdictFx.SMALL + "cut_future", "Its Future", 0, 0, (p, level) -> cut((ServerPlayer) p, Cut.FUTURE))
            .details(p -> seconds(FUTURE_TICKS + FUTURE_PER_THREAD * held(p)))
            .description(p -> "It forgets what it was doing and whom it hunted. What it prepared is gone, and it cannot use its powers.")
            .option(EternalEdictFx.SMALL + "cut_power", "Its Power", 0, 0, (p, level) -> cut((ServerPlayer) p, Cut.POWER))
            .details(p -> "-" + held(p) / POWER_THREADS + " Sequences, -" + Math.round(POWER_WEAKER * held(p) * 100) + "% damage")
            .description(p -> "For 30 seconds (15 for a boss) it counts as one Sequence lower for every three threads, and hits 5% weaker for each.")
            .option(EternalEdictFx.SMALL + "cut_fortune", "Its Fortune", 0, 0, (p, level) -> cut((ServerPlayer) p, Cut.FORTUNE))
            .details(p -> "Misfortune " + held(p))
            .description(p -> "Every blessing and ward, all its luck and good fortune are gone. Ill luck comes instead, one level for each thread.")
            .option(EternalEdictFx.SMALL + "cut_bonds", "Its Bonds", 0, 0, (p, level) -> cut((ServerPlayer) p, Cut.BONDS))
            .details(p -> "stands alone")
            .description(p -> "Links and pacts are cut and its summons vanish. For 20 seconds (10 for a boss) its servants leave it and nobody can help it.")
            .option(EternalEdictFx.SMALL + "cut_life", "Its Life", 0, 0, (p, level) -> cut((ServerPlayer) p, Cut.LIFE))
            .details(p -> Math.round(LIFE_DAMAGE + LIFE_PER_THREAD * held(p)) + " damage")
            .description(p -> "Nothing softens this cut. What is left below " + Math.round(lifeEnds(held(p)) * 100) + "% of its health (bosses 4%) ends.");

    static AbilityWheel.Result sever(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, SEVER_RANGE);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy you want to cut something out of.");
        String name = target.getDisplayName().getString();
        if (FateThreads.count(player, target) < 1) return EternalEdict.refuse(player, "You hold no thread of " + name + " to cut.");
        CHOSEN.put(player, new EternalEdictBending.Chosen(target.getUUID(), name));
        SEVER_MENU.open(player);
        return AbilityWheel.Result.FREE;                        // paid when it is chosen
    }

    /** The threads held of the one chosen, for the menu's numbers. */
    private static int held(Player player) {
        EternalEdictBending.Chosen chosen = CHOSEN.get(player);
        FateThreads.Hold hold = chosen == null ? null : FateThreads.hold(player, chosen.id());
        return hold == null ? 0 : hold.count();
    }

    static void cut(ServerPlayer player, Cut what) {
        EternalEdictBending.Chosen chosen = CHOSEN.remove(player);
        if (chosen == null || !(player.level() instanceof ServerLevel sl)) return;
        if (!(sl.getEntity(chosen.id()) instanceof LivingEntity target) || !Spells.isEnemy(player, target)
                || Spells.distanceToBody(target, player.position()) > SEVER_RANGE * 2) {
            EternalEdict.refuse(player, chosen.name() + " is out of your reach.");
        } else if (FateThreads.count(player, target) < 1) {
            EternalEdict.refuse(player, "The last thread of " + chosen.name() + " has slipped out of your hand.");
        } else if (Spells.paySpirituality(player, SEVER_COST)) {
            sever(player, target, what, sl);
        }
    }

    /** The cut itself: takes every thread the caster holds of the target. */
    static void sever(LivingEntity caster, LivingEntity target, Cut what, ServerLevel sl) {
        int threads = FateThreads.takeAll(caster, target);
        EternalEdictFxHighest.sever(sl, caster, target, what.id, threads);
        int ticks = switch (what) {
            case FUTURE -> cutFuture(target, threads, sl);
            case POWER -> cutPower(target, threads);
            case FORTUNE -> cutFortune(caster, target, threads);
            case BONDS -> cutBonds(caster, target, sl);
            case LIFE -> cutLife(caster, target, threads);
        };
        String name = target.getDisplayName().getString();
        if (caster instanceof ServerPlayer player) {
            if (ticks > 0) HudTimer.show(player, MINE, name + ": no " + what.id, ticks, RGB);
            if (what == Cut.LIFE && !target.isAlive()) Spells.tell(player, Component.literal("The life of " + name + " is cut through."));
        }
        if (!(target instanceof ServerPlayer victim) || !victim.isAlive()) return;
        if (ticks > 0) HudTimer.show(victim, SEVERED, switch (what) {
            case FUTURE -> "No future";
            case POWER -> "Power severed";
            default -> "Alone";
        }, ticks, RED);
        Spells.tell(victim, Component.literal(switch (what) {
            case FUTURE -> "Your future is cut. You cannot use your powers, and what you prepared is gone.";
            case POWER -> "Your power is cut. You are less than you were.";
            case FORTUNE -> "Your fortune is cut. Every blessing has left you.";
            case BONDS -> "Your bonds are cut. Nobody can help you.";
            case LIFE -> "Your life is cut.";
        }));
    }

    private static String seconds(int ticks) {
        return (ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.valueOf(ticks / 20f)) + " s";
    }

    /** It forgets whom it hunted, what it prepared is gone, and its powers are out of its reach. */
    private static int cutFuture(LivingEntity target, int threads, ServerLevel sl) {
        int ticks = Spells.holdLength(target, FUTURE_TICKS + FUTURE_PER_THREAD * threads);
        EternalEdictSensation.interrupt(target, sl);
        Performance playing = Performance.of(target);
        if (playing != null) playing.breakOff();
        Countdown.cancel(target);
        Prediction.end(target);
        if (target instanceof Mob mob && mob.getTarget() != null) {
            LivingEntity hunted = mob.getTarget();
            LoseTrack.forget(mob, hunted);
            Forgotten.apply(mob, hunted, ticks);
        }
        if (target instanceof ServerPlayer player) {
            if (EternalEdictDeath.preparedTicks(player) > 0) EternalEdictDeath.clearState(player);
            EternalEdictJudgement.takeAllBack(player, "The end you named is cut away with your future.");
        }
        AbilityLock.apply(target, ticks);
        return ticks;
    }

    private static int cutPower(LivingEntity target, int threads) {
        int ticks = forBoss(target, POWER_TICKS), lower = threads / POWER_THREADS;
        if (lower > 0) SequenceGap.lower(target, lower, ticks);
        Enfeebled.apply(target, POWER, POWER_WEAKER * threads, ticks);
        return ticks;
    }

    private static int cutFortune(LivingEntity caster, LivingEntity target, int threads) {
        Dispel.boons(target);
        Dispel.statuses(target);
        if (BentFate.isRight(target)) BentFate.end(target);
        FortuneBars.set(target, FortuneBars.Bar.LUCK, 0);
        FortuneBars.set(target, FortuneBars.Bar.FORTUNE, 0);
        Misfortune.add(target, caster, threads, Math.max(threads, Misfortune.MAX_LEVEL), FORTUNE_TICKS);
        return 0;
    }

    private static int cutLife(LivingEntity caster, LivingEntity target, int threads) {
        Spells.strikeTrue(caster, target, (LIFE_DAMAGE + LIFE_PER_THREAD * threads) * EternalEdict.growth(caster, EternalEdict.BLADE));
        if (target.isAlive() && isBelow(target, lifeEnds(threads), LIFE_ENDS_BOSS)) Spells.execute(caster, target);
        return 0;
    }

    private static float lifeEnds(int threads) {
        return LIFE_ENDS + LIFE_ENDS_PER_THREAD * threads;
    }

    private static int forBoss(LivingEntity target, int ticks) {
        return Spells.isBoss(target) ? Math.round(ticks * Spells.BOSS_HOLD) : ticks;
    }

    // =========================
    // Sever: its Bonds
    // =========================

    private static int cutBonds(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        int ticks = forBoss(target, BONDS_TICKS);
        long now = sl.getGameTime();
        ALONE.values().removeIf(until -> until <= now);
        ALONE.put(target.getUUID(), now + ticks);
        cutLinks(caster, target, sl);
        if (target instanceof Mob mob && Marionette.isMarionette(mob) && !Marionette.isSummoned(mob)) Marionette.release(mob);
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(BONDS_REACH), one -> one != target && one.isAlive())) {
            if (target.getUUID().equals(masterOf(mob))) servantLeaves(mob);
            else if (target instanceof Mob one && MobSpells.isFriend(one, mob) && fights(mob, caster)) {
                LoseTrack.forget(mob, caster);
                LoseTrack.ignore(mob, caster, ticks, 0);        // its pack leaves the fight to it, until they are struck
            }
        }
        return ticks;
    }

    private static boolean fights(Mob mob, LivingEntity caster) {
        return mob.getTarget() == caster || mob.getTarget() != null && Spells.isFriend(caster, mob.getTarget());
    }

    /** Pain it shares or sends on, or that others send on to it (not what the caster or their friends send), and its pacts. */
    private static void cutLinks(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        DamageLink.clearRedirect(target);
        DamageLink.unshare(target);
        DamageWeb.Web web = DamageWeb.of(target);
        if (web != null) web.remove(target);
        for (LivingEntity one : Spells.livingAround(caster, sl, target.position(), BONDS_REACH))
            if (one != target && !Spells.isFriend(caster, one) && DamageLink.redirectTarget(one) == target) DamageLink.clearRedirect(one);
        for (SoulPact.Pact pact : List.copyOf(SoulPact.of(target))) SoulPact.end(sl, pact);
    }

    /** A summon is gone for good, a puppet or a hired hand is let go, a pet or a friend only stands aside meanwhile. */
    private static void servantLeaves(Mob mob) {
        if (Construct.isBuilt(mob)) Construct.end(mob);
        else if (Dispel.isConjured(mob)) Dispel.unmake(mob);
        else if (Marionette.isMarionette(mob)) Marionette.release(mob);
        else if (HelpingHand.isHelping(mob)) HelpingHand.end(mob);
        else mob.setTarget(null);
    }

    private static @Nullable UUID masterOf(@Nullable Entity servant) {
        if (!(servant instanceof Mob mob)) return null;
        if (Construct.isBuilt(mob)) return Construct.ownerOf(mob);
        if (MobFriends.isFriendMob(mob)) return MobFriends.ownerId(mob);
        if (HelpingHand.isHelping(mob)) return HelpingHand.ownerOf(mob);
        if (Marionette.isMarionette(mob)) return Marionette.masterId(mob);
        LivingEntity owner = Betrayal.ownerOf(mob);
        return owner == null ? null : owner.getUUID();
    }

    /** Its bonds are cut: nobody helps it, and its servants fight for nobody. */
    static boolean isAlone(@Nullable Entity one) {
        return one != null && !ALONE.isEmpty() && isAlone(one.getUUID(), one.level().getGameTime());
    }

    private static boolean isAlone(@Nullable UUID id, long now) {
        return id != null && ALONE.getOrDefault(id, 0L) > now;
    }

    private static boolean standsAside(@Nullable Entity servant) {
        return servant instanceof Mob && !ALONE.isEmpty() && isAlone(masterOf(servant), servant.level().getGameTime());
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (!isDrawn(player)) return;
        if (SHOWN_IN.get(player) != sl.dimension()) {           // another world: the look of it stayed behind
            SHOWN_IN.put(player, sl.dimension());
            EternalEdictFxHighest.bladeDrawn(sl, player, ConjuredWeapon.ticksLeft(player, NAME));
        }
        if (player.swinging && player.swingTime == 0) EternalEdictFxHighest.bladeSwing(sl, player);
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    /** The blade's own blows come through status/ConjuredWeapon. */
    static void hurt(LivingHurtEvent event) {}

    static void clearState(Player player) {
        ConjuredWeapon.putAway(player, NAME);
        CHOSEN.remove(player);
        for (String timer : List.of(NAME, MINE, SEVERED)) HudTimer.hide(player, timer);
    }

    /** What only this class listens to. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class BladeEvents {

        private BladeEvents() {}

        /** What a blow that goes past armour comes to, once everything has made it bigger or smaller. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onBladeHurt(LivingHurtEvent event) {
            Past past = PAST.isEmpty() ? null : PAST.get(event.getEntity().getUUID());
            if (past != null && past.whole < 0 && !event.getEntity().level().isClientSide())
                PAST.put(event.getEntity().getUUID(), new Past(past.tick, past.share, event.getAmount()));
        }

        /** Armour has had its say: a share of what it took off comes back. */
        @SubscribeEvent(priority = Priority.LOW)
        public static void onBladeDamage(LivingDamageEvent event) {
            if (PAST.isEmpty() || event.getEntity().level().isClientSide()) return;
            Past past = PAST.remove(event.getEntity().getUUID());
            if (past != null && past.tick == event.getEntity().level().getGameTime() && past.whole > event.getAmount())
                event.setAmount(event.getAmount() + (past.whole - event.getAmount()) * past.share);
        }

        /** The servants of one whose bonds are cut pick nobody... */
        @SubscribeEvent
        public static boolean onAloneTarget(LivingChangeTargetEvent event) {
            return event.getNewTarget() != null && !event.getEntity().level().isClientSide() && standsAside(event.getEntity());
        }

        /** ...and strike nobody. */
        @SubscribeEvent
        public static boolean onAloneServantStrikes(LivingAttackEvent event) {
            return !event.getEntity().level().isClientSide() && standsAside(event.getSource().getEntity());
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onAloneDeath(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) ALONE.remove(event.getEntity().getUUID());
        }

        /** Servants already in a fight let go of it, for as long as the bonds are cut. */
        @SubscribeEvent
        public static void onAloneTick(TickEvent.LevelTickEvent.Post event) {
            if (ALONE.isEmpty() || !(event.level() instanceof ServerLevel sl) || sl.getGameTime() % 10 != 0) return;
            for (UUID id : List.copyOf(ALONE.keySet())) {
                if (!isAlone(id, sl.getGameTime())) ALONE.remove(id);
                else if (sl.getEntity(id) instanceof LivingEntity one)
                    for (Mob mob : sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(BONDS_REACH), m -> m != one && m.getTarget() != null && id.equals(masterOf(m))))
                        mob.setTarget(null);
            }
        }

        @SubscribeEvent
        public static void onBladeServerStops(ServerStoppingEvent event) {
            ALONE.clear();
            PAST.clear();
        }
    }
}

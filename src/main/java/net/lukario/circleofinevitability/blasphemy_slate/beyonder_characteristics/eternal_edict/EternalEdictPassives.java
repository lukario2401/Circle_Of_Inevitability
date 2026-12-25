package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequencePassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What an Eternal Edict Beyonder is without casting anything.
 *
 *   9 Dreamless            no power of sleep and dreams takes them (status/Slumber), phantoms leave them alone, and the
 *                          threads they hold of whoever they look at show
 *   8 Musician             they hear hidden and invisible creatures within 12 blocks
 *   7 Danger Premonition   a thread twitches about a second before a blow, a shot or a blast lands
 *   6 Mute                 their steps and swings make no vibration: sculk sensors and wardens do not hear them
 *   5 Deceased             the undead leave them alone until they strike one, they need no air, no poison, wither or
 *                          hunger takes hold, and a search from further than 32 blocks passes over them as over a dead man
 *   4 Partial Godhood      more health with every Sequence, Resistance, half of any Misfortune, and what binds,
 *                          frightens or confuses them lasts half as long
 *   3 Prayers              whoever prays to the Goddess of Fate at a Ritual Table near is heard, and can be answered
 *   2 Eyeless              blindness and darkness mean nothing to them, and everything alive within 48 blocks that their
 *                          eyes cannot see shows through the walls
 *   1 Severing Blows       a fifth of their plain blows goes past armour, what is left below 5% of its health ends, and
 *                          once a second a blow gathers a thread
 *   0 Eternal Life         killed, they come back out of the river if enough others live near: EternalEdictJudgement.diedNot
 *
 * Dreamless, Mute, Severing Blows and not being blinded hold for Beyonder mobs of the Pathway too, and so does Deceased
 * except for the far search. The effects are in SequencePassives.
 */
public final class EternalEdictPassives {

    static final double LOOK_RANGE = 48, LOOK_ANGLE = 6;
    static final int LOOK_EVERY = 10;

    static final double HEARING = 12;
    static final int HEARD_SHOWN = 30;
    static final int HEARD_SAID_EVERY = 200;                    // "something unseen is near" at most this often

    static final double DANGER_RANGE = 24;
    static final int DANGER_AHEAD = 20, DANGER_EVERY = 4;
    static final int DANGER_SAME = 60;                          // the same danger is felt again only after this
    static final int DANGER_ANY = 15;                           // and two different ones are at least this far apart

    static final int TRUCE_BROKEN = 1200;                       // an undead they struck fights them this long
    static final double KIN_SAW = 8;                            // and so do the undead this close to it
    static final double SEARCHED_FROM = 32;                     // from further away divination finds a dead man
    static final int SEARCH_TICKS = 40;

    static final int GODHOOD_HEALTH = 8, GODHOOD_HEALTH_MORE = 4;       // at Sequence 4, and for each Sequence past it
    static final float GODHOOD_HOLDS = 0.5f;                    // roots, fear and faltering last this share
    private static final Identifier GODHOOD_ID = Physique.id("blade_of_fate_godhood");
    private static final String GODHOOD = "blade_of_fate_godhood";

    static final double PRAYER_HEARING = 256;
    static final int PRAYER_COST = 1500, PRAYER_LEVELS = 5, PRAYER_FORTUNE = 3, PRAYER_TICKS = 1200;

    static final double EYELESS_SIGHT = 48;
    static final int EYELESS_SHOWN = 30;

    static final float SEVERING_PAST_ARMOUR = 0.2f, SEVERING_ENDS = 0.05f, SEVERING_ENDS_BOSS = 0.02f;
    static final int SEVERING_THREAD_EVERY = 20;
    private static final String SEVERING = "blade_of_fate_severing";

    private static final String THREADS = "blade_of_fate_threads", HEARD = "blade_of_fate_heard", FELT = "blade_of_fate_felt";

    /** Whose threads show on the player's screen, and what they were told last. */
    private record Shown(LivingEntity target, int count, int most) {}

    private static final PlayerMap<Shown> SHOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    /** The dangers each player has felt already: whose, and until when it is not said again. */
    private static final PlayerMap<Map<UUID, Long>> DANGERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** Whose danger another sense of theirs has told them of (only the Fate Spindle does), and until when this one keeps quiet about it. */
    private static final PlayerMap<Map<UUID, Long>> TOLD = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private EternalEdictPassives() {}

    // =========================
    // 9: Dreamless
    // =========================

    /** They sleep without dreams: nothing that works through sleep or dreams takes hold. */
    static boolean isDreamless(LivingEntity one) {
        return EternalEdict.isEternalEdict(one, EternalEdict.DREAMLESS);
    }

    /** SequencePassives, once a second: no phantom comes for them, however long they stay awake. */
    public static void dreamless(Player who) {
        if (!(who instanceof ServerPlayer player)) return;
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        for (Mob mob : LoseTrack.chasing(player, 64)) if (mob instanceof Phantom) mob.setTarget(null);
    }

    // =========================
    // 9: the threads they hold
    // =========================

    static void showThreads(ServerPlayer player, ServerLevel sl) {
        Shown before = SHOWN.get(player);
        LivingEntity target = isDreamless(player) && !FateThreads.of(player).isEmpty() ? AimCreature.pick(player, sl, LOOK_RANGE, LOOK_ANGLE) : null;
        int count = target == null ? 0 : FateThreads.count(player, target);
        if (count <= 0) {
            hideThreads(player, before);
            return;
        }
        int most = FateThreads.cap(player);
        if (before != null && before.target != target) EternalEdictFx.strands(player, before.target, 0, before.most);
        if (before == null || before.count != count || before.most != most)
            HudCounter.show(player, THREADS, EternalEdictFx.SMALL + "thread", "Threads", count, most, EternalEdictFx.SILVER & 0xFFFFFF);
        EternalEdictFx.strands(player, target, count, most);
        SHOWN.put(player, new Shown(target, count, most));
    }

    private static void hideThreads(ServerPlayer player, @Nullable Shown before) {
        if (before == null) return;
        SHOWN.remove(player);
        HudCounter.hide(player, THREADS);
        EternalEdictFx.strands(player, before.target, 0, before.most);
    }

    /** How many threads the player's screen shows now (0: the counter is hidden). */
    static int threadsShown(Player player) {
        Shown shown = SHOWN.get(player);
        return shown == null ? 0 : shown.count;
    }

    // =========================
    // 8: hearing what hides
    // =========================

    /** SequencePassives, once a second: whoever hides within HEARING blocks is outlined for them. */
    public static void hearHidden(Player who) {
        if (who instanceof ServerPlayer player && player.level() instanceof ServerLevel sl) hidden(player, sl);
    }

    static List<LivingEntity> hidden(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> heard = Spells.livingAround(player, sl, player.position(), HEARING);
        heard.removeIf(e -> !(e.isInvisible() || Concealment.isHidden(e) || Unnoticed.isUnnoticed(e))
                || DoorHidden.isHidden(e) || Information.blocked(player, e));       // the Spirit World makes no sound here
        LivingEntity nearest = null;
        for (LivingEntity one : heard) {
            EntitySight.show(player, one, HEARD_SHOWN);
            if (!Spells.isFriend(player, one) && (nearest == null || one.distanceToSqr(player) < nearest.distanceToSqr(player))) nearest = one;
        }
        if (nearest != null && !Timers.active(player, HEARD)) {
            Timers.start(player, HEARD, HEARD_SAID_EVERY);
            player.sendOverlayMessage(Component.literal("You hear something unseen ").append(Threats.side(player, nearest.position()))
                    .append(".").withStyle(ChatFormatting.AQUA));
        }
        return heard;
    }

    // =========================
    // 7: Danger Premonition
    // =========================

    /** Whether this premonition works for them. */
    public static boolean hasPremonition(Player player) {
        return !player.isSpectator() && !player.isCreative() && EternalEdict.isEternalEdict(player, EternalEdict.FATE_PRYER);
    }

    /** Whether it has warned them of this one (whoever or whatever was the source) a moment ago. */
    public static boolean hasFelt(ServerPlayer player, Entity source) {
        return isIn(DANGERS.get(player), source, player.level().getGameTime());
    }

    /** Another sense has warned them of this one: this one keeps quiet about it, and about what it shoots, for as long as after a warning of its own. */
    public static void toldOf(ServerPlayer player, Entity source) {
        long now = player.level().getGameTime();
        Map<UUID, Long> told = TOLD.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        told.values().removeIf(until -> until <= now);
        told.put(source.getUUID(), now + DANGER_SAME);
    }

    private static boolean isTold(ServerPlayer player, Entity source, long now) {
        Map<UUID, Long> told = TOLD.get(player);
        return told != null && (isIn(told, source, now) || source instanceof Projectile shot && shot.getOwner() != null && isIn(told, shot.getOwner(), now));
    }

    private static boolean isIn(@Nullable Map<UUID, Long> felt, Entity source, long now) {
        Long until = felt == null ? null : felt.get(source.getUUID());
        return until != null && until > now;
    }

    /** Feels the first danger that has not been felt yet. True when one was. */
    static boolean premonition(ServerPlayer player, ServerLevel sl) {
        if (Timers.active(player, FELT)) return false;
        List<Threats.Threat> coming = Threats.incoming(player, sl, DANGER_RANGE, DANGER_AHEAD);
        long now = sl.getGameTime();
        Map<UUID, Long> felt = DANGERS.get(player);
        if (felt != null) felt.values().removeIf(until -> until <= now);
        for (Threats.Threat threat : coming) {
            if (felt != null && felt.containsKey(threat.source().getUUID()) || isTold(player, threat.source(), now)) continue;
            if (felt == null) DANGERS.put(player, felt = new HashMap<>());
            felt.put(threat.source().getUUID(), now + DANGER_SAME);
            Timers.start(player, FELT, DANGER_ANY);
            EternalEdictFx.premonition(player, threat.from());
            if (!Threats.inView(player, threat.from()))
                player.sendOverlayMessage(Component.literal("Danger ").append(Threats.side(player, threat.from())).append(".").withStyle(ChatFormatting.RED));
            return true;
        }
        return false;
    }

    // =========================
    // 6: Mute
    // =========================

    /** What a body gives away by moving, fighting and using things. Blocks it breaks and doors it opens are still heard. */
    private static final List<Holder<GameEvent>> SOUNDS = List.of(GameEvent.STEP, GameEvent.HIT_GROUND, GameEvent.SWIM, GameEvent.SPLASH,
            GameEvent.FLAP, GameEvent.ELYTRA_GLIDE, GameEvent.BOUNCE, GameEvent.TELEPORT, GameEvent.ENTITY_ACTION, GameEvent.ENTITY_DAMAGE,
            GameEvent.EQUIP, GameEvent.UNEQUIP, GameEvent.EAT, GameEvent.DRINK, GameEvent.ITEM_INTERACT_START,
            GameEvent.ITEM_INTERACT_FINISH, GameEvent.PROJECTILE_SHOOT);

    /** True: nobody hears it. */
    static boolean isMuted(@Nullable Entity cause, GameEvent event) {
        if (!(cause instanceof LivingEntity one) || !EternalEdict.isEternalEdict(one, EternalEdict.MUTE)) return false;
        for (Holder<GameEvent> sound : SOUNDS) if (sound.value() == event) return true;       // by identity: two events of one radius are equal
        return false;
    }

    // =========================
    // 5: Deceased
    // =========================

    static boolean isDeceased(LivingEntity one) {
        return EternalEdict.isEternalEdict(one, EternalEdict.DECEASED);
    }

    /** SequencePassives, once a second: air is not needed, the undead lose interest, and far searches find a dead man. */
    public static void deceased(Player who) {
        if (!(who instanceof ServerPlayer player)) return;
        if (player.getAirSupply() < player.getMaxAirSupply()) player.setAirSupply(player.getMaxAirSupply());
        for (Mob mob : LoseTrack.chasing(player, 32)) if (leavesDeadAlone(mob, player)) LoseTrack.forget(mob, player);
        // a stronger veil from elsewhere is left to run out by itself
        if (!Unreadable.isUnreadable(player) || Unreadable.range(player) == SEARCHED_FROM) Unreadable.apply(player, SEARCH_TICKS, SEARCHED_FROM);
    }

    /** An undead with a will of its own takes one of the Deceased for its kind, until they strike it. */
    static boolean leavesDeadAlone(LivingEntity undead, LivingEntity deceased) {
        if (!undead.is(EntityTypeTags.UNDEAD) || !(undead instanceof Mob mob) || !isDeceased(deceased)) return false;
        if (Spells.isNaturalBoss(undead) || Beyonders.isBeyonder(undead) || Provoked.within(undead, deceased, TRUCE_BROKEN)) return false;
        return !Taunt.isTaunted(undead) && !Marionette.isMarionette(undead) && !MobFriends.isFriendMob(undead)
                && !(mob instanceof OwnableEntity owned && owned.getOwnerReference() != null);
    }

    /** What only kills the living. */
    private static boolean onlyHurtsTheLiving(DamageSource source) {
        return source.is(DamageTypes.DROWN) || source.is(DamageTypes.STARVE) || source.is(DamageTypes.WITHER);
    }

    // =========================
    // 4: Partial Godhood
    // =========================

    static boolean isDemigod(LivingEntity one) {
        return EternalEdict.isEternalEdict(one, EternalEdict.FATEBENDER);
    }

    /** SequencePassives, once a second: the body of a demigod. It goes again when nobody renews it. */
    public static void partialGodhood(Player who) {
        Timers.start(who, GODHOOD, SequencePassives.CHECK_EVERY_TICKS * 2);
        godhoodBody(who);
    }

    private static void godhoodBody(Player who) {
        int health = GODHOOD_HEALTH;
        for (int s = EternalEdict.FATEBENDER - 1; s >= 0; s--) if (EternalEdict.isEternalEdict(who, s)) health += GODHOOD_HEALTH_MORE;
        Physique.keep(who, Attributes.MAX_HEALTH, GODHOOD_ID, health, AttributeModifier.Operation.ADD_VALUE, Timers.active(who, GODHOOD));
    }

    // =========================
    // 3: Prayers
    // =========================

    /** Someone prayed at a Ritual Table: every Attendant of fate near hears it, if it was meant for the Goddess of Fate. One of them can answer. */
    static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(":the_goddess_of_fate") || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer weaver : List.copyOf(sl.players())) {
            if (weaver == worshipper || !EternalEdict.isEternalEdict(weaver, EternalEdict.FATES_ATTENDANT)
                    || weaver.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            boolean asked = SidePrompt.ask(weaver, "A prayer to the Goddess of Fate", List.of(worshipper.getDisplayName().getString() + " prays, "
                    + Math.round(weaver.distanceTo(worshipper)) + " blocks from you.", "Answer? You give " + PRAYER_COST
                    + " spirituality. They get good fortune and a minute of Luck and Regeneration, and you get " + PRAYER_LEVELS + " levels of theirs."), null, 200, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) EternalEdict.refuse(weaver, "Someone else has answered it.");
                else answered[0] = answerPrayer(weaver, worshipper);
            });
            if (asked) EternalEdictFxHighest.prayerHeard(weaver);
        }
    }

    static boolean answerPrayer(ServerPlayer weaver, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved()) {
            EternalEdict.refuse(weaver, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(weaver, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        weaver.giveExperienceLevels(levels);
        FortuneBars.add(worshipper, FortuneBars.Bar.FORTUNE, PRAYER_FORTUNE);
        for (var effect : List.of(MobEffects.LUCK, MobEffects.REGENERATION)) worshipper.addEffect(new MobEffectInstance(effect, PRAYER_TICKS, 0), weaver);
        Spells.tell(worshipper, Component.literal("A thread of your fate is taken up by a gentle hand."));
        EternalEdictFxHighest.prayerHeard(worshipper);
        return true;
    }

    // =========================
    // 2: Eyeless
    // =========================

    static boolean isEyeless(LivingEntity one) {
        return EternalEdict.isEternalEdict(one, EternalEdict.WEB_WEAVER);
    }

    /** SequencePassives, once a second: they see by the threads, so whatever lives behind walls or hides is outlined. */
    public static void eyeless(Player who) {
        if (!(who instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.DARKNESS);
        for (LivingEntity one : byThreads(player, sl)) EntitySight.show(player, one, EYELESS_SHOWN);
    }

    /** Everything alive near that their eyes would miss. */
    static List<LivingEntity> byThreads(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> seen = Spells.livingAround(player, sl, player.position(), EYELESS_SIGHT);
        seen.removeIf(one -> DoorHidden.isHidden(one) || Information.blocked(player, one)
                || !one.isInvisible() && !Concealment.isHidden(one) && player.hasLineOfSight(one));
        return seen;
    }

    // =========================
    // 1: Severing Blows
    // =========================

    /** A plain blow by hand cuts a little into the fate itself. The Blade of Fate does it better, and in its place. */
    private static void severingBlow(LivingEntity striker, LivingEntity struck, DamageSource source) {
        if (!EternalEdict.isEternalEdict(striker, EternalEdict.BLADE) || !Spells.isMelee(source, struck) || Spells.isSpellHit(struck)
                || Spells.isPiercing(struck) || Spells.isFriend(striker, struck) || EternalEdictBlade.isDrawn(striker) || !(struck.level() instanceof ServerLevel sl)) return;
        EternalEdictBlade.pastArmour(struck, SEVERING_PAST_ARMOUR);
        EternalEdictBlade.endsBelow(striker, struck, SEVERING_ENDS, SEVERING_ENDS_BOSS, sl);
        if (Timers.active(striker, SEVERING)) return;
        Timers.start(striker, SEVERING, SEVERING_THREAD_EVERY);
        EternalEdict.gather(striker, struck, 1);
        EternalEdictFxHighest.severingBlow(sl, striker, struck);
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);                               // the outlines of Feel the Flow and of hearing run out
        if (player.tickCount % LOOK_EVERY == 0) showThreads(player, sl);
        if (player.tickCount % SequencePassives.CHECK_EVERY_TICKS == 0) godhoodBody(player);
        if (player.tickCount % DANGER_EVERY == 0 && hasPremonition(player)) premonition(player, sl);
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    /** A judge's blow cuts deeper; and the truce of the dead ends for whom they strike, and for its kin that saw it. */
    static void hurt(LivingHurtEvent event) {
        LivingEntity struck = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity striker) || striker == struck) return;
        severingBlow(striker, struck, event.getSource());
        if (!struck.is(EntityTypeTags.UNDEAD) || !isDeceased(striker)) return;
        Provoked.by(struck, striker);
        Provoked.spread(struck, striker, KIN_SAW);
    }

    static void clearState(Player player) {
        DANGERS.remove(player);
        TOLD.remove(player);
        Timers.clear(player, HEARD);
        Timers.clear(player, FELT);
        EntitySight.clear(player);
        if (player instanceof ServerPlayer one) hideThreads(one, SHOWN.get(one));
    }

    /** What only the passives listen to. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PassiveEvents {

        static {
            Slumber.addImmunity(EternalEdictPassives::isDreamless);
            Misfortune.addHalfLevels(EternalEdictPassives::isDemigod);
            Information.addHidden(one -> one instanceof LivingEntity living && isDeceased(living));
            Root.addDurationScale((target, restriction) -> isDemigod(target) ? GODHOOD_HOLDS : 1f);
            Fear.addDurationScale(target -> isDemigod(target) ? GODHOOD_HOLDS : 1.0);
            Falter.addDurationScale(target -> isDemigod(target) ? GODHOOD_HOLDS : 1.0);
            Blind.addImmunity(EternalEdictPassives::isEyeless);
            Worship.onPrayer(EternalEdictPassives::prayed);
        }

        private PassiveEvents() {}

        /** Phantoms are what sleepless dreams send: they never pick a Dreamless. */
        @SubscribeEvent
        public static boolean onDreamlessPhantomTarget(LivingChangeTargetEvent event) {
            return event.getEntity() instanceof Phantom && event.getNewTarget() != null && isDreamless(event.getNewTarget());
        }

        /** The undead do not pick one of the Deceased. */
        @SubscribeEvent
        public static boolean onDeceasedTarget(LivingChangeTargetEvent event) {
            LivingEntity wanted = event.getNewTarget();
            return wanted != null && !wanted.level().isClientSide() && leavesDeadAlone(event.getEntity(), wanted);
        }

        /** Water, hunger and withering kill only the living. */
        @SubscribeEvent
        public static boolean onDeceasedSuffers(LivingAttackEvent event) {
            return !event.getEntity().level().isClientSide() && onlyHurtsTheLiving(event.getSource()) && isDeceased(event.getEntity());
        }

        @SubscribeEvent
        public static void onDeceasedEffect(MobEffectEvent.Applicable event) {
            Holder<MobEffect> effect = event.getEffectInstance().getEffect();
            if ((effect.is(MobEffects.POISON) || effect.is(MobEffects.WITHER) || effect.is(MobEffects.HUNGER))
                    && !event.getEntity().level().isClientSide() && isDeceased(event.getEntity())) event.setResult(Result.DENY);
            if ((effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS))
                    && !event.getEntity().level().isClientSide() && isEyeless(event.getEntity())) event.setResult(Result.DENY);
        }

        /** A shot leaves someone's hand (Foretell waits for it), and what a Mute does is not heard. */
        @SubscribeEvent
        public static boolean onMuteVibration(VanillaGameEvent event) {
            Entity cause = event.getCause();
            if (cause == null || event.getLevel().isClientSide()) return false;
            if (event.getVanillaEvent() == GameEvent.PROJECTILE_SHOOT.value()) EternalEdictPrying.usedPower(cause);
            return isMuted(cause, event.getVanillaEvent());
        }
    }
}

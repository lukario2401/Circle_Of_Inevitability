package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Lingering;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What an Everlasting is without casting anything.
 *
 *   9 Insights            those of the open gates (EverlastingInsights)
 *   8 Commentator's Ear   a soft sound a second before a blow lands; whoever Listens to them shows through walls (what their voice sits in
 *                         is EverlastingGaze)
 *   7 Carrying Voice      EverlastingGaze; cheaper trades are in SequencePassives
 *   6 Perfect Pitch       silence and deafness last half as long; a voice fades half as fast (EverlastingGaze)
 *   5 Shut Mind           nobody reads their thoughts
 *   4 Partial Godhood     more health (Resistance is in SequencePassives), and no sleep, fear, charm or madness while nobody above them is near
 *   3 Messenger           hears prayers to the Inextinguishable Ravings and may answer; true names do not harm them (EverlastingVoice)
 *   2 Pure Mind           no body to hurt: no hunger, drowning, falls, poison, wither, bleeding or sickness; plain blows and shots do less,
 *                         the light of the Sun does more
 *   1 No Escape           nothing silences them; some plain blows pass through nothing
 *   0 Everlasting         killed, a voice stays, and stands up again beside whoever remembers it best (status/Lingering)
 */
final class EverlastingPassives implements EverlastingPart {

    // =========================
    // Numbers
    // =========================

    // 8: Commentator's Ear
    static final double EAR_RANGE = 24, SENSES = 32;
    static final int EAR_AHEAD = 20;
    private static final int EAR_EVERY = 5, EAR_RESTS = 60, SENSED_SHOWN = 30;

    // 4: Partial Godhood
    static final int GODHOOD_HEALTH = 8, HEALTH_MORE = 4;
    /** Anyone above them this near can still get into their head, and holds the door open for others. */
    static final double OUTRANKED = 48;
    private static final Identifier GODHOOD_ID = Physique.id("everlasting_godhood");

    // 3: Messenger
    static final double PRAYER_HEARING = 256;
    static final int PRAYER_COST = 1500, PRAYER_LEVELS = 5, PRAYER_INSIGHT = 12000, PRAYER_PROMPT = 200;
    static final float PRAYER_RESONANCE = 30;
    private static final String DEITY = ":the_inextinguishable_ravings", SUN = "Sun";

    // 2: Pure Mind
    static final float PLAIN_LEFT = 0.65f, LIGHT_MORE = 1.25f;
    private static final int FULL_FOOD = 20;

    // 1: No Escape
    static final float PASSES_THROUGH = 0.25f;

    // 0: Everlasting
    static final int REMAINS_TICKS = 240, REMAINS_WITHIN = 12000, REMAINS_MOST = 1920;
    static final float RETURNS_WITH = 0.5f;

    static final Lingering GHOST = Lingering.of("everlasting")
            .lasts(REMAINS_TICKS)
            .longer(2, REMAINS_WITHIN, REMAINS_MOST)
            .returnsWith(RETURNS_WITH)
            .only(EverlastingPassives::isRemembered)
            .beside(EverlastingPassives::remembersBest)
            .keys(2, 3)
            .throughWalls()
            .shows("You remain", EverlastingFx.LILAC & 0xFFFFFF)
            .onBegin(EverlastingPassives::becomesVoice)
            .everySecond(spirit -> {
                if (spirit.level() instanceof ServerLevel sl) EverlastingFxHighest.remainsNear(sl, spirit);
            })
            .onReturn((back, beside) -> {
                if (back.level() instanceof ServerLevel sl) EverlastingFxHighest.returns(sl, back);
                Spells.tell(back, Component.literal(beside == null ? "The place remembers you." : beside.getDisplayName().getString() + " remembered you."));
            })
            .register();

    // =========================
    // State
    // =========================

    /** Something that shuts their ears or mouth: when it would end, and when it does. */
    private record Shut(long end, long half) {}

    private static final Map<UUID, Shut> EARS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH), MOUTH = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** What each Commentator was warned of last, and until when it is not said again. */
    private record Warned(UUID of, long until) {}
    private static final Map<UUID, Warned> WARNED = PlayerMap.untilLogout();

    @Override public void setUp() {
        Information.addHidden(one -> one instanceof LivingEntity living && Everlasting.isEverlasting(living, Everlasting.SECRET_TRANSMITTER));
        Slumber.addImmunity(EverlastingPassives::isCollected);
        Fear.addImmunity(EverlastingPassives::isCollected);
        Madness.addImmunity(EverlastingPassives::isCollected);
        Disordered.addImmunity(EverlastingPassives::isCollected);
        Parasite.addHostImmunity(EverlastingPassives::isCollected);
        Bleeding.addImmunity(EverlastingPassives::isPureMind);
        BodyKind.addRule(one -> isPureMind(one) ? BodyKind.SPIRIT : null);
        // sleep and exile are no silence: whoever is asleep or not here says nothing
        Root.addImmunity((one, restriction) -> restriction == RootRestriction.ABILITIES && Everlasting.isEverlasting(one, Everlasting.VOICE)
                && Slumber.kind(one) == null && !Exile.isExiled(one));
        Worship.onPrayer(EverlastingPassives::prayed);
    }

    private static boolean isPureMind(LivingEntity one) {
        return Everlasting.isEverlasting(one, Everlasting.ATTENDANT);
    }

    /** No sleep, fear, charm or madness takes a Philosopher, unless someone above them is near who could have sent it. */
    static boolean isCollected(LivingEntity one) {
        return Everlasting.isEverlasting(one, Everlasting.PHILOSOPHER) && !isOutranked(one);
    }

    private static boolean isOutranked(LivingEntity one) {
        return one.level() instanceof ServerLevel sl && !sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(OUTRANKED),
                other -> other != one && other.isAlive() && SequenceGap.stronger(other, one) && !Spells.isFriend(one, other)).isEmpty();
    }

    // =========================
    // Every tick and every second
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);
        if (player.tickCount % EAR_EVERY == 0 && Everlasting.isEverlasting(player, Everlasting.COMMENTATOR)) hearIt(player, sl);
        if (Everlasting.isEverlasting(player, Everlasting.SINGER)) perfectPitch(player);
        if (isPureMind(player)) player.setAirSupply(player.getMaxAirSupply());
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (Everlasting.isEverlasting(player, Everlasting.COMMENTATOR)) for (LivingEntity one : sensed(player, sl)) EntitySight.show(player, one, SENSED_SHOWN);
        if (isPureMind(player)) needsNothing(player);
    }

    /** The hearts, for every player: they must also go when somebody leaves the Pathway. */
    @Override public void serverTick(long time) {
        if (time % 20 != 0 || ServerLifecycleHooks.getCurrentServer() == null) return;
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) keepHearts(player);
    }

    static void keepHearts(ServerPlayer player) {
        boolean mine = Everlasting.PATHWAY.equals(SoulCore.getPathway(player)) && Everlasting.isEverlasting(player, Everlasting.PHILOSOPHER);
        Physique.keep(player, Attributes.MAX_HEALTH, GODHOOD_ID, mine ? godhoodHealth(Everlasting.sequenceOf(player)) : 0, AttributeModifier.Operation.ADD_VALUE, mine);
    }

    /** 4 hearts at Sequence 4 and 2 more for each one after it. */
    static int godhoodHealth(int sequence) {
        return GODHOOD_HEALTH + HEALTH_MORE * Math.max(0, Everlasting.PHILOSOPHER - sequence);
    }

    // =========================
    // 8: Commentator's Ear
    // =========================

    /** Whoever Listens to them near enough to be felt through a wall. */
    static List<LivingEntity> sensed(ServerPlayer player, ServerLevel sl) {
        return Resonance.listeners(player, sl).stream()
                .filter(one -> one != player && Resonance.atLeast(player, one, Resonance.Stage.LISTENING) && one.distanceToSqr(player) <= SENSES * SENSES).toList();
    }

    /** A soft sound for what is about to land. A Running Commentary says it aloud, so then it is not needed. */
    private static void hearIt(ServerPlayer player, ServerLevel sl) {
        if (player.isSpectator() || EverlastingCommentary.isCommenting(player)) return;
        Threats.Threat threat = Threats.first(player, sl, EAR_RANGE, EAR_AHEAD);
        if (threat == null) return;
        long now = sl.getGameTime();
        Warned last = WARNED.get(player.getUUID());
        if (last != null && last.of.equals(threat.source().getUUID()) && now < last.until) return;
        WARNED.put(player.getUUID(), new Warned(threat.source().getUUID(), now + EAR_RESTS));
        EverlastingFx.playFor(player, "warned", 0.4f, 1.15f);
    }

    // =========================
    // 6: Perfect Pitch
    // =========================

    /** Half of a silence or a deafness is enough for them. What holds the whole body (a stun) is no silence and lasts as long as it lasts. */
    static void perfectPitch(ServerPlayer player) {
        if (isHalfOver(EARS, player, Deafened.ticksLeft(player))) Deafened.remove(player);
        boolean silenced = Silence.isSilenced(player) && !Root.has(player, RootRestriction.MOVE) && !Root.has(player, RootRestriction.ATTACK);
        if (isHalfOver(MOUTH, player, silenced ? Silence.ticksLeft(player) : 0)) Silence.lift(player);
    }

    private static boolean isHalfOver(Map<UUID, Shut> known, ServerPlayer player, int left) {
        if (left <= 0) {
            known.remove(player.getUUID());
            return false;
        }
        long now = player.level().getGameTime(), end = now + left;
        Shut shut = known.get(player.getUUID());
        if (shut == null || end > shut.end + 2) {                  // a new one, or more of it
            shut = new Shut(end, now + left / 2);
            known.put(player.getUUID(), shut);
        }
        return now >= shut.half;
    }

    // =========================
    // 3: Prayers
    // =========================

    /** Someone prayed at a Ritual Table: every Messenger near hears it, if it was meant for the Ravings. */
    private static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(DEITY) || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer messenger : List.copyOf(sl.players())) {
            if (messenger == worshipper || !Everlasting.isEverlasting(messenger, Everlasting.MESSENGER)
                    || messenger.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            Heaven gift = giftFor(messenger, worshipper);
            SidePrompt.ask(messenger, "A prayer to the Inextinguishable Ravings", List.of(worshipper.getDisplayName().getString() + " prays, "
                            + Math.round(messenger.distanceTo(worshipper)) + " blocks from you.",
                    "Answer? You give " + PRAYER_COST + " spirituality" + (gift == null ? "" : " and lend them the insight of the " + gift.name + " for 10 minutes")
                            + ". Fear, sleep and madness leave them. You get " + PRAYER_LEVELS + " levels of theirs, and they remember you."), null, PRAYER_PROMPT, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) Everlasting.refuse(messenger, "Someone else has answered it.");
                else answered[0] = answerPrayer(messenger, worshipper);
            });
        }
    }

    static boolean answerPrayer(ServerPlayer messenger, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved()) {
            Everlasting.refuse(messenger, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(messenger, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        messenger.giveExperienceLevels(levels);
        Slumber.wake(worshipper);
        Fear.end(worshipper);
        Madness.clear(worshipper);
        Heaven gift = giftFor(messenger, worshipper);
        if (gift != null) {
            Gates.lend(worshipper, gift, PRAYER_INSIGHT);
            if (worshipper.level() instanceof ServerLevel sl) EverlastingFx.insightShared(sl, worshipper, gift);
        }
        Resonance.set(messenger, worshipper, Math.min(Resonance.MAX, Resonance.of(messenger, worshipper) + PRAYER_RESONANCE));
        Spells.tell(worshipper, Component.literal("Something answers, in your own voice."));
        return true;
    }

    /** An open gate of theirs whose insight the other does not have, or null. */
    private static @Nullable Heaven giftFor(ServerPlayer messenger, ServerPlayer worshipper) {
        for (Heaven heaven : Gates.open(messenger)) if (heaven != Heaven.FORMLESS && !Gates.hasInsight(worshipper, heaven)) return heaven;
        return null;
    }

    // =========================
    // 2: Pure Mind, 1: No Escape
    // =========================

    private static void needsNothing(ServerPlayer player) {
        if (player.getFoodData().getFoodLevel() < FULL_FOOD) player.getFoodData().setFoodLevel(FULL_FOOD);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.HUNGER);
        player.removeEffect(MobEffects.NAUSEA);
        Bleeding.remove(player);
    }

    private static boolean sickens(Holder<MobEffect> effect) {
        return effect.is(MobEffects.POISON) || effect.is(MobEffects.WITHER) || effect.is(MobEffects.HUNGER) || effect.is(MobEffects.NAUSEA);
    }

    /** Harm that needs a body. */
    private static boolean needsBody(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.STARVE) || source.is(DamageTypes.WITHER);
    }

    /** A swing, a bite, an arrow: whatever no power stands behind. */
    private static boolean isPlain(DamageSource source, LivingEntity victim) {
        return !Spells.isSpellHit(victim) && (Spells.isMelee(source, victim) || source.is(DamageTypeTags.IS_PROJECTILE));
    }

    /** Light and purification: the powers of the Sun Pathway. */
    private static boolean isLight(DamageSource source, LivingEntity victim) {
        return Spells.isSpellHit(victim) && source.getEntity() instanceof LivingEntity caster && SUN.equals(Beyonders.pathwayOf(caster));
    }

    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (needsBody(source)) return isPureMind(victim);
        if (!isPlain(source, victim) || !Everlasting.isEverlasting(victim, Everlasting.VOICE) || !Leaning.comes(victim.getRandom(), PASSES_THROUGH, victim, source.getEntity())) return false;
        if (victim.level() instanceof ServerLevel sl) EverlastingFxHigher.formWhispers(sl, victim);
        return true;
    }

    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!isPureMind(victim)) return;
        if (isPlain(event.getSource(), victim)) event.setAmount(event.getAmount() * PLAIN_LEFT);
        else if (isLight(event.getSource(), victim)) event.setAmount(event.getAmount() * LIGHT_MORE);
    }

    // =========================
    // 0: Everlasting
    // =========================

    /** A death. True: they do not die, a voice stays. EverlastingForms asks, after everything else that dies in their place. */
    static boolean remains(LivingDeathEvent event) {
        return event.getEntity() instanceof ServerPlayer player && Everlasting.isEverlasting(player, Everlasting.EVERLASTING) && GHOST.begin(player, event.getSource());
    }

    /** Somebody in this world still has their voice in its head. */
    static boolean isRemembered(LivingEntity dead) {
        return Resonance.heard(dead).stream().anyMatch(one -> one.value() > 0 && one.level() == dead.level().dimension());
    }

    /** The one who remembers them best, of those who are really there. */
    private static @Nullable LivingEntity remembersBest(LivingEntity spirit) {
        if (!(spirit.level() instanceof ServerLevel sl)) return null;
        for (LivingEntity one : Resonance.listeners(spirit, sl)) if (one != spirit && Resonance.of(spirit, one) > 0) return one;       // the deepest first
        return null;
    }

    private static void becomesVoice(LivingEntity dead, int ticks) {
        EverlastingSongs.stop(dead);
        EverlastingForms.end(dead);
        if (dead.level() instanceof ServerLevel sl) EverlastingFxHighest.remains(sl, dead, ticks);
        Spells.tell(dead, Component.literal("Your body is gone. Your voice is not: Commentary and Oratory still work, for " + ticks / 20 + " seconds."));
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        WARNED.remove(player.getUUID());
        EARS.remove(player.getUUID());
        MOUTH.remove(player.getUUID());
        EntitySight.clear(player);
    }

    @Override public void stops() {
        WARNED.clear();
        EARS.clear();
        MOUTH.clear();
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PassiveEvents {
        private PassiveEvents() {}

        /** Pure Mind: there is nothing to sicken. */
        @SubscribeEvent
        public static void onEverlastingSickens(MobEffectEvent.Applicable event) {
            if (!event.getEntity().level().isClientSide() && sickens(event.getEffectInstance().getEffect()) && isPureMind(event.getEntity())) event.setResult(Result.DENY);
        }
    }
}

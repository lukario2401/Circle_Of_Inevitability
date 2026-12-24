package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.combat.Wants;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.InVain;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 3, Oratory (Orator, Sequence 7): speaking to a crowd. A speech that lifts friends and disarms whoever listens (Address), a
 * floor nobody else gets to take (Let Me Finish), everybody's eyes (Eyes on Me), one favour asked of one listener (Persuade), other
 * mouths that say it all as well (Mouthpiece, combat/Voice), and a second thought in every enemy's head (Sow Doubt).
 *
 * The casts take any creature as the speaker, so a Beyonder mob uses the same ones (EverlastingMobs). A new speech is one line in
 * SPEECHES, another favour one constant in Plea.
 */
final class EverlastingOratory implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int ADDRESS_COST = 300, FINISH_COST = 250, EYES_COST = 200, PERSUADE_COST = 400, MOUTHPIECE_COST = 350, DOUBT_COST = 300;

    // Address
    static final double ADDRESS_RANGE = 24;
    /** When each sentence is said (ticks). The last one is the finale. */
    static final int[] SENTENCES = {40, 80, 120};
    static final float ADDRESS_SLOW = 0.3f, HEAVY_BLOW = 0.25f;
    static final int ADDRESS_BOON = 600, ADDRESS_LIMP = 80, ADDRESS_PAUSE = 20;
    static final float ADDRESS_RESONANCE = 15;
    static final String SPEAKING = "everlasting_address";

    // Let Me Finish
    static final double FINISH_RANGE = 16;
    static final int FINISH_TICKS = 160, FINISH_LONGER = 200, CUT_HOLD = 10;
    static final int CUTS = 2, CUTS_MORE = 3, CUTS_BOSS = 1;
    /** No more often than this does the speaker say so (ticks). */
    private static final int REBUKE_EVERY = 25;
    private static final String FINISHING = "everlasting_let_me_finish";

    // Eyes on Me
    static final double EYES_RANGE = 20;
    static final int EYES_TICKS = 120, EYES_HOLD = 30;
    static final float ELSEWHERE_CUT = 0.25f;

    // Persuade
    static final double PERSUADE_RANGE = 20;
    /** How much further it may have gone while the speaker was choosing. */
    private static final double PERSUADE_SLACK = 8;
    static final float PERSUADE_RESONANCE = 50, STAND_RESONANCE = 75;
    static final int AWAY_TICKS = 600, AWAY_WALK = 160, AWAY_PLAYER = 100;
    /** For good: nobody waits this long. */
    static final int DROP_TICKS = 20 * 60 * 60, DROP_PLAYER = 60;
    static final int LIE_TICKS = 160;
    static final int STAND_TICKS = 500, STAND_MORE = 100, STAND_CALM = 300;
    /** How often a player or a boss says no: 30% at an even gap, 10% less for each Sequence the speaker is ahead. */
    static final Command.Odds DEFIANCE = Command.Odds.of(0.3, 0.1, 0.05, 0.8);

    // Mouthpiece
    static final double MOUTHPIECE_RANGE = 20, MOUTHPIECE_ANGLE = 12;
    static final int MOUTHPIECE_TICKS = 3600, MOUTHPIECE_LONGER = 6000;
    static final float MOUTHPIECE_RESONANCE = 3;

    // Sow Doubt
    static final double DOUBT_RANGE = 16;
    static final int DOUBT_TICKS = 160;
    static final float DOUBT_CHANCE = 0.3f, DOUBT_DEEPER = 0.3f;
    /** Whether it can bring itself to cast is decided anew this often (ticks): as often as a Beyonder mob thinks of casting. */
    private static final int DOUBT_WINDOW = 20;

    /** The colour of the speaker's words, and of the answers they get. */
    static final int SAID = EverlastingFx.VOICE & 0xFFFFFF, ANSWERED = EverlastingFx.LILAC & 0xFFFFFF;

    // =========================
    // What is said
    // =========================

    /** What comes before a speech, and its three sentences. */
    private record Speech(String opening, String... sentences) {}

    private static final List<Speech> SPEECHES = List.of(
            new Speech("Friends. I will be brief.", "They have more swords than we do.", "We have more reasons.", "Let us see which one cuts."),
            new Speech("Can everyone hear me?", "You were told this could not be won.", "So was I, by the same people.", "I notice they are not here."),
            new Speech("I had something prepared.", "It was about courage.", "Then I looked at you and threw it away.", "You know all of it already."),
            new Speech("One moment, all of you.", "Somebody sent you here to die.", "He stayed at home, where it is warm.", "Think about that while you hold that sword."),
            new Speech("This will not take long.", "I have had better enemies than these.", "I have never had better friends.", "That is the whole speech."),
            new Speech("Yes, you at the back as well.", "You can stop at any time.", "Nobody here will ask you why.", "I will not even write it down."),
            new Speech("Is this a bad time?", "It usually is, when I speak.", "And afterwards it is always a little better.", "So. Shall we?"));

    private static final String[] FLOOR = {"Nobody interrupts me now.", "I have the floor.", "Questions at the end, please."};
    private static final String[] REBUKES = {"Let me finish.", "I was speaking.", "As I was saying.", "You will get your turn.", "Not now.", "Hold that thought."};
    private static final String[] LOOK_HERE = {"Look at me.", "Over here.", "I am the one you want.", "Eyes up."};
    private static final String[] LOOK_THERE = {"No. Look at me.", "He means me.", "Over here, then."};
    private static final String[] LENDS = {"Testing. Testing.", "I will say it for you.", "My mouth, your words.", "Is that what I sound like?"};
    private static final String[] TAKES_BACK = {"That was not me.", "What did I just say?", "My jaw hurts."};
    private static final String[] DOUBTS_SAID = {"Are you sure about this?", "And if you are wrong?", "Count your friends again.", "Who told you to do that?"};
    private static final String[] REFUSES = {"No.", "Nice try.", "You talk too much.", "Ask me something else."};

    /** A favour asked of one listener: its key, what the menu calls it, how it is asked, how it is answered. */
    enum Plea {
        AWAY("away", "Go away", "Go home.", "...Fine.", "It walks away and forgets you for 30 seconds. A player is afraid of you for 5."),
        DROP("drop", "Drop that", "Put that down.", "It was heavy anyway.", "It lets go of what it holds, for good. A player or a boss can take it up again after 3 seconds."),
        LIE_DOWN("lie_down", "Lie down", "Have a rest.", "Just for a moment.", "It has no wish to fight for 8 seconds: no blows, no abilities, hardly a step."),
        WITH_ME("with_me", "Stand with me", "Stand with me.", "...All right.", "It fights for you for a while and then goes its way. It must be Convinced (75 Resonance). No bosses or players."),
        TELL_ME("tell_me", "Tell me", "Tell me about yourself.", "", "It tells you who it is, how it is, what it wants, whom it hunts and what it is about to do.");

        final String key, title, asks, answers, what;

        Plea(String key, String title, String asks, String answers, String what) {
            this.key = key;
            this.title = title;
            this.asks = asks;
            this.answers = answers;
            this.what = what;
        }
    }

    // =========================
    // Who is under what
    // =========================

    /** Whose eyes are on whom, and for whom they were asked. */
    private record Look(UUID at, UUID speaker, long until) {}
    private record Doubt(LivingEntity speaker, LivingEntity one, long until) {}

    /** One Let Me Finish: how often each listener will still be cut off. */
    private static final class Floor {
        final LivingEntity speaker;
        final long until;
        final Map<UUID, Integer> left = new HashMap<>();
        final Set<LivingEntity> listening = new HashSet<>();
        long said;

        Floor(LivingEntity speaker, long until) {
            this.speaker = speaker;
            this.until = until;
        }
    }

    private static final Map<UUID, Look> LOOKING = new HashMap<>();
    private static final Map<UUID, Doubt> DOUBTING = new HashMap<>();
    /** Friends no fear takes, and until when. */
    private static final Map<UUID, Long> BOLD = new HashMap<>();
    private static final Map<UUID, Floor> FLOORS = new HashMap<>();
    /** Whom a player is asking a favour of while the menu is open. */
    private static final PlayerMap<LivingEntity> ASKED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private static final AbilityMenu FAVOURS = favours();

    @Override
    public void setUp() {
        Fear.addImmunity(one -> BOLD.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime());
        Root.addHold((one, restriction) -> restriction == RootRestriction.ABILITIES && one instanceof LivingEntity living && isHoldingBack(living));
        Support.addBlocker((provider, receiver) -> areDivided(provider, receiver));
        Healing.addScale((source, target) -> source != target && areDivided(source, target) ? 0 : 1);
        Voice.addMouthListener((speaker, creature, on) -> {
            if (!(creature.level() instanceof ServerLevel sl)) return;
            if (on) EverlastingFx.mouthpiece(sl, speaker, creature, mouthpieceTicks(speaker));
            else EverlastingFx.mouthpieceGone(sl, creature);
        });
    }

    // =========================
    // Address
    // =========================

    static AbilityWheel.Result address(ServerPlayer player, ServerLevel sl) {
        if (Performance.isPlaying(player, SPEAKING)) return Everlasting.refuse(player, "You are speaking already.");
        if (Performance.of(player) != null || EverlastingSongs.isSinging(player)) return Everlasting.refuse(player, "One thing at a time: you have only one mouth.");
        return speak(player, sl) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "You cannot speak now.");
    }

    /** The speech begins. False when this one cannot speak now. */
    static boolean speak(LivingEntity speaker, ServerLevel sl) {
        Speech speech = SPEECHES.get(speaker.getRandom().nextInt(SPEECHES.size()));
        boolean begun = Performance.of(speaker, SPEAKING).stages(SENTENCES[0], SENTENCES[1]).finale(SENTENCES[2]).slow(ADDRESS_SLOW).heavyBlow(HEAVY_BLOW)
                .onStage(sentence -> sentence(speaker, sl, speech, sentence))
                .onFinale(() -> {
                    sentence(speaker, sl, speech, 2);
                    lastWord(speaker, sl);
                })
                .onEnd(end -> {
                    EverlastingFx.addressEnds(sl, speaker, end == Performance.End.BROKEN);
                    if (!(speaker instanceof ServerPlayer player)) return;
                    HudTimer.hide(player, SPEAKING);
                    if (end == Performance.End.BROKEN) over(player, "Your speech is cut short.");
                })
                .start();
        if (!begun) return false;
        SpokenWords.say(speaker, speech.opening, SAID);
        if (speaker instanceof ServerPlayer player) HudTimer.show(player, SPEAKING, "Last word", SENTENCES[2], EverlastingFx.LILAC & 0xFFFFFF);
        return true;
    }

    private static void sentence(LivingEntity speaker, ServerLevel sl, Speech speech, int sentence) {
        SpokenWords.say(speaker, speech.sentences[sentence], SAID);
        EverlastingFx.address(sl, speaker, sentence, Voice.reach(speaker, ADDRESS_RANGE));
        Holder<MobEffect> boon = sentence == 0 ? MobEffects.STRENGTH : sentence == 1 ? MobEffects.RESISTANCE : MobEffects.SPEED;
        List<LivingEntity> friends = new ArrayList<>(List.of(speaker));
        for (LivingEntity one : Voice.alliesHearing(speaker, sl, ADDRESS_RANGE)) if (one != speaker && Spells.isFriend(speaker, one)) friends.add(one);
        for (LivingEntity friend : friends) {
            Support.effect(speaker, friend, new MobEffectInstance(boon, ADDRESS_BOON, 0));
            Fear.end(friend);
            BOLD.put(friend.getUUID(), sl.getGameTime() + ADDRESS_BOON);
        }
        Resonance.addAll(speaker, Voice.enemiesHearing(speaker, sl, ADDRESS_RANGE), ADDRESS_RESONANCE);
    }

    /** Whoever is Moved lays down its arms, the others need a moment. */
    private static void lastWord(LivingEntity speaker, ServerLevel sl) {
        for (LivingEntity one : Voice.enemiesHearing(speaker, sl, ADDRESS_RANGE)) {
            if (isMoved(speaker, one)) {
                int ticks = Everlasting.hold(speaker, one, ADDRESS_LIMP);
                if (Slumber.put(one, ticks, Slumber.Kind.LIMP)) EverlastingFx.laysDownArms(sl, one, ticks);
            } else {
                Root.apply(one, Everlasting.hold(speaker, one, ADDRESS_PAUSE), RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES);
                EverlastingFx.hesitates(sl, one);
            }
        }
    }

    // =========================
    // Let Me Finish
    // =========================

    static AbilityWheel.Result letMeFinish(ServerPlayer player, ServerLevel sl) {
        if (hasTheFloor(player)) return Everlasting.refuse(player, "You have the floor already.");
        int ticks = Beyonder.hasSequence(player, Everlasting.PHILOSOPHER) ? FINISH_LONGER : FINISH_TICKS;
        takeTheFloor(player, sl, ticks);
        HudTimer.show(player, FINISHING, "The floor is yours", ticks, SAID);
        return AbilityWheel.Result.DONE;
    }

    static boolean hasTheFloor(LivingEntity speaker) {
        Floor floor = FLOORS.get(speaker.getUUID());
        return floor != null && floor.until > speaker.level().getGameTime();
    }

    /** For so long every enemy that hears this one is cut off as it starts to strike, shoot or cast. */
    static void takeTheFloor(LivingEntity speaker, ServerLevel sl, int ticks) {
        Floor floor = new Floor(speaker, sl.getGameTime() + ticks);
        FLOORS.put(speaker.getUUID(), floor);
        SpokenWords.say(speaker, pick(speaker, FLOOR), SAID);
        floor.said = sl.getGameTime();
        EverlastingFx.letMeFinish(sl, speaker, ticks);
        Later.repeat(sl, 2, ticks, tick -> {
            if (FLOORS.get(speaker.getUUID()) != floor || !Spells.casterStillHere(speaker, sl) || Silence.isSilenced(speaker)) return false;
            if (tick % 4 == 0) listen(floor, sl);
            for (LivingEntity one : List.copyOf(floor.listening)) if (isUnderWay(one)) cut(floor, one, sl);
            return true;
        }, () -> {
            for (LivingEntity one : floor.listening) InVain.end(one);
            FLOORS.remove(speaker.getUUID(), floor);
            if (speaker instanceof ServerPlayer player) HudTimer.hide(player, FINISHING);
        });
    }

    /** Whoever hears it now is in for it, whoever does not any more is not. */
    private static void listen(Floor floor, ServerLevel sl) {
        Set<LivingEntity> hearing = new HashSet<>(Voice.enemiesHearing(floor.speaker, sl, FINISH_RANGE));
        floor.listening.removeIf(one -> {
            if (hearing.contains(one)) return false;
            InVain.end(one);
            return true;
        });
        for (LivingEntity one : hearing) {
            int left = floor.left.computeIfAbsent(one.getUUID(), id -> cutsFor(floor.speaker, one));
            if (left > 0 && InVain.left(one) == 0 && floor.listening.add(one)) expect(floor, one, left, sl);
        }
    }

    private static int cutsFor(LivingEntity speaker, LivingEntity one) {
        return Spells.isBoss(one) ? CUTS_BOSS : Beyonder.hasSequence(speaker, Everlasting.PHILOSOPHER) ? CUTS_MORE : CUTS;
    }

    /** The next things it does come to nothing. */
    private static void expect(Floor floor, LivingEntity one, int left, ServerLevel sl) {
        InVain.next(one, left, (int) (floor.until - sl.getGameTime()), who -> interrupted(floor, who, sl));
    }

    /** It draws a bow, or is in the middle of a speech, a song or a rite, and was not just cut off. */
    private static boolean isUnderWay(LivingEntity one) {
        return !Root.has(one, RootRestriction.ABILITIES) && (Threats.drawing(one) || Performance.of(one) != null || Song.of(one) != null);
    }

    private static void cut(Floor floor, LivingEntity one, ServerLevel sl) {
        if (floor.left.getOrDefault(one.getUUID(), 0) <= 0) return;
        interrupted(floor, one, sl);
        int left = floor.left.get(one.getUUID());
        if (left > 0) expect(floor, one, left, sl);
        else InVain.end(one);
    }

    private static void interrupted(Floor floor, LivingEntity one, ServerLevel sl) {
        floor.left.merge(one.getUUID(), -1, Integer::sum);
        one.stopUsingItem();
        Root.apply(one, CUT_HOLD, RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES, RootRestriction.USE_ITEMS);   // a song or a speech ends with it
        EverlastingFx.cutOff(sl, floor.speaker, one);
        if (one instanceof ServerPlayer player) over(player, "You are cut off.");
        if (sl.getGameTime() - floor.said < REBUKE_EVERY) return;
        floor.said = sl.getGameTime();
        SpokenWords.say(floor.speaker, pick(floor.speaker, REBUKES), SAID);
    }

    // =========================
    // Eyes on Me
    // =========================

    static AbilityWheel.Result eyesOnMe(ServerPlayer player, ServerLevel sl) {
        return callEyes(player, sl) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "No enemy hears you.");
    }

    /** Every enemy that hears it turns to the speaker, or to the Mouthpiece nearest to it. False: nobody hears. */
    static boolean callEyes(LivingEntity speaker, ServerLevel sl) {
        List<LivingEntity> hearing = Voice.enemiesHearing(speaker, sl, EYES_RANGE);
        if (hearing.isEmpty()) return false;
        long now = sl.getGameTime();
        Set<LivingEntity> seen = new HashSet<>();
        for (LivingEntity one : hearing) {
            LivingEntity at = lookedAt(speaker, one);
            seen.add(at);
            // a second call finds them looking already: nobody can be kept standing by calling again and again
            if (!isLooking(one, now)) Root.apply(one, Everlasting.hold(speaker, one, EYES_HOLD), RootRestriction.MOVE, RootRestriction.JUMP);
            LOOKING.put(one.getUUID(), new Look(at.getUUID(), speaker.getUUID(), now + EYES_TICKS));
            Spells.faceNow(one, at.getEyePosition());
            Taunt.apply(one, at, EYES_TICKS);
        }
        for (LivingEntity at : seen) {
            SpokenWords.say(at, pick(speaker, at == speaker ? LOOK_HERE : LOOK_THERE), SAID);
            EverlastingFx.eyesOnMe(sl, at, Voice.reach(speaker, EYES_RANGE));
        }
        return true;
    }

    private static boolean isLooking(LivingEntity one, long now) {
        Look look = LOOKING.get(one.getUUID());
        return look != null && look.until > now;
    }

    private static LivingEntity lookedAt(LivingEntity speaker, LivingEntity one) {
        return Voice.mouthpieces(speaker).stream().filter(mouth -> mouth != one && mouth.isAlive() && mouth.level() == one.level() && mouth.distanceTo(one) <= EYES_RANGE)
                .min(Comparator.comparingDouble(one::distanceToSqr)).orElse(speaker);
    }

    // =========================
    // Persuade
    // =========================

    private static AbilityMenu favours() {
        AbilityMenu menu = AbilityMenu.create("everlasting_persuade").title("What do you ask of it?").iconSize(40).ring(72);
        for (Plea plea : Plea.values()) {
            menu.option(EverlastingFx.WHEEL + "persuade_" + plea.key, plea.title, 0, 0, (player, sl) -> ask(player, sl, plea))
                    .description(player -> plea.what)
                    .details(player -> whyNot(player, ASKED.get(player), plea))
                    .lockedWhen(player -> !whyNot(player, ASKED.get(player), plea).isEmpty());
        }
        return menu;
    }

    /** Opens the five favours. It is paid for when one is asked. */
    static AbilityWheel.Result persuade(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, PERSUADE_RANGE);
        if (target == null) return Everlasting.refuse(player, "Look at an enemy, or a villager.");
        String deaf = whyDeaf(player, target);
        if (!deaf.isEmpty()) return Everlasting.refuse(player, deaf);
        ASKED.put(player, target);
        if (Beyonder.isCastingUnbound(player)) ask(player, sl, Plea.LIE_DOWN);
        else FAVOURS.open(player);
        return AbilityWheel.Result.FREE;
    }

    /** One favour was chosen. False (and nothing is paid) when it cannot be asked any more. */
    static boolean ask(ServerPlayer player, ServerLevel sl, Plea plea) {
        LivingEntity target = ASKED.remove(player);
        if (target == null || !player.isAlive()) return false;
        String why = !target.isAlive() || target.level() != sl || target.distanceTo(player) > PERSUADE_RANGE + PERSUADE_SLACK ? "It does not hear you any more." : whyDeaf(player, target);
        if (why.isEmpty()) why = whyNot(player, target, plea);
        if (!why.isEmpty()) {
            Everlasting.refuse(player, why);
            return false;
        }
        if (!Spells.paySpirituality(player, PERSUADE_COST)) return false;
        EverlastingVoice.owes(player, PERSUADE_COST);
        EverlastingRavings.casts(player);
        beg(player, target, sl, plea);
        return true;
    }

    /** Why it would not listen to anything at all, or "". */
    private static String whyDeaf(LivingEntity speaker, LivingEntity target) {
        if (isVillager(target)) return "";
        if (!Resonance.hasMind(speaker, target)) return "There is no mind in it to talk to.";
        int now = (int) Resonance.of(speaker, target);
        return now >= PERSUADE_RESONANCE ? "" : "It is not Moved yet: " + now + " of " + (int) PERSUADE_RESONANCE + " Resonance.";
    }

    /** Why this one favour cannot be asked of it, or "". */
    static String whyNot(LivingEntity speaker, @Nullable LivingEntity target, Plea plea) {
        if (target == null) return "Nobody is listening.";
        return switch (plea) {
            case AWAY, LIE_DOWN -> "";
            case DROP -> target.getMainHandItem().isEmpty() && target.getOffhandItem().isEmpty() ? "Its hands are empty." : "";
            case TELL_ME -> Information.blocked(speaker, target) ? "Its thoughts are closed to you." : "";
            case WITH_ME -> {
                if (!(target instanceof Mob mob) || isVillager(target) || Spells.isBoss(target)) yield "It would never.";
                if (Resonance.of(speaker, target) < STAND_RESONANCE) yield "Needs " + (int) STAND_RESONANCE + " Resonance.";
                if (Marionette.isMarionette(mob) || MobFriends.isFriendMob(mob)) yield "It serves somebody else.";
                yield speaker instanceof Player player && MobFriends.of(player).size() >= MobFriends.MAX_FRIENDS ? "You have company enough." : "";
            }
        };
    }

    /** The favour is asked, and granted unless a great one says no. Whoever says no has still listened: half the Resonance is used up. */
    static boolean beg(LivingEntity speaker, LivingEntity target, ServerLevel sl, Plea plea) {
        SpokenWords.say(speaker, plea.asks, SAID);
        EverlastingFx.reaches(sl, speaker, target, SAID);
        Command.Heard heard = hears(speaker, target);
        if (!isVillager(target)) Resonance.spend(speaker, target, heard.defied() ? PERSUADE_RESONANCE / 2 : PERSUADE_RESONANCE);
        if (heard.heeds()) grant(speaker, target, sl, plea, heard);
        else SpokenWords.say(target, pick(speaker, REFUSES), ANSWERED);
        EverlastingFx.persuade(sl, speaker, target, plea.key, heard.heeds());
        return heard.heeds();
    }

    private static Command.Heard hears(LivingEntity speaker, LivingEntity target) {
        int gap = SequenceGap.of(speaker, target);
        boolean mayDefy = Spells.isGreat(target) && !Resonance.atLeast(speaker, target, Resonance.Stage.ENTHRALLED) && !EverlastingRavings.irresistible(speaker);
        return mayDefy ? Command.give(gap, 1, DEFIANCE, Leaning.roll(speaker.getRandom(), speaker, target)) : new Command.Heard(Command.Answer.OBEYS, gap, 1);
    }

    private static void grant(LivingEntity speaker, LivingEntity target, ServerLevel sl, Plea plea, Command.Heard heard) {
        if (!plea.answers.isEmpty()) SpokenWords.say(target, plea.answers, ANSWERED);
        switch (plea) {
            case AWAY -> leaves(speaker, target, sl, heard);
            case DROP -> Disarm.apply(target, Spells.isGreat(target) ? heard.ticks(DROP_PLAYER) : DROP_TICKS);
            case LIE_DOWN -> {
                int ticks = Everlasting.hold(speaker, target, heard.ticks(LIE_TICKS));
                if (Slumber.put(target, ticks, Slumber.Kind.LIMP)) EverlastingFx.laysDownArms(sl, target, ticks);
            }
            case WITH_ME -> {
                if (speaker instanceof ServerPlayer player && target instanceof Mob mob)
                    HelpingHand.send(mob, player, foeOf(player, mob), standTicks(player), STAND_CALM);
            }
            case TELL_ME -> tells(speaker, target, sl);
        }
    }

    static int standTicks(LivingEntity speaker) {
        return STAND_TICKS + STAND_MORE * Math.max(0, Everlasting.ORATOR - Everlasting.sequenceOf(speaker));
    }

    private static @Nullable LivingEntity foeOf(ServerPlayer player, Mob asked) {
        LivingEntity foe = CurrentFoe.of(player, EYES_RANGE, 200);
        return foe == asked ? null : foe;
    }

    /** It turns its back on the speaker and walks. */
    private static void leaves(LivingEntity speaker, LivingEntity target, ServerLevel sl, Command.Heard heard) {
        if (!(target instanceof Mob mob)) {
            Fear.apply(target, speaker, Everlasting.hold(speaker, target, heard.ticks(AWAY_PLAYER)));
            return;
        }
        LoseTrack.forget(mob, speaker);
        LoseTrack.ignore(mob, speaker, heard.ticks(AWAY_TICKS), 0);
        Later.repeat(sl, 20, AWAY_WALK, tick -> {
            if (!mob.isAlive() || mob.isRemoved() || mob.level() != sl || mob.getTarget() != null || !speaker.isAlive()) return false;
            Vec3 away = mob.position().subtract(speaker.position()).multiply(1, 0, 1);
            Vec3 to = mob.position().add((away.lengthSqr() < 0.01 ? mob.getLookAngle().multiply(1, 0, 1) : away).normalize().scale(10));
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1);
            return true;
        });
    }

    /** It says who it is, one thing after another, and the speaker can read it all in the chat. */
    private static void tells(LivingEntity speaker, LivingEntity target, ServerLevel sl) {
        List<String> story = story(target, speaker, sl);
        Spells.tell(speaker, Component.literal(target.getDisplayName().getString() + " tells you:").withStyle(ChatFormatting.LIGHT_PURPLE));
        for (int i = 0; i < story.size(); i++) {
            String line = story.get(i);
            Spells.tell(speaker, Component.literal("  " + line).withStyle(ChatFormatting.GRAY));
            Later.run(sl, i * 30, () -> {
                if (target.isAlive() && target.level() == sl) SpokenWords.say(target, line, ANSWERED);
            });
        }
    }

    /** What there is to tell about it, in its own words. */
    static List<String> story(LivingEntity target, LivingEntity speaker, ServerLevel sl) {
        List<String> story = new ArrayList<>();
        story.add(Beyonders.isBeyonder(target) ? "I am " + Beyonders.describe(target) + "." : "I am nobody in particular.");
        story.add("I have " + Math.round(target.getHealth()) + " of " + Math.round(target.getMaxHealth()) + " health left.");
        if (target instanceof Mob) story.add("What I want most is " + new ItemStack(Wants.of(target)).getHoverName().getString() + ".");
        LivingEntity prey = target instanceof Mob mob ? mob.getTarget() : target.getLastHurtMob();
        story.add(prey == null ? "I am after nobody." : prey == speaker ? "I am after you. You knew that." : "I am after " + prey.getDisplayName().getString() + ".");
        Intentions.Intent next = Intentions.of(target, sl);
        story.add(switch (next.kind()) {
            case STRIKE -> "I was about to strike.";
            case SHOOT -> "I was about to shoot.";
            case CAST -> next.what().isEmpty() ? "I was about to use a power." : "I was about to use " + next.what() + ".";
            case BURST -> "I was about to go off. Sorry.";
            case FLEE -> "I was about to leave.";
            case HEAL -> "I was about to look after my wounds.";
            case HIDE -> "I was about to hide.";
            case GUARD -> "I was only holding my ground.";
            default -> "I had no plans.";
        });
        return story;
    }

    // =========================
    // Mouthpiece
    // =========================

    static AbilityWheel.Result mouthpiece(ServerPlayer player, ServerLevel sl) {
        LivingEntity creature = AimCreature.pick(player, sl, MOUTHPIECE_RANGE, MOUTHPIECE_ANGLE);
        if (creature == null) return Everlasting.refuse(player, "Look at someone who will speak for you.");
        if (Voice.isMouthpiece(creature, player)) {
            SpokenWords.say(creature, pick(player, TAKES_BACK), ANSWERED);
            Voice.silence(creature);
            return AbilityWheel.Result.FREE;
        }
        if (!mayLend(player, creature))
            return Everlasting.refuse(player, "It will not speak for you: a friend, a villager, a tamed creature, or an enemy with 75 Resonance will.");
        if (Voice.speakerThrough(creature) != null) return Everlasting.refuse(player, "It speaks for somebody else.");
        return lend(player, creature) ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "It cannot speak for you now.");
    }

    static boolean mayLend(LivingEntity speaker, LivingEntity creature) {
        return Spells.isFriend(speaker, creature) || isVillager(creature) || creature instanceof OwnableEntity pet && pet.getOwnerReference() != null
                || Resonance.atLeast(speaker, creature, Resonance.Stage.CONVINCED);
    }

    /** From now on it says what the speaker says. */
    static boolean lend(LivingEntity speaker, LivingEntity creature) {
        if (!Voice.lend(speaker, creature, mouthpieceTicks(speaker), mouthpiecesOf(speaker) + EverlastingPhilosophy.bodies(speaker).size())) return false;
        SpokenWords.say(creature, pick(speaker, LENDS), ANSWERED);
        return true;
    }

    /** How many can speak for someone at once: 1, 2 from Sequence 6, 3 from 5, 4 from 3. */
    static int mouthpiecesOf(LivingEntity speaker) {
        return Beyonder.hasSequence(speaker, Everlasting.MESSENGER) ? 4 : Beyonder.hasSequence(speaker, Everlasting.SECRET_TRANSMITTER) ? 3
                : Beyonder.hasSequence(speaker, Everlasting.SINGER) ? 2 : 1;
    }

    static int mouthpieceTicks(LivingEntity speaker) {
        return Beyonder.hasSequence(speaker, Everlasting.PHILOSOPHER) ? MOUTHPIECE_LONGER : MOUTHPIECE_TICKS;
    }

    /** What it does, and who speaks for this player now ('player' is null in the guide). */
    static String mouthpieceDescription(@Nullable ServerPlayer player) {
        String what = "A friend, a villager, a tamed creature or a Convinced enemy (75 Resonance) lends you its mouth for 3 minutes (5 from Sequence 4): "
                + "all you say and sing sounds from it too, and it listens itself. Pick this again on it to let it go.";
        if (player == null) return what + " One at a time, 2 from Sequence 6, 3 from 5, 4 from 3.";
        List<LivingEntity> mouths = Voice.mouthpieces(player);
        return what + " Speaking for you (" + mouths.size() + " of " + mouthpiecesOf(player) + "): "
                + (mouths.isEmpty() ? "nobody." : String.join(", ", mouths.stream().map(EverlastingOratory::mouthLine).toList()) + ".");
    }

    /** "Villager 1:20". */
    private static String mouthLine(LivingEntity mouth) {
        int seconds = Voice.mouthTicksLeft(mouth) / 20;
        return mouth.getDisplayName().getString() + " " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    // =========================
    // Sow Doubt
    // =========================

    static AbilityWheel.Result sowDoubt(ServerPlayer player, ServerLevel sl) {
        return doubt(player, sl, DOUBT_TICKS) > 0 ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "No enemy hears you.");
    }

    /** Every enemy that hears it is of two minds for so long. How many are. */
    static int doubt(LivingEntity speaker, ServerLevel sl, int ticks) {
        List<LivingEntity> hearing = Voice.enemiesHearing(speaker, sl, DOUBT_RANGE);
        if (hearing.isEmpty()) return 0;
        SpokenWords.say(speaker, pick(speaker, DOUBTS_SAID), SAID);
        for (LivingEntity one : hearing) DOUBTING.put(one.getUUID(), new Doubt(speaker, one, sl.getGameTime() + ticks));
        EverlastingFx.sowDoubt(sl, speaker, Voice.reach(speaker, DOUBT_RANGE), ticks);
        return hearing.size();
    }

    private static @Nullable Doubt doubtOf(LivingEntity one) {
        if (one.level().isClientSide() || DOUBTING.isEmpty()) return null;
        Doubt doubt = DOUBTING.get(one.getUUID());
        return doubt == null || doubt.until <= one.level().getGameTime() ? null : doubt;
    }

    static boolean isDoubting(LivingEntity one) {
        return doubtOf(one) != null;
    }

    /** How often it holds back: 0.3, up to 0.6 the deeper the voice sits in it. 0 when it does not doubt. */
    static float doubtChance(LivingEntity one) {
        Doubt doubt = doubtOf(one);
        return doubt == null ? 0 : DOUBT_CHANCE + DOUBT_DEEPER * Resonance.of(doubt.speaker, one) / Resonance.MAX;
    }

    /** For this second it cannot bring itself to use a power. What it is in the middle of goes on. */
    static boolean isHoldingBack(LivingEntity one) {
        float chance = doubtChance(one);
        if (chance <= 0 || Performance.of(one) != null || Song.of(one) != null) return false;
        long window = one.level().getGameTime() / DOUBT_WINDOW;
        return new java.util.Random(one.getUUID().getLeastSignificantBits() * 31 + window * 7919).nextFloat() < chance;
    }

    private static boolean areDivided(@Nullable LivingEntity provider, @Nullable LivingEntity receiver) {
        return provider != null && receiver != null && provider != receiver && isDoubting(provider) && isDoubting(receiver);
    }

    /** Its hesitation is seen: now is the time to act. */
    private static void hesitate(LivingEntity one) {
        if (one.level() instanceof ServerLevel sl) EverlastingFx.hesitates(sl, one);
        if (one instanceof ServerPlayer player) over(player, "You hesitate.");
    }

    // =========================
    // Shared
    // =========================

    static boolean isMoved(LivingEntity speaker, LivingEntity one) {
        return Resonance.atLeast(speaker, one, Resonance.Stage.MOVED);
    }

    static boolean isVillager(Entity one) {
        return one instanceof AbstractVillager;
    }

    static String pick(LivingEntity speaker, String[] lines) {
        return lines[speaker.getRandom().nextInt(lines.length)];
    }

    /** A line over the hotbar. */
    static void over(ServerPlayer player, String words) {
        player.sendOverlayMessage(Component.literal(words).withStyle(ChatFormatting.GRAY));
    }

    // =========================
    // Events
    // =========================

    /** Whoever lends its mouth hears every word of it. */
    @Override
    public void second(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity mouth : Voice.mouthpieces(player)) Everlasting.resound(player, mouth, MOUTHPIECE_RESONANCE);
    }

    @Override
    public void serverTick(long time) {
        if (time % DOUBT_WINDOW != 0) return;
        LOOKING.values().removeIf(look -> look.until <= time);
        DOUBTING.values().removeIf(doubt -> doubt.until <= time);
        BOLD.values().removeIf(until -> until <= time);
        for (Doubt doubt : List.copyOf(DOUBTING.values())) if (Beyonders.isBeyonder(doubt.one) && isHoldingBack(doubt.one)) hesitate(doubt.one);
    }

    @Override
    public boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (DOUBTING.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity one) || one == victim) return false;
        if (Spells.isSpellHit(victim) || !Leaning.comes(one.getRandom(), doubtChance(one), victim, one)) return false;          // a power was held back, or not, as it was cast
        hesitate(one);
        return true;
    }

    @Override
    public void hurt(LivingHurtEvent event) {
        if (LOOKING.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity one)) return;
        Look look = LOOKING.get(one.getUUID());
        if (look == null || look.until <= one.level().getGameTime()) return;
        UUID victim = event.getEntity().getUUID();
        if (!victim.equals(look.at) && !victim.equals(look.speaker)) event.setAmount(event.getAmount() * (1 - ELSEWHERE_CUT));
    }

    @Override
    public void died(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        LOOKING.remove(id);
        DOUBTING.remove(id);
        BOLD.remove(id);
    }

    @Override
    public void clearState(Player player) {
        if (Performance.isPlaying(player, SPEAKING)) Performance.of(player).stop();
        FLOORS.remove(player.getUUID());                         // its beat sees that and lets everyone go
        ASKED.remove(player);
        LOOKING.remove(player.getUUID());
        DOUBTING.remove(player.getUUID());
        BOLD.remove(player.getUUID());
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
        UUID id = player.getUUID();
        LOOKING.values().removeIf(look -> look.speaker.equals(id));
        DOUBTING.values().removeIf(doubt -> doubt.speaker.getUUID().equals(id));
    }

    @Override
    public void stops() {
        LOOKING.clear();
        DOUBTING.clear();
        BOLD.clear();
        FLOORS.clear();
        ASKED.clear();
    }
}

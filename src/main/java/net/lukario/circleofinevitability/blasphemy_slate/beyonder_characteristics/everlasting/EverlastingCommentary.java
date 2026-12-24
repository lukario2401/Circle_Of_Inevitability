package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.combat.Remarks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 2, Commentary (the Commentator, Sequence 8): seeing what everyone is about to do, and saying something about it that counts.
 *
 * What a remark or a praise says and does stands in combat/Remarks, what a creature is inclined to do in combat/Intentions: new ones
 * are added there. A new kind of blow for Critique is one line in Blow.
 */
final class EverlastingCommentary implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int READ_COST = 60, REMARK_COST = 40, PRAISE_COST = 50, CRITIQUE_COST = 80, RUNNING_COST = 60, REVIEW_COST = 100;
    /** What Running Commentary takes every second. */
    static final int RUNNING_UPKEEP = 12;

    // =========================
    // Numbers (ticks, blocks, damage, shares)
    // =========================
    static final int READ_TICKS = 300, READ_EVERY = 10, READ_MOST = 48;
    static final double READ_RADIUS = 24, READ_PER_SEQUENCE = 2, READ_AIM = 10;

    static final double REMARK_RANGE = 20;
    static final float REMARK_DAMAGE = 4, REMARK_RESONANCE = 15;

    static final double PRAISE_RANGE = 20;

    static final double CRITIQUE_RANGE = 16, CRITIQUE_HEARD = 24;
    static final int CRITIQUE_REMEMBERS = 200, CRITIQUE_TICKS = 600;
    static final float CRITIQUE_CUT = 0.4f;

    static final double RUNNING_RANGE = 16, RUNNING_SEES = 24, RUNNING_CLOSE = 12;
    static final float RUNNING_RESONANCE = 4, RUNNING_CUT = 0.25f;
    static final int RUNNING_LOOKS_EVERY = 5, RUNNING_AHEAD = 20, RUNNING_TOLD = 40, RUNNING_TALKS = 80;

    static final double REVIEW_RANGE = 20;
    static final float REVIEW_DAMAGE = 4, REVIEW_PER_RESONANCE = 0.25f, REVIEW_IMPRESSES = 25;

    private static final String READING = "everlasting_reading", COMMENTS = "everlasting_commentary";
    private static final int VOICE = EverlastingFx.VOICE & 0xFFFFFF;

    @Override
    public void setUp() {
        Remarks.addHold((speaker, target, ticks) -> Everlasting.isEverlasting(speaker, Everlasting.COMMENTATOR) ? Everlasting.hold(speaker, target, ticks) : 0);
    }

    private static AbilityWheel.Result result(ServerPlayer player, @Nullable String why) {
        return why == null ? AbilityWheel.Result.DONE : Everlasting.refuse(player, why);
    }

    // =========================
    // Read the Heart
    // =========================

    static AbilityWheel.Result readTheHeart(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, READING, READ_TICKS);
        HudTimer.show(player, READING, "Read the Heart", READ_TICKS, EverlastingFx.LILAC & 0xFFFFFF);
        read(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static double readRadius(LivingEntity caster) {
        return READ_RADIUS + READ_PER_SEQUENCE * Math.max(0, Everlasting.COMMENTATOR - Everlasting.sequenceOf(caster));
    }

    /** Half a second of it: a sign over every head, and advice about the one they look at. How many of them mean the player. */
    static int read(ServerPlayer player, ServerLevel sl) {
        double radius = readRadius(player);
        int hostile = 0;
        for (LivingEntity one : legible(player, sl, radius)) {
            Intentions.Intent intent = Intentions.of(one, sl);
            boolean meansYou = intent.means(player);
            if (meansYou) hostile++;
            EverlastingFx.intention(player, one, intent.kind(), meansYou);
        }
        LivingEntity eyed = AimCreature.pick(player, sl, radius, READ_AIM);
        if (eyed != null && isLegible(player, eyed)) {
            player.sendOverlayMessage(Component.literal(Intentions.advice(player, eyed, sl)).withStyle(Intentions.of(eyed, sl).means(player) ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE));
        }
        return hostile;
    }

    /** Everyone near whose heart can be read, the nearest first. */
    private static List<LivingEntity> legible(ServerPlayer player, ServerLevel sl, double radius) {
        List<LivingEntity> all = Spells.livingAround(player, sl, player.position(), radius);
        all.removeIf(one -> !isLegible(player, one));
        all.sort(Comparator.comparingDouble(player::distanceToSqr));
        return all.size() > READ_MOST ? all.subList(0, READ_MOST) : all;
    }

    private static boolean isLegible(ServerPlayer player, LivingEntity one) {
        return !Information.blocked(player, one) && !Concealment.isHidden(one);
    }

    // =========================
    // Remark
    // =========================

    static AbilityWheel.Result remark(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = EverlastingWords.meant(player, sl);
        String why = target == null ? "Look at the enemy you want to say something about." : EverlastingWords.unheard(player, target, REMARK_RANGE);
        if (why != null) return Everlasting.refuse(player, why);
        remark(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The caster says what fits this one best, and it hits home (combat/Remarks). Which remark it was; null: nothing came to mind. */
    static Remarks.@Nullable Remark remark(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float damage = REMARK_DAMAGE * Everlasting.might(caster, target, Everlasting.COMMENTATOR);      // before the remark costs it a shield or a friend
        Remarks.Remark said = Remarks.TAUNTS.make(caster, target, sl, Everlasting.growth(caster, Everlasting.COMMENTATOR));
        if (said == null) return null;
        EverlastingFx.remark(sl, caster, target, said.id());
        if (target.isAlive()) Spells.strike(caster, target, damage);
        if (target.isAlive()) Everlasting.resound(caster, target, REMARK_RESONANCE);
        return said;
    }

    // =========================
    // Praise
    // =========================

    static AbilityWheel.Result praise(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, Voice.reach(player, PRAISE_RANGE));
        if (friend != null) {
            String why = EverlastingWords.unheard(player, friend, PRAISE_RANGE);
            if (why != null) return Everlasting.refuse(player, why);
        }
        praise(player, friend == null ? player : friend, sl);
        return AbilityWheel.Result.DONE;
    }

    static Remarks.@Nullable Remark praise(LivingEntity caster, LivingEntity friend, ServerLevel sl) {
        Remarks.Remark said = Remarks.PRAISE.make(caster, friend, sl, Everlasting.sequenceOf(caster) <= Everlasting.SECRET_TRANSMITTER ? 2 : 1);
        if (said != null) EverlastingFx.praise(sl, caster, friend, said.id());
        return said;
    }

    // =========================
    // Critique
    // =========================

    /** A kind of blow, how it is called, and what a Commentator has to say about it. The first that fits a blow is its kind. */
    enum Blow {
        SPELL("Spells", "I have read better.", "Too many words for such a small idea."),
        BLAST("Blasts", "Loud is not the same as good."),
        SHOT("Shots", "One always sees it coming. Look at the arc.", "All string, no thought."),
        FIRE("Fire", "Fire again. How original."),
        FALL("Falls", "It is the last step one has to watch."),
        MELEE("Blows", "All shoulder and no wrist.", "The left foot gives it away every time.");

        final String title;
        final List<String> words;

        Blow(String title, String... words) {
            this.title = title;
            this.words = List.of(words);
        }

        /** The name its look goes by (EverlastingFx.critique): "melee", "shot", "fire", "blast", "spell", "fall". */
        String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        static @Nullable Blow of(DamageSource source, LivingEntity victim) {
            if (Spells.isSpellHit(victim) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)) return SPELL;
            if (source.is(DamageTypeTags.IS_EXPLOSION)) return BLAST;
            if (source.is(DamageTypeTags.IS_PROJECTILE)) return SHOT;
            if (source.is(DamageTypeTags.IS_FIRE)) return FIRE;
            if (source.is(DamageTypeTags.IS_FALL)) return FALL;
            return Spells.isMelee(source, victim) ? MELEE : null;
        }
    }

    private record Taken(Blow blow, long at) {}

    /** What a Commentator has taken apart, until when, the oldest first. */
    private static final class Critic {
        final LivingEntity who;
        final Map<Blow, Long> until = new EnumMap<>(Blow.class);

        Critic(LivingEntity who) {
            this.who = who;
        }
    }

    private static final Map<UUID, Taken> LAST_TAKEN = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);
    private static final Map<UUID, Critic> CRITICS = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);

    static AbilityWheel.Result critique(ServerPlayer player, ServerLevel sl) {
        return result(player, takeApart(player, sl));
    }

    /** The same for a mob: false when nothing has hit it or its friends lately. */
    static boolean critique(LivingEntity caster, ServerLevel sl) {
        return takeApart(caster, sl) == null;
    }

    private static @Nullable String takeApart(LivingEntity caster, ServerLevel sl) {
        Blow blow = lastTaken(caster, sl);
        if (blow == null) return "Nothing has hit you or a friend near you in the last 10 seconds.";
        long now = sl.getGameTime();
        Critic critic = CRITICS.computeIfAbsent(caster.getUUID(), id -> new Critic(caster));
        critic.until.values().removeIf(until -> until <= now);
        critic.until.remove(blow);
        while (critic.until.size() >= critiques(caster)) {
            Blow oldest = critic.until.entrySet().stream().min(Map.Entry.comparingByValue()).orElseThrow().getKey();
            critic.until.remove(oldest);
            HudTimer.hide(playerOrNull(caster), hud(oldest));
        }
        critic.until.put(blow, now + CRITIQUE_TICKS);
        HudTimer.show(playerOrNull(caster), hud(blow), blow.title + " -40%", CRITIQUE_TICKS, VOICE);
        SpokenWords.say(caster, blow.words.get(caster.getRandom().nextInt(blow.words.size())), VOICE);
        EverlastingFx.critique(sl, caster, blow.id(), CRITIQUE_TICKS);
        return null;
    }

    /** How many kinds a Commentator can keep in mind at once. */
    static int critiques(LivingEntity caster) {
        int sequence = Everlasting.sequenceOf(caster);
        return sequence <= Everlasting.PHILOSOPHER ? 3 : sequence <= Everlasting.SINGER ? 2 : 1;
    }

    /** The kind of the last blow the caster or a friend near them took, or null. */
    static @Nullable Blow lastTaken(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> side = new ArrayList<>(List.of(caster));     // first: of two blows in the same tick their own counts
        side.addAll(Spells.alliesAround(caster, sl, caster.position(), CRITIQUE_RANGE));
        Taken last = null;
        for (LivingEntity one : side) {
            Taken taken = LAST_TAKEN.get(one.getUUID());
            if (taken != null && sl.getGameTime() - taken.at <= CRITIQUE_REMEMBERS && (last == null || taken.at > last.at)) last = taken;
        }
        return last == null ? null : last.blow;
    }

    /** Who has told this one, or its side, how a blow of this kind is done: null when nobody has. */
    private static @Nullable LivingEntity criticFor(LivingEntity victim, Blow blow, ServerLevel sl) {
        for (Critic critic : CRITICS.values()) {
            Long until = critic.until.get(blow);
            if (until == null || until <= sl.getGameTime() || !critic.who.isAlive() || critic.who.isRemoved() || critic.who.level() != sl) continue;
            if (critic.who == victim || Spells.isFriend(critic.who, victim) && Voice.hears(victim, critic.who, CRITIQUE_HEARD)) return critic.who;
        }
        return null;
    }

    private static String hud(Blow blow) {
        return "everlasting_critique_" + blow.id();
    }

    private static @Nullable Player playerOrNull(LivingEntity one) {
        return one instanceof Player player ? player : null;
    }

    // =========================
    // Running Commentary
    // =========================

    /** Something that is about to hit them: who or what it is, from where, and what is said about it. */
    record Danger(Entity source, Vec3 from, int ticks, String what) {}

    /** Whose blows each speaker was told of, and until when that counts. */
    private static final Map<UUID, Map<UUID, Long>> TOLD = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);

    private static final List<String> TALK = List.of("A bold choice.", "And there it goes again.", "Nobody taught it that, I hope.", "Watch the feet. No, the other feet.",
            "This is where it usually goes wrong.", "One has to admire the persistence.", "And now, a pause.", "I would not have done that.");

    static AbilityWheel.Result runningCommentary(ServerPlayer player, ServerLevel sl) {
        if (isCommenting(player)) {
            endCommentary(player);
            return AbilityWheel.Result.FREE;
        }
        TOLD.put(player.getUUID(), new HashMap<>());
        HudCounter.show(player, COMMENTS, EverlastingFx.WHEEL + "running_commentary", "Commentary", 0, HudCounter.COLOUR_ONLY, VOICE);
        EverlastingFx.runningCommentary(sl, player);
        SpokenWords.say(player, "Good evening, and welcome.", VOICE);
        return AbilityWheel.Result.DONE;
    }

    static boolean isCommenting(Entity who) {
        return TOLD.containsKey(who.getUUID());
    }

    static void endCommentary(ServerPlayer player) {
        if (TOLD.remove(player.getUUID()) == null) return;
        HudCounter.hide(player, COMMENTS);
        player.sendOverlayMessage(Component.literal("You have nothing more to say.").withStyle(ChatFormatting.GRAY));
    }

    /** One second of talking: it is paid for, and sinks into every enemy who hears. False: they fell silent. */
    static boolean talk(ServerPlayer player, ServerLevel sl) {
        if (Silence.isSilenced(player) || !Spells.paySpirituality(player, RUNNING_UPKEEP)) {
            endCommentary(player);
            return false;
        }
        Resonance.addAll(player, Voice.enemiesHearing(player, sl, RUNNING_RANGE), RUNNING_RESONANCE);
        EverlastingFx.runningCommentary(sl, player);
        if (player.tickCount % RUNNING_TALKS == 0 && CurrentFoe.inFight(player, 100)) SpokenWords.say(player, TALK.get(player.getRandom().nextInt(TALK.size())), VOICE);
        return true;
    }

    /** What is about to hit them is said once, and counts as long as it threatens. How many new things there were to tell. */
    static int warn(ServerPlayer player, ServerLevel sl) {
        Map<UUID, Long> told = TOLD.get(player.getUUID());
        if (told == null) return 0;
        long now = sl.getGameTime();
        told.values().removeIf(until -> until <= now);
        Danger first = null;
        int news = 0;
        for (Danger danger : dangers(player, sl)) {
            if (told.put(danger.source.getUUID(), now + RUNNING_TOLD) != null) continue;
            news++;
            if (first == null) first = danger;
        }
        if (first == null) return 0;
        player.sendOverlayMessage(Component.literal(first.what + ", ").append(Threats.side(player, first.from)).append(".").withStyle(ChatFormatting.GOLD));
        EverlastingFx.warned(player, first.from);
        return news;
    }

    /** Everything about to hit them within a second, the most urgent first. */
    static List<Danger> dangers(ServerPlayer player, ServerLevel sl) {
        List<Danger> all = new ArrayList<>();
        for (Threats.Threat threat : Threats.incoming(player, sl, RUNNING_SEES, RUNNING_AHEAD)) {
            String who = threat.source().getName().getString();
            all.add(new Danger(threat.source(), threat.from(), threat.ticks(), switch (threat.kind()) {
                case SHOT -> "A shot";
                case AIMED -> who + " takes aim";
                case FUSE -> who + " is about to burst";
                case CLOSING -> who + " strikes";
            }));
        }
        for (Mob mob : LoseTrack.chasing(player, RUNNING_CLOSE)) {
            if (Spells.isFriend(player, mob) || all.stream().anyMatch(danger -> danger.source == mob)) continue;
            Intentions.Intent intent = Intentions.of(mob, sl);
            if (!intent.threatens(player, RUNNING_AHEAD)) continue;
            all.add(new Danger(mob, mob.position(), intent.soon(), mob.getName().getString() + (intent.kind() == Intentions.Kind.CAST ? " casts" + (intent.what().isEmpty() ? "" : " " + intent.what())
                    : intent.kind() == Intentions.Kind.SHOOT ? " shoots" : intent.kind() == Intentions.Kind.BURST ? " is about to burst" : " strikes")));
        }
        all.sort(Comparator.comparingInt(Danger::ticks));
        return all;
    }

    /** They were told of this one, or of whoever sent it. */
    static boolean wasTold(LivingEntity victim, DamageSource source) {
        Map<UUID, Long> told = TOLD.get(victim.getUUID());
        if (told == null) return false;
        long now = victim.level().getGameTime();
        for (Entity one : new Entity[]{source.getDirectEntity(), source.getEntity()}) if (one != null && told.getOrDefault(one.getUUID(), 0L) > now) return true;
        return false;
    }

    // =========================
    // Review
    // =========================

    private static final List<String> VERDICTS = List.of("One star. I would not fight this again.", "Two stars. One of them is for turning up.", "Three stars. Adequate.",
            "Four stars. I was nearly interested.", "Five stars. I have nothing to add.");

    static AbilityWheel.Result review(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = EverlastingWords.meant(player, sl);
        String why = target == null ? "Look at the enemy you want to review." : EverlastingWords.unheard(player, target, REVIEW_RANGE);
        if (why != null) return Everlasting.refuse(player, why);
        review(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The last word on it: all Resonance the caster has in it becomes damage. The more it listened, the fewer stars it gets. */
    static void review(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float might = Everlasting.might(caster, target, Everlasting.COMMENTATOR);                          // while it still listens
        float used = Resonance.spend(caster, target, Resonance.MAX);
        int stars = stars(used);
        SpokenWords.say(caster, VERDICTS.get(stars - 1), VOICE);
        Spells.strike(caster, target, (REVIEW_DAMAGE + used * REVIEW_PER_RESONANCE) * might);
        boolean dies = !target.isAlive();
        EverlastingFx.review(sl, caster, target, stars, dies);
        if (!dies) return;
        for (LivingEntity one : Voice.enemiesHearing(caster, sl, REVIEW_RANGE)) if (one != target) Everlasting.resound(caster, one, REVIEW_IMPRESSES);
    }

    /** 5 for one that never listened, 1 for one that hung on every word. */
    static int stars(float resonance) {
        return Math.clamp(5 - (int) (resonance / 25), 1, 5);
    }

    // =========================
    // Events
    // =========================

    @Override
    public void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % READ_EVERY == 0 && Timers.active(player, READING)) read(player, sl);
        if (!isCommenting(player)) return;
        if (player.tickCount % RUNNING_LOOKS_EVERY == 0) warn(player, sl);
        if (player.tickCount % 20 == 0) talk(player, sl);
    }

    @Override
    public void serverTick(long time) {
        if (time % 200 != 0) return;
        // whoever has left the Pathway does not tick here any more
        for (UUID id : List.copyOf(TOLD.keySet())) {
            ServerPlayer player = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(id);
            if (player != null && !Everlasting.isEverlasting(player, Everlasting.COMMENTATOR)) endCommentary(player);
        }
        LAST_TAKEN.values().removeIf(taken -> time - taken.at > CRITIQUE_REMEMBERS);
        CRITICS.values().removeIf(critic -> critic.who.isRemoved() && !(critic.who instanceof Player) || critic.until.values().stream().allMatch(until -> until <= time));
    }

    @Override
    public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return;
        Blow blow = Blow.of(event.getSource(), victim);
        if (blow != null) {
            LivingEntity critic = CRITICS.isEmpty() || Spells.isPiercing(victim) ? null : criticFor(victim, blow, sl);
            if (critic != null) {
                event.setAmount(event.getAmount() * (1 - CRITIQUE_CUT));
                EverlastingFx.critiqueHelps(sl, victim, blow.id());
            }
            LAST_TAKEN.put(victim.getUUID(), new Taken(blow, sl.getGameTime()));
        }
        if (!TOLD.isEmpty() && !Spells.isPiercing(victim) && wasTold(victim, event.getSource())) event.setAmount(event.getAmount() * (1 - RUNNING_CUT));
    }

    /** The maps have forgotten a dead player before this runs, so what stands on the screen is taken off whatever they say. */
    @Override
    public void clearState(Player player) {
        TOLD.remove(player.getUUID());
        LAST_TAKEN.remove(player.getUUID());
        CRITICS.remove(player.getUUID());
        Timers.clear(player, READING);
        HudCounter.hide(player, COMMENTS);
        for (Blow blow : Blow.values()) HudTimer.hide(player, hud(blow));
        HudTimer.hide(player, READING);
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override
    public void stops() {
        TOLD.clear();
        CRITICS.clear();
        LAST_TAKEN.clear();
    }
}

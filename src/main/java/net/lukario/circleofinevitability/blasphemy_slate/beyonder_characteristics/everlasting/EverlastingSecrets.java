package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Key 5, Secrets (Secret Transmitter, Sequence 5; The Door 3). A living Secret is whispered into the heart of an enemy that has listened to
 * them. It lies still, then it lives, then it is ripe, all by itself; the climax of the same gate's melody or that gate's Word
 * makes it do its worst (status/Implanted does the living, LivingSecrets says what each does). Besides that: what a friend can be
 * told (Share Knowledge), what one should not read (Dangerous Knowledge), and all of it said aloud at once (Open Secret).
 *
 * Planting takes any creature as the owner, Beyonder mobs do it too (EverlastingHigherMobs). Whoever plants without paying (a sealed
 * letter, the Ravings) calls implant(...). A blow a Secret deals can be told from others with isBiting(...).
 */
final class EverlastingSecrets implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int SECRET_COST = 3500, DOOR_COST = 12000, SHARE_COST = 3000, OPEN_COST = 6000;

    // Planting. Told heart to heart: no wall, no water and no deaf ear keeps it out
    static final double PLANT_RANGE = 24;
    static final float PLANT_RESONANCE = 20;
    static final int PLANT_RAVINGS = 4;
    /** It grows this much faster in whoever is Moved (50 Resonance). */
    static final double MOVED_PACE = 2;
    /** How many of one owner's a heart holds, by Sequence (0 to 9). */
    static final int[] ROOM = {8, 5, 5, 3, 3, 2, 2, 2, 2, 2};
    /** How far away they can look at whoever a Mouthpiece stands beside, and how far off the crosshair one behind a wall may be (degrees). */
    private static final double LOOK = 64, LOOK_OFF = 5;

    // Share Knowledge
    static final double SHARE_LOOK = 24, SHARE_RANGE = 8, SHARE_SIGHT = 64;
    static final int SHARE_TICKS = 3600, SHARE_SHOWN = 12;
    static final float SHARE_MIGHT = 1.10f;

    // Dangerous Knowledge
    static final int READ_RAVINGS = 25;
    static final float READ_BACK = 0.2f;

    // Open Secret
    static final double OPEN_RANGE = 48;

    /** Every so often the host has the thought again (ticks). */
    private static final int THINKS_EVERY = 120;
    /** Whether it finds the word is decided anew this often (ticks): as often as a Beyonder mob thinks of casting. */
    private static final int WORD_WINDOW = 20;

    // what the owner sees of whoever they look at
    private static final double GAZE_RANGE = 48, GAZE_ANGLE = 6;
    private static final int GAZE_EVERY = 10, GAZE_LINES = 4;
    private static final String HUD = "everlasting_secret_";

    private static final int SAID = EverlastingFx.LILAC & 0xFFFFFF;
    private static final String[] OPENED = {"And now you all know.", "It was never much of a secret.", "Let me say that a little louder."};

    /** Harm somebody did, and when. */
    private record Harm(long at, float amount) {}
    private static final Map<UUID, Deque<Harm>> HARM = new HashMap<>();

    /** A friend who knows what the owner knows. */
    private record Share(LivingEntity owner, LivingEntity friend, long until) {}
    private static final Map<UUID, Share> SHARED = new HashMap<>();

    /** Whoever sleeps because of a Dreamer, whom it will fear, and for how long. */
    private record Nightmare(LivingEntity of, int ticks) {}
    private static final Map<UUID, Nightmare> NIGHTMARES = new HashMap<>();

    /** Who has read what should not be read: their next Secret is ripe at once. */
    private static final PlayerSet READ = PlayerSet.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** What the counters of each player say now. */
    private static final Map<UUID, List<String>> SHOWN = PlayerMap.untilLogout();

    @Override
    public void setUp() {
        Implanted.room(owner -> Everlasting.isEverlasting(owner, Everlasting.SECRET_TRANSMITTER) ? room(owner) : 1);
        Implanted.pace(one -> LivingSecrets.of(one) != null && Resonance.atLeast(one.owner(), one.host(), Resonance.Stage.MOVED) ? MOVED_PACE : 1);
        // it does not leap into what has no mind either
        Implanted.addImmunity((owner, host) -> Everlasting.isEverlasting(owner, Everlasting.SECRET_TRANSMITTER) && !Resonance.hasMind(owner, host));
        Root.addHold((one, restriction) -> restriction == RootRestriction.ABILITIES && one instanceof LivingEntity living && isSpeechless(living));
        Casts.addAnyCasterListener((caster, sl, cast) -> deed(caster, sl));
        Slumber.addWakeListener((sleeper, kind) -> {
            Nightmare dream = NIGHTMARES.remove(sleeper.getUUID());
            if (dream != null && sleeper.isAlive()) Fear.apply(sleeper, dream.of, dream.ticks);
        });
    }

    static int cost(Heaven heaven) { return heaven == Heaven.FORMLESS ? DOOR_COST : SECRET_COST; }

    static String description(Heaven heaven) {
        LivingSecrets.Secret secret = LivingSecrets.of(heaven);
        return secret == null ? "Nobody has told this Secret yet."
                : "For an enemy within " + (int) PLANT_RANGE + " blocks that has listened to you (25 Resonance). " + secret.description;
    }

    /** How many Secrets of this one fit into one heart. */
    static int room(LivingEntity owner) { return ROOM[Everlasting.sequenceOf(owner)]; }

    // =========================
    // Their life (what is the same for all of them)
    // =========================

    /** The kind of thing it is for status/Implanted. LivingSecrets asks for each of its table once. */
    static Implanted.Kind kindOf(LivingSecrets.Secret secret) {
        Heaven heaven = secret.heaven;
        return Implanted.kind(LivingSecrets.ID + heaven.id)
                .grows(LivingSecrets.SEED, LivingSecrets.RIPENS)
                .lasts(LivingSecrets.LASTS)
                .every(LivingSecrets.BEAT, (one, sl) -> lives(one, sl, secret))
                .onStage((one, sl) -> stage(one, sl, secret))
                .onWake((one, sl, strength) -> {
                    EverlastingFxHigher.secretWakes(sl, one.host(), heaven, strength);
                    secret.wakes.run(one, sl, strength);
                })
                .onEnd((one, end) -> ends(one, end, secret))
                .leaps(LivingSecrets.LEAPS, (one, from, sl) -> {
                    LivingSecrets.moved(one);
                    EverlastingFxHigher.secretLeaps(sl, from.getBoundingBox().getCenter(), one.host(), heaven);
                    if (one.owner() instanceof ServerPlayer owner) EverlastingOratory.over(owner, heaven.secret() + " found somebody else.");
                    warn(one, secret);
                })
                .register();
    }

    private static void lives(Implanted one, ServerLevel sl, LivingSecrets.Secret secret) {
        LivingEntity host = one.host();
        if (LivingSecrets.isSecond(one)) EverlastingFxHigher.secretLives(sl, host, secret.heaven, one.stage());
        if (Slumber.isAsleep(host)) return;                                          // nobody is there to tell it to
        if (one.age() % THINKS_EVERY < LivingSecrets.BEAT) thinks(one, secret);
        if (secret.isDue(one)) secret.acts.run(one, sl);
    }

    private static void stage(Implanted one, ServerLevel sl, LivingSecrets.Secret secret) {
        EverlastingFxHigher.secretStage(sl, one.host(), secret.heaven, one.stage());
        if (one.stage() == Implanted.Stage.LIVING) warn(one, secret);
        else {
            thinks(one, secret);
            if (one.owner() instanceof ServerPlayer owner) EverlastingOratory.over(owner, secret.heaven.secret() + " is ripe.");
        }
    }

    private static void ends(Implanted one, Implanted.End end, LivingSecrets.Secret secret) {
        if (end == Implanted.End.WOKEN || end == Implanted.End.HOST_DIED || !(one.host().level() instanceof ServerLevel sl)) return;
        if (one.host().isAlive()) EverlastingFxHigher.secretGone(sl, one.host(), secret.heaven);
        if (one.host() instanceof ServerPlayer host) EverlastingOratory.over(host, "It is quiet in there again.");
        if (one.owner() instanceof ServerPlayer owner && end != Implanted.End.LEFT)
            EverlastingOratory.over(owner, secret.heaven.secret() + (end == Implanted.End.CLEANSED ? " was washed out." : " has withered."));
    }

    /** It lives: a player is told what has them, and what helps. */
    private static void warn(Implanted one, LivingSecrets.Secret secret) {
        thinks(one, secret);
        if (one.host() instanceof ServerPlayer player)
            Illusions.whisper(player, Component.literal("A Secret lives in you: " + secret.heaven.secret() + ". A cleanse or a bucket of milk takes out the youngest one."));
    }

    /** A line only the host hears. A creature has nobody to keep it from, and mutters. */
    private static void thinks(Implanted one, LivingSecrets.Secret secret) {
        List<String> thoughts = one.isRipe() ? secret.ripe : secret.living;
        if (thoughts.isEmpty()) return;
        String thought = thoughts.get(one.host().getRandom().nextInt(thoughts.size()));
        if (one.host() instanceof ServerPlayer player) SpokenWords.whisper(player, player, thought, EverlastingFx.glowOf(secret.heaven));
        else SpokenWords.say(one.host(), thought, EverlastingFx.glowOf(secret.heaven), SpokenWords.timeToRead(thought), 0.6f);
    }

    /** A blow from a Secret within, not from anybody's hand. */
    static boolean isBiting(Entity who) { return LivingSecrets.isBiting(who); }

    /** All living or sleeping Secrets of this owner in this heart, the oldest first. */
    static List<Implanted> in(LivingEntity host, LivingEntity owner) {
        List<Implanted> found = new ArrayList<>();
        for (Implanted one : Implanted.in(host)) if (LivingSecrets.of(one) != null && one.owner().getUUID().equals(owner.getUUID())) found.add(one);
        return found;
    }

    // =========================
    // Planting
    // =========================

    static AbilityWheel.Result plant(ServerPlayer player, ServerLevel sl, Heaven heaven) {
        LivingEntity host = meant(player, sl);
        String why = whyNot(player, host, heaven, Resonance.Stage.LISTENING.from);
        if (why != null) return Everlasting.refuse(player, why);
        whisper(player, sl, host, heaven);
        return AbilityWheel.Result.DONE;
    }

    /** The same for a mob: it is enough that the host has heard it at all, players forget a voice so quickly. */
    static boolean plant(LivingEntity caster, ServerLevel sl, LivingEntity host, Heaven heaven) {
        if (whyNot(caster, host, heaven, 1) != null) return false;
        whisper(caster, sl, host, heaven);
        return true;
    }

    /** Only the Secret itself, for nothing and from anywhere, in whoever has a mind: null when there is no room for it. */
    static @Nullable Implanted implant(LivingEntity owner, LivingEntity host, Heaven heaven) {
        LivingSecrets.Secret secret = LivingSecrets.of(heaven);
        if (secret == null || !Resonance.hasMind(owner, host) || !(host.level() instanceof ServerLevel sl)) return null;
        Implanted one = Implanted.plant(owner, host, secret.kind());
        if (one != null) EverlastingFxHigher.secretPlanted(sl, Voice.nearestMouth(owner, host), host, heaven);
        return one;
    }

    private static void whisper(LivingEntity caster, ServerLevel sl, LivingEntity host, Heaven heaven) {
        Implanted one = implant(caster, host, heaven);
        if (one == null) return;
        String told = LivingSecrets.of(heaven).told;
        SpokenWords.say(Voice.nearestMouth(caster, host), told, EverlastingFx.glowOf(heaven), SpokenWords.timeToRead(told), 0.6f);
        if (host instanceof ServerPlayer player) SpokenWords.whisper(player, player, told, EverlastingFx.glowOf(heaven));
        Everlasting.resound(caster, host, PLANT_RESONANCE);
        EverlastingRavings.add(caster, PLANT_RAVINGS);
        if (READ.remove(caster.getUUID())) one.ripen();
    }

    /** Whom they mean: the enemy they look at. One who has listened is felt, and can be meant, through a wall as well. */
    private static @Nullable LivingEntity meant(ServerPlayer player, ServerLevel sl) {
        LivingEntity seen = Spells.aimEnemy(player, sl, LOOK);
        if (seen != null) return seen;
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double most = Math.cos(Math.toRadians(LOOK_OFF));
        LivingEntity best = null;
        for (LivingEntity one : Resonance.listeners(player, sl)) {
            if (!Resonance.atLeast(player, one, Resonance.Stage.LISTENING) || !Spells.isEnemy(player, one) || !Voice.hearsWithin(one, player, PLANT_RANGE)) continue;
            double cos = look.dot(one.getBoundingBox().getCenter().subtract(eye).normalize());
            if (cos < most) continue;
            most = cos;
            best = one;
        }
        return best;
    }

    /** Why it cannot be planted there, or null when it can. */
    static @Nullable String whyNot(LivingEntity caster, @Nullable LivingEntity host, Heaven heaven, float listens) {
        LivingSecrets.Secret secret = LivingSecrets.of(heaven);
        if (secret == null) return "Nobody has told this Secret yet.";
        if (host == null) return "Look at the enemy it is meant for.";
        boolean player = host instanceof Player;
        if (!Resonance.hasMind(caster, host)) return "There is no mind in it that could keep a Secret.";
        if (!Voice.hearsWithin(host, caster, PLANT_RANGE)) return (player ? "They are" : "It is") + " too far away.";
        if (Implanted.find(host, caster, secret.kind()) != null) return heaven.secret() + " is already in " + (player ? "them." : "it.");
        if (Resonance.of(caster, host) < listens) return (player ? "They have" : "It has") + " not listened to you yet: 25 Resonance.";
        if (!Implanted.canPlant(caster, host, secret.kind())) {
            int room = Implanted.roomOf(caster);
            return in(host, caster).size() >= room ? "This heart holds only " + room + " of your Secrets." : "Nothing takes root in " + (player ? "them." : "it.");
        }
        return null;
    }

    // =========================
    // Share Knowledge
    // =========================

    static AbilityWheel.Result shareKnowledge(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = Spells.aimAlly(player, sl, SHARE_LOOK);
        List<LivingEntity> friends = aimed != null ? List.of(aimed)
                : Spells.alliesAround(player, sl, player.position(), SHARE_RANGE).stream().filter(one -> one != player && Spells.isFriend(player, one)).toList();
        if (friends.isEmpty()) return Everlasting.refuse(player, "No friend is near enough to be told.");
        for (LivingEntity friend : friends) share(player, friend, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The friend has the owner's insights, sees whom the owner's voice sits in, and knows where to strike. */
    static void share(LivingEntity owner, LivingEntity friend, ServerLevel sl) {
        for (Heaven heaven : Gates.open(owner)) Gates.lend(friend, heaven, SHARE_TICKS);
        SHARED.put(friend.getUUID(), new Share(owner, friend, sl.getGameTime() + SHARE_TICKS));
        EverlastingFxHigher.shareKnowledge(sl, owner, friend);
        if (friend instanceof ServerPlayer player)
            EverlastingOratory.over(player, "For 3 minutes you know what " + owner.getDisplayName().getString() + " knows.");
    }

    static boolean isTold(LivingEntity friend, LivingEntity owner) {
        Share share = SHARED.get(friend.getUUID());
        return share != null && share.until > friend.level().getGameTime() && share.owner.getUUID().equals(owner.getUUID());
    }

    /** Once a second: every enemy the owner's voice sits in, the nearest first. */
    private static void showListeners(Share share) {
        if (!(share.friend instanceof ServerPlayer player) || player.isRemoved() || !(player.level() instanceof ServerLevel sl)) return;
        Resonance.listeners(share.owner, sl).stream()
                .filter(one -> one != player && one.distanceToSqr(player) <= SHARE_SIGHT * SHARE_SIGHT && Resonance.atLeast(share.owner, one, Resonance.Stage.LISTENING) && Spells.isEnemy(player, one))
                .sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(SHARE_SHOWN)
                .forEach(one -> SpellFx.markFor(player, one, EverlastingFx.LILAC, 20));
    }

    // =========================
    // Dangerous Knowledge
    // =========================

    static AbilityWheel.Result dangerousKnowledge(ServerPlayer player, ServerLevel sl) {
        float most = Spells.maxSpiritualityOf(player);
        if (READ.contains(player.getUUID()) && Spells.spiritualityOf(player) >= most) return Everlasting.refuse(player, "You know enough for now. Tell it to somebody.");
        EverlastingFxHigher.dangerousKnowledge(sl, player);
        Spells.giveSpirituality(player, most * READ_BACK);
        READ.add(player.getUUID());
        EverlastingOratory.over(player, "You should not have read that. Your next Secret is ripe at once.");
        EverlastingRavings.add(player, READ_RAVINGS);
        return AbilityWheel.Result.DONE;
    }

    static boolean hasRead(LivingEntity who) { return READ.contains(who.getUUID()); }

    // =========================
    // Open Secret
    // =========================

    static AbilityWheel.Result openSecret(ServerPlayer player, ServerLevel sl) {
        if (open(player, sl) > 0) return AbilityWheel.Result.DONE;
        boolean seeds = Implanted.of(player).stream().anyMatch(one -> isNear(one, player, sl));
        return Everlasting.refuse(player, seeds ? "They are still seeds. Give them a moment." : "No Secret of yours is within " + (int) OPEN_RANGE + " blocks.");
    }

    /** Every living Secret of this one that is near does its worst. How many did. */
    static int open(LivingEntity caster, ServerLevel sl) {
        List<Implanted> living = ripeEnough(caster, sl);
        if (living.isEmpty()) return 0;
        SpokenWords.say(caster, EverlastingOratory.pick(caster, OPENED), SAID);
        EverlastingFxHigher.openSecret(sl, caster, OPEN_RANGE);
        // sleep comes last: whatever hurts after it would wake the host again
        living.sort(Comparator.comparing(one -> LivingSecrets.of(one).heaven == Heaven.SILVER));
        int woken = 0;
        for (Implanted one : living) {
            if (one.isOver() || !one.host().isAlive()) continue;                       // another one killed it: this one leaps
            one.wake(1);
            woken++;
        }
        return woken;
    }

    /** Those an Open Secret would wake. */
    static List<Implanted> ripeEnough(LivingEntity caster, ServerLevel sl) {
        List<Implanted> living = new ArrayList<>();
        for (Implanted one : Implanted.of(caster)) if (one.isLiving() && isNear(one, caster, sl)) living.add(one);
        return living;
    }

    private static boolean isNear(Implanted one, LivingEntity caster, ServerLevel sl) {
        return LivingSecrets.of(one) != null && one.host().level() == sl && one.host().isAlive() && Spells.distanceToBody(one.host(), caster.getEyePosition()) <= OPEN_RANGE;
    }

    // =========================
    // What the host does (LivingSecrets says what comes of it)
    // =========================

    /** For this second its powers do not come to it. What it is in the middle of goes on. */
    static boolean isSpeechless(LivingEntity host) {
        if (host.level().isClientSide()) return false;
        float chance = 0;
        for (Implanted one : Implanted.in(host)) chance = Math.max(chance, lost(one));
        if (chance <= 0 || Performance.of(host) != null || Song.of(host) != null) return false;
        long window = host.level().getGameTime() / WORD_WINDOW;
        return new Random(host.getUUID().getMostSignificantBits() * 31 + window * 104729).nextFloat() < chance;
    }

    /** How often a word is lost to this one. */
    private static float lost(Implanted one) {
        LivingSecrets.Secret secret = one.isLiving() ? LivingSecrets.of(one) : null;
        return secret == null ? 0 : (float) secret.loses.applyAsDouble(one);
    }

    /** It lets something fly, or uses a trick of its own: is it lost on the way. */
    private static boolean losesIt(LivingEntity host) {
        if (!(host.level() instanceof ServerLevel sl)) return false;
        for (Implanted one : Implanted.in(host)) {
            float chance = lost(one);
            if (chance <= 0 || host.getRandom().nextFloat() >= chance) continue;
            LivingSecrets.stolen(one, sl);
            return true;
        }
        return false;
    }

    /** It has struck, shot or cast. */
    private static void deed(LivingEntity host, ServerLevel sl) {
        for (Implanted one : Implanted.in(host)) {
            LivingSecrets.Secret secret = one.isLiving() && !one.isOver() ? LivingSecrets.of(one) : null;
            if (secret != null && secret.deed != null) secret.deed.run(one, sl);
        }
    }

    /** All the harm it did in the last so many ticks (600 are remembered). */
    static float harmBy(LivingEntity one, int ticks) {
        long since = one.level().getGameTime() - ticks;
        float all = 0;
        for (Harm harm : HARM.getOrDefault(one.getUUID(), new ArrayDeque<>())) if (harm.at >= since) all += harm.amount;
        return all;
    }

    /** From a Dreamer: when it wakes, it is afraid. */
    static void wakesAfraid(LivingEntity sleeper, LivingEntity of, int ticks) {
        NIGHTMARES.put(sleeper.getUUID(), new Nightmare(of, ticks));
    }

    // =========================
    // What the owner sees
    // =========================

    @Override
    public void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % GAZE_EVERY != 0 || !Everlasting.isEverlasting(player, Everlasting.SECRET_TRANSMITTER)) return;
        LivingEntity target = AimCreature.pick(player, sl, GAZE_RANGE, GAZE_ANGLE);
        show(player, target == null ? List.of() : in(target, player));
    }

    /** One line for each Secret in whoever they look at: its gate's sign, its name, how far it is and the seconds it has left. */
    private static void show(ServerPlayer player, List<Implanted> secrets) {
        List<String> before = SHOWN.getOrDefault(player.getUUID(), List.of()), now = new ArrayList<>();
        for (int i = 0; i < Math.min(secrets.size(), GAZE_LINES); i++) {
            Implanted one = secrets.get(i);
            Heaven heaven = LivingSecrets.of(one).heaven;
            boolean more = i == GAZE_LINES - 1 && secrets.size() > GAZE_LINES;
            String words = more ? "and " + (secrets.size() - i) + " more Secrets" : label(one);
            int left = more ? 0 : (one.ticksLeft() + 19) / 20;
            now.add(words + left);
            if (i < before.size() && before.get(i).equals(now.get(i))) continue;
            HudCounter.show(player, HUD + i, EverlastingFx.SMALL + "sigil_" + heaven.id, words, left, more ? HudCounter.COLOUR_ONLY : 0, EverlastingFx.glowOf(heaven));
        }
        for (int i = now.size(); i < before.size(); i++) HudCounter.hide(player, HUD + i);
        if (now.isEmpty()) SHOWN.remove(player.getUUID());
        else SHOWN.put(player.getUUID(), now);
    }

    /** "The Butcher, ripe". */
    static String label(Implanted one) {
        LivingSecrets.Secret secret = LivingSecrets.of(one);
        return (secret == null ? "A Secret" : secret.heaven.secret()) + switch (one.stage()) {
            case SEED -> ", a seed";
            case LIVING -> ", living";
            case RIPE -> ", ripe";
        };
    }

    // =========================
    // Events
    // =========================

    @Override
    public void serverTick(long time) {
        if (time % 20 != 0) return;
        LivingSecrets.sweep(time);
        SHARED.values().removeIf(share -> share.until <= time || !share.friend.isAlive() || share.owner.isRemoved() && Resonance.find(server(), share.owner.getUUID()) == null);
        for (Share share : List.copyOf(SHARED.values())) showListeners(share);
        if (time % 100 != 0) return;
        NIGHTMARES.keySet().removeIf(id -> !(Resonance.find(server(), id) instanceof LivingEntity sleeper) || !Slumber.isAsleep(sleeper));
        HARM.values().removeIf(all -> {
            all.removeIf(harm -> harm.at < time - LivingSecrets.JUDGE_REMEMBERS);
            return all.isEmpty();
        });
    }

    private static net.minecraft.server.MinecraftServer server() { return ServerLifecycleHooks.getCurrentServer(); }

    @Override
    public boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity host) || host == victim || LivingSecrets.isBiting(victim)) return false;
        if (LivingSecrets.guards(host, victim)) return true;
        if (Implanted.in(host).isEmpty()) return false;
        // whoever loves does not strike. A power it has loosed already is only half of what it was (hurt)
        if (!Spells.isSpellHit(victim) && gentle(host, victim) <= 0) return true;
        // a plain creature's fangs, breath or scream is all the magic it has
        boolean trick = !(host instanceof Player) && !Beyonders.isBeyonder(host) && !(source.getDirectEntity() instanceof Projectile) && !Spells.isMelee(source, victim);
        return trick && losesIt(host);
    }

    /** What is left of the host's blows on this one: 1 unless they planted something gentle in it. */
    private static float gentle(LivingEntity host, LivingEntity victim) {
        float left = 1;
        for (Implanted one : Implanted.in(host)) {
            LivingSecrets.Secret secret = one.isLiving() && one.owner().getUUID().equals(victim.getUUID()) ? LivingSecrets.of(one) : null;
            if (secret != null) left = Math.min(left, (float) secret.gentle.applyAsDouble(one));
        }
        return left;
    }

    @Override
    public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim || LivingSecrets.isBiting(victim)) return;
        if (!Implanted.in(attacker).isEmpty()) {
            float left = gentle(attacker, victim);
            if (left < 1) event.setAmount(event.getAmount() * Math.max(left, LivingSecrets.BELOVED));
        }
        Share share = SHARED.isEmpty() ? null : SHARED.get(attacker.getUUID());
        if (share != null && isTold(attacker, share.owner) && !in(victim, share.owner).isEmpty()) event.setAmount(event.getAmount() * SHARE_MIGHT);
    }

    @Override
    public void damaged(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity host) || host == victim || !(host.level() instanceof ServerLevel sl)) return;
        if (LivingSecrets.isBiting(victim) || LivingSecrets.isBiting(host)) return;         // nor is what its thorns give back for a bite its deed
        float harm = Math.min(event.getAmount(), victim.getHealth() + victim.getAbsorptionAmount());
        if (harm <= 0) return;
        HARM.computeIfAbsent(host.getUUID(), id -> new ArrayDeque<>()).addLast(new Harm(sl.getGameTime(), harm));
        for (Implanted one : Implanted.in(host)) {
            LivingSecrets.Secret secret = one.isLiving() ? LivingSecrets.of(one) : null;
            if (secret != null && secret.strikes != null) secret.strikes.run(one, sl, victim, harm);
        }
        deed(host, sl);
    }

    /** A shot of the host's: it may be gone before it flies. */
    private static boolean shoots(Projectile shot) {
        if (shot instanceof FishingHook || shot instanceof ThrownTrident || shot instanceof FireworkRocketEntity) return false;      // a hook, a lost weapon, a flight
        if (!(shot.getOwner() instanceof LivingEntity host) || Implanted.in(host).isEmpty() || !(host.level() instanceof ServerLevel sl)) return false;
        if (losesIt(host)) return true;
        deed(host, sl);
        return false;
    }

    @Override
    public void died(LivingDeathEvent event) {
        UUID id = event.getEntity().getUUID();
        SHARED.remove(id);
        NIGHTMARES.remove(id);
        LivingSecrets.forget(event.getEntity());
    }

    @Override
    public void clearState(Player player) {
        READ.remove(player.getUUID());
        NIGHTMARES.remove(player.getUUID());
        LivingSecrets.forget(player);
        if (player instanceof ServerPlayer owner) show(owner, List.of());
        if (Everlasting.isEverlasting(player, Everlasting.SECRET_TRANSMITTER)) return;
        // they have left the Pathway: nobody tells these any more
        for (Implanted one : Implanted.of(player)) if (LivingSecrets.of(one) != null) one.remove();
        SHARED.values().removeIf(share -> share.owner.getUUID().equals(player.getUUID()));
    }

    @Override
    public void leaves(ServerPlayer player) {
        SHARED.remove(player.getUUID());
        SHARED.values().removeIf(share -> share.owner.getUUID().equals(player.getUUID()));
        NIGHTMARES.remove(player.getUUID());
    }

    @Override
    public void stops() {
        HARM.clear();
        SHARED.clear();
        NIGHTMARES.clear();
        READ.clear();
        SHOWN.clear();
        LivingSecrets.stops();
    }

    /** The one moment no Part is told of. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class SecretEvents {
        private SecretEvents() {}

        @SubscribeEvent
        public static boolean onEverlastingHostShoots(EntityJoinLevelEvent event) {
            return !event.getLevel().isClientSide() && !event.loadedFromDisk() && event.getEntity() instanceof Projectile shot && shoots(shot);
        }
    }
}

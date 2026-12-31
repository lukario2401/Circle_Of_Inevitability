package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Midnight Poems. A poem has four lines, one a second, and each works at once on everybody in reach whom it is meant for. They can resist: 20% for each
 * Sequence they stand above you, 40% more for whoever crouches without striking or has a honeycomb in the ear, and every line they resist wears them down.
 *
 * A new poem is one block in POEMS: its look (PoemsFx.Poem), the Sequence, the price, what it does, its four lines, what each does to enemies and to
 * friends, and what the fourth adds. Its key entry, its icon, its hover text and how it is recited follow from that:
 *
 *   poem(PoemsFx.Poem.PACIFY, 8, 110, "They lose the will to live...").says("It faints", "and withers", "and is", "gone.")
 *           .enemies((recital, one, line) -> ...).last((recital, one, line) -> ...);
 */
final class Poems {

    static final int EVERY = 20, GOES_ON = 80, WORN = 1200, SILVER = 0xC9CEDB;
    static final double RESIST = .2, CLOSED = .4, WEARS = .2, AURA = 8;

    @FunctionalInterface interface Line { void on(Recital recital, LivingEntity one, int line); }

    static final class Verse {
        final PoemsFx.Poem look;
        final int from, cost;
        final String does;
        String[] says = {"", "", "", ""};
        Line enemies = (recital, one, line) -> {}, friends = (recital, one, line) -> {}, last = (recital, one, line) -> {}, lastFriends = (recital, one, line) -> {};
        /** Once a line, with everybody it has reached. */
        java.util.function.BiConsumer<Recital, List<LivingEntity>> all = (recital, heard) -> {};
        /** Walls and helmets do not keep it out from this Sequence on. */
        int throughWalls = -1;

        Verse(PoemsFx.Poem look, int from, int cost, String does) {
            this.look = look;
            this.from = from;
            this.cost = cost;
            this.does = does;
        }

        Verse says(String... lines) { says = lines; return this; }
        Verse enemies(Line what) { enemies = what; return this; }
        Verse friends(Line what) { friends = what; return this; }
        Verse last(Line what) { last = what; return this; }
        Verse lastFriends(Line what) { lastFriends = what; return this; }
        Verse all(java.util.function.BiConsumer<Recital, List<LivingEntity>> what) { all = what; return this; }
        Verse throughWalls(int sequence) { throughWalls = sequence; return this; }
    }

    static final class Recital {
        final LivingEntity you;
        final ServerLevel sl;
        final Verse verse;
        final int sequence;
        /** 1, or a half when it is recited for you. */
        final float strength;
        final long began;
        final float paid;
        int line, heard;
        boolean over;
        final Map<UUID, Integer> lines = new HashMap<>();                       // how many each of them has heard

        Recital(LivingEntity you, ServerLevel sl, Verse verse, float strength, float paid) {
            this.you = you;
            this.sl = sl;
            this.verse = verse;
            this.sequence = DarknessPathway.sequenceOf(you);
            this.strength = strength;
            this.began = sl.getGameTime();
            this.paid = paid;
        }

        int ticks(int ticks) { return Math.max(1, Math.round(DarknessPathway.grownTime(you, verse.from, ticks) * strength)); }
        String tag() { return DarknessPathway.tag("poem_" + verse.look.id, you); }
        /** What only those who hear it may see: from Sequence 2 on nobody else knows of the Threat of Horror. */
        Eyes eyes() { return Eyes.all(sl); }
    }

    static final Map<String, Verse> POEMS = new LinkedHashMap<>();
    private static final Map<UUID, List<Recital>> RECITING = new HashMap<>();
    private static final Map<UUID, int[]> WORN_DOWN = new HashMap<>();          // how many lines they have resisted, and until when that counts
    private static final Map<UUID, Long> PEACE = new HashMap<>(), LULLED = new HashMap<>(), AGITATED = new HashMap<>(), GIVEN_UP = new HashMap<>(), WREATH = new HashMap<>();
    private record Crack(long until, float more) {}
    private static final Map<UUID, Crack> CRACKS = new HashMap<>();
    private record Dusk(LivingEntity who, long until, float left) {}
    private static final Map<UUID, Dusk> DUSK = new HashMap<>();
    private record Dead(ServerLevel level, EntityType<?> type, Vec3 at, float yaw, long when) {}
    /** Who has died since yesterday, for the Elegy. */
    private static final Deque<Dead> DEAD = new ArrayDeque<>();
    private static final int REMEMBERS = 24000, MOST_DEAD = 256, RISE = 5;
    private static final float DUSK_SHIELD = 30, ELEGY = 40;
    private static final net.minecraft.resources.Identifier OLD = Physique.id("darkness_grows_old");

    static {
        poem(PoemsFx.Poem.TRANQUILIZE, 8, 90, "Friends lose one bad effect and all fear with each line. Creatures forget their anger and are Calm for 2 seconds. Whoever has lost control shows it at the fourth line, and staggers for 2 seconds.")
                .says("When once the sun", "sinks in the west,", "and dewdrops pearl", "the evening's breast.")
                .friends((recital, one, line) -> soothes(recital, one))
                .enemies((recital, one, line) -> {
                    PoemsFx.sunSinks(recital.eyes(), one, recital.you);
                    if (one instanceof Mob mob) mob.setTarget(null);
                    Moods.calm(recital.you, one, recital.ticks(40));
                })
                .last((recital, one, line) -> {
                    if (Madness.get(one) <= 0) return;
                    PoemsFx.trueShape(recital.eyes(), one);
                    Root.applyOwned(one, "darkness_true_shape", 40, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
                });
        poem(PoemsFx.Poem.LULLABY, 8, 120, "Calm for 3 seconds and 1 Tide with each line, and 2 more Tide at the fourth. Creatures that hear it to the end believe that they only dreamed you.")
                .says("Calm is the morn", "without a sound,", "calm as to suit", "a calmer grief.")
                .enemies((recital, one, line) -> {
                    PoemsFx.cradle(recital.eyes(), one, recital.you, 60, DarknessPathway.tag("cradle", one));
                    if (recital.sequence <= 7) LULLED.put(one.getUUID(), recital.sl.getGameTime() + 200);
                    Moods.calm(recital.you, one, recital.ticks(60));
                    Tide.raise(recital.you, one, (DarknessGrowth.LULLABY.at(recital.sequence) - 2) / 4 * recital.strength);
                })
                .last((recital, one, line) -> {
                    Tide.raise(recital.you, one, 2 * recital.strength);
                    if (one instanceof Mob mob) {
                        mob.setTarget(null);
                        mob.setLastHurtByMob(null);
                        Forgotten.apply(mob, recital.you, 1200);
                    }
                    if (recital.sequence == 0 && Sleepers.of(one) instanceof Sleepers.Sleep sleep) Sleepers.longer(sleep, one instanceof Player ? 120 : DarknessPathway.great(one) ? 200 : Endings.FOR_EVER);
                });
        poem(PoemsFx.Poem.PACIFY, 8, 110, "They lose the will to live: 15% weaker and slower for 6 seconds, and the lines add up. After the fourth they lie limp for 3 seconds.")
                .says("It faints", "and withers", "and is", "gone.")
                .enemies(Poems::withers).last(Poems::givesUp);
        poem(PoemsFx.Poem.THREAT_OF_HORROR, 8, 110, "Horror for 3 seconds with each line, and 1 Tide for whoever moves. After the fourth they run away from you for 4 seconds and drop what they are holding. Players keep it.")
                .says("The Flower", "that once has bloomed", "forever", "dies.")
                .enemies(Poems::threatens).last(Poems::runs).throughWalls(6);
        poem(PoemsFx.Poem.AGITATE, 6, 600, "You sing it. With each line they strike whoever is nearest for 3 seconds, friend or not. After the fourth the crack in their soul shows for 10 seconds, and every blow that hits it does a quarter more.")
                .says("Things fall apart,", "the centre", "cannot", "hold.")
                .enemies((recital, one, line) -> {
                    int ticks = Math.round((recital.sequence <= 5 ? 80 : 60) * recital.strength);
                    if (DarknessPathway.great(one)) ticks /= 2;
                    PoemsFx.agitated(recital.eyes(), one, ticks, DarknessPathway.tag("agitated", one));
                    AGITATED.put(one.getUUID(), recital.sl.getGameTime() + ticks);
                    LivingEntity nearest = Spells.nearest(recital.sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(16), other -> other != one && other != recital.you && other.isAlive() && !other.isSpectator()), one);
                    if (nearest != null) Taunt.apply(one, nearest, ticks);
                })
                .last((recital, one, line) -> {
                    int ticks = DarknessPathway.great(one) ? 100 : 200;
                    CRACKS.put(one.getUUID(), new Crack(recital.sl.getGameTime() + ticks, recital.sequence == 0 ? 1.5f : recital.sequence <= 4 ? 4 / 3f : 1.25f));
                    PoemsFx.soulCrack(recital.eyes(), one, recital.lines.getOrDefault(one.getUUID(), 1), ticks, DarknessPathway.tag("crack", one));
                    if (recital.sequence <= 1) {
                        Curse.gives(recital.you, one, 1, Misfortune.MAX_LEVEL);
                        Misfortune.trigger(one, false);
                    }
                });
        poem(PoemsFx.Poem.ELEGY, 0, 56000, "A poem of Death, for the dead. Each line does 40 damage to every enemy, and whoever has died within 48 blocks since yesterday rises to fight for you until morning. After the fourth they take the place of whoever is about to die on your side, once each.")
                .says("The paths", "of glory", "lead but", "to the grave.")
                .enemies((recital, one, line) -> DarknessPathway.strikeFlat(recital.you, one, ELEGY * recital.strength, DarknessPathway.How.THROUGH))
                .all((recital, heard) -> rise(recital))
                .lastFriends((recital, one, line) -> {
                    WREATH.put(one.getUUID(), recital.sl.getGameTime() + 12000);
                    PoemsFx.wreath(recital.eyes(), one, 1200, DarknessPathway.tag("wreath", one));
                });
        poem(PoemsFx.Poem.EVENSONG, 0, 56000, "A poem of the Twilight Giant, for the evening. Each line is a shield for 30 damage for everybody on your side. After the fourth enemies grow old in that light: their armour and weapons are half as good for a minute.")
                .says("Sunset", "and evening star,", "and one clear call", "for me.")
                .friends((recital, one, line) -> {
                    float left = Math.min(4 * DUSK_SHIELD, (DUSK.get(one.getUUID()) instanceof Dusk dusk && dusk.until > recital.sl.getGameTime() ? dusk.left : 0) + DUSK_SHIELD * recital.strength);
                    DUSK.put(one.getUUID(), new Dusk(one, recital.sl.getGameTime() + 1200, left));
                    PoemsFx.duskShield(recital.eyes(), one, (int) Math.ceil(left / DUSK_SHIELD), 1200, DarknessPathway.tag("dusk", one));
                })
                .last((recital, one, line) -> {
                    int ticks = DarknessPathway.great(one) ? 600 : 1200;
                    PoemsFx.growsOld(recital.eyes(), one, ticks, DarknessPathway.tag("old", one));
                    Enfeebled.apply(one, "darkness_old", .5f, ticks);
                    if (one.getAttribute(Attributes.ARMOR) == null) return;
                    one.getAttribute(Attributes.ARMOR).addOrUpdateTransientModifier(new AttributeModifier(OLD, -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                    Later.run(recital.sl, ticks, () -> one.getAttribute(Attributes.ARMOR).removeModifier(OLD));
                });
    }

    private Poems() {}

    static void init() {
        Silence.addCastsThrough((player, key) -> key == 2 && DarknessPathway.isDarkness(player, 7));
        Slumber.addImmunity(one -> isSoothed(one));
        Fear.addImmunity(one -> isSoothed(one));
        Casts.addAnyCasterListener((caster, sl, cast) -> interrupts(caster));
    }

    private static Verse poem(PoemsFx.Poem look, int from, int cost, String does) {
        Verse verse = new Verse(look, from, cost, does);
        POEMS.put(look.id, verse);
        return verse;
    }

    /** One entry for each poem. */
    static void entries(AbilityWheel key) {
        for (Verse verse : POEMS.values()) DarknessPathway.add(key, verse.look.id, verse.look.title, verse.from, verse.cost, (player, sl) -> cast(player, sl, verse), verse.does).free(player -> isReciting(player, verse)).notCopyable();
    }

    // ---------- reciting ----------

    /** At Sequence 8 you need your voice: silence and water take it. */
    static boolean hasVoice(LivingEntity you) { return DarknessPathway.sequenceOf(you) <= 7 || !Silence.isSilenced(you) && !you.isUnderWater(); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl, Verse verse) {
        List<Recital> now = RECITING.getOrDefault(player.getUUID(), List.of());
        for (Recital one : List.copyOf(now)) if (one.verse == verse) {          // you have heard enough
            ends(one, true);
            return AbilityWheel.Result.FREE;
        }
        if (!hasVoice(player)) return DarknessPathway.refuse(player, "You have no voice.");
        int sequence = DarknessPathway.sequenceOf(player);
        float strength = 1;
        if (!now.isEmpty()) {
            if (sequence > 5) for (Recital one : List.copyOf(now)) ends(one, true);
            else if (now.size() >= 2) return DarknessPathway.refuse(player, "Two poems at once are enough.");
            else if (sequence > 0) strength = .5f;
        }
        begins(player, sl, verse, strength, Spells.costFor(player, DarknessPathway.price(player, verse.look.id, verse.cost)));
        return AbilityWheel.Result.DONE;
    }

    static Recital begins(LivingEntity you, ServerLevel sl, Verse verse, float strength, float paid) {
        Recital recital = new Recital(you, sl, verse, strength, paid);
        RECITING.computeIfAbsent(you.getUUID(), id -> new ArrayList<>()).add(recital);
        PoemsFx.begins(recital.eyes(), you, verse.look, EVERY, recital.tag());
        if (strength < 1) {                                                                                  // one of your spirits recites it
            PoemsFx.singer(recital.eyes(), you, EVERY * 4 + 10, recital.tag() + "_singer");
            SpiritsFx.spiritSounds(recital.eyes(), you.position(), Spirits.helper(you, 1), .5f);
        }
        else if (recital.sequence <= 6) PoemsFx.sings(recital.eyes(), you, EVERY * 4, recital.tag() + "_sings");
        if (verse.look == PoemsFx.Poem.EVENSONG) PoemsFx.evening(recital.eyes(), you, EVERY * 4 + 40, recital.tag() + "_evening");
        return recital;
    }

    private static boolean isReciting(LivingEntity you, Verse verse) { return RECITING.getOrDefault(you.getUUID(), List.of()).stream().anyMatch(one -> one.verse == verse); }

    static boolean isReciting(LivingEntity you) { return RECITING.containsKey(you.getUUID()); }

    /** Lines you do not speak are paid back. */
    private static void ends(Recital recital, boolean early) {
        if (recital.over) return;
        recital.over = true;
        if (RECITING.get(recital.you.getUUID()) instanceof List<Recital> all) {
            all.remove(recital);
            if (all.isEmpty()) RECITING.remove(recital.you.getUUID());
        }
        if (early) {
            PoemsFx.stops(recital.eyes(), recital.you, recital.tag());
            Spells.giveSpirituality(recital.you, recital.paid * (PoemsFx.Poem.LINES - recital.line) / PoemsFx.Poem.LINES);
        }
        if (recital.you instanceof ServerPlayer player && !isReciting(player)) DarknessHud.hideVerses(player);
    }

    /** Before Sequence 6 a poem ends when you strike or cast something else. */
    static void interrupts(LivingEntity you) {
        if (RECITING.isEmpty() || !RECITING.containsKey(you.getUUID()) || DarknessPathway.sequenceOf(you) <= 6) return;
        for (Recital one : List.copyOf(RECITING.get(you.getUUID()))) if (you.level().getGameTime() > one.began) ends(one, true);
    }

    /** At Sequence 8 a blow still stops a poem. */
    static void struck(LivingEntity you) {
        if (RECITING.isEmpty() || !RECITING.containsKey(you.getUUID()) || DarknessPathway.sequenceOf(you) <= 7) return;
        for (Recital one : List.copyOf(RECITING.get(you.getUUID()))) ends(one, true);
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 200 == 0) sweep(server.overworld().getGameTime());
        for (List<Recital> all : List.copyOf(RECITING.values())) for (Recital recital : List.copyOf(all)) {
            LivingEntity you = recital.you;
            if (!you.isAlive() || you.isRemoved() || you.level() != recital.sl) {
                ends(recital, false);
                continue;
            }
            if (!hasVoice(you)) {
                ends(recital, true);
                continue;
            }
            long age = recital.sl.getGameTime() - recital.began;
            if (age < 5 || (age - 5) % EVERY != 0) continue;
            speaks(recital, recital.line++);
            if (recital.line >= PoemsFx.Poem.LINES) ends(recital, false);
        }
    }

    static double reach(LivingEntity you) { return DarknessGrowth.POEMS.at(DarknessPathway.sequenceOf(you)); }

    private static void speaks(Recital recital, int line) {
        LivingEntity you = recital.you;
        ServerLevel sl = recital.sl;
        double radius = reach(you);
        boolean secret = recital.sequence <= 2 && (recital.verse.look == PoemsFx.Poem.THREAT_OF_HORROR || recital.verse.look == PoemsFx.Poem.AGITATE);
        PoemsFx.line(recital.eyes(), you, recital.verse.look, line, Math.min(radius, 32));
        if (!secret) SpokenWords.say(you, recital.verse.says[line], SILVER);
        else if (you instanceof ServerPlayer player) SpokenWords.whisper(player, you, recital.verse.says[line], SILVER);
        if (you instanceof ServerPlayer player) DarknessHud.verses(player, line + 1, PoemsFx.Poem.LINES);
        boolean last = line == PoemsFx.Poem.LINES - 1, walls = recital.sequence <= recital.verse.throughWalls || recital.sequence <= 4;
        List<LivingEntity> hear = new ArrayList<>(walls ? Spells.enemiesAround(you, sl, you.position(), radius) : Voice.enemiesHearing(you, sl, radius));
        for (LivingEntity one : NightDomain.enemiesIn(you)) if (!hear.contains(one)) hear.add(one);          // there the night itself recites
        List<LivingEntity> heard = new ArrayList<>();
        for (LivingEntity one : hear) {
            if (recital.sequence > 6 && BodyKind.of(one) == BodyKind.SPIRIT || Voice.isDeaf(one) && !Sleepers.isAsleep(one)) continue;
            if (resists(you, one, last)) continue;
            heard.add(one);
            recital.lines.merge(one.getUUID(), 1, Integer::sum);
            Later.run(sl, PoemsFx.waveTicks(Math.min(radius, 32), Math.min(32, one.distanceTo(you))), () -> {
                if (!one.isAlive() || one.level() != sl) return;
                recital.verse.enemies.on(recital, one, line);
                if (last && one.isAlive()) recital.verse.last.on(recital, one, line);
            });
            if (recital.sequence <= 3 && one instanceof ServerPlayer player) DarknessHud.grey(player, 25);
        }
        List<LivingEntity> friends = new ArrayList<>(Voice.alliesHearing(you, sl, radius));
        friends.removeIf(one -> !Spells.isFriend(you, one));                                                 // whoever is kept apart from you is neither
        if (!friends.contains(you)) friends.add(you);
        for (LivingEntity one : friends) {
            recital.verse.friends.on(recital, one, line);
            if (last) recital.verse.lastFriends.on(recital, one, line);
        }
        recital.verse.all.accept(recital, heard);
        recital.heard = heard.size();
        if (last && you instanceof ServerPlayer player && heard.size() + friends.size() - 1 >= 3) net.lukario.circleofinevitability.advancing.Acting.did(player, "poem_heard");
    }

    // ---------- whoever resists ----------

    static double odds(LivingEntity you, LivingEntity one, boolean last) {
        int sequence = DarknessPathway.sequenceOf(you);
        if (last && sequence == 0) return 0;
        double odds = RESIST * Math.max(0, SequenceGap.of(one, you));
        if (one.isCrouching() && !one.swinging) odds += CLOSED;
        if (sequence > 4 && (one.getOffhandItem().is(Items.HONEYCOMB) || one.getItemBySlot(EquipmentSlot.HEAD).is(Items.HONEYCOMB))) odds += CLOSED;
        int[] worn = WORN_DOWN.get(one.getUUID());
        if (worn != null && worn[1] > one.level().getServer().getTickCount()) odds -= WEARS * worn[0];
        return Math.max(0, odds);
    }

    private static boolean resists(LivingEntity you, LivingEntity one, boolean last) {
        double odds = odds(you, one, last);
        if (odds <= 0 || one.getRandom().nextDouble() >= odds) return false;
        int now = one.level().getServer().getTickCount();
        int[] worn = WORN_DOWN.get(one.getUUID());
        WORN_DOWN.put(one.getUUID(), new int[]{(worn != null && worn[1] > now ? worn[0] : 0) + 1, now + WORN});
        PoemsFx.resists(Eyes.all((ServerLevel) one.level()), one);
        if (DarknessPathway.sequenceOf(you) <= 1) Curse.gives(you, one, 1, Misfortune.MAX_LEVEL);
        return true;
    }

    // ---------- Tranquilize ----------

    private static void soothes(Recital recital, LivingEntity one) {
        var bad = Spells.harmfulEffects(one);
        if (!bad.isEmpty()) one.removeEffect(bad.getFirst().getEffect());
        Fear.end(one);
        Moods.ends(one);
        if (recital.sequence <= 6) Healing.apply(recital.you, one, (8 - recital.sequence) * recital.strength);
        if (recital.sequence <= 4) Madness.reduce(one, 1);
        if (recital.sequence <= 3) PEACE.put(one.getUUID(), recital.sl.getGameTime() + 400);
        if (recital.sequence <= 1) Misfortune.clear(one);
        if (recital.sequence == 0) Madness.clear(one);
    }

    static boolean isSoothed(LivingEntity one) { return !PEACE.isEmpty() && PEACE.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    // ---------- Pacify ----------

    private static void withers(Recital recital, LivingEntity one, int line) {
        PoemsFx.withers(recital.eyes(), one, line);
        float each = recital.sequence <= 2 ? .25f : recital.sequence <= 5 ? .2f : .15f;
        float share = Math.min(.9f, each * recital.lines.getOrDefault(one.getUUID(), 1) * recital.strength);
        int ticks = DarknessPathway.great(one) ? recital.ticks(120) / 2 : recital.ticks(120);
        Enfeebled.apply(one, "darkness_pacify", share, ticks);
        Tempo.apply(one, "darkness_pacify", 1 - share, ticks);
        if (recital.sequence <= 3) NoHeal.apply(one, ticks);
        Tide.touched(recital.you, one);
    }

    private static void givesUp(Recital recital, LivingEntity one, int line) {
        boolean great = DarknessPathway.great(one);
        if (recital.sequence <= 4 && !great && one.getHealth() < one.getMaxHealth() * .2f) {
            Spells.execute(recital.you, one);
            return;
        }
        int ticks = DarknessPathway.hold(recital.you, one, "limp", 8, Math.round(60 * recital.strength));
        if (ticks == 0) return;
        Slumber.putOwned(one, ticks, Slumber.Kind.LIMP, "darkness_limp");
        PoemsFx.limp(recital.eyes(), one, ticks, DarknessPathway.tag("limp", one));
        if (recital.sequence == 0) GIVEN_UP.put(one.getUUID(), recital.sl.getGameTime() + ticks);
        if (recital.sequence <= 1 && great) for (Mob mob : recital.sl.getEntitiesOfClass(Mob.class, one.getBoundingBox().inflate(32), mob -> mob != one && !Spells.isBoss(mob) && mob.getTarget() == recital.you)) Forgotten.apply(mob, recital.you, 120);
    }

    // ---------- the Threat of Horror ----------

    private static void threatens(Recital recital, LivingEntity one, int line) {
        int ticks = Math.round((Spirits.singsAlong(recital.you) ? 80 : 60) * recital.strength);
        PoemsFx.bloomDies(recital.sequence <= 2 && one instanceof ServerPlayer player ? Eyes.only(player) : recital.eyes(), one);
        boolean moves = one.getKnownMovement().horizontalDistanceSqr() > .0004;
        Moods.horror(recital.you, one, DarknessPathway.grownTime(recital.you, 8, ticks));
        if (moves) Tide.raise(recital.you, one, recital.strength);
        if (recital.sequence <= 1 && Misfortune.level(one) < 3) Curse.gives(recital.you, one, 1, 3);
    }

    private static void runs(Recital recital, LivingEntity one, int line) {
        LivingEntity you = recital.you;
        ServerLevel sl = recital.sl;
        boolean great = DarknessPathway.great(one);
        Moods.horror(you, one, Math.round(80 * recital.strength));
        if (!(one instanceof Player)) Disarm.apply(one, great ? 40 : 80);
        if (recital.sequence <= 3 && !great && (one.getHealth() < 20 || SequenceGap.of(you, one) >= 5 && one.getRandom().nextBoolean())) {
            Spells.execute(you, one);
            return;
        }
        if (recital.sequence <= 4) Later.repeat(sl, 5, 80, tick -> {            // what they run into in the dark hurts them
            if (!one.isAlive() || one.level() != sl) return false;
            if (!one.horizontalCollision || LightsOut.light(one) >= 8) return true;
            DarknessPathway.strike(you, one, DarknessPathway.grown(you, 4, 10), DarknessPathway.How.PLAIN);
            return false;
        });
        if (recital.sequence == 0) Later.repeat(sl, 2, great ? 40 : 80, tick -> {
            if (!one.isAlive() || one.level() != sl || !you.isAlive()) return false;
            Spells.faceNow(one, you.getEyePosition());
            return true;
        });
    }

    // ---------- Elegy ----------

    static void dies(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl) || !(one instanceof Mob) || Spells.isBoss(one) || Marionette.isMarionette(one) || BodyKind.of(one) == BodyKind.CONSTRUCT) return;
        DEAD.addLast(new Dead(sl, one.getType(), one.position(), one.getYRot(), sl.getGameTime()));
        if (DEAD.size() > MOST_DEAD) DEAD.removeFirst();
    }

    @SuppressWarnings("unchecked")
    private static void rise(Recital recital) {
        ServerLevel sl = recital.sl;
        long time = Night.time(sl);
        int ticks = (int) Math.max(1200, Math.floorMod(24000 - time, 24000L)), many = 0;
        for (Dead dead : List.copyOf(DEAD)) {
            if (many >= RISE * recital.strength || dead.level != sl || dead.at.distanceTo(recital.you.position()) > 48 || sl.getGameTime() - dead.when > REMEMBERS) continue;
            many++;
            DEAD.remove(dead);
            PoemsFx.deadRises(recital.eyes(), dead.at, dead.yaw);
            Later.run(sl, PoemsFx.DEAD_RISE, () -> {
                if (!recital.you.isAlive()) return;
                Mob risen = Marionette.spawnSummon((EntityType<? extends Mob>) dead.type, recital.you, sl, dead.at, dead.yaw, ticks);
                if (risen != null) PoemsFx.deadShade(recital.eyes(), risen, 100, DarknessPathway.tag("shade", risen));
            });
        }
    }

    /** One of the dead takes the place of whoever is about to die on your side. */
    static boolean saves(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        if (WREATH.isEmpty() || WREATH.getOrDefault(victim.getUUID(), 0L) <= victim.level().getGameTime() || !DeathSaves.allowed(victim, source, false)) return false;
        WREATH.remove(victim.getUUID());
        if (victim instanceof Player) DeathSaves.undoBlow(victim);
        else victim.setHealth(victim.getMaxHealth() * .3f);
        DeathSaves.grace(victim, DeathSaves.GRACE);
        PoemsFx.deadTakesTheirPlace(Eyes.all((ServerLevel) victim.level()), victim, DarknessPathway.tag("wreath", victim));
        return true;
    }

    // ---------- blows ----------

    /** What a blow becomes: the crack in a soul, somebody who has given up, a shield of dusk. */
    static float strikes(LivingEntity victim, @Nullable LivingEntity attacker, float amount) {
        long now = victim.level().getGameTime();
        if (attacker != null && CRACKS.get(victim.getUUID()) instanceof Crack crack && crack.until > now) {
            amount *= crack.more;
            PoemsFx.soulCrackHit(Eyes.all((ServerLevel) victim.level()), victim, attacker);
        }
        if (attacker != null && !GIVEN_UP.isEmpty() && GIVEN_UP.getOrDefault(victim.getUUID(), 0L) > now && DarknessPathway.isDarkness(attacker, 0)) {
            GIVEN_UP.remove(victim.getUUID());
            amount *= 2;
        }
        // from Sequence 3 on the agitated strike themselves for a fifth of it
        if (attacker != null && attacker != victim && AGITATED.getOrDefault(attacker.getUUID(), 0L) > now && Taunt.isTaunted(attacker)) {
            float own = amount / 5;
            LivingEntity one = attacker;
            Later.run((ServerLevel) victim.level(), 1, () -> { if (one.isAlive()) one.hurtServer((ServerLevel) one.level(), one.damageSources().magic(), own); });
        }
        if (DUSK.get(victim.getUUID()) instanceof Dusk dusk) {
            if (dusk.until <= now) DUSK.remove(victim.getUUID());
            else {
                float taken = Math.min(dusk.left, amount), left = dusk.left - taken;
                amount -= taken;
                String tag = DarknessPathway.tag("dusk", victim);
                Eyes.all((ServerLevel) victim.level()).clear(victim, tag);
                if (left <= 0) DUSK.remove(victim.getUUID());
                else {
                    DUSK.put(victim.getUUID(), new Dusk(victim, dusk.until, left));
                    PoemsFx.duskShield(Eyes.all((ServerLevel) victim.level()), victim, (int) Math.ceil(left / DUSK_SHIELD), (int) (dusk.until - now), tag);
                }
            }
        }
        return amount;
    }

    /** From Sequence 7 on whoever goes under in a Lullaby dreams what you want. */
    static boolean isLulled(LivingEntity one) { return LULLED.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    /** From Sequence 2 on whoever comes near and has not struck you yet is Calm. */
    static void presence(ServerPlayer you, ServerLevel sl) {
        if (DarknessPathway.sequenceOf(you) > 2) return;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), AURA))
            if ((one instanceof Enemy || one instanceof Player || one instanceof Mob mob && mob.getTarget() == you) && !Provoked.within(you, one, 1200) && !Moods.isInHorror(one)) Moods.calm(you, one, 45);
    }

    // ---------- the end ----------

    private static void sweep(long now) {
        for (Map<UUID, Long> all : List.of(PEACE, LULLED, AGITATED, GIVEN_UP, WREATH)) all.values().removeIf(until -> until <= now);
        CRACKS.values().removeIf(crack -> crack.until <= now);
        DEAD.removeIf(dead -> now - dead.when > REMEMBERS);
        if (WORN_DOWN.size() > 256) WORN_DOWN.clear();
    }

    static void forget(LivingEntity who) {
        for (Recital one : List.copyOf(RECITING.getOrDefault(who.getUUID(), List.of()))) ends(one, false);
        DUSK.remove(who.getUUID());
    }

    static void stops() {
        for (Map<UUID, ?> all : List.of(RECITING, WORN_DOWN, PEACE, LULLED, AGITATED, GIVEN_UP, WREATH, CRACKS, DUSK)) all.clear();
        DEAD.clear();
    }
}

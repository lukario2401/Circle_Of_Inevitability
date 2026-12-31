package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Lies: something false that comes true for whoever believes it. The yellow line, the believers, the tearing and the closing of eyes come by themselves; what it
 * is, what it does as long as it is a Lie and what it does when it is true is yours:
 *
 *   Lies.Lie lie = Lies.of(you, sl, spot, "painted_wall").shape(FiveEyesFx.Lie.THING, 2).lasts(400)
 *           .sound()                              // it can be heard: a Warden falls for it too
 *           .every((lie, sl) -> ...)              // each tick: who runs from it, who steps in
 *           .whenTrue((lie, who) -> ...)          // it has just come true for this one
 *           .onEnd(lie -> ...)                    // torn, over, replaced
 *           .put();
 *   Lies.of(you, body, "image")                   // the Lie is somebody: it is where they are, and gone with them
 *   lie.believe(who)      lie.isTrueFor(who)      Lies.of(entity)        // the Lie this body is
 *
 * For whom it comes true: Sequence 8 to 5 only whoever believes it, 4 and 3 every enemy who can see it, 2 and stronger the whole world.
 */
public final class Lies {

    /** 20 seconds, unless it says otherwise. */
    static final int LASTS = 400;

    public static final class Lie {
        final LivingEntity you;
        final ServerLevel sl;
        final String kind;
        final @Nullable LivingEntity body;
        final long began;
        Vec3 at;
        FiveEyesFx.Lie shape = FiveEyesFx.Lie.PERSON;
        float size = 1;
        boolean sound, world, over, counts = true, forEver;
        int lasts = LASTS;
        BiConsumer<Lie, ServerLevel> every = (lie, sl) -> {};
        BiConsumer<Lie, LivingEntity> whenTrue = (lie, who) -> {};
        Consumer<Lie> onEnd = lie -> {};
        final Set<UUID> believers = new HashSet<>();
        final java.util.Map<UUID, Integer> looks = new java.util.HashMap<>();

        private Lie(LivingEntity you, ServerLevel sl, Vec3 at, @Nullable LivingEntity body, String kind) {
            this.you = you;
            this.sl = sl;
            this.at = at;
            this.body = body;
            this.kind = kind;
            this.began = sl.getServer().getTickCount();
        }

        public Lie shape(FiveEyesFx.Lie shape, float size) {
            this.shape = shape;
            this.size = size;
            return this;
        }

        public Lie lasts(int ticks) { lasts = ticks; return this; }
        public Lie sound() { sound = true; return this; }
        /** It does not count toward the Lies one can have at once: your own face, your puppets. */
        public Lie free() { counts = false; return this; }
        public Lie every(BiConsumer<Lie, ServerLevel> action) { every = action; return this; }
        public Lie whenTrue(BiConsumer<Lie, LivingEntity> action) { whenTrue = action; return this; }
        /** It stays for good, also when you are gone (until the server stops). */
        Lie forEver() { forEver = true; return this; }
        public Lie onEnd(Consumer<Lie> action) { onEnd = action; return this; }

        /** The world holds only so many of yours: the oldest goes. */
        public Lie put() {
            if (counts) {
                List<Lie> all = of(you);
                all.removeIf(lie -> !lie.counts);
                for (int i = 0; i <= all.size() - most(you); i++) all.get(i).end();
            }
            ALL.add(this);
            line();
            return this;
        }

        public Vec3 at() { return body == null ? at : body.position(); }
        public LivingEntity owner() { return you; }
        public int age() { return (int) (sl.getServer().getTickCount() - began); }
        public int left() { return forEver ? 1000000 : lasts - age(); }
        public boolean isBelieved() { return world || !believers.isEmpty(); }
        public boolean isTrueFor(@Nullable LivingEntity who) { return who != null && (world || believers.contains(who.getUUID())); }

        /** They fell for it: an eye shuts, and it comes true. */
        public void believe(LivingEntity who) {
            if (over || !Spells.isEnemy(you, who) || FoolMatchups.seesNoLife(who, kind) || who instanceof Player && !Config.foolLiesFoolPlayers) return;
            boolean fell = FiveEyes.fallsFor(you, who, "lie" + System.identityHashCode(this), sound);
            if (!fell && FiveEyes.most(you, who) == 0 || !sound && who.getType() == net.minecraft.world.entity.EntityTypes.WARDEN) return;
            comesTrue(who);
        }

        /** For this one, for all enemies who see it, or for the world. */
        void comesTrue(LivingEntity who) {
            if (isTrueFor(who)) return;
            int sequence = FoolPathway.sequenceOf(you);
            believers.add(who.getUUID());
            shows();
            whenTrue.accept(this, who);
            if (sequence > 4) return;
            if (sequence <= 2) world = true;
            Vec3 eye = at().add(0, size, 0);
            for (LivingEntity one : Spells.enemiesAround(you, sl, at(), 32)) {
                if (one == who || one instanceof Player && !Config.foolLiesFoolPlayers || believers.contains(one.getUUID()) || !one.hasLineOfSight(you) && !Spells.clearLine(one, sl, one.getEyePosition(), eye)) continue;
                believers.add(one.getUUID());
                whenTrue.accept(this, one);
            }
        }

        /** Nobody needs to believe it: Sequence 0, for three times the price. */
        void trueForAll() {
            world = true;
            shows();
        }

        private void shows() {
            if (body != null) FiveEyesFx.believed(Eyes.all(sl), body);
            else FiveEyesFx.believed(Eyes.all(sl), at, shape, size);
        }

        private String tag() { return "fool_lie_" + System.identityHashCode(this); }

        private void line() {
            if (!(you instanceof ServerPlayer player) || isBelieved() || player.level() != sl) return;
            if (body != null) FiveEyesFx.line(player, body, 44, tag());
            else FiveEyesFx.line(player, at, shape, size, 44, tag());
        }

        public void end() {
            if (over) return;
            over = true;
            ALL.remove(this);
            if (you instanceof ServerPlayer player) {
                Eyes only = Eyes.only(player);
                if (body != null) only.clear(body, tag());
                else only.clear(at, tag());
            }
            onEnd.accept(this);
        }

        /** Fire and blasts believe nothing. One that is believed cannot be torn. */
        void tear() {
            if (over || isBelieved()) return;
            FiveEyesFx.torn(Eyes.all(sl), at(), Math.max(.6f, size / 2));
            end();
        }
    }

    private static final List<Lie> ALL = new ArrayList<>();

    private Lies() {}

    public static Lie of(LivingEntity you, ServerLevel sl, Vec3 at, String kind) { return new Lie(you, sl, at, null, kind); }

    public static Lie of(LivingEntity you, LivingEntity body, String kind) { return new Lie(you, (ServerLevel) body.level(), body.position(), body, kind); }

    /** Yours that stand now, the oldest first. Your own false face is not among them: that is you. */
    static List<Lie> of(LivingEntity you) {
        List<Lie> all = new ArrayList<>();
        for (Lie lie : ALL) if (lie.you == you && lie.body != you) all.add(lie);
        return all;
    }

    /** The Lie this body is, or null. */
    public static @Nullable Lie is(@Nullable LivingEntity body) {
        if (body != null) for (Lie lie : ALL) if (lie.body == body) return lie;
        return null;
    }

    static List<Lie> all() { return new ArrayList<>(ALL); }

    static int most(LivingEntity you) { return FoolGrowth.LIES.intAt(FoolPathway.sequenceOf(you)); }

    static boolean near(LivingEntity you, LivingEntity who, double blocks) {
        for (Lie lie : ALL) if (lie.you == you && lie.sl == who.level() && lie.at().distanceToSqr(who.position()) < blocks * blocks) return true;
        return false;
    }

    /** All five eyes of this one are shut: every Lie near it is true. */
    static void trueAround(LivingEntity you, LivingEntity who) { for (Lie lie : of(you)) if (lie.sl == who.level() && lie.at().distanceTo(who.position()) < 16) lie.comesTrue(who); }

    /** A blow that went past you lands in a Lie of yours, if one stands beside you. */
    static void hitInstead(LivingEntity you, LivingEntity attacker, LivingEntity victim) {
        for (Lie lie : of(you)) if (lie.sl == victim.level() && lie.at().distanceTo(victim.position()) < 6) {
            lie.believe(attacker);
            return;
        }
    }

    /** Somebody strikes the body of a Lie. */
    static void struck(LivingEntity body, LivingEntity attacker) { if (!ALL.isEmpty() && is(body) instanceof Lie lie && lie.body != lie.you) {
        if (Spells.isEnemy(lie.you, attacker) && !Puppets.is(body)) FoolDeeds.imageStruck(lie.you);
        lie.believe(attacker);
    } }

    /** Every so often, for a Lie that is somebody (a false face, a puppet that lives on): an enemy that has stood within 8 blocks for three seconds and seen it without going for it has taken it for real. */
    static void harmless(Lie lie, ServerLevel sl) {
        if (lie.age() % 20 != 7 || lie.body == null) return;
        for (LivingEntity one : Spells.enemiesAround(lie.you, sl, lie.at(), 8)) {
            if (lie.isTrueFor(one) || one == lie.body || !one.hasLineOfSight(lie.body)) continue;
            boolean goes = one instanceof net.minecraft.world.entity.Mob mob && (mob.getTarget() == lie.body || mob.getTarget() == lie.you) || net.lukario.circleofinevitability.combat.Provoked.within(one, lie.you, 100);
            if (goes) lie.looks.remove(one.getUUID());
            else if (lie.looks.merge(one.getUUID(), 1, Integer::sum) >= 3) lie.believe(one);
        }
        if (lie.age() % 600 == 7) lie.looks.clear();
    }

    static void tearAround(ServerLevel sl, Vec3 at, double radius) { if (!ALL.isEmpty()) for (Lie lie : all()) if (lie.sl == sl && lie.at().add(0, lie.size / 2, 0).distanceTo(at) < radius + lie.size) lie.tear(); }

    static void tick(MinecraftServer server) {
        if (ALL.isEmpty()) return;
        for (Lie lie : all()) {
            if (lie.over) continue;
            if (lie.left() <= 0 || lie.body != null && (!lie.body.isAlive() || lie.body.isRemoved()) || !lie.forEver && (lie.you.isRemoved() || !lie.you.isAlive())) {
                lie.end();
                continue;
            }
            if (lie.body != null && lie.body.isOnFire()) lie.tear();
            if (lie.over) continue;
            if (!lie.forEver && lie.age() % 20 == 19 && FoolMatchups.inItsLight(lie)) lie.lasts -= 20;
            lie.every.accept(lie, lie.sl);
            if (lie.age() % 40 == 39) lie.line();
        }
    }

    static void forget(LivingEntity you) { for (Lie lie : of(you)) if (!lie.forEver) lie.end(); }

    static void stops() { ALL.clear(); }

}

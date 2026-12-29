package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Key 7, Define (Sequence 1): for 40 seconds a thing is what you say it is. One more, once, in a static block (its words in the air are the model
 * "define_<id>", its icon "define_<id>"):
 *
 *   Definitions.add("night", "It is night", "For your enemies it is dark.")
 *           .aims(d -> d.target != null, "Look at somebody.")       // only if it needs somebody or something to be said about
 *           .begins(d -> ...).second(d -> ...).ends(d -> ...);
 *
 * What answers a blow or a death instead asks Definitions.of(you, KIND) from BlackEmperorEvents.
 */
public final class Definitions {

    static final int LASTS = 800, CHARGES = 3;
    static final double WITHIN = 48, CRACKS = 32, THICKEST = 6, THROUGH = 5;
    static final String CHOSEN = "black_emperor_definition";
    /** Pathways whose powers are holy. */
    public static final Set<String> HOLY = new java.util.HashSet<>(Set.of("Sun"));

    /** Something that can be said. */
    public static final class Kind {
        final String id, name, text;
        private Predicate<Definition> about = d -> true;
        private String missing = "";
        private Consumer<Definition> begins = d -> {}, second = d -> {}, ends = d -> {};

        private Kind(String id, String name, String text) {
            this.id = id;
            this.name = name;
            this.text = text;
        }

        /** It is said about whoever or whatever you look at: this has to be true, or the reason is told. */
        public Kind aims(Predicate<Definition> about, String missing) {
            this.about = about;
            this.missing = missing;
            return this;
        }
        public Kind begins(Consumer<Definition> what) { begins = what; return this; }
        public Kind second(Consumer<Definition> what) { second = what; return this; }
        public Kind ends(Consumer<Definition> what) { ends = what; return this; }
    }

    /** One that holds now. */
    public static final class Definition {
        public final Kind kind;
        public final LivingEntity you;
        public final ServerLevel sl;
        public final @Nullable LivingEntity target;
        public final @Nullable Works.Work work;
        final long until;
        int left = CHARGES;
        boolean over;

        private Definition(Kind kind, LivingEntity you, ServerLevel sl, @Nullable LivingEntity target, @Nullable Works.Work work, int ticks) {
            this.kind = kind;
            this.you = you;
            this.sl = sl;
            this.target = target;
            this.work = work;
            this.until = sl.getGameTime() + ticks;
        }

        int ticksLeft() { return (int) Math.max(1, until - sl.getGameTime()); }
        List<LivingEntity> enemies(double within) { return Spells.enemiesAround(you, sl, you.position(), within); }
    }

    private static final List<Kind> ALL = new ArrayList<>();

    static List<Kind> all() { return List.copyOf(ALL); }
    private static final Map<UUID, List<Definition>> HELD = new HashMap<>();
    private static final Map<UUID, Long> WALKED = new HashMap<>();

    public static Kind add(String id, String name, String text) {
        Kind kind = new Kind(id, name, text);
        ALL.add(kind);
        return kind;
    }

    static final Kind GIFT = add("gift", "Every blow is a gift", "Whoever you strike, and whoever strikes you, is bought: Weaken and Arrogance, for as long as this holds.");
    static final Kind ME = add("me", "That one is me", "Look at any creature, a pig will do. It wears a tiny crown that everybody sees, through walls too. As long as it lives and stays within 48 blocks of you, nothing can kill you.")
            .aims(d -> d.target instanceof Mob, "Look at a creature.")
            .begins(d -> crown(d, 22)).second(d -> crown(d, 24));
    static final Kind STANDINS = add("standins", "They are only my stand-ins", "The next 3 blows that would hurt you hurt the enemy nearest to you.");
    static final Kind CORRUPTED = add("corrupted", "That one is corrupted", "Holy powers do double to it, iron golems hunt it, and what should cleanse it burns it.")
            .aims(d -> d.target != null && Spells.isEnemy(d.you, d.target), "Look at an enemy.")
            .begins(Definitions::corrupted).second(Definitions::corrupted);
    static final Kind LOOPHOLE = add("loophole", "Everything is a loophole", "Every enemy within 32 blocks has a loophole open that is never used up.")
            .begins(Definitions::cracks).second(Definitions::cracks);
    static final Kind ABOVE = add("above", "I am above", "Your weight is 4 over everybody, whatever they do.");
    static final Kind DEAD = add("dead", "Dead is whoever can barely stand", "Whoever is below 20% of their health within 48 blocks is dead (players 10%, bosses 4%).");
    static final Kind DOOR = add("door", "A wall is a door", "You walk, reach and strike through walls. For everybody else a door is a wall.").second(Definitions::doorsAreWalls);
    static final Kind MINE = add("mine", "This is mine", "A servant, pet, summoned creature, field or conjured wall that you look at is yours.")
            .aims(d -> d.target instanceof Mob mob && !Spells.isBoss(mob) && isSomebodys(mob, d.you) || d.work != null, "Look at a servant, a pet, something summoned, a field or a conjured wall of somebody else.")
            .begins(Definitions::takes).second(d -> { if (d.target != null) BlackEmperorFx.on(d.sl, BlackEmperorFx.still("mine", 0, 22), d.target, .1, d.you); })
            .ends(Definitions::givesBack);

    private Definitions() {}

    static void init() {
        Spells.addEvilCheck(one -> isCorrupted(one));
        Spells.addFarAim((caster, sl) -> of(caster, DOOR) == null ? null : Spells.aimLiving(caster, sl, WITHIN, true, one -> Spells.isEnemy(caster, one) && Spells.canBeChosen(caster, one)));
        Cleansing.addListener(one -> {
            Definition d = about(one, CORRUPTED);
            if (d == null) return;
            one.igniteForSeconds(5);
            Later.run(d.sl, 1, () -> { if (one.isAlive()) Spells.strike(d.you, one, 20); });
        });
    }

    // ---------- the ability ----------

    static int most(LivingEntity you) { return Lent.rules(you, 0) ? 3 : 1; }

    private static @Nullable Kind chosen(Player you) {
        String id = you.getPersistentData().getStringOr(CHOSEN, "");
        return ALL.stream().filter(kind -> kind.id.equals(id)).findFirst().orElse(null);
    }

    static String chosenName(Player you) {
        Kind kind = chosen(you);
        return kind == null ? "nothing yet" : "\"" + kind.name + "\"";
    }

    static void choose(Player you, Kind kind) { you.getPersistentData().putString(CHOSEN, kind.id); }

    /** Picked in the list: what to say. */
    static void open(ServerPlayer you) {
        AbilityList list = AbilityList.create("black_emperor_definitions").title("Define").hint("From now on the key says this");
        for (Kind kind : ALL) list.row(BlackEmperorPathway.icon("define_" + kind.id), kind.name, of(you, kind) != null ? "holds now" : "").description(kind.text).marked(kind == chosen(you));
        list.onPick((player, picks) -> {
            choose(player, ALL.get(picks.getFirst()));
            player.sendOverlayMessage(Component.literal("Define: " + chosenName(player)));
        }).open(you);
    }

    static AbilityWheel.Result define(ServerPlayer you, ServerLevel sl) {
        Kind kind = chosen(you);
        if (kind == null) {
            open(you);
            return AbilityWheel.Result.FREE;
        }
        LivingEntity target = Spells.aimLiving(you, sl, WITHIN, false, one -> Spells.canBeChosen(you, one));
        return says(kind, you, target, Works.aimed(you, sl, WITHIN), sl, Lent.lasts(you, LASTS)) ? AbilityWheel.Result.DONE : BlackEmperorPathway.refuse(you, kind.missing);
    }

    /** It is so from now on. False: there is nothing here it could be said about. */
    static boolean says(Kind kind, LivingEntity you, @Nullable LivingEntity target, @Nullable Works.Work work, ServerLevel sl, int ticks) {
        if (kind == MINE && !(target instanceof Mob mob && isSomebodys(mob, you))) target = null;         // then it is said about the field they stand in
        Definition d = new Definition(kind, you, sl, target, work, ticks);
        if (!kind.about.test(d)) return false;
        List<Definition> mine = HELD.computeIfAbsent(you.getUUID(), id -> new ArrayList<>());
        for (Definition old : List.copyOf(mine)) if (old.kind == kind) end(old);
        while (mine.size() >= most(you)) end(mine.getFirst());
        HELD.computeIfAbsent(you.getUUID(), id -> mine);
        mine.add(d);
        kind.begins.accept(d);
        Vec3 before = you.position().add(Spells.flatLook(you).scale(4)).add(0, 1.6, 0);
        BlackEmperorFx.at(sl, BlackEmperorFx.still("define_" + kind.id, 0, 34), before, you.getYRot() + 180);
        BlackEmperorSounds.play(sl, you.position(), BlackEmperorSounds.THROAT, 1f, .9f);
        Later.run(sl, 12, () -> BlackEmperorSounds.play(sl, you.position(), BlackEmperorSounds.PAGE, 1f, .7f));
        if (you instanceof Player player) HudTimer.show(player, "black_emperor_define_" + kind.id, kind.name, ticks, BlackEmperorPathway.GOLD & 0xFFFFFF);
        return true;
    }

    private static void end(Definition d) {
        List<Definition> mine = HELD.get(d.you.getUUID());
        if (mine != null && mine.remove(d) && mine.isEmpty()) HELD.remove(d.you.getUUID(), mine);
        if (d.over) return;
        d.over = true;
        d.kind.ends.accept(d);
        if (d.you instanceof Player player) HudTimer.hide(player, "black_emperor_define_" + d.kind.id);
    }

    // ---------- asking ----------

    static @Nullable Definition of(@Nullable LivingEntity you, Kind kind) {
        if (you != null && !HELD.isEmpty()) for (Definition d : HELD.getOrDefault(you.getUUID(), List.of())) if (d.kind == kind && !d.over) return d;
        return null;
    }

    private static @Nullable Definition about(@Nullable LivingEntity one, Kind kind) {
        if (one != null && !HELD.isEmpty()) for (List<Definition> mine : HELD.values()) for (Definition d : mine) if (d.kind == kind && d.target == one && !d.over) return d;
        return null;
    }

    static boolean isAbove(LivingEntity you) { return of(you, ABOVE) != null; }
    static boolean isCorrupted(LivingEntity one) { return about(one, CORRUPTED) != null; }

    // ---------- time ----------

    static void tick() {
        if (HELD.isEmpty()) return;
        for (List<Definition> mine : List.copyOf(HELD.values())) for (Definition d : List.copyOf(mine)) {
            long now = d.sl.getGameTime();
            boolean gone = d.target != null && d.kind != MINE && (!d.target.isAlive() || d.target.level() != d.sl);
            if (now >= d.until || !d.you.isAlive() || d.you.isRemoved() || d.you.level() != d.sl || gone || d.left <= 0) {
                if (gone && d.kind == ME && d.you instanceof ServerPlayer you) you.sendOverlayMessage(Component.literal("That one was you."));
                end(d);
                continue;
            }
            if (d.kind == DEAD && now % 5 == 0) for (LivingEntity one : d.enemies(WITHIN))
                if (Executions.finish(d.you, one, one instanceof Player ? .1f : .2f, .04f) == Executions.Outcome.ENDED)
                    BlackEmperorFx.at(d.sl, BlackEmperorFx.run("execution", 24), one.position(), BlackEmperorFx.facing(one, d.you));
            if (d.kind == DOOR && d.you instanceof ServerPlayer you) walksThrough(you, d.sl, now);
            if ((d.until - now) % 20 == 0) d.kind.second.accept(d);
        }
    }

    // ---------- one by one ----------

    /** The tiny crown: for everybody's eyes, through walls. */
    private static void crown(Definition d, int ticks) {
        ParticleShapes.modelOnTurning(d.sl, BlackEmperorModels.of("tiny_crown").glow().seeThrough().lifetime(ticks).fade(0, 2), d.target, new Vec3(0, d.target.getBbHeight() + .05, 0), 0, 0, 0);
    }

    /** That one is you, and it is alive and near: nothing kills you. */
    static boolean isElsewhere(LivingEntity you, DamageSource source) {
        Definition d = of(you, ME);
        if (d == null || !d.target.isAlive() || d.target.distanceToSqr(you) > WITHIN * WITHIN || !DeathSaves.check(you, source).claim()) return false;
        you.setHealth(Math.max(1, you.getHealth()));
        crown(d, 24);
        d.sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, d.target.getX(), d.target.getY() + d.target.getBbHeight(), d.target.getZ(), 12, .3, .3, .3, .1);
        return true;
    }

    /** One of the 3 blows that hurt somebody else instead. True: not you. */
    static boolean standsIn(LivingEntity you, @Nullable LivingEntity attacker, float amount, ServerLevel sl) {
        Definition d = attacker == null || PassedOn.now() ? null : of(you, STANDINS);
        if (d == null) return false;
        LivingEntity instead = Spells.nearest(d.enemies(CRACKS), you.position());
        if (instead == null) return false;
        d.left--;
        BlackEmperorFx.at(sl, BlackEmperorFx.run("stand_in", 14), instead.position(), instead.getYRot());
        if (you instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(d.left == 0 ? "That was the last of them." : d.left + (d.left == 1 ? " stand-in left" : " stand-ins left")));
        Later.run(sl, 1, () -> PassedOn.run(() -> { if (instead.isAlive()) Spells.strike(you, instead, amount); }));
        return true;
    }

    /** Whoever strikes you, and whoever you strike. */
    static void struck(LivingEntity attacker, LivingEntity victim, ServerLevel sl) {
        bought(of(attacker, GIFT), victim, sl);
        bought(of(victim, GIFT), attacker, sl);
    }

    private static void bought(@Nullable Definition d, LivingEntity who, ServerLevel sl) {
        if (d == null || !who.isAlive() || !Spells.isEnemy(d.you, who) || Bribes.has(who, d.you, Bribes.WEAKEN) && Bribes.has(who, d.you, Bribes.ARROGANCE)) return;
        BlackEmperorSounds.play(sl, who.position(), BlackEmperorSounds.COIN, 1f, 1f);
        Bribes.take(d.you, who, Bribes.WEAKEN, d.ticksLeft(), 1, sl);
        Bribes.take(d.you, who, Bribes.ARROGANCE, d.ticksLeft(), 1, sl);
    }

    private static void corrupted(Definition d) {
        BlackEmperorFx.on(d.sl, BlackEmperorFx.still("corrupted", 0, 23), d.target, .2, d.you);
        for (IronGolem golem : d.sl.getEntitiesOfClass(IronGolem.class, d.target.getBoundingBox().inflate(32), one -> one != d.target && !Taunt.isTaunted(one))) Taunt.apply(golem, d.target, 40);
    }

    /** How much more this does to one you called corrupted. */
    static float holy(LivingEntity victim, @Nullable LivingEntity attacker, @Nullable WhatHit.Use use) {
        if (attacker == null || HELD.isEmpty() || !isCorrupted(victim)) return 1;
        String pathway = attacker instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(attacker);
        boolean smites = use != null && !use.isAbility() && attacker.getMainHandItem().getEnchantments().keySet().stream().anyMatch(one -> one.is(net.minecraft.world.item.enchantment.Enchantments.SMITE));
        return HOLY.contains(pathway) && use != null && use.isAbility() || attacker instanceof IronGolem || smites ? 2 : 1;
    }

    private static void cracks(Definition d) {
        for (LivingEntity one : d.enemies(CRACKS)) {
            if (Loopholes.count(one) == 0) Loopholes.open(one, null);
            Loopholes.keepOpen(one, 24);
        }
    }

    // ---------- a wall is a door ----------

    private static void walksThrough(ServerPlayer you, ServerLevel sl, long now) {
        if (!you.getLastClientInput().forward() || you.isPassenger() || WALKED.getOrDefault(you.getUUID(), 0L) > now) return;
        Teleport.WallPass pass = Teleport.throughWall(you, sl, THICKEST);
        if (pass == null || !Teleport.of(you).fallGuard(20).go(sl, pass.exit())) return;
        WALKED.put(you.getUUID(), now + 8);
        BlackEmperorFx.at(sl, BlackEmperorFx.still("wall_door", 0, 16), pass.face(), you.getYRot() + 180);
        Spells.sound(sl, pass.exit(), SoundEvents.WOODEN_DOOR_CLOSE, .7f, .7f);
    }

    /** They struck a block: whoever is right behind it is struck. */
    static boolean strikesThrough(ServerPlayer you, ServerLevel sl) {
        if (of(you, DOOR) == null) return false;
        LivingEntity one = Spells.aimLiving(you, sl, THROUGH, true, other -> Spells.isEnemy(you, other));
        if (one == null) return false;
        you.attack(one);
        return true;
    }

    /** Whoever is no friend of one who said it does not get through a door near them. */
    static boolean isWall(Player player, BlockPos door) {
        if (HELD.isEmpty()) return false;
        for (List<Definition> mine : HELD.values()) for (Definition d : mine)
            if (d.kind == DOOR && d.sl == player.level() && d.you != player && !Spells.isFriend(d.you, player) && door.distToCenterSqr(d.you.position()) < WITHIN * WITHIN) return true;
        return false;
    }

    private static void doorsAreWalls(Definition d) {
        for (LivingEntity one : d.enemies(24)) for (BlockPos pos : BlockPos.betweenClosed(one.blockPosition().offset(-3, -1, -3), one.blockPosition().offset(3, 2, 3))) {
            var state = d.sl.getBlockState(pos);
            if (Doors.isDoor(state) && state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN) && d.you.distanceToSqr(Vec3.atCenterOf(pos)) > 9)
                d.sl.setBlock(pos, state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, false), 3);
        }
    }

    // ---------- this is mine ----------

    private static boolean isSomebodys(Mob mob, LivingEntity you) {
        LivingEntity master = Organisations.masterOf(mob);
        return master != you && (master != null || Marionette.isMarionette(mob) || Construct.isBuilt(mob) || mob instanceof net.minecraft.world.entity.OwnableEntity owned && owned.getOwnerReference() != null);
    }

    private static void takes(Definition d) {
        if (d.target instanceof Mob mob && isSomebodys(mob, d.you)) {
            mob.setTarget(null);
            boolean strings = Marionette.isMarionette(mob) || Construct.isBuilt(mob);
            if (strings ? Marionette.isMarionette(mob) && Marionette.turnOn(mob, d.ticksLeft()) : Marionette.controlInGroup(mob, d.you, d.ticksLeft() + 40, "black_emperor_mine", 9)) return;
            Betrayal.turnOnOwner(mob, d.ticksLeft());
        } else if (d.work != null) d.work.reading().favour(d.you);
    }

    private static void givesBack(Definition d) {
        if (d.target instanceof Mob mob && "black_emperor_mine".equals(Marionette.groupOf(mob))) Marionette.release(mob);
        else if (d.target == null && d.work != null && d.work.reading().reader() == d.you) d.work.reading().favour(null);
    }

    // ---------- keeping house ----------

    static void endAll(LivingEntity who) { for (Definition d : List.copyOf(HELD.getOrDefault(who.getUUID(), List.of()))) end(d); }

    static void forget(LivingEntity who) {
        endAll(who);
        WALKED.remove(who.getUUID());
    }

    static void stops() {
        for (List<Definition> mine : List.copyOf(HELD.values())) for (Definition d : List.copyOf(mine)) end(d);
        HELD.clear();
        WALKED.clear();
    }
}

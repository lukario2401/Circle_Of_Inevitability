package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.KillMemory;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Prediction;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Wants;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 3 of the Eternal Edict Pathway, Fate Prying (Fate Pryer, Sequence 7): seeing the threads between creatures,
 * reading one of them, having read a blow before it is struck, and saying what a creature is about to do.
 *
 * Two registries, one call each in a static block:
 *
 *   EternalEdictPrying.addRelation("sworn to", EternalEdictFx.GOLD, (one, near, sl) -> whoItIsSwornTo(one));
 *   EternalEdictPrying.addGuess(new Guess("sleep", "It will sleep", "It falls asleep.", (guess, target) -> target.isSleeping()));
 */
public final class EternalEdictPrying {

    static final int PRY_COST = 200;
    static final int PRY_TICKS = 400;
    static final double PRY_RADIUS = 32;
    static final int PRY_THREADS = 40, PRY_CREATURES = 80;
    static final int PRY_SHOWN = 24;                            // drawn again every second
    static final int PRY_GATHERS = 5;
    static final double PRY_VIEW = 50;                          // degrees round the crosshair that count as "in view"
    static final double KIN_REACH = 12;                         // how far a young one's parent is looked for

    static final int READ_COST = 180;
    static final double READ_RANGE = 32, READ_AIM = 8;
    static final int READ_THREADS = 2;
    static final int READ_FRESH = 1200;                         // a power older than this says nothing about what is next

    static final int AHEAD_COST = 450;
    static final int AHEAD_TICKS = 200;
    static final double AHEAD_REACH = 8;
    static final float AHEAD_ON_ITSELF = 0.5f;

    static final int FORETELL_COST = 300;
    static final double FORETELL_RANGE = 32;
    static final int FORETELL_TICKS = 200;
    static final float FORETELL_DAMAGE = 14;
    static final int FORETELL_HOLD = 40;
    static final int FORETELL_THREADS = 2;
    static final double RUN_DISTANCE = 10;
    static final float BLEED_SHARE = 0.15f;

    private static final String PRY = "blade_of_fate_pry", AHEAD = "blade_of_fate_ahead", FORETELL = "blade_of_fate_foretell";

    private EternalEdictPrying() {}

    // =========================
    // Relations
    // =========================

    /** Who 'one' is tied to in this way. 'near': everyone who can be seen now, nearest first; others may be named too and are left out. */
    @FunctionalInterface
    public interface Finder {
        Collection<? extends LivingEntity> of(LivingEntity one, List<LivingEntity> near, ServerLevel sl);
    }

    private record Relation(String name, int color, Finder finder) {}

    /** One thread the pryer sees. */
    record Tie(LivingEntity a, LivingEntity b, String name, int color) {}

    private static final List<Relation> RELATIONS = new ArrayList<>();

    /** Once, in a static block: one more kind of thread Pry Into Fate shows. Between two creatures the first kind added is drawn. */
    public static void addRelation(String name, int color, Finder finder) {
        RELATIONS.add(new Relation(name, color, finder));
    }

    static {
        addRelation("hunts", EternalEdictFx.CUT, (one, near, sl) -> {
            LivingEntity prey = one instanceof Mob mob ? preyOf(mob) : null;
            return prey == null ? List.of() : List.of(prey);
        });
        addRelation("tied by soul", EternalEdictFx.SILVER, EternalEdictPrying::souls);
        addRelation("belongs to", EternalEdictFx.GOLD, (one, near, sl) -> {
            LivingEntity master = masterOf(one, sl);
            return master == null ? List.of() : List.of(master);
        });
        addRelation("death between them", EternalEdictFx.VIOLET, EternalEdictPrying::deaths);
        addRelation("kin", EternalEdictFx.LINEN, EternalEdictPrying::kin);
    }

    /** Whom it goes after: its target, or the one its brain means to attack. Null: nobody. (The Fate Spindle's prying reads it too.) */
    public static @Nullable LivingEntity preyOf(Mob mob) {
        if (mob.getTarget() != null) return mob.getTarget();
        var brain = mob.getBrain();
        return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) ? brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : null;
    }

    /** Whom it obeys: who tamed it, whose marionette or summon it is, who holds its leash, who leads its raid. Null: nobody here. */
    static @Nullable LivingEntity masterOf(LivingEntity one, ServerLevel sl) {
        if (one instanceof OwnableEntity owned && owned.getOwner() != null) return owned.getOwner();
        UUID master = Marionette.masterId(one);
        if (master != null && sl.getEntity(master) instanceof LivingEntity lord) return lord;
        if (one instanceof Mob mob && mob.getLeashHolder() instanceof LivingEntity holder) return holder;
        if (one instanceof Raider raider && raider.getCurrentRaid() != null && !raider.isPatrolLeader()) {
            for (Raider other : raider.getCurrentRaid().getAllRaiders()) if (other != raider && other.isPatrolLeader() && other.isAlive()) return other;
        }
        return null;
    }

    private static List<LivingEntity> souls(LivingEntity one, List<LivingEntity> near, ServerLevel sl) {
        List<LivingEntity> tied = new ArrayList<>(DamageLink.sharedWith(one));
        LivingEntity bears = DamageLink.redirectTarget(one);
        if (bears != null) tied.add(bears);
        DamageWeb.Web web = DamageWeb.of(one);
        if (web != null) for (LivingEntity other : near) if (other != one && DamageWeb.of(other) == web) tied.add(other);
        for (SoulPact.Pact pact : SoulPact.of(one)) if (sl.getEntity(pact.other(one)) instanceof LivingEntity other) tied.add(other);
        return tied;
    }

    /** One of the two has hurt the other just now, or a player has killed its kind. */
    private static List<LivingEntity> deaths(LivingEntity one, List<LivingEntity> near, ServerLevel sl) {
        List<LivingEntity> tied = new ArrayList<>();
        if (one.getLastHurtByMob() != null) tied.add(one.getLastHurtByMob());
        if (one instanceof ServerPlayer killer) {
            Set<Object> killed = new HashSet<>();
            for (KillMemory.Kill kill : KillMemory.recent(killer)) killed.add(kill.type());
            if (!killed.isEmpty()) for (LivingEntity other : near) if (killed.contains(other.getType())) tied.add(other);
        }
        return tied;
    }

    private static List<LivingEntity> kin(LivingEntity one, List<LivingEntity> near, ServerLevel sl) {
        if (one instanceof Villager villager && villager.getBrain().hasMemoryValue(MemoryModuleType.BREED_TARGET)) {
            LivingEntity partner = villager.getBrain().getMemory(MemoryModuleType.BREED_TARGET).orElse(null);
            return partner == null ? List.of() : List.of(partner);
        }
        if (!one.isBaby()) return List.of();
        LivingEntity parent = Spells.nearest(near.stream().filter(o -> o != one && !o.isBaby() && o.getType() == one.getType()
                && o.distanceTo(one) <= KIN_REACH).toList(), one);
        return parent == null ? List.of() : List.of(parent);
    }

    // =========================
    // Pry Into Fate
    // =========================

    static AbilityWheel.Result pry(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, PRY, PRY_TICKS);
        HudTimer.show(player, PRY, "Prying", PRY_TICKS, EternalEdictFx.SILVER & 0xFFFFFF);
        EternalEdictFx.pry(sl, player, PRY_RADIUS);
        see(player, sl);
        int gathered = 0;
        for (LivingEntity enemy : Spells.enemiesInSight(player, sl, PRY_RADIUS, PRY_VIEW)) {
            if (gathered++ >= PRY_GATHERS) break;
            EternalEdict.gather(player, enemy, 1);
        }
        return AbilityWheel.Result.DONE;
    }

    /** Whether Pry Into Fate shows them every thread near right now: another sight of theirs draws none of its own then. */
    public static boolean isPrying(LivingEntity one) {
        return Timers.active(one, PRY);
    }

    /** One second of sight: the threads are drawn, and the action bar says how many end in the player. */
    static List<Tie> see(ServerPlayer player, ServerLevel sl) {
        List<Tie> ties = ties(player, sl);
        int hunted = 0;
        for (Tie tie : ties) {
            EternalEdictFx.relation(player, tie.a, tie.b, tie.color, PRY_SHOWN);
            if (tie.b == player && tie.color == EternalEdictFx.CUT) hunted++;
        }
        player.sendOverlayMessage(Component.literal(ties.isEmpty() ? "No thread runs between anyone here."
                : (ties.size() == 1 ? "1 thread" : ties.size() + " threads") + (hunted == 0 ? ", none of them hunts you" : ", " + hunted + " hunting you"))
                .withStyle(hunted == 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
        return ties;
    }

    /** The threads between everyone near, the nearest first; one for each pair. */
    static List<Tie> ties(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> near = Spells.livingAround(player, sl, player.position(), PRY_RADIUS);
        near.removeIf(e -> Concealment.isHidden(e) || Information.blocked(player, e));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        if (near.size() > PRY_CREATURES) near = new ArrayList<>(near.subList(0, PRY_CREATURES));
        near.addFirst(player);
        Set<LivingEntity> here = new HashSet<>(near);
        Set<String> pairs = new HashSet<>();
        List<Tie> ties = new ArrayList<>();
        for (Relation relation : RELATIONS) {
            for (LivingEntity one : near) {
                for (LivingEntity other : relation.finder.of(one, near, sl)) {
                    if (other == one || !here.contains(other)) continue;
                    int a = Math.min(one.getId(), other.getId()), b = Math.max(one.getId(), other.getId());
                    if (pairs.add(a + "/" + b)) ties.add(new Tie(one, other, relation.name, relation.color));
                }
            }
        }
        ties.sort(Comparator.comparingDouble(t -> Math.min(t.a.distanceToSqr(player), t.b.distanceToSqr(player))));
        return ties.size() > PRY_THREADS ? new ArrayList<>(ties.subList(0, PRY_THREADS)) : ties;
    }

    // =========================
    // Read One Thread
    // =========================

    static AbilityWheel.Result readOne(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, READ_RANGE, READ_AIM);
        if (target == null) return EternalEdict.refuse(player, "Look at the creature whose thread you want to read.");
        if (Information.blocked(player, target)) return EternalEdict.refuse(player, "Its thread is blank. Something hides it from you.");
        EternalEdictFx.readOne(sl, player, target);
        player.sendSystemMessage(Component.literal(name(target)).withStyle(ChatFormatting.WHITE)
                .append(Component.literal(", " + Math.round(target.getHealth()) + " of " + Math.round(target.getMaxHealth()) + " health, "
                        + target.getArmorValue() + " armor").withStyle(ChatFormatting.GRAY)));
        line(player, "Wants", wants(player, target, sl));
        line(player, "Why", why(player, target, sl));
        line(player, "From", from(player, target, sl));
        line(player, "Next", next(player, target, sl));
        EternalEdict.gather(player, target, READ_THREADS);
        return AbilityWheel.Result.DONE;
    }

    private static void line(ServerPlayer player, String what, String words) {
        player.sendSystemMessage(Component.literal("  " + what + ": ").withStyle(ChatFormatting.AQUA).append(Component.literal(words).withStyle(ChatFormatting.GRAY)));
    }

    private static String name(Entity one) {
        return one.getDisplayName().getString();
    }

    private static String name(ServerPlayer reader, Entity one) {
        return one == reader ? "you" : name(one);
    }

    /** What it wants now. */
    static String wants(ServerPlayer reader, LivingEntity target, ServerLevel sl) {
        if (Fear.isAfraid(target)) {
            LivingEntity source = Fear.sourceOf(target);
            return source == null ? "to get away from here." : "to get away from " + name(reader, source) + ".";
        }
        LivingEntity prey = target instanceof Mob mob ? preyOf(mob) : null;
        if (prey != null) return "to kill " + name(reader, prey) + ".";
        String thing = new ItemStack(Wants.of(target)).getHoverName().getString();
        LivingEntity master = masterOf(target, sl);
        if (master != null) return "what " + name(reader, master) + " wants. For itself: " + thing + ".";
        return thing + ".";
    }

    /** Why it wants it. */
    static String why(ServerPlayer reader, LivingEntity target, ServerLevel sl) {
        LivingEntity hurtBy = target.getLastHurtByMob();
        if (Fear.isAfraid(target)) return "it is afraid for its life.";
        LivingEntity prey = target instanceof Mob mob ? preyOf(mob) : null;
        if (prey != null) {
            LivingEntity master = masterOf(target, sl);
            if (Feud.of(target) != null) return "they were set against each other.";
            if (hurtBy == prey) return name(reader, prey) + " hurt it.";
            if (master != null) return "it serves " + name(reader, master) + ".";
            return target instanceof Enemy ? "it is in its nature." : "something provoked it.";
        }
        if (hurtBy != null) return name(reader, hurtBy) + " hurt " + (target instanceof Player ? "them" : "it") + " a moment ago.";
        if (target.getHealth() < target.getMaxHealth() * 0.3f) return "it is badly hurt and has little time.";
        return target instanceof Player ? "nobody near has given them a reason to fight." : "nothing troubles it.";
    }

    /** Where it comes from: whose it is, and what power runs in it. */
    static String from(ServerPlayer reader, LivingEntity target, ServerLevel sl) {
        List<String> parts = new ArrayList<>();
        if (Beyonders.isBeyonder(target)) parts.add("the " + Beyonders.pathwayOf(target) + " Pathway, Sequence " + Beyonders.sequenceOf(target));
        LivingEntity master = masterOf(target, sl);
        if (Marionette.isSummoned(target)) parts.add("called here by " + (master == null ? "someone" : name(reader, master)));
        else if (master != null) parts.add("it belongs to " + name(reader, master));
        if (target instanceof Raider raider && raider.hasActiveRaid()) parts.add("it came with a raid");
        if (target instanceof Villager villager && villager.getBrain().hasMemoryValue(MemoryModuleType.HOME))
            villager.getBrain().getMemory(MemoryModuleType.HOME).ifPresent(home -> parts.add("its home is at "
                    + home.pos().getX() + ", " + home.pos().getY() + ", " + home.pos().getZ()));
        if (target.isBaby()) parts.add("it has not lived long");
        if (parts.isEmpty()) return target instanceof Player ? "an ordinary life, no Pathway." : "an ordinary life, like all its kind.";
        return String.join("; ", parts) + ".";
    }

    /** What it will do next. */
    static String next(ServerPlayer reader, LivingEntity target, ServerLevel sl) {
        if (target instanceof Creeper creeper && creeper.getSwellDir() > 0) return "it bursts.";
        if (Fear.isAfraid(target)) return "it runs.";
        LivingEntity prey = target instanceof Mob mob ? preyOf(mob) : null;
        String act = null;
        if (Threats.drawing(target)) act = prey != null ? "it shoots " + name(reader, prey) + "."
                : Threats.aimsAt(target, reader.getBoundingBox().getCenter()) ? "it shoots you." : "it lets the arrow go.";
        else if (target instanceof SpellcasterIllager caster && caster.isCastingSpell()) act = "it finishes the spell it has begun.";
        else if (prey != null) act = target.distanceTo(prey) < 4 ? "it strikes " + name(reader, prey) + "." : "it closes in on " + name(reader, prey) + ".";
        else if (target.isUsingItem()) act = "it uses the " + target.getUseItem().getHoverName().getString() + " in its hand.";
        else if (target instanceof Mob mob && mob.getNavigation().isInProgress()) act = "it walks on to where it is going.";
        else if (target.getDeltaMovement().horizontalDistanceSqr() > 0.01) act = "it keeps going the way it goes.";
        if (act == null) act = "nothing. It stays where it is.";
        Casts.Cast last = Casts.last(target);
        if (last != null && last.age(sl) <= READ_FRESH) act += " It used " + last.name() + " " + Math.max(1, last.age(sl) / 20) + " s ago.";
        return act;
    }

    // =========================
    // Read Ahead
    // =========================

    static AbilityWheel.Result readAhead(ServerPlayer player, ServerLevel sl) {
        readAhead((LivingEntity) player, sl);
        HudTimer.show(player, AHEAD, "Read Ahead", AHEAD_TICKS, EternalEdictFx.SILVER & 0xFFFFFF);
        if (FateThreads.of(player).isEmpty()) player.sendOverlayMessage(Component.literal("You hold no threads yet: nothing can be turned aside without one.").withStyle(ChatFormatting.GRAY));
        return AbilityWheel.Result.DONE;
    }

    static void readAhead(LivingEntity caster, ServerLevel sl) {
        Timers.start(caster, AHEAD, AHEAD_TICKS);
        Prediction.grant(caster, AHEAD_TICKS);
        EternalEdictFx.readAhead(sl, caster, AHEAD_TICKS);
    }

    /** Whether this Read Ahead runs for them now: it answers their blows, and nothing else of theirs should spend a second thread. */
    public static boolean isReadingAhead(LivingEntity one) {
        return Timers.active(one, AHEAD);
    }

    /** True while a turned blow is landing elsewhere, so two readers do not trade it for ever. */
    private static boolean turning;

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity who = event.getEntity();
        DamageSource source = event.getSource();
        if (turning || !Timers.active(who, AHEAD) || !(who.level() instanceof ServerLevel sl)
                || !(source.getEntity() instanceof LivingEntity attacker) || !EternalEdictSensation.avoidable(who, source)
                || who.invulnerableTime > 10 || FateThreads.count(who, attacker) <= 0) return false;
        FateThreads.spend(who, attacker, 1);
        if (source.getDirectEntity() instanceof Projectile shot) Dodge.remember(who, shot);
        LivingEntity landsOn = null;
        if (EternalEdict.isEternalEdict(who, EternalEdict.FATEBENDER) && attacker.isAlive() && attacker.level() == sl) {
            List<LivingEntity> others = Spells.enemiesAround(who, sl, attacker.position(), AHEAD_REACH);
            others.removeIf(o -> o == attacker || !Spells.canBeChosen(who, o));
            LivingEntity nearest = Spells.nearest(others, attacker);
            if (nearest != null) landsOn = nearest;
            else if (Spells.isEnemy(who, attacker)) landsOn = attacker;
        }
        EternalEdictFx.turnedAside(sl, who, attacker, landsOn);
        if (landsOn != null) {
            turning = true;
            try {
                Spells.strike(who, landsOn, event.getAmount() * (landsOn == attacker ? AHEAD_ON_ITSELF : 1));
            } finally {
                turning = false;
            }
        }
        return true;
    }

    // =========================
    // Foretell
    // =========================

    /** Whether it has come true. Asked every tick until it has or the time is up; what only an event can tell uses Foretold.happened. */
    @FunctionalInterface
    public interface Check {
        boolean came(Foretold guess, LivingEntity target);
    }

    /** One thing that can be foretold. 'id' names its small icon (blade_of_fate/guess_ID) and its sign over the target. */
    public record Guess(String id, String name, String words, Check check) {}

    /** What a player has said about one creature. */
    public static final class Foretold {
        final LivingEntity target;
        final Guess guess;
        final long until;
        final Level level;
        final Vec3 from;                                        // where the caster stood: walking away from it oneself proves nothing
        final double started;
        float health, lost;
        /** An event has shown it to be true (it struck, it used a power). */
        boolean happened;

        Foretold(ServerPlayer caster, LivingEntity target, Guess guess) {
            this.target = target;
            this.guess = guess;
            this.until = target.level().getGameTime() + FORETELL_TICKS;
            this.level = caster.level();
            this.from = caster.position();
            this.started = target.position().distanceTo(from);
            this.health = target.getHealth() + target.getAbsorptionAmount();
        }

        public boolean happened() { return happened; }
        /** How much further it is now from where the one who said it stood then. */
        public double ran() { return target.position().distanceTo(from) - started; }
        /** Health it has lost since. */
        public float lost() { return lost; }
    }

    /** What was said, and by whom. */
    private static final Map<UUID, Foretold> FORETOLD = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    private static final Map<String, Guess> GUESSES = new LinkedHashMap<>();

    /** Once, in a static block: one more thing a Fate Pryer can foretell. */
    public static void addGuess(Guess guess) {
        GUESSES.put(guess.id, guess);
    }

    static {
        addGuess(new Guess("strike", "It will strike", "It hurts someone, anyone, in the next 10 seconds.", (guess, target) -> guess.happened));
        addGuess(new Guess("run", "It will run", "It gets 10 blocks further from where you stand now than it is.",
                (guess, target) -> target.level() == guess.level && guess.ran() >= RUN_DISTANCE || leftTheWorld(guess, target)));
        addGuess(new Guess("power", "It will use a power", "It uses an ability, shoots, casts a spell, or its fuse burns.",
                (guess, target) -> guess.happened || target instanceof Creeper creeper && creeper.getSwellDir() > 0
                        || target instanceof SpellcasterIllager caster && caster.isCastingSpell()
                        || target instanceof Guardian guardian && guardian.hasActiveAttackTarget()));
        addGuess(new Guess("bleed", "It will bleed", "It loses 15% of its full health, whoever does it.",
                (guess, target) -> guess.lost >= target.getMaxHealth() * BLEED_SHARE));
        Casts.addAnyCasterListener((caster, sl, cast) -> usedPower(caster));
    }

    /** Away through a portal is running too. */
    private static boolean leftTheWorld(Foretold guess, LivingEntity target) {
        return target.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION || target.isAlive() && target.level() != guess.level;
    }

    static AbilityWheel.Result foretell(ServerPlayer player, ServerLevel sl) {
        Foretold open = FORETOLD.get(player.getUUID());
        if (open != null) return EternalEdict.refuse(player, "You have already foretold what " + name(open.target) + " will do. "
                + Math.max(1, (open.until - sl.getGameTime()) / 20) + " s until it is decided.");
        LivingEntity target = Spells.aimEnemy(player, sl, FORETELL_RANGE);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy whose fate you want to foretell.");
        List<Guess> guesses = List.copyOf(GUESSES.values());
        AbilityList list = AbilityList.create("blade_of_fate_foretell").title("What will " + name(target) + " do?").hint("It has 10 seconds to prove you right");
        for (Guess guess : guesses) list.row(EternalEdictFx.SMALL + "guess_" + guess.id, guess.name, "").description(guess.words);
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            if (FORETOLD.containsKey(p.getUUID())) return;
            if (!target.isAlive() || target.isRemoved() || target.level() != p.level() || target.distanceTo(p) > FORETELL_RANGE * 1.5) {
                EternalEdict.refuse(p, "It is out of your sight.");
                return;
            }
            if (Spells.paySpirituality(p, FORETELL_COST)) foretell(p, target, guesses.get(picks.getFirst()).id);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** It is said. */
    static void foretell(ServerPlayer player, LivingEntity target, String id) {
        Guess guess = GUESSES.get(id);
        if (guess == null) return;
        FORETOLD.put(player.getUUID(), new Foretold(player, target, guess));
        HudTimer.show(player, FORETELL, guess.name, FORETELL_TICKS, EternalEdictFx.GOLD & 0xFFFFFF);
        EternalEdictFx.foretold(player, target, id, FORETELL_TICKS);
    }

    static boolean hasForetold(ServerPlayer player) {
        return FORETOLD.containsKey(player.getUUID());
    }

    /** One tick of waiting for it to come true. */
    static void await(ServerPlayer player, ServerLevel sl) {
        Foretold said = FORETOLD.get(player.getUUID());
        if (said == null) return;
        LivingEntity target = said.target;
        float health = target.getHealth() + target.getAbsorptionAmount();
        said.lost += Math.max(0, said.health - health);
        said.health = health;
        boolean gone = !target.isAlive() || target.isRemoved() || target.level() != sl;
        if (said.guess.check.came(said, target)) {
            end(player);
            cameTrue(player, sl, target);
        } else if (gone || said.until <= sl.getGameTime()) {
            end(player);
            if (!gone) EternalEdictFx.foretellFalse(player, target);
            player.sendOverlayMessage(Component.literal(gone ? name(target) + " is gone. Nobody will know." : "You were wrong about " + name(target) + ".").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void end(ServerPlayer player) {
        FORETOLD.remove(player.getUUID());
        HudTimer.hide(player, FORETELL);
    }

    /** You were right: its fate is settled. */
    private static void cameTrue(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        player.sendOverlayMessage(Component.literal("As you foretold. The fate of " + name(target) + " is settled.").withStyle(ChatFormatting.GOLD));
        if (!target.isAlive() || target.isRemoved() || target.level() != sl) return;
        EternalEdictFx.foretellTrue(sl, player, target);
        Root.applyOwned(target, FORETELL, Spells.holdLength(target, FORETELL_HOLD), RootRestriction.EVERYTHING);
        Spells.strike(player, target, FORETELL_DAMAGE * EternalEdict.growth(player, EternalEdict.FATE_PRYER) * EternalEdict.grip(player, target));
        if (target.isAlive()) EternalEdict.gather(player, target, FORETELL_THREADS);
    }

    private static void tell(Entity who, String id) {
        if (FORETOLD.isEmpty()) return;
        for (Foretold said : FORETOLD.values()) if (said.target == who && said.guess.id.equals(id)) said.happened = true;
    }

    /** It used an ability, or shot something (EternalEdictPassives hears the shot). */
    static void usedPower(Entity who) {
        tell(who, "power");
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0 && Timers.active(player, PRY)) see(player, sl);
        await(player, sl);
    }

    static void hurt(LivingHurtEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && attacker != event.getEntity() && event.getAmount() > 0) tell(attacker, "strike");
    }

    static void clearState(Player player) {
        if (Timers.active(player, AHEAD)) Prediction.end(player);
        for (String timer : List.of(PRY, AHEAD)) {
            Timers.clear(player, timer);
            HudTimer.hide(player, timer);
        }
        FORETOLD.remove(player.getUUID());
        HudTimer.hide(player, FORETELL);
    }
}

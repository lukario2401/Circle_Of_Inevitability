package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.KillMemory;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Call It Up: somebody or something you know (Acquaintances) steps out of a point of light, gray, as strong as they were then, and is on your side until their time is over.
 * Everybody called up is a Lie, and can become your puppet. One more question they answer: a line in QUESTIONS.
 */
final class CallItUp {

    /** What one can call up. The id is the last part of the icon call_&lt;id&gt;. */
    enum What {
        THING("thing", "Something you once held", 6000, "With all its enchantments, for 5 minutes, even if it is lost, sold or broken. Sealed artifacts too, but nothing that belongs to a uniqueness."),
        CREATURE("creature", "A creature you have killed", 2400, "For 2 minutes. It fights for you without thinking much."),
        FRIEND("friend", "A friend", 2400, "For 2 minutes, as strong as when you last saw them. If they are far away they can slip into it and steer it themselves."),
        YOURSELF("yourself", "Yourself, an hour ago", 1200, "For a minute, with the abilities you had."),
        STRONGER("stronger", "Somebody stronger than you", 600, "A boss, or somebody of a better Sequence whom you have fought. For 30 seconds, with a third of their strength.");

        final String id, title, says;
        final int ticks;

        What(String id, String title, int ticks, String says) {
            this.id = id;
            this.title = title;
            this.ticks = ticks;
            this.says = says;
        }
    }

    interface Answers { String says(ServerPlayer you, Mob mob, ServerLevel sl); }
    /** What one of them can tell you, from Sequence 1 on, once. */
    static final Map<String, Answers> QUESTIONS = new LinkedHashMap<>();

    /** Whom nobody can call up: the entity tag fool_never_called_up. */
    static final TagKey<EntityType<?>> NEVER = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_never_called_up"));
    static final String MARK = "fool_called_up", SELF_KILLED = "fool_yourself_killed";
    static final int STAYS = 60000, KNOWN_WELL = 50, FAR = 64;
    static final float THIRD = 1 / 3f;
    static final double REACH = 16;
    private static final Identifier WEAK = Physique.id("fool_called_third");

    private static final class Called {
        final LivingEntity you;
        final Mob mob;
        final Acquaintances.Known known;
        final long until;
        Lies.@Nullable Lie lie;
        @Nullable UUID steers;
        boolean asked;
        int age, step;

        Called(LivingEntity you, Mob mob, Acquaintances.Known known, long until) {
            this.you = you;
            this.mob = mob;
            this.known = known;
            this.until = until;
        }

        String tag() { return FoolPathway.tag("called", mob); }
    }

    private static final List<Called> ALL = new ArrayList<>();

    static {
        BeyonderMobs.addDeathRule((sl, body, killer) -> is(body) ? BeyonderMobs.Death.TAKEN : BeyonderMobs.Death.PASS);      // it was never really here: no characteristic
        QUESTIONS.put("Where are others like you?", (you, mob, sl) -> {
            LivingEntity kin = Spells.nearest(sl.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(128), one -> one != mob && one.getType() == mob.getType() && !is(one)), mob.position());
            return kin == null ? "There is nobody like me near here." : "At " + kin.blockPosition().toShortString() + ".";
        });
        QUESTIONS.put("What is the strongest thing near here?", (you, mob, sl) -> {
            LivingEntity best = null;
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(128), one -> one != you && one.isAlive() && !(one instanceof Mob other && is(other)))) if (best == null || one.getMaxHealth() > best.getMaxHealth()) best = one;
            return best == null ? "Nothing." : best.getDisplayName().getString() + ", at " + best.blockPosition().toShortString() + ". It has " + Math.round(best.getHealth()) + " health.";
        });
        QUESTIONS.put("Is anybody after me?", (you, mob, sl) -> {
            List<Mob> all = LoseTrack.chasing(you, 128);
            return all.isEmpty() ? "Nobody." : all.size() + " of them. The nearest is " + all.getFirst().getDisplayName().getString() + ", at " + all.getFirst().blockPosition().toShortString() + ".";
        });
    }

    private CallItUp() {}

    static void init() {}

    static boolean is(@Nullable Entity one) { return one instanceof Mob && one.getPersistentData().contains(MARK); }

    static boolean isOf(@Nullable Entity one, LivingEntity you) { return one instanceof Mob mob && called(mob) instanceof Called called && called.you == you; }

    private static @Nullable Called called(Entity one) {
        for (Called called : ALL) if (called.mob == one) return called;
        return null;
    }

    static List<Mob> of(LivingEntity you) { return new ArrayList<>(ALL.stream().filter(one -> one.you == you).map(one -> one.mob).toList()); }

    /** At the same time, and how many of them bosses, angels or somebody else stronger than you. */
    static int most(LivingEntity you) { return FoolPathway.sequenceOf(you) <= 2 ? 9 : 3; }
    static int mostStrong(LivingEntity you) { return FoolPathway.sequenceOf(you) <= 2 ? 3 : 1; }

    // ---------- choosing ----------

    private static List<Acquaintances.Known> known(ServerPlayer you, What what) {
        return what != What.YOURSELF ? Acquaintances.of(you, what) : Acquaintances.anHourAgo(you) instanceof Acquaintances.Known then ? List.of(then) : List.of();
    }

    static void choose(ServerPlayer player) {
        What chosen = chosen(player);
        AbilityList list = AbilityList.create("fool_call").title("Whom do you know?").hint(of(player).size() + " of " + most(player) + " are here. The better you know them, the longer they stay");
        HistoryFx.looksFor(player, 100, FoolPathway.tag("looks_for", player));
        for (What one : What.values()) {
            boolean nobody = known(player, one).isEmpty();
            list.row(FoolPathway.icon("call_" + one.id), one.title, nobody ? "Nobody yet" : "").description(one.says).locked(nobody).marked(one == chosen);
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            What what = What.values()[picks.getFirst()];
            if (what != What.YOURSELF) whom(you, what);
            else {
                Kept.choose(you, "call_it_up", what.id + ":");
                FoolPathway.fire(you, "call_it_up");
            }
        }).open(player);
    }

    private static void whom(ServerPlayer player, What what) {
        List<Acquaintances.Known> all = known(player, what);
        String chosen = Kept.chosen(player, "call_it_up", "");
        AbilityList list = AbilityList.create("fool_call_whom").title(what.title).hint(what.says);
        for (Acquaintances.Known one : all) list.row(FoolPathway.icon("call_" + what.id), one.name(), what == What.THING ? "" : time(player, one) / 20 + " seconds").marked(chosen.equals(what.id + ":" + one.key()));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0 || picks.getFirst() >= all.size()) return;
            next(you, all.get(picks.getFirst()));
            FoolPathway.fire(you, "call_it_up");
        }).open(player);
    }

    /** The next one you call up is this one. */
    static void next(ServerPlayer you, Acquaintances.Known known) { Kept.choose(you, "call_it_up", known.what().id + ":" + known.key()); }

    private static What chosen(ServerPlayer you) {
        String chosen = Kept.chosen(you, "call_it_up", "");
        for (What one : What.values()) if (chosen.startsWith(one.id + ":")) return one;
        return What.CREATURE;
    }

    /** Longer with every one of its kind you have met, up to twice the time. */
    static int time(LivingEntity you, Acquaintances.Known known) {
        double well = you instanceof ServerPlayer player && known.what() != What.THING ? Math.min(1, Acquaintances.met(player, known) / (double) KNOWN_WELL) : 0;
        return (int) (FoolPathway.grownTime(you, 3, known.what().ticks) * (1 + well));
    }

    // ---------- calling ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (FoolPathway.sequenceOf(player) == 0 && Spells.aimLiving(player, sl, REACH, false, one -> isOf(one, player)) instanceof Mob mob && called(mob) instanceof Called called && !called.known.isPerson() && !called.known.isBoss()) return stays(player, sl, called);
        What what = chosen(player);
        String chosen = Kept.chosen(player, "call_it_up", "");
        Acquaintances.Known known = null;
        List<Acquaintances.Known> all = known(player, what);
        for (Acquaintances.Known one : all) if (known == null || chosen.equals(what.id + ":" + one.key())) known = one;
        if (known == null) return FoolPathway.refuse(player, "You know nobody yet whom you could call up. Kill something, or hold something");
        if (what == What.THING) return thing(player, sl, known);
        String why = room(player, what);
        if (why != null) return FoolPathway.refuse(player, why);
        return calls(player, sl, known, spot(player, sl), time(player, known)) ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, "There is no room for them here");
    }

    private static @Nullable String room(LivingEntity you, What what) {
        if (ALL.stream().filter(one -> one.you == you).count() >= most(you)) return "You cannot keep more than " + most(you) + " of them here";
        if (what == What.STRONGER && ALL.stream().filter(one -> one.you == you && one.known.what() == What.STRONGER).count() >= mostStrong(you)) return "You cannot keep more than " + mostStrong(you) + " of the strong ones here";
        return null;
    }

    private static Vec3 spot(LivingEntity you, ServerLevel sl) {
        Vec3 wanted = Spells.aimGround(you, sl, REACH), found = Teleport.standNear(you, sl, wanted, 4);
        return found != null ? found : you.position();
    }

    private static AbilityWheel.Result thing(ServerPlayer you, ServerLevel sl, Acquaintances.Known known) {
        ItemStack stack = Acquaintances.thing(you, known);
        if (stack.isEmpty()) return FoolPathway.refuse(you, "You do not remember it well enough");
        HistoryFx.thingCalled(Eyes.all(sl), you);
        Later.run(sl, HistoryFx.CALLED, () -> { if (you.isAlive()) SleightOfHand.gives(you, SleightOfHand.lends(stack, sl.getGameTime() + time(you, known))); });
        return AbilityWheel.Result.DONE;
    }

    static boolean calls(LivingEntity you, ServerLevel sl, Acquaintances.Known known, Vec3 at, int ticks) {
        if (FoolPermissions.HISTORY.over(you) != null) {                                                  // what happened stays happened
            FoolPermissions.refused(you);
            return false;
        }
        float yaw = you.getYRot();
        boolean strong = known.what() == What.STRONGER;
        if (Acquaintances.body(known, sl, at, yaw) instanceof Mob shape) {
            HistoryFx.calledUp(Eyes.all(sl), at, yaw, Math.max(.4f, shape.getBbHeight() / 1.9f), strong);
            Later.run(sl, HistoryFx.CALLED, () -> { if (you.isAlive() && you.level() == sl) stands(you, sl, known, shape, ticks); else shape.discard(); });
            return true;
        }
        return false;
    }

    private static void stands(LivingEntity you, ServerLevel sl, Acquaintances.Known known, Mob mob, int ticks) {
        mob.getPersistentData().putString(MARK, known.what().id);
        if (!sl.addFreshEntity(mob)) return;
        if (!Marionette.summon(mob, you, ticks + 40)) {
            mob.discard();
            return;
        }
        if (known.what() == What.STRONGER) Physique.keep(mob, Attributes.MAX_HEALTH, WEAK, THIRD - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        mob.setHealth(mob.getMaxHealth());
        if (known.isPerson() && Guise.Look.load(known.data().getCompoundOrEmpty("look")) instanceof Guise.Look look) Guise.wear(mob, look);
        Called called = new Called(you, mob, known, sl.getGameTime() + ticks);
        ALL.add(called);
        called.lie = Lies.of(you, mob, "called").lasts(ticks + 40).sound().free().put();
        HistoryFx.grayMark(Eyes.all(sl), mob, 110, called.tag());
        ServerPlayer person = known.what() == What.FRIEND ? sl.getServer().getPlayerList().getPlayer(UUID.fromString(known.key())) : null;
        LivingEntity other = FoolMatchups.slipsIn(you, mob, person, sl);
        if (other instanceof ServerPlayer player) asked(player, called, sl, you.getDisplayName().copy().append(" has called up one of your people out of the past. Do you slip into it?"));
        else if (other != null) {
            taken(mob, other);
            Spells.tell(you, Component.literal("Something stronger has slipped into it. It opens its eyes, and they are not its own."));
            return;
        }
        if (known.what() == What.FRIEND && you instanceof ServerPlayer player) asks(player, called, sl);
    }

    /** At Sequence 0 one of them stays, as if it had never died. */
    private static AbilityWheel.Result stays(ServerPlayer you, ServerLevel sl, Called called) {
        if (!Spells.paySpirituality(you, STAYS)) return AbilityWheel.Result.REFUSED;
        ALL.remove(called);
        if (called.lie != null) called.lie.end();
        lives(called.mob);
        called.mob.setPersistenceRequired();
        Eyes.all(sl).clear(called.mob, called.tag());
        you.sendOverlayMessage(Component.literal(called.known.name() + " has never died"));
        return AbilityWheel.Result.FREE;
    }

    /** Somebody else has it now: Error has stolen it, or a stronger one of Darkness has slipped into it. */
    static void taken(Mob mob, LivingEntity by) {
        if (!(called(mob) instanceof Called called)) return;
        int left = (int) Math.max(20, called.until - mob.level().getGameTime());
        LivingEntity you = called.you;
        over(called);
        Marionette.forget(mob);
        if (!Marionette.summon(mob, by, left)) {
            mob.discard();
            return;
        }
        if (Spells.isEnemy(by, you)) Marionette.send(mob, you);
        Later.run((ServerLevel) mob.level(), left, () -> { if (mob.isAlive()) mob.discard(); });
    }

    /** It is only a creature now. */
    private static void lives(Mob mob) {
        Marionette.forget(mob);
        mob.getPersistentData().remove(MARK);
        Physique.remove(mob, Attributes.MAX_HEALTH, WEAK);
    }

    /** Somebody takes its threads: it goes on as a puppet and does not leave when its time is up. */
    static void becomesPuppet(Mob mob) {
        if (!is(mob)) return;
        Called called = called(mob);
        if (called != null) {
            ALL.remove(called);
            if (called.lie != null) called.lie.end();
        }
        lives(mob);
    }

    // ---------- a friend slips into it ----------

    private static void asks(ServerPlayer you, Called called, ServerLevel sl) {
        ServerPlayer friend = sl.getServer().getPlayerList().getPlayer(UUID.fromString(called.known.key()));
        if (friend == null || friend == you || friend.isAlive() && friend.level() == sl && friend.distanceTo(called.mob) < FAR) return;
        asked(friend, called, sl, you.getDisplayName().copy().append(" has called you up out of the past. Do you slip into it?"));
    }

    private static void asked(ServerPlayer friend, Called called, ServerLevel sl, Component question) {
        Asked.of("fool_called_up", 600).option(FoolPathway.icon("call_friend"), "Yes", "You steer it, and your body waits where it is", one -> {
            if (one.isAlive() && called.mob.isAlive() && ALL.contains(called) && ThroughItsEyes.slips(one, sl, called.mob)) called.steers = one.getUUID();
        }).option(FoolPathway.icon("go_unseen"), "No", "It fights without you", one -> {}).ask(friend, question);
    }

    static boolean steers(ServerPlayer who, LivingEntity mob) { return called(mob) instanceof Called called && who.getUUID().equals(called.steers); }

    // ---------- while they are here ----------

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Called called : List.copyOf(ALL)) {
            Mob mob = called.mob;
            if (!mob.isAlive() || mob.isRemoved() || !Marionette.isMarionetteOf(mob, called.you)) {
                over(called);
                continue;
            }
            ServerLevel sl = (ServerLevel) mob.level();
            if (sl.getGameTime() >= called.until) {
                goesBack(called);
                continue;
            }
            called.age++;
            if (called.age % 20 == 0 && mob.isOnFire() && !mob.isInLava()) mob.clearFire();                     // no sun burns what has long been over
            if (called.age % 100 == 0) HistoryFx.grayMark(Eyes.all(sl), mob, 110, called.tag());
            if (called.age % 10 == 0 && called.steers == null && FoolPathway.sequenceOf(called.you) <= 1) thinks(called, sl);
        }
    }

    /** From Sequence 1 on they have a mind of their own: they look for whoever means you harm, step round behind them, and hold back when they are hurt. */
    private static void thinks(Called called, ServerLevel sl) {
        Mob mob = called.mob;
        LivingEntity target = mob.getTarget();
        if (target == null) {
            target = Spells.nearest(LoseTrack.chasing(called.you, 32), called.you.position());
            if (target != null) Marionette.send(mob, target);
            return;
        }
        if (mob.getHealth() < mob.getMaxHealth() * .3f && mob.distanceTo(target) < 6) {
            Vec3 away = mob.position().add(mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(8));
            mob.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
            mob.heal(mob.getMaxHealth() * .01f);
        } else if (mob.distanceTo(target) < 6 && --called.step <= 0 && target.getLookAngle().dot(mob.position().subtract(target.position()).normalize()) > .5) {
            Vec3 behind = Teleport.standNear(mob, sl, target.position().subtract(Spells.flatLook(target).scale(1.8)), 1.5);
            if (behind == null) return;
            called.step = 8;
            HistoryFx.bank(Eyes.all(sl), mob.position(), .5f, 16, called.tag());
            Teleport.of(mob).go(sl, behind);
        }
    }

    /** You touch one of yours: it answers one question. */
    static boolean touches(ServerPlayer you, Entity one) {
        Called called = one instanceof Mob ? called(one) : Guise.bodyOf(one) instanceof Mob body ? called(body) : null;
        if (called == null || called.you != you || FoolPathway.sequenceOf(you) > 1 || called.asked) return false;
        List<String> all = List.copyOf(QUESTIONS.keySet());
        AbilityList list = AbilityList.create("fool_question").title("One question").hint("They answer only once");
        for (String question : all) list.row(FoolPathway.icon("call_it_up"), question, "");
        list.onPick((player, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0 && called.mob.isAlive()) answers(player, called.mob, all.get(picks.getFirst())); }).open(you);
        return true;
    }

    static boolean answers(ServerPlayer you, Mob mob, String question) {
        if (!(called(mob) instanceof Called called) || called.asked) return false;
        called.asked = true;
        Spells.tell(you, Component.literal(called.known.name() + ": " + QUESTIONS.get(question).says(you, mob, (ServerLevel) mob.level())));
        return true;
    }

    /** Only a third of what it had. */
    static float strikes(LivingEntity who) { return !ALL.isEmpty() && is(who) && What.STRONGER.id.equals(who.getPersistentData().getStringOr(MARK, "")) ? THIRD : 1; }

    // ---------- going back ----------

    private static void over(Called called) {
        ALL.remove(called);
        if (called.lie != null) called.lie.end();
        Guise.takeOff(called.mob);
    }

    static void goesBack(Mob mob) { if (called(mob) instanceof Called called) goesBack(called); }

    private static void goesBack(Called called) {
        Mob mob = called.mob;
        ServerLevel sl = (ServerLevel) mob.level();
        HistoryFx.goesBack(Eyes.all(sl), mob);
        over(called);
        mob.setNoAi(true);
        Later.run(sl, HistoryFx.GONE, mob::discard);
    }

    /** Somebody has killed one of them. When it was you, and they believed it, that is something a Fool has to do once (FoolDeeds). */
    static void died(LivingEntity who, @Nullable LivingEntity killer) {
        if (!is(who) || !(called(who) instanceof Called called)) return;
        if (called.known.what() == What.YOURSELF && killer != null && called.you instanceof ServerPlayer you && called.lie != null && called.lie.isTrueFor(killer)) {
            Kept.of(you).putInt(SELF_KILLED, Kept.of(you).getIntOr(SELF_KILLED, 0) + 1);
            FoolDeeds.fooled(you, "history");
        }
        HistoryFx.goesBack(Eyes.all((ServerLevel) who.level()), who);
        over(called);
    }

    /** One that comes back into the world after its caller has gone does not belong here any more. */
    static void joins(Mob mob) { if (is(mob)) Later.run((ServerLevel) mob.level(), 2, () -> { if (is(mob) && called(mob) == null) mob.discard(); }); }

    static void forget(LivingEntity you) { for (Called called : List.copyOf(ALL)) if (called.you == you) goesBack(called); }

    static void stops() {
        for (Called called : ALL) called.mob.discard();
        ALL.clear();
    }

    // ---------- creatures ----------

    /** The last three bosses you have killed step out of the fog, all gray. Whoever has killed none meets what they have killed lately. */
    static boolean against(Mob mob, LivingEntity target, ServerLevel sl) {
        List<Acquaintances.Known> all = new ArrayList<>();
        if (target instanceof Player player) {
            all.addAll(Acquaintances.bosses(player));
            for (KillMemory.Kill kill : KillMemory.recent(player)) if (all.size() < 3 && KillMemory.fights(kill)) {
                CompoundTag data = new CompoundTag();
                data.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(kill.type()).toString());
                all.add(new Acquaintances.Known(What.CREATURE, data.getStringOr("id", ""), kill.type().getDescription().getString(), data));
            }
        }
        boolean came = false;
        for (int i = 0; i < Math.min(3, all.size()); i++) {
            Vec3 wanted = mob.position().add(Vec3.directionFromRotation(0, mob.getYRot() + (i - 1) * 50).scale(3)), spot = Teleport.standNear(mob, sl, wanted, 4);
            came |= calls(mob, sl, all.get(i), spot == null ? mob.position() : spot, What.CREATURE.ticks);
        }
        return came;
    }
}

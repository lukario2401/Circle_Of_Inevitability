package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LateImage;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Whereabouts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Anchors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Crystal Ball. Picking it opens the questions, the key asks the one you chose. One more question is one line in ASKS: its id (the icon is
 * ask_&lt;id&gt;), the words, the Sequence it opens at, what the player has to type for it (or null), and what it answers.
 */
final class CrystalBall {

    @FunctionalInterface
    interface Answers { void to(ServerPlayer player, ServerLevel sl, String typed); }

    record Ask(String id, String text, int from, String answer, @Nullable String typed, Answers answers) {}

    static final int TAKES = 40, DEMIGOD_TAKES = 20, NEXT = 400, TOMORROW = 200, AHEAD = 60;
    static final double FAR = 2000, DEMIGOD_FAR = 10000;

    static final List<Ask> ASKS = List.of(
            new Ask("where_is_it", "Where is it?", 7, "The nearest structure, biome or ore you name. A line of stars leads you there for 2 minutes.", "A structure, a biome or a block", CrystalBall::whereIsIt),
            new Ask("where_was_i", "Where was I?", 7, "Your last death, your bed and your last ten portals. From Sequence 5 on it writes the one you pick down as a Coordinate.", null, CrystalBall::whereWasI),
            new Ask("is_it_who", "Is it who it says it is?", 7, "Look at somebody: doubles, disguises and illusions show themselves. Ask about a second one within 20 seconds, and you see whether the two are the same.", null, CrystalBall::isItWho),
            new Ask("what_next", "What will it do next?", 7, "Look at somebody: for 20 seconds you see one second ahead what it will do.", null, CrystalBall::whatNext),
            new Ask("where_are_they", "Where are they?", 5, "Direction and distance of a player or a creature you name. It opens the Position lock in them, however far away they are.", "A player or a creature", CrystalBall::whereAreThey),
            new Ask("what_happened", "What happened here?", 4, "Which powers were used at this spot in the last 10 minutes, and by whom. Pick one, and it is written into your book, if the ink holds.", null, CrystalBall::whatHappened));

    /** Whom somebody has found last: Dimension Sight looks at them. */
    private static final Map<UUID, UUID> FOUND = new HashMap<>();

    static { Casts.KEPT = Math.max(Casts.KEPT, 12000); }

    private CrystalBall() {}

    static void choose(ServerPlayer player) {
        int sequence = DoorPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("door_crystal_ball").title("What do you ask?").hint("The key asks it");
        String now = player.getPersistentData().getStringOr("door_ask", "where_is_it");
        for (Ask ask : ASKS) list.row(DoorPathway.icon("ask_" + ask.id), ask.text, sequence <= ask.from ? "" : "Sequence " + ask.from).description(ask.answer).locked(sequence > ask.from).marked(ask.id.equals(now));
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            Ask ask = ASKS.get(picks.getFirst());
            you.getPersistentData().putString("door_ask", ask.id);
            if (ask.typed != null) types(you, ask, false);
        }).open(player);
    }

    private static void types(ServerPlayer player, Ask ask, boolean asks) {
        AbilityTextPrompt.create("door_ask_" + ask.id).title(ask.text).hint(ask.typed).otherwise((you, level, text) -> {
            you.getPersistentData().putString("door_ask_" + ask.id, text.trim());
            if (asks) DoorPathway.POSITION_KEY.cast(you, DoorPathway.entry("crystal_ball"));
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        String id = player.getPersistentData().getStringOr("door_ask", "where_is_it");
        Ask ask = ASKS.stream().filter(one -> one.id.equals(id) && sequence <= one.from).findFirst().orElse(ASKS.getFirst());
        String typed = player.getPersistentData().getStringOr("door_ask_" + ask.id, "");
        if (ask.typed != null && typed.isEmpty()) {
            types(player, ask, true);
            return AbilityWheel.Result.FREE;
        }
        if (sequence == 0) tomorrow(player, sl);
        if (sequence <= 2) {
            PositionFx.skyAnswers(Eyes.all(sl), player, 40, "door_sky_" + player.getId());
            ask.answers.to(player, sl, typed);
            return AbilityWheel.Result.DONE;
        }
        int ticks = sequence <= 4 ? DEMIGOD_TAKES : TAKES;
        Vec3 stood = player.position();
        PositionFx.crystalBall(Eyes.all(sl), player, ticks, "door_ball_" + player.getId());
        Later.run(sl, ticks, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            if (player.position().distanceTo(stood) > .6) {
                PositionFx.ballSilent(Eyes.all(sl), player);
                Spells.tell(player, Component.literal("You moved, and the ball went dark."));
                return;
            }
            PositionFx.ballAnswers(Eyes.all(sl), player);
            ask.answers.to(player, sl, typed);
        });
        return AbilityWheel.Result.DONE;
    }

    private static double far(ServerPlayer player) { return DoorPathway.sequenceOf(player) <= 4 ? DEMIGOD_FAR : FAR; }

    /** Whoever keeps a secret, or is covered by Interference, gives a wrong answer, until you hold Position. */
    static boolean lies(ServerPlayer player, Entity one) { return !DoorPathway.isDoor(player, 1) && Information.blocked(player, one); }

    private static void silent(ServerPlayer player, ServerLevel sl, String why) {
        PositionFx.ballSilent(Eyes.all(sl), player);
        Spells.tell(player, Component.literal(why));
    }

    private static String away(ServerPlayer player, ServerLevel there, Vec3 at) {
        if (there != player.level()) return "in " + there.dimension().identifier().getPath().replace('_', ' ') + ", at " + (int) at.x + " " + (int) at.y + " " + (int) at.z;
        return Math.round(at.distanceTo(player.position())) + " blocks to the " + StructureFinder.direction(player.position(), at);
    }

    // ---------- the answers ----------

    private static void whereIsIt(ServerPlayer player, ServerLevel sl, String typed) {
        Whereabouts.find(player, typed, far(player), DoorPathway.isDoor(player, 2), Whereabouts.PLACES, found -> {
            if (found == null) {
                silent(player, sl, "The stars know no " + typed + " within " + (int) far(player) + " blocks.");
                return;
            }
            Spells.tell(player, Component.literal("The nearest " + found.name() + " is " + away(player, found.level(), found.at()) + "."));
            Trails.leads(player, found.level(), found.at());
        });
    }

    private static void whereWasI(ServerPlayer player, ServerLevel sl, String typed) {
        List<Coordinates.Coordinate> all = new ArrayList<>();
        player.getLastDeathLocation().ifPresent(at -> all.add(new Coordinates.Coordinate("Where I died", at.dimension().toString(), Vec3.atBottomCenterOf(at.pos()), 0)));
        var bed = player.getRespawnConfig();
        if (bed != null) all.add(new Coordinates.Coordinate("My bed", bed.respawnData().dimension().toString(), Vec3.atBottomCenterOf(bed.respawnData().pos()).add(0, 1, 0), 0));
        all.addAll(Portals.used(player));
        if (all.isEmpty()) {
            silent(player, sl, "You have not died, slept or used a portal yet.");
            return;
        }
        boolean writes = DoorPathway.isDoor(player, 5);
        AbilityList list = AbilityList.create("door_where_was_i").title("Where was I?").hint(writes ? "Pick one to write it down as a Coordinate" : "Pick one to be led there");
        for (var one : all) list.row(DoorPathway.icon("ask_where_was_i"), one.name(), one.where());
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() >= all.size()) return;
            var one = all.get(picks.getFirst());
            ServerLevel there = Teleport.levelNamed(you.level().getServer(), one.dimension());
            if (there == null) return;
            if (writes) {
                boolean room = Coordinates.write(you, one.name().equals("Portal") ? "Portal " + one.where() : one.name(), there, one.at(), one.yaw());
                Spells.tell(you, Component.literal(room ? "Written down as a Coordinate." : "You have no room for another Coordinate."));
            }
            Trails.leads(you, there, one.at());
        }).open(player);
    }

    private static void isItWho(ServerPlayer player, ServerLevel sl, String typed) {
        LivingEntity one = Eye.of(player).anybody(player, 48);
        if (one == null) {
            silent(player, sl, "Look at somebody when you ask.");
            return;
        }
        String is = null;
        if (lies(player, one)) is = null;                                                     // it says all is well
        else if (LateImage.picture(player) != one && one.getClass().getSimpleName().equals("Picture")) is = "an image that runs behind somebody";
        else if (FalseBody.isFalse(one)) {
            UUID owner = FalseBody.ownerId(one);
            ServerPlayer real = owner == null ? null : sl.getServer().getPlayerList().getPlayer(owner);
            is = "an empty likeness" + (real == null ? "" : " of " + real.getScoreboardName());
        } else if (Likeness.bodyOf(one) != null || Likeness.faceOf(one) != null) {
            var body = Likeness.bodyOf(one);
            is = "a " + (body == null ? one : body).getType().getDescription().getString() + " that wears somebody's face";
        } else if (one instanceof ServerPlayer other && !other.getDisplayName().getString().contains(other.getScoreboardName())) is = other.getScoreboardName() + " under another name";
        else if (net.lukario.circleofinevitability.status.Construct.isBuilt(one)) is = "a thing that somebody has conjured";
        // two, one after the other: their silhouettes lie over each other
        Asked before = ASKED.put(player.getUUID(), new Asked(one.getUUID(), who(one, is), one.getName().getString(), sl.getGameTime() + 400));
        if (before != null && !before.id.equals(one.getUUID()) && before.until > sl.getGameTime()) {
            boolean same = before.who.equals(who(one, is));
            is = same ? is : is == null ? "" : is;
            PositionFx.silhouettes(Eyes.only(player), one.position().add(0, one.getBbHeight() + .3, 0), Spells.yawOf(player.position().subtract(one.position())), same);
            Spells.tell(player, Component.literal(before.name + " and " + one.getName().getString() + (same ? " are the same." : " are not the same.") + (is == null || is.isEmpty() ? "" : " This is " + is + ".")));
            return;
        }
        PositionFx.silhouettes(Eyes.only(player), one.position().add(0, one.getBbHeight() + .3, 0), Spells.yawOf(player.position().subtract(one.position())), is == null);
        Spells.tell(player, Component.literal(is == null ? one.getName().getString() + " is who it says it is." : "It is " + is + "."));
    }

    private record Asked(UUID id, String who, String name, long until) {}
    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    /** Whose body it is, whatever it looks like. */
    private static String who(LivingEntity one, @Nullable String is) {
        if (FalseBody.isFalse(one) && FalseBody.ownerId(one) != null) return FalseBody.ownerId(one).toString();
        if (one instanceof ServerPlayer) return one.getUUID().toString();
        LivingEntity body = Likeness.bodyOf(one);
        return is != null && body == null ? one.getUUID().toString() : (body == null ? one : body).getType().toString();
    }

    private static void whatNext(ServerPlayer player, ServerLevel sl, String typed) {
        LivingEntity one = Eye.of(player).enemy(player, 48);
        if (one == null || lies(player, one)) {
            silent(player, sl, one == null ? "Look at somebody when you ask." : "The stars disagree about it.");
            return;
        }
        String[] said = {""};
        Later.repeat(sl, 5, DoorPathway.grownTime(player, 7, NEXT), tick -> {
            if (!one.isAlive() || one.level() != sl || !Spells.casterStillHere(player, sl)) return false;
            Intentions.Intent will = Intentions.of(one, sl);
            if (will == null) return true;
            if (will.kind().isHarm() && will.soon() >= 0 && will.soon() <= 20 && tick % 20 == 0) {
                PositionFx.blowAhead(Eyes.only(player), one);
                Vec3 to = will.at() != null ? will.at().getBoundingBox().getCenter() : one.getEyePosition().add(one.getLookAngle().scale(8));
                if (will.kind() != Intentions.Kind.STRIKE) PositionFx.shotAhead(Eyes.only(player), one.getEyePosition(), to, 20);
            }
            String says = "It will " + will.kind().verb + (will.at() == null ? "" : will.at() == player ? " you" : " " + will.at().getName().getString()) + (will.what() == null || will.what().isBlank() ? "" : ": " + will.what());
            if (!says.equals(said[0]) || tick % 40 == 0) player.sendOverlayMessage(Component.literal(says));
            said[0] = says;
            return true;
        });
    }

    private static void whereAreThey(ServerPlayer player, ServerLevel sl, String typed) {
        Whereabouts.find(player, typed, Double.MAX_VALUE, true, Whereabouts.SOMEBODY, found -> {
            if (found == null || found.level() != player.level() && !DoorPathway.isDoor(player, 2)) {
                silent(player, sl, "The stars do not see " + typed + (found == null ? "." : " in this world."));
                return;
            }
            if (found.entity() instanceof LivingEntity one && KeptSecrets.hiddenFrom(player, one)) {
                silent(player, sl, "The stars do not see " + typed + ".");
                return;
            }
            boolean lies = lies(player, found.entity());
            Vec3 at = lies ? Interference.seems(found.entity()) : found.at();
            Spells.tell(player, Component.literal(found.name() + " is " + away(player, found.level(), at) + "."));
            Trails.leads(player, found.level(), at);
            if (lies) return;
            FOUND.put(player.getUUID(), found.entity().getUUID());
            if (found.entity() instanceof LivingEntity one) DoorLocks.open(player, one, Authority.POSITION);
        });
    }

    /** Whom they found last, wherever they are now. */
    static @Nullable Entity found(ServerPlayer player) {
        UUID id = FOUND.get(player.getUUID());
        if (id == null) return null;
        for (ServerLevel sl : player.level().getServer().getAllLevels()) {
            Entity one = sl.getEntity(id);
            if (one != null && one.isAlive()) return one;
        }
        return null;
    }

    private static void whatHappened(ServerPlayer player, ServerLevel sl, String typed) {
        Vec3 at = player.position();
        PositionFx.happenedHere(Eyes.only(player), at);
        List<Casts.Cast> all = Casts.near(sl, at, 16, 12000);
        if (all.isEmpty()) {
            Spells.tell(player, Component.literal("No power was used here in the last 10 minutes."));
            return;
        }
        AbilityList list = AbilityList.create("door_what_happened").title("What happened here?");
        for (int i = 0; i < Math.min(24, all.size()); i++) {
            Casts.Cast one = all.get(i);
            Entity caster = sl.getEntity(one.caster());
            boolean secret = caster != null && caster != player && lies(player, caster);
            long ago = one.age(sl) / 20;
            list.row(one.entry() != null ? one.entry().icon() : DoorPathway.icon("ask_what_happened"), one.name(), (secret ? "somebody" : one.casterName()) + ", " + (ago < 60 ? ago + " seconds ago" : ago / 60 + " minutes ago"));
        }
        list.hint(Book.WRITES >= DoorPathway.sequenceOf(player) ? "Pick one to record it" : "").onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() >= all.size() || !DoorPathway.isDoor(you, Book.WRITES)) return;
            Casts.Cast one = all.get(picks.getFirst());
            Book.What what = Book.what(AbilityCatalog.id(one));
            if (what == null) Spells.tell(you, Component.literal(one.name() + " cannot be written down."));
            else Recording.writes(you, you.level().getEntity(one.caster()) instanceof LivingEntity caster ? caster : you, what, what.sequence());
        }).open(player);
    }

    /** Sequence 0: for ten seconds everybody stands where they will stand three seconds from now. */
    private static void tomorrow(ServerPlayer player, ServerLevel sl) {
        Later.repeat(sl, 5, TOMORROW, tick -> {
            if (!Spells.casterStillHere(player, sl)) return false;
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 48)) {
                Vec3 way = one instanceof net.minecraft.world.entity.Mob mob && mob.getNavigation().getPath() != null && mob.getNavigation().getPath().getEndNode() != null
                        ? Vec3.atBottomCenterOf(mob.getNavigation().getPath().getEndNode().asBlockPos()).subtract(one.position()) : new Vec3(one.getX() - one.xOld, 0, one.getZ() - one.zOld).scale(AHEAD);
                double most = one.getSpeed() * AHEAD * 2;
                Vec3 then = one.position().add(way.length() > most && most > 0 ? way.normalize().scale(most) : way);
                if (then.distanceTo(one.position()) > 1) PositionFx.tomorrow(Eyes.only(player), one, then, one.getYRot(), PositionFx.Stance.WALKS);
            }
            return true;
        });
    }

    static void stops() { FOUND.clear(); }
}

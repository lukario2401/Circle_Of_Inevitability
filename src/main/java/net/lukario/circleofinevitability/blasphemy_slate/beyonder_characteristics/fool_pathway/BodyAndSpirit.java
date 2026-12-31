package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Body and Spirit: one press, and you are all spirit. Walls, blades and chains go through you, and you can neither strike nor cast. From Sequence 0 on your hand is a body. */
final class BodyAndSpirit {

    static final int A_SECOND = 2000, LOOK = 60;
    private static final String SPIRIT = "fool_all_spirit";
    private static final Set<UUID> ON = new HashSet<>();

    static {
        AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (!is(player) || wanted == null || wanted.key().equals("body_and_spirit")) return wanted;
            player.sendOverlayMessage(Component.literal("You have no body to do that with"));
            return null;
        });
    }

    private BodyAndSpirit() {}

    static void init() {}

    static boolean is(LivingEntity who) { return ON.contains(who.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            ends(player);
            return AbilityWheel.Result.FREE;
        }
        ON.add(player.getUUID());
        Root.remove(player);
        WallWalk.start(player, SPIRIT);
        shows(player, sl);
        return AbilityWheel.Result.DONE;
    }

    private static void shows(ServerPlayer you, ServerLevel sl) { FacesFx.allSpirit(Eyes.all(sl), you, LOOK, FoolPathway.tag("spirit", you)); }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (!is(you)) return;
        if (you.tickCount % 20 == 0 && !Spells.paySpirituality(you, A_SECOND) || !FoolPathway.isFool(you, 1)) {
            ends(you);
            return;
        }
        if (Root.isRooted(you)) Root.remove(you);
        if (you.tickCount % 10 == 0) Flight.grant(you, 30);
        if (!WallWalk.isOn(you)) WallWalk.start(you, SPIRIT);
        you.fallDistance = 0;
        you.clearFire();
        if (you.tickCount % (LOOK - 10) == 0) shows(you, sl);
    }

    static void ends(LivingEntity you) {
        if (!ON.remove(you.getUUID()) || !(you instanceof ServerPlayer player)) return;
        WallWalk.stop(player, SPIRIT);
        Flight.end(player);
        if (you.level() instanceof ServerLevel sl) FacesFx.allBody(Eyes.all(sl), you, FoolPathway.tag("spirit", you));
    }

    /** Nothing goes into them, and nothing comes out of them, unless their hand is a body (Sequence 0). */
    static boolean goesThrough(LivingEntity attacker, LivingEntity victim) {
        if (ON.isEmpty()) return false;
        if (is(victim)) return true;
        if (attacker == null || !is(attacker)) return false;
        if (FoolPathway.sequenceOf(attacker) > 0) return true;
        if (attacker.level() instanceof ServerLevel sl) FacesFx.spiritStrikes(Eyes.all(sl), attacker, victim);
        return false;
    }

    static void forget(LivingEntity who) { ends(who); }

    static void stops() { ON.clear(); }
}

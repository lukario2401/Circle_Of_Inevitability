package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Walk in the Spirit World. Sequence 2: only your spirit goes (combat/Elsewhere), and where it stays for five seconds your body comes after it. From Sequence 1 on you
 * go with your body: a world of its own round you (combat/Seclusion), through walls, and out wherever you like.
 */
final class SpiritWalk {

    static final int TICKS = 1200, STAYS = 100;
    static final double FAR = 2000, TAKES = 4, WIDE = 16, STILL = .5;
    /** Eight times as fast as one walks. */
    static final float FAST = .16f, USUAL = .05f;
    private static final String NAME = "fool_spirit_world";

    private static final class Walk {
        Vec3 stays;
        int still;
        Walk(Vec3 at) { stays = at; }
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();

    private SpiritWalk() {}

    static void init() {}

    static boolean walks(LivingEntity who) { return WALKS.containsKey(who.getUUID()); }

    /** With their body, at Sequence 0: everything they do in there is half as strong again. */
    static boolean inFull(LivingEntity who) { return !WALKS.isEmpty() && walks(who) && FoolPathway.sequenceOf(who) == 0; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (walks(player)) {
            ends(player, false);
            return AbilityWheel.Result.FREE;
        }
        int sequence = FoolPathway.sequenceOf(player), ticks = FoolPathway.grownTime(player, 2, TICKS);
        FateFx.leaves(Eyes.all(sl), player);
        Later.run(sl, FateFx.SPIRIT_LEAVES, () -> {
            if (!player.isAlive() || player.level() != sl || walks(player)) return;
            if (sequence >= 2) {
                if (!Elsewhere.look(player, sl, player.position()).roams(FAR).lasts(ticks).endsOn(one -> false).onBack(() -> ends(player, true)).go()) return;
            } else {
                List<LivingEntity> along = new ArrayList<>(List.of(player));
                if (sequence == 0) along.addAll(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(TAKES), one -> one != player && one.distanceTo(player) <= TAKES && !one.isSpectator()));
                Seclusion.at(player.position(), WIDE).of(along).follows(player).knownTo(SpiritVision::isOn).silent().lasts(ticks).open(player, sl, NAME);
                Flight.grant(player, ticks);
                WallWalk.start(player, NAME);
            }
            WALKS.put(player.getUUID(), new Walk(player.position()));
            speed(player, FAST);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void speed(ServerPlayer player, float speed) {
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** 'back': the spirit is already in its body again. */
    static void ends(ServerPlayer player, boolean back) {
        if (WALKS.remove(player.getUUID()) == null) return;
        speed(player, USUAL);
        if (Seclusion.isOpen(player, NAME) || WallWalk.isOn(player) && NAME.equals(WallWalk.source(player))) {
            Seclusion.close(player, NAME);
            WallWalk.stop(player, NAME);
            Flight.end(player);
            FallGuard.protect(player, 200);
        } else if (!back) Elsewhere.back(player);
    }

    static void tick(ServerPlayer you, ServerLevel sl, long time) {
        Walk walk = WALKS.get(you.getUUID());
        if (walk == null) return;
        boolean body = FoolPathway.sequenceOf(you) <= 1 && !Elsewhere.isAway(you);
        if (body && !Seclusion.isOpen(you, NAME)) {
            ends(you, true);
            return;
        }
        if (time % 10 == 0) {
            List<ServerPlayer> seers = sl.getPlayers(one -> one != you && SpiritVision.isOn(one) && one.distanceTo(you) < 64);
            if (!body && !seers.isEmpty()) FateFx.spirit(Eyes.only(sl, seers), you.position(), you.getYRot(), 12, FoolPathway.tag("spirit", you));
            FateFx.spiritGround(Eyes.only(you), Spells.groundAt(you, sl, you.position()), 6, 14, "fool_spirit_ground");
        }
        if (body) return;
        if (you.position().distanceTo(walk.stays) > STILL) {
            walk.stays = you.position();
            walk.still = 0;
        } else if (++walk.still >= STAYS) {
            WALKS.remove(you.getUUID());
            speed(you, USUAL);
            if (Elsewhere.wakeHere(you)) FateFx.comesAfter(Eyes.all(sl), you);
            else Elsewhere.back(you);
        } else if (walk.still % 20 == 0 && walk.still >= 40) you.sendOverlayMessage(Component.literal("Your body comes after you in " + (STAYS - walk.still) / 20));
    }

    static void left(ServerPlayer who) { ends(who, false); }

    static void stops() { WALKS.clear(); }
}

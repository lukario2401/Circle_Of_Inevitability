package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Real-server checks for the Wild Door downside (DoorWildCasting). Registered in DoorGameTests (door_wild_*).
 * They swap DoorWildCasting's seams (what was seen, how it is cast, who is hidden) for fakes and put them back after.
 */
final class DoorWildCastingTests {
    private DoorWildCastingTests() {}

    record Shot(DoorSeen.Seen seen, float strength, float yaw, float pitch) {}

    private static DoorSeen.Seen seen(String id, int sequence) {
        return new DoorSeen.Seen(id, "test_pathway", sequence, Component.literal(id));
    }

    /** A survival test player standing in the test structure, and the fakes put back when the test ends. */
    private static ServerPlayer player(GameTestHelper h, List<DoorSeen.Seen> seen, List<Shot> shots) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "door-wild-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        p.setYRot(37f);
        p.setXRot(-12f);

        Function<net.minecraft.world.entity.player.Player, List<DoorSeen.Seen>> oldSeen = DoorWildCasting.seenSource;
        DoorWildCasting.Caster oldCaster = DoorWildCasting.caster;
        Predicate<net.minecraft.world.entity.Entity> oldHidden = DoorWildCasting.hidden;
        DoorWildCasting.seenSource = who -> who == p ? seen : oldSeen.apply(who);
        DoorWildCasting.caster = (who, s, strength) -> {
            if (who != p) return oldCaster.cast(who, s, strength);
            shots.add(new Shot(s, strength, who.getYRot(), who.getXRot()));
            return true;
        };
        h.addCleanup(ok -> {
            DoorWildCasting.seenSource = oldSeen;
            DoorWildCasting.caster = oldCaster;
            DoorWildCasting.hidden = oldHidden;
            p.discard();
        });
        return p;
    }

    /** The tables lean the right way, and the pick follows the weights. */
    static void weights(GameTestHelper h) {
        for (int q = 1; q <= 9; q++) {
            h.assertTrue(DoorWildCasting.WEIGHTS[q] > DoorWildCasting.WEIGHTS[q - 1], "Sequence " + q + " is commoner than " + (q - 1));
            h.assertTrue(DoorWildCasting.WINDUP_SECONDS[q] <= DoorWildCasting.WINDUP_SECONDS[q - 1], "Sequence " + q + " winds up no longer than " + (q - 1));
            h.assertTrue(DoorWildCasting.REST_SECONDS[q] <= DoorWildCasting.REST_SECONDS[q - 1], "Sequence " + q + " rests no longer than " + (q - 1));
            h.assertTrue(DoorWildCasting.STRENGTH[q] < 1f, "Wild casts are weaker than R");
        }
        h.assertTrue(DoorWildCasting.WINDUP_SECONDS[9] >= 1, "Even Sequence 9 gives a second of warning");
        List<DoorSeen.Seen> both = List.of(seen("weak", 9), seen("strong", 0));
        RandomSource random = RandomSource.create(42);
        int weak = 0, strong = 0;
        for (int i = 0; i < 20000; i++) {
            if (DoorWildCasting.pick(both, random).sequence() == 0) strong++;
            else weak++;
        }
        h.assertTrue(strong > 0, "A Sequence 0 ability does come through sometimes");
        h.assertTrue(weak > strong * 50, "Sequence 9 comes far more often than Sequence 0: " + weak + " to " + strong);
        h.assertTrue(DoorWildCasting.pick(List.of(), random) == null, "Nothing seen, nothing picked");
        h.assertTrue(DoorWildCasting.sequence(seen("odd", 14)) == 9 && DoorWildCasting.sequence(seen("odd", -3)) == 0, "Odd Sequences are clamped");
        h.succeed();
    }

    /** A weak one: picked, warned for a second, then cast weaker, aimed, with the bearer's facing put back. */
    static void tellThenCast(GameTestHelper h) {
        List<Shot> shots = new ArrayList<>();
        ServerPlayer p = player(h, List.of(seen("spark", 9)), shots);
        CompoundTag state = new CompoundTag();
        long now = h.getLevel().getGameTime();
        state.putLong(DoorWildCasting.NEXT, now);
        h.assertFalse(DoorWildCasting.tick(p, state, 1f, now), "Nothing goes off on the pick itself");
        CompoundTag pending = state.getCompoundOrEmpty(DoorWildCasting.PENDING);
        h.assertFalse(pending.isEmpty(), "The Door starts to open");
        h.assertTrue(pending.getLongOr("at", 0L) == now + 20L, "A Sequence 9 power warns for one second");
        h.assertTrue(DoorWildCasting.tell(p) != null, "The wind-up is drawn");
        h.assertTrue(shots.isEmpty(), "No cast during the warning");
        String aim = pending.getStringOr("aim", "");

        h.assertTrue(DoorWildCasting.tick(p, state, 1f, now + 20), "It goes off when the warning ends");
        h.assertTrue(shots.size() == 1, "Exactly one cast");
        Shot shot = shots.get(0);
        h.assertTrue(shot.seen().abilityId().equals("spark"), "The picked power went off");
        h.assertTrue(shot.strength() > 0f && shot.strength() <= DoorWildCasting.STRENGTH[9] + 1e-4f, "Weaker than from R: " + shot.strength());
        if (aim.equals(DoorWildCasting.Aim.SELF.name())) h.assertTrue(shot.pitch() == 90f, "Turned at the bearer's own feet");
        h.assertTrue(Math.abs(p.getYRot() - 37f) < 1e-3 && Math.abs(p.getXRot() + 12f) < 1e-3, "The bearer's facing is put back");
        h.assertTrue(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty() && DoorWildCasting.tell(p) == null, "The wind-up is over");
        h.assertTrue(state.getLongOr(DoorWildCasting.NEXT, 0L) >= now + 20 + DoorWildCasting.GAP_MIN * 20L, "Then the Door rests");
        h.assertTrue(DoorWildCasting.guarded(p, h.getLevel().getGameTime()), "The safety window is open after a wild cast");

        // From the inventory (strength .5) it is weaker still and rarer.
        state.putLong(DoorWildCasting.NEXT, now + 40);
        DoorWildCasting.tick(p, state, .5f, now + 40);
        DoorWildCasting.tick(p, state, .5f, now + 60);
        h.assertTrue(shots.size() == 2 && shots.get(1).strength() <= DoorWildCasting.STRENGTH[9] * .5f + 1e-4f, "Half as strong from the inventory");
        h.assertTrue(state.getLongOr(DoorWildCasting.NEXT, 0L) >= now + 60 + DoorWildCasting.GAP_MIN * 2 * 20L, "And twice as rare");
        h.succeed();
    }

    /** A Sequence 0: eight seconds of warning, a long rest, then a lock that keeps it from coming back soon. */
    static void strongIsSlowAndLocked(GameTestHelper h) {
        List<Shot> shots = new ArrayList<>();
        List<DoorSeen.Seen> seen = new ArrayList<>(List.of(seen("end_of_all", 0)));
        ServerPlayer p = player(h, seen, shots);
        CompoundTag state = new CompoundTag();
        long now = h.getLevel().getGameTime();
        state.putLong(DoorWildCasting.NEXT, now);
        DoorWildCasting.tick(p, state, 1f, now);
        long at = state.getCompoundOrEmpty(DoorWildCasting.PENDING).getLongOr("at", 0L);
        h.assertTrue(at == now + DoorWildCasting.WINDUP_SECONDS[0] * 20L, "A Sequence 0 power warns for " + DoorWildCasting.WINDUP_SECONDS[0] + " s");
        for (long t = now + 20; t < at; t += 20) DoorWildCasting.tick(p, state, 1f, t);
        h.assertTrue(shots.isEmpty(), "Nothing before the warning ends");
        h.assertTrue(DoorWildCasting.tick(p, state, 1f, at), "Then it goes off");
        h.assertTrue(shots.get(0).strength() <= DoorWildCasting.STRENGTH[0] + 1e-4f, "At an angel's reduced strength");
        h.assertTrue(state.getLongOr(DoorWildCasting.NEXT, 0L) >= at + (DoorWildCasting.GAP_MIN + DoorWildCasting.REST_SECONDS[0]) * 20L,
                "A long rest after a Sequence 0");

        // The lock: when the rest is over early, a Sequence 0 still may not come through again for a while.
        state.putLong(DoorWildCasting.NEXT, at + 40);
        DoorWildCasting.tick(p, state, 1f, at + 40);
        h.assertTrue(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty(), "No second Sequence 0 inside the lock");
        seen.add(seen("small_thing", 9));
        for (int i = 0; i < 30; i++) {
            CompoundTag copy = state.copy();
            copy.remove(DoorWildCasting.PENDING);
            copy.putLong(DoorWildCasting.NEXT, at + 100);
            DoorWildCasting.tick(p, copy, 1f, at + 100);
            h.assertTrue(copy.getCompoundOrEmpty(DoorWildCasting.PENDING).getIntOr("sequence", -1) == 9, "Inside the lock only the weak one can come");
        }
        long after = at + DoorWildCasting.ANGEL_LOCK * 20L;
        List<DoorSeen.Seen> open = DoorWildCasting.allowed(state, seen, after);
        h.assertTrue(open.size() == 2, "Once the lock is over the strong one can come again");
        h.succeed();
    }

    /** Never in the spirit world: no pick, and a wind-up holds until two seconds after they step out. */
    static void neverHidden(GameTestHelper h) {
        List<Shot> shots = new ArrayList<>();
        ServerPlayer p = player(h, List.of(seen("spark", 9)), shots);
        boolean[] inside = {true};
        DoorWildCasting.hidden = e -> e == p && inside[0];
        CompoundTag state = new CompoundTag();
        long now = h.getLevel().getGameTime();
        state.putLong(DoorWildCasting.NEXT, now);
        DoorWildCasting.tick(p, state, 1f, now);
        h.assertTrue(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty(), "Nothing is picked in the spirit world");

        inside[0] = false;
        DoorWildCasting.tick(p, state, 1f, now + 40);
        h.assertFalse(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty(), "Out of it, the Door starts to open");
        inside[0] = true;
        for (long t = now + 60; t <= now + 200; t += 20) DoorWildCasting.tick(p, state, 1f, t);
        h.assertTrue(shots.isEmpty(), "A wind-up holds while they walk the spirit world");
        inside[0] = false;
        DoorWildCasting.tick(p, state, 1f, now + 220);
        h.assertTrue(shots.isEmpty(), "Not the moment they step out");
        DoorWildCasting.tick(p, state, 1f, now + 220 + DoorWildCasting.HOLD * 20L);
        h.assertTrue(shots.size() == 1, "It comes through after they had time to see it");
        h.succeed();
    }

    /** Exempt bearers (creative here) get nothing, and a wind-up already running is dropped. */
    static void exempt(GameTestHelper h) {
        List<Shot> shots = new ArrayList<>();
        ServerPlayer p = player(h, List.of(seen("spark", 9)), shots);
        CompoundTag state = new CompoundTag();
        long now = h.getLevel().getGameTime();
        state.putLong(DoorWildCasting.NEXT, now);
        DoorWildCasting.tick(p, state, 1f, now);
        h.assertFalse(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty(), "Survival: the Door starts to open");
        p.setGameMode(GameType.CREATIVE);
        DoorWildCasting.tick(p, state, 1f, now + 20);
        h.assertTrue(shots.isEmpty(), "Exempt: nothing goes off");
        h.assertTrue(state.getCompoundOrEmpty(DoorWildCasting.PENDING).isEmpty() && DoorWildCasting.tell(p) == null, "Exempt: the wind-up is dropped");
        h.succeed();
    }

    /** In the safety window their own blows and blows with no attacker leave a heart, and the void gives them back. */
    static void neverKills(GameTestHelper h) {
        ServerPlayer p = player(h, List.of(), new ArrayList<>());
        Vec3 start = p.position();
        DoorWildCasting.openGuard(p);
        p.setHealth(3f);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().fellOutOfWorld(), 50f);
        h.assertTrue(p.isAlive() && p.getHealth() >= 1.9f, "The void (no attacker) leaves them a heart: " + p.getHealth());
        p.setPos(start.x, h.getLevel().getMinY() - 8, start.z);
        DoorWildCasting.guard(p, h.getLevel().getGameTime());
        h.assertTrue(p.position().distanceTo(start) < .5, "Dropped below the world, they are pulled back: " + p.position());
        h.succeed();
    }
}

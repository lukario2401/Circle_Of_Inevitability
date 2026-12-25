package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for what stays round a bearer of The Fate Spindle (part 9: SpindleAround behind SpindleLadies, SpindleRiver, SpindleEdictWords and
 * SpindleBladeLook): each call changes what it should and nothing else, what ends is gone, nothing survives death or clear(), and both packets come
 * out of a buffer as they went in. How it looks is tested without the game (tools/tests/FateSpindleLadiesTest). Run with
 * -PonlyTests=fate_spindle_*; each has a test_instance JSON named after it.
 */
public final class FateSpindleAroundGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_around_women", () -> FateSpindleAroundGameTests::women);
        FUNCTIONS.register("fate_spindle_around_river", () -> FateSpindleAroundGameTests::river);
        FUNCTIONS.register("fate_spindle_around_laws", () -> FateSpindleAroundGameTests::laws);
        FUNCTIONS.register("fate_spindle_around_blade", () -> FateSpindleAroundGameTests::blade);
        FUNCTIONS.register("fate_spindle_around_ends", () -> FateSpindleAroundGameTests::ends);
        FUNCTIONS.register("fate_spindle_around_unseen", () -> FateSpindleAroundGameTests::unseen);
        FUNCTIONS.register("fate_spindle_around_packets", () -> FateSpindleAroundGameTests::packets);
    }

    private FateSpindleAroundGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String name) {
        ServerPlayer p = TestKit.player(h, name);
        h.addCleanup(ok -> SpindleAround.clear(p));
        return p;
    }

    private static void women(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-women");
        h.assertTrue(SpindleAround.of(p) == null, "Nobody stands behind someone who opened no eye");
        SpindleLadies.works(p, 0, 1, 9);
        SpindleLadies.roundTurns(p, 2);
        h.assertTrue(SpindleAround.of(p) == null, "Work alone calls nobody");
        SpindleLadies.stand(p);
        h.assertTrue(SpindleAround.of(p).stands() && SpindleAround.of(p).lead() == -1, "They stand, and nobody leads yet");
        SpindleLadies.leads(p, 1, 2);
        SpindleLadies.works(p, 1, 3, 5);
        SpindleAroundPacket now = SpindleAround.of(p);
        h.assertTrue(now.lead() == 1 && now.round() == 2 && now.done() == 3 && now.of() == 5, "The weaver leads and has done three of five");
        SpindleLadies.leads(p, 2, 2);
        h.assertTrue(SpindleAround.of(p).done() == 0, "The next one begins anew");
        SpindleLadies.leads(p, 7, 0);
        h.assertTrue(SpindleAround.of(p).lead() == 2, "There are three of them");
        SpindleLadies.leave(p);
        h.assertTrue(SpindleAround.of(p) == null, "They are gone");
        h.succeed();
    }

    private static void river(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-river");
        Zombie foe = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
        SpindleRiver.flow(p, new Vec3(1, 0, 0));
        SpindleRiver.takes(p, foe);
        h.assertTrue(SpindleAround.of(p) == null, "There is no river yet");
        p.setYRot(0);
        SpindleRiver.begin(p, 24);
        SpindleRiver.flow(p, new Vec3(0, 0, 1));
        h.assertTrue(SpindleAround.of(p).river() && SpindleAround.of(p).radius() == 24 && Float.isNaN(SpindleAround.of(p).flow()), "It runs to where they look, and nobody has to be told where that is");
        SpindleRiver.flow(p, new Vec3(-1, 0, 0));
        h.assertTrue(Math.abs(SpindleAround.of(p).flow() - 90) < .01f, "A flow of its own is told");
        SpindleRiver.flow(p, new Vec3(-1, 0, .05));
        h.assertTrue(Math.abs(SpindleAround.of(p).flow() - 90) < .01f, "A small turn of it is not");
        SpindleRiver.flow(p, null);
        h.assertTrue(Float.isNaN(SpindleAround.of(p).flow()), "No flow: where they look");
        SpindleRiver.takes(p, foe);
        SpindleRiver.heals(p, p);
        SpindleRiver.takes(p, null);
        SpindleRiver.end(p);
        h.assertTrue(SpindleAround.of(p) == null, "It runs dry");
        h.succeed();
    }

    private static void laws(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-laws");
        SpindleEdictWords.speak(p, 3, "There is no fourth.", 48, 100, false);
        SpindleEdictWords.speak(p, 0, "  ", 48, 100, false);
        SpindleEdictWords.speak(p, 0, null, 48, 100, false);
        SpindleEdictWords.speak(p, 0, "Over before it began.", 48, 0, false);
        h.assertTrue(SpindleAround.of(p) == null, "None of these is a law");
        SpindleEdictWords.speak(p, 0, "No enemy who strikes shall go unpunished.", 48, 1200, false);
        SpindleEdictWords.speak(p, 2, "x".repeat(400), 48, 1200, true);
        List<SpindleAroundPacket.Law> laws = SpindleAround.of(p).laws();
        h.assertTrue(laws.size() == 2 && laws.get(0).slot() == 0 && laws.get(1).slot() == 2 && laws.get(1).everyone(), "Two laws, each in its slot");
        h.assertTrue(laws.get(1).words().length() <= SpindleAroundPacket.LONGEST, "No law without end");
        int before = laws.get(0).number();
        SpindleEdictWords.speak(p, 0, "No enemy who strikes shall go unpunished.", 48, 1200, false);
        h.assertTrue(SpindleAround.of(p).laws().get(0).number() != before, "Spoken again it is a new law");
        SpindleEdictWords.struck(p, p);
        SpindleEdictWords.struck(p, 2, p);
        SpindleEdictWords.binds(p);
        SpindleEdictWords.struck(p, null);
        SpindleEdictWords.ends(p, 0);
        SpindleEdictWords.ends(p, 1);
        SpindleEdictWords.ends(p, -1);
        h.assertTrue(SpindleAround.of(p).laws().size() == 1, "One is over");
        SpindleEdictWords.speak(p, 2, "Short.", 48, 3, false);
        h.runAfterDelay(6, () -> {
            h.assertTrue(SpindleAround.of(p) == null || SpindleAround.of(p).laws().isEmpty(), "A law whose time is over is not told to anyone who comes later");
            h.succeed();
        });
    }

    private static void blade(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-blade-look");
        SpindleBladeLook.swings(p, p);
        SpindleBladeLook.away(p);
        h.assertTrue(SpindleAround.of(p) == null, "No blade, nothing to see");
        SpindleBladeLook.inHand(p);
        SpindleBladeLook.inHand(p);
        SpindleBladeLook.swings(p, null);
        h.assertTrue(SpindleAround.of(p).blade(), "It is in their hand");
        SpindleBladeLook.away(p);
        h.assertTrue(SpindleAround.of(p) == null, "It is gone");
        h.succeed();
    }

    /** Every call takes null; death takes everything, and so does clear. */
    private static void ends(GameTestHelper h) {
        for (ServerPlayer nobody : new ServerPlayer[]{null}) {
            SpindleLadies.stand(nobody);
            SpindleLadies.leads(nobody, 0, 0);
            SpindleLadies.works(nobody, 0, 1, 1);
            SpindleLadies.roundTurns(nobody, 1);
            SpindleLadies.leave(nobody);
            SpindleLadies.clear(nobody);
            SpindleRiver.begin(nobody, 24);
            SpindleRiver.flow(nobody, null);
            SpindleRiver.heals(nobody, null);
            SpindleRiver.takes(nobody, null);
            SpindleRiver.end(nobody);
            SpindleEdictWords.speak(nobody, 0, "x", 1, 1, true);
            SpindleEdictWords.struck(nobody, null);
            SpindleEdictWords.binds(nobody);
            SpindleEdictWords.ends(nobody, 0);
            SpindleBladeLook.inHand(nobody);
            SpindleBladeLook.swings(nobody, null);
            SpindleBladeLook.away(nobody);
        }
        ServerPlayer p = player(h, "spindle-ends");
        everything(p);
        h.assertTrue(SpindleAround.of(p) != null, "All of it stands");
        SpindleLadies.clear(p);
        h.assertTrue(SpindleAround.of(p) == null, "All of it is gone");
        everything(p);
        p.kill(h.getLevel());
        h.assertTrue(p.isAlive() || SpindleAround.of(p) == null, "Nothing of it outlives them");
        h.succeed();
    }

    /** Unseen after a false death they show none of it; a form that only hides the body shows it all. */
    private static void unseen(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-unseen");
        h.addCleanup(ok -> {
            HiddenBody.show(p);
            Unnoticed.end(p);
        });
        everything(p);
        h.assertTrue(!SpindleAround.of(p).unseen(), "Everybody sees them");
        SpindleLadies.clear(p);
        HiddenBody.hide(p, 100);
        everything(p);
        h.assertTrue(!SpindleAround.of(p).unseen(), "In a form they stand with them");
        SpindleLadies.clear(p);
        Unnoticed.hide(p, 100);
        everything(p);
        h.assertTrue(SpindleAround.of(p).unseen() && SpindleAround.of(p).stands(), "Unseen: still there, and not shown");
        h.succeed();
    }

    private static void everything(ServerPlayer p) {
        SpindleLadies.stand(p);
        SpindleLadies.leads(p, 0, 0);
        SpindleRiver.begin(p, 24);
        SpindleEdictWords.speak(p, 1, "Everyone who drinks is struck by lightning.", 48, 1200, true);
        SpindleBladeLook.inHand(p);
    }

    private static void packets(GameTestHelper h) {
        ServerPlayer p = player(h, "spindle-packets");
        everything(p);
        SpindleRiver.flow(p, new Vec3(Math.sin(Math.toRadians(p.getYRot())), 0, -Math.cos(Math.toRadians(p.getYRot()))));        // against where they look
        for (SpindleAroundPacket sent : new SpindleAroundPacket[]{SpindleAround.of(p), SpindleAroundPacket.nothing(p.getId())}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            sent.encode(buffer);
            SpindleAroundPacket came = SpindleAroundPacket.read(buffer);
            h.assertTrue(came.equals(sent), "It arrives as it was sent: " + sent + ", " + came);
            h.assertTrue(buffer.readableBytes() == 0, "Nothing is left over");
        }
        for (SpindleMomentPacket.Kind kind : SpindleMomentPacket.Kind.values()) {
            SpindleMomentPacket sent = new SpindleMomentPacket(p.getId(), kind, -1, -1);
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            sent.encode(buffer);
            h.assertTrue(new SpindleMomentPacket(buffer).equals(sent) && buffer.readableBytes() == 0, "The moment " + kind + " arrives as it was sent");
        }
        h.succeed();
    }
}

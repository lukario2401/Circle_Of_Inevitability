package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ScalesTipBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DueProcessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NothingHiddenDrawback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Real-server checks for the Justiciar uniqueness. Run with -PjusticiarTests. */
public final class JusticiarGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("justiciar_law", () -> JusticiarGameTests::law);
        FUNCTIONS.register("justiciar_gates", () -> JusticiarGameTests::gates);
        FUNCTIONS.register("justiciar_charged", () -> JusticiarGameTests::charged);
        FUNCTIONS.register("justiciar_due_process", () -> JusticiarGameTests::dueProcess);
        FUNCTIONS.register("justiciar_sentence", () -> JusticiarGameTests::sentence);
        FUNCTIONS.register("justiciar_scales_tip", () -> JusticiarGameTests::scalesTip);
        FUNCTIONS.register("justiciar_unshadowed", () -> JusticiarGameTests::unshadowed);
    }
    private JusticiarGameTests() {}

    private static final Uniqueness U = Justiciar.UNIQUENESS;

    /** A test player, holding the sword when 'holding'. */
    private static ServerPlayer player(GameTestHelper h, boolean holding) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "justiciar-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, .5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        if (holding) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(U.item()));
        h.addCleanup(ok -> p.discard());
        return p;
    }

    private static void tick(ServerPlayer p) {
        SealedArtifacts.tickCarried(p.level(), p);
    }

    private static Wielder wielder(ServerPlayer p) {
        return U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id()));
    }

    private static <T> T drawback(Class<T> type) {
        return U.drawbacks().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static <T> T boon(Class<T> type) {
        return U.boons().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static void law(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        tick(p);
        h.assertTrue(Math.abs(U.corruption(p) - U.gainPerSecond()) < 1e-6, "Held, it counts as carried");
        h.assertTrue(U.meter().equals("Law") && !U.isWorn(), "A held sword with a Law meter");
        h.assertTrue(U.level(0).name().equals("Statute") && U.levelAt(30) == Justiciar.VERDICT
                && U.levelAt(60) == Justiciar.SENTENCE && U.levelAt(80) == Justiciar.ABSOLUTE, "Statute, Verdict, Sentence, Absolute");
        U.setCorruption(p, 30);
        ItemStack sword = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        tick(p);
        h.assertTrue(U.corruption(p) < 30, "Put away before Absolute, the law fades");
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        U.setCorruption(p, 75 - U.gainPerSecond() / 2);
        tick(p);
        h.assertTrue(U.bound(p), "At Absolute it binds itself to you");
        U.reset(p);
        h.succeed();
    }

    private static void gates(GameTestHelper h) {
        h.assertTrue(U.requiredLevel(9) == Justiciar.STATUTE && U.requiredLevel(3) == Justiciar.STATUTE, "Sequence 3-9 from the start");
        h.assertTrue(U.requiredLevel(2) == Justiciar.SENTENCE && U.requiredLevel(0) == Justiciar.ABSOLUTE, "1-2 need Sentence, 0 Absolute");
        h.assertTrue(U.powers().contains(JusticiarPowers.SUMMONS) && U.powers().contains(JusticiarPowers.BALANCE)
                && U.powers().contains(JusticiarPowers.FINAL_JUDGMENT), "Its own three powers are on the list");
        h.assertTrue(U.powers().size() > 3, "...beside the Hand Of Order abilities it lends");
        h.succeed();
    }

    /** Whoever hurts the wielder stands Charged: it glows and the wielder hits it x1.5. */
    private static void charged(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob pig = h.spawn(EntityTypes.PIG, new BlockPos(1, 1, 3));
        pig.setNoAi(true);
        h.assertTrue(JusticiarCourt.innocent(p, pig), "A pig that did nothing is innocent");
        Justiciar.CHARGED.taken(wielder(p), h.getLevel().damageSources().mobAttack(pig), 2f);
        h.assertTrue(JusticiarCourt.charged(p, pig), "It hurt the wielder: Charged");
        h.assertTrue(pig.hasEffect(MobEffects.GLOWING), "...and it glows");
        h.assertTrue(!JusticiarCourt.innocent(p, pig), "...and is no longer innocent");
        float dealt = Justiciar.CHARGED.dealt(wielder(p), pig, h.getLevel().damageSources().playerAttack(p), 4f);
        h.assertTrue(Math.abs(dealt - 6f) < 1e-3, "Charged ones take x1.5 (" + dealt + ")");
        U.reset(p);
        h.succeed();
    }

    /** Due Process: the hand will not strike an innocent, until it is Charged. Monsters are fair game. */
    private static void dueProcess(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob cow = h.spawn(EntityTypes.COW, new BlockPos(1, 1, 3));
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 3));
        cow.setNoAi(true);
        zombie.setNoAi(true);
        DueProcessDrawback due = drawback(DueProcessDrawback.class);
        Wielder w = wielder(p);
        h.assertTrue(UniquenessItem.bites(due, w), "Due Process acts from Statute");
        h.assertTrue(due.swallows(w, cow), "The cow is innocent: the blow is swallowed");
        h.assertTrue(!due.swallows(w, zombie), "A monster is not");
        h.assertTrue(!due.swallows(w, null), "Using an item is never swallowed");
        JusticiarCourt.charge(h.getLevel(), p, cow, 100);
        h.assertTrue(!due.swallows(w, cow), "Charged, the cow may be struck");
        U.reset(p);
        h.succeed();
    }

    /** Sentence Carried Out: a Charged foe left under 20% is executed outright. */
    private static void sentence(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
        zombie.setNoAi(true);
        zombie.setHealth(6);
        Wielder w = wielder(p);
        var source = h.getLevel().damageSources().playerAttack(p);
        h.assertTrue(Justiciar.SENTENCE_CARRIED_OUT.dealt(w, zombie, source, 3f) == 3f, "Not Charged: the blow is the blow");
        JusticiarCourt.charge(h.getLevel(), p, zombie, 100);
        float dealt = Justiciar.SENTENCE_CARRIED_OUT.dealt(w, zombie, source, 3f);
        h.assertTrue(dealt > zombie.getHealth() + 100, "Charged and left under 20%: executed (" + dealt + ")");
        U.reset(p);
        h.succeed();
    }

    /** The Scales Tip: the bigger the foe, the harder the blow, up to x2.5. */
    private static void scalesTip(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob golem = h.spawn(EntityTypes.IRON_GOLEM, new BlockPos(1, 1, 3));
        Mob chicken = h.spawn(EntityTypes.CHICKEN, new BlockPos(2, 1, 3));
        golem.setNoAi(true);
        chicken.setNoAi(true);
        ScalesTipBoon tip = boon(ScalesTipBoon.class);
        var source = h.getLevel().damageSources().playerAttack(p);
        float onGolem = tip.dealt(wielder(p), golem, source, 10f);
        h.assertTrue(Math.abs(onGolem - 20f) < 1e-3, "An iron golem (100 health against 20) takes x2 (" + onGolem + ")");
        h.assertTrue(tip.dealt(wielder(p), chicken, source, 10f) == 10f, "A chicken takes the blow as it is");
        U.reset(p);
        h.succeed();
    }

    /** The Unshadowed helmet spares the wielder every Justiciar downside; the powers stay. */
    private static void unshadowed(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        U.setCorruption(p, 30);                                       // Verdict: Nothing Hidden acts
        Mob cow = h.spawn(EntityTypes.COW, new BlockPos(1, 1, 3));
        cow.setNoAi(true);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.UNSHADOWED_HELMET.get()));
        Wielder w = wielder(p);
        h.assertTrue(w.exempt() && !w.suffering() && w.empowered(), "Exempt from the downsides, the powers still work");
        h.assertTrue(!UniquenessItem.bites(drawback(DueProcessDrawback.class), w), "Due Process does not bite");
        NothingHiddenDrawback hidden = drawback(NothingHiddenDrawback.class);
        hidden.second(w);
        h.assertTrue(!p.hasEffect(MobEffects.GLOWING), "Nothing Hidden does not make them glow");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        hidden.second(wielder(p));
        h.assertTrue(p.hasEffect(MobEffects.GLOWING), "Without the helmet, at Verdict, they glow");
        U.reset(p);
        h.succeed();
    }
}

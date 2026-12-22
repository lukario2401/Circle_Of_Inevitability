package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthVortex.Flow;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthVortex.Line;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Shade;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Keys 4 to 6 of the Truth Pathway. Run: ./gradlew runGameTestServer -PtruthTests */
public final class TruthHigherGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("truth_ambition", () -> TruthHigherGameTests::ambition);
        FUNCTIONS.register("truth_table", () -> TruthHigherGameTests::table);
        FUNCTIONS.register("truth_overseer", () -> TruthHigherGameTests::overseer);
        FUNCTIONS.register("truth_vortex", () -> TruthHigherGameTests::vortex);
        FUNCTIONS.register("truth_form", () -> TruthHigherGameTests::form);
    }

    private TruthHigherGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        var board = h.getLevel().getScoreboard();
        var team = board.getPlayerTeam("truth_tests");
        if (team == null) team = board.addPlayerTeam("truth_tests");
        board.addPlayerToTeam(p.getScoreboardName(), team);
        SoulCore.setPathway(p, Truth.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            if (TruthForm.isFog(p)) Form.end(p);
            Truth.clearState(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        return h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return wheel.cast(p, wheel.entry(key), true);
    }

    private static boolean hit(ServerPlayer p, LivingEntity by, float amount) {
        p.invulnerableTime = 0;
        return p.hurtServer((net.minecraft.server.level.ServerLevel) p.level(), p.damageSources().mobAttack(by), amount);
    }

    /** Ambition: a named target makes you faster until it dies, nothing holds you, and holds are short. */
    private static void ambition(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(cast(p, Truth.AMBITION, "name_your_ambition") == AbilityWheel.Result.DONE, "Named");
        h.assertTrue(TruthAmbition.bonus(p) >= 0.1f && p.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "At least 10%, speed too");
        Root.apply(p, 300, RootRestriction.EVERYTHING);
        h.assertTrue(Root.ticksLeft(p, RootRestriction.MOVE) <= 101, "A hold lasts a third as long: " + Root.ticksLeft(p, RootRestriction.MOVE));
        Fear.apply(p, husk, 200);
        float health = husk.getHealth();
        h.assertTrue(cast(p, Truth.AMBITION, "refuse_to_rest") == AbilityWheel.Result.DONE, "Refuse to Rest");
        h.assertTrue(!Root.isRooted(p) && !Fear.isAfraid(p), "Nothing holds it");
        h.assertTrue(husk.getHealth() < health, "What stood close was struck");
        Husk next = husk(h, 1.5, 2.2);
        h.assertTrue(TruthAmbition.strike(p, h.getLevel(), 0) && next.getHealth() < next.getMaxHealth(), "A step of the rush lands");
        if (husk.isAlive()) husk.kill(h.getLevel());
        h.assertTrue(TruthAmbition.bonus(p) == 0, "It is dead: the ambition is over");
        h.succeed();
    }

    /** The fog: half the blows pass, a body of fog is small, and it leaves corruption behind. */
    private static void form(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        h.assertTrue(cast(p, Truth.AMBITION, "mythical_form") == AbilityWheel.Result.DONE && TruthForm.isFog(p) && !TruthForm.isBody(p), "Incomplete");
        int through = 0;
        for (int i = 0; i < 60; i++) {
            p.setHealth(p.getMaxHealth());
            float before = p.getHealth();
            hit(p, husk, 2);
            if (p.getHealth() == before) through++;
        }
        h.assertTrue(through > 12 && through < 48, "About half pass through: " + through + " of 60");
        int corruption = SoulCore.getCorruption(p);
        h.assertTrue(cast(p, Truth.AMBITION, "mythical_form") == AbilityWheel.Result.FREE && !TruthForm.isFog(p), "Ended by hand");
        h.assertTrue(SoulCore.getCorruption(p) > corruption, "It leaves corruption");
        SoulCore.setSequence(p, 3);
        cast(p, Truth.AMBITION, "mythical_form");
        h.assertTrue(TruthForm.isBody(p) && p.getAttributeValue(Attributes.SCALE) < 0.5, "Fog fits through gaps");
        h.succeed();
    }

    /** Offers: the chance follows the price, a paid demand is met, a player is asked, a blow loses the item. Skim takes its share. */
    private static void table(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk husk = husk(h, 1.5, 2.5);
        husk.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Shade.raise(husk, 40);
        face(p, husk);
        h.assertTrue(cast(p, Truth.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.REFUSED, "Nothing to offer");
        ItemStack star = new ItemStack(Items.NETHER_STAR, 4), dirt = new ItemStack(Items.DIRT);
        double rich = TruthTable.chance(p, husk, TruthTable.Demand.PUT_DOWN, star), poor = TruthTable.chance(p, husk, TruthTable.Demand.STAND, dirt);
        h.assertTrue(rich > 0.9 && poor < rich, "Stars " + rich + ", dirt " + poor);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, star);
        h.assertTrue(cast(p, Truth.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.FREE && TruthTable.listens(p, husk), "It listens");
        h.assertTrue(TruthTable.settle(p, husk, husk, TruthTable.Demand.PUT_DOWN, 1, star.copy()), "Settled");
        h.assertTrue(p.getOffhandItem().getCount() == 3 && Disarm.isDisarmed(husk) && husk.getMainHandItem().isEmpty(), "Paid one, and it put the sword down");
        TruthTable.comply(p, h.getLevel(), husk, TruthTable.Demand.LET_GO);
        float health = p.getHealth();
        hit(p, husk, 4);
        h.assertTrue(p.getHealth() == health, "It let go: its blow does nothing");
        cast(p, Truth.UNDER_TABLE, "make_an_offer");
        husk.invulnerableTime = 0;
        husk.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1);
        h.assertTrue(!TruthTable.listens(p, husk) && p.getOffhandItem().getCount() < 3, "Struck during the deal: the item is lost");
        hit(p, husk, 4);
        h.assertTrue(p.getHealth() < health, "And it no longer spares you");

        ServerPlayer other = player(h, 9);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 2));
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 2.5));
        other.setPos(at.x, at.y, at.z);
        Vec3 aside = h.absoluteVec(new Vec3(2.8, 1, 0.8));
        husk.setPos(aside.x, aside.y, aside.z);
        face(p, other);
        cast(p, Truth.UNDER_TABLE, "make_an_offer");
        TruthTable.offer(p, other, other, TruthTable.Demand.LET_GO);
        h.assertTrue(SidePrompt.isAsked(other), "A player is asked");
        SidePrompt.answer(other, false);
        h.assertTrue(p.getOffhandItem().getCount() == 2, "A no costs no item");
        h.assertTrue(cast(p, Truth.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.REFUSED, "Not again for 30 seconds");

        p.setHealth(4);
        cast(p, Truth.UNDER_TABLE, "skim");
        husk.setHealth(5);
        Healing.apply(husk, 8);
        h.assertTrue(husk.getHealth() < 12 && p.getHealth() > 4, "A quarter of the healing is skimmed");

        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(2, 3, 2)))
            if (pos.getX() != 1 || pos.getZ() != 1 || pos.getY() == 0 || pos.getY() == 3) h.setBlock(pos, Blocks.STONE);
        h.assertTrue(TruthSealedTable.isClosedRoom(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1))), "A closed room");
        h.setBlock(new BlockPos(1, 2, 0), Blocks.AIR);
        h.assertTrue(!TruthSealedTable.isClosedRoom(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)), 2), "An open one");
        ItemStack answer = TruthSealedTable.somethingWorth(TruthSealedTable.KINDS.get("Gems"), 60);
        h.assertTrue(!answer.isEmpty() && answer.getItem() != Items.LAPIS_LAZULI, "Something of its worth: " + answer);
        h.succeed();
    }

    /** The duty: nothing small can hurt the overseer, three barriers stop the great, an innocent's blood ends it. */
    private static void overseer(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, Truth.OVERSIGHT, "all_secrets") == AbilityWheel.Result.REFUSED, "No area yet");
        h.assertTrue(cast(p, Truth.OVERSIGHT, "oversee") == AbilityWheel.Result.DONE && TruthOverseer.covers(p, husk), "Overseen");
        float mine = p.getHealth(), its = husk.getHealth();
        hit(p, husk, 5);
        h.assertTrue(p.getHealth() == mine && husk.getHealth() < its, "The blow goes back");
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), p.damageSources().explosion(null, null), 10);
        h.assertTrue(p.getHealth() == mine, "Explosions do nothing");
        var warden = h.spawnWithNoFreeWill(EntityTypes.WARDEN, new Vec3(0.5, 1, 2.5));
        for (int i = 0; i < 3; i++) hit(p, warden, 5);
        h.assertTrue(p.getHealth() == mine && TruthOverseer.barriers(p) == 0, "Three barriers, three strikes");
        hit(p, warden, 3);
        h.assertTrue(p.getHealth() < mine, "The fourth lands");
        warden.discard();

        Concealment.hide(husk, 200);
        cast(p, Truth.OVERSIGHT, "all_secrets");
        h.assertTrue(!Concealment.isHidden(husk), "Nothing stays hidden");
        boolean halted = false;
        for (int i = 0; i < 40 && !halted; i++) halted = TruthOverseer.speak(p, h.getLevel(), husk, TruthOverseer.Word.HALT);
        h.assertTrue(halted && Root.has(husk, RootRestriction.MOVE), "Halt");
        TruthOverseer.speak(p, h.getLevel(), husk, TruthOverseer.Word.RELEASE);
        h.assertTrue(!Root.has(husk, RootRestriction.MOVE), "Release");

        Cow cow = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 1.5));
        h.assertTrue(TruthOverseer.isProtected(p), "Still protected");
        cow.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1);
        h.assertTrue(!TruthOverseer.isProtected(p), "An innocent was struck first");
        h.succeed();
    }

    /** The web: wounds, health, speed, strength and afflictions move, and five parties keep the weaver alive once. */
    private static void vortex(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Husk a = husk(h, 0.5, 2.5), b = husk(h, 1.5, 2.5), c = husk(h, 2.5, 2.5), d = husk(h, 2.5, 1.5);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        a.setHealth(20);
        b.setHealth(10);
        double speed = c.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(TruthVortex.weave(p, List.of(new Line(p.getUUID(), a.getUUID(), Flow.WOUNDS), new Line(a.getUUID(), b.getUUID(), Flow.HEALTH),
                new Line(c.getUUID(), d.getUUID(), Flow.SPEED), new Line(d.getUUID(), c.getUUID(), Flow.STRENGTH), new Line(p.getUUID(), d.getUUID(), Flow.AFFLICTIONS))), "Woven");
        h.assertTrue(c.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "Speed left it");
        float mine = p.getHealth(), its = a.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 4);
        h.assertTrue(p.getHealth() == mine && a.getHealth() < its, "The wound is the goat's: " + p.getHealth() + "/" + mine + ", " + a.getHealth());
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        p.tickCount = 20;
        float before = b.getHealth();
        TruthVortex.tick(p, h.getLevel());
        h.assertTrue(b.getHealth() > before, "Health flows");
        h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS) && d.hasEffect(MobEffects.WEAKNESS), "So does weakness");
        cast(p, Truth.OVERSIGHT, "close_the_vortex");
        h.assertTrue(!TruthVortex.isOpen(p) && Math.abs(c.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "Closed: the speed is back");

        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        TruthVortex.weave(p, List.of(new Line(a.getUUID(), p.getUUID(), Flow.SPEED), new Line(b.getUUID(), p.getUUID(), Flow.SPEED),
                new Line(c.getUUID(), p.getUUID(), Flow.SPEED), new Line(d.getUUID(), p.getUUID(), Flow.SPEED)));
        p.invulnerableTime = 0;
        h.assertTrue(TruthVortex.isOpen(p) && List.of(a, b, c, d).stream().allMatch(LivingEntity::isAlive), "Five parties: " + List.of(a, b, c, d).stream().map(LivingEntity::getHealth).toList());
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 100000);
        h.assertTrue(p.isAlive() && p.getHealth() <= 2.01f, "Mist does not die: " + p.getHealth());
        h.assertTrue(cast(p, Truth.OVERSIGHT, "weave_the_vortex") == AbilityWheel.Result.FREE, "The screen opens");
        h.succeed();
    }
}

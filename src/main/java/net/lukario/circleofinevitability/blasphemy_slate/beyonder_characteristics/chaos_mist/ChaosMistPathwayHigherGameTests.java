package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayVortex.Flow;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayVortex.Line;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexActionPacket;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Shade;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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

/** Keys 4 to 6 of the Chaos Mist Pathway. Run: ./gradlew runGameTestServer -PchaosMistPathwayTests */
public final class ChaosMistPathwayHigherGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("truth_ambition", () -> ChaosMistPathwayHigherGameTests::ambition);
        FUNCTIONS.register("truth_table", () -> ChaosMistPathwayHigherGameTests::table);
        FUNCTIONS.register("truth_deals_off", () -> ChaosMistPathwayHigherGameTests::dealsOff);
        FUNCTIONS.register("truth_sealed_table", () -> ChaosMistPathwayHigherGameTests::sealedTable);
        FUNCTIONS.register("truth_overseer", () -> ChaosMistPathwayHigherGameTests::overseer);
        FUNCTIONS.register("truth_vortex", () -> ChaosMistPathwayHigherGameTests::vortex);
        FUNCTIONS.register("truth_prayer", () -> ChaosMistPathwayHigherGameTests::prayer);
        FUNCTIONS.register("truth_form", () -> ChaosMistPathwayHigherGameTests::form);
    }

    private ChaosMistPathwayHigherGameTests() {}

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
        SoulCore.setPathway(p, ChaosMistPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            if (ChaosMistPathwayForm.isFog(p)) Form.end(p);
            ChaosMistPathway.clearState(p);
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
        h.assertTrue(cast(p, ChaosMistPathway.AMBITION, "name_your_ambition") == AbilityWheel.Result.DONE, "Named");
        h.assertTrue(ChaosMistPathwayAmbition.bonus(p) >= 0.1f && p.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "At least 10%, speed too");
        Root.apply(p, 300, RootRestriction.EVERYTHING);
        h.assertTrue(Root.ticksLeft(p, RootRestriction.MOVE) <= 101, "A hold lasts a third as long: " + Root.ticksLeft(p, RootRestriction.MOVE));
        Fear.apply(p, husk, 200);
        float health = husk.getHealth();
        h.assertTrue(cast(p, ChaosMistPathway.AMBITION, "refuse_to_rest") == AbilityWheel.Result.DONE, "Refuse to Rest");
        h.assertTrue(!Root.isRooted(p) && !Fear.isAfraid(p), "Nothing holds it");
        h.assertTrue(husk.getHealth() < health, "What stood close was struck");
        Husk next = husk(h, 1.5, 2.2);
        h.assertTrue(ChaosMistPathwayAmbition.strike(p, h.getLevel(), 0) && next.getHealth() < next.getMaxHealth(), "A step of the rush lands");
        if (husk.isAlive()) husk.kill(h.getLevel());
        h.assertTrue(ChaosMistPathwayAmbition.bonus(p) == 0, "It is dead: the ambition is over");
        h.succeed();
    }

    /** The fog: half the blows pass, a body of fog is small, and it leaves corruption behind. */
    private static void form(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        h.assertTrue(cast(p, ChaosMistPathway.AMBITION, "mythical_form") == AbilityWheel.Result.DONE && ChaosMistPathwayForm.isFog(p) && !ChaosMistPathwayForm.isBody(p), "Incomplete");
        int through = 0;
        for (int i = 0; i < 60; i++) {
            p.setHealth(p.getMaxHealth());
            float before = p.getHealth();
            hit(p, husk, 2);
            if (p.getHealth() == before) through++;
        }
        h.assertTrue(through > 12 && through < 48, "About half pass through: " + through + " of 60");
        int corruption = SoulCore.getCorruption(p);
        h.assertTrue(cast(p, ChaosMistPathway.AMBITION, "mythical_form") == AbilityWheel.Result.FREE && !ChaosMistPathwayForm.isFog(p), "Ended by hand");
        h.assertTrue(SoulCore.getCorruption(p) > corruption, "It leaves corruption");
        SoulCore.setSequence(p, 3);
        cast(p, ChaosMistPathway.AMBITION, "mythical_form");
        h.assertTrue(ChaosMistPathwayForm.isBody(p) && p.getAttributeValue(Attributes.SCALE) < 0.5, "Fog fits through gaps");
        h.succeed();
    }

    /** Offers: the chance follows the price, a paid demand is met, a player is asked, a blow loses the item. Skim takes its share. */
    private static void table(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk husk = husk(h, 1.5, 2.5);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Shade.raise(husk, 40);
        face(p, husk);
        h.assertTrue(cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.REFUSED, "Nothing to offer");
        ItemStack star = new ItemStack(Items.NETHER_STAR, 4), dirt = new ItemStack(Items.DIRT);
        double rich = ChaosMistPathwayTable.chance(p, husk, ChaosMistPathwayTable.Demand.PUT_DOWN, star), poor = ChaosMistPathwayTable.chance(p, husk, ChaosMistPathwayTable.Demand.STAND, dirt);
        h.assertTrue(rich > 0.9 && poor < rich, "Stars " + rich + ", dirt " + poor);
        p.setItemInHand(InteractionHand.OFF_HAND, star);
        h.assertTrue(cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.FREE && ChaosMistPathwayTable.listens(p, husk), "It listens");
        h.assertTrue(ChaosMistPathwayTable.settle(p, husk, husk, ChaosMistPathwayTable.Demand.PUT_DOWN, 1, star.copy()), "Settled");
        h.assertTrue(p.getOffhandItem().getCount() == 3 && Disarm.isDisarmed(husk) && husk.getMainHandItem().isEmpty(), "Paid one, and it put the sword down");
        ChaosMistPathwayTable.comply(p, h.getLevel(), husk, ChaosMistPathwayTable.Demand.LET_GO);
        float health = p.getHealth();
        hit(p, husk, 4);
        h.assertTrue(p.getHealth() == health, "It let go: its blow does nothing");
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        husk.invulnerableTime = 0;
        husk.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1);
        h.assertTrue(!ChaosMistPathwayTable.listens(p, husk) && p.getOffhandItem().getCount() < 3, "Struck during the deal: the item is lost");
        hit(p, husk, 4);
        h.assertTrue(p.getHealth() < health, "And it no longer spares you");

        ServerPlayer other = player(h, 9);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 2));
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 2.5));
        other.setPos(at.x, at.y, at.z);
        Vec3 aside = h.absoluteVec(new Vec3(2.8, 1, 0.8));
        husk.setPos(aside.x, aside.y, aside.z);
        face(p, other);
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        ChaosMistPathwayTable.offer(p, other, other, ChaosMistPathwayTable.Demand.LET_GO);
        h.assertTrue(SidePrompt.isAsked(other), "A player is asked");
        SidePrompt.answer(other, false);
        h.assertTrue(p.getOffhandItem().getCount() == 2, "A no costs no item");
        h.assertTrue(cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer") == AbilityWheel.Result.REFUSED, "Not again for 30 seconds");

        p.setHealth(4);
        cast(p, ChaosMistPathway.UNDER_TABLE, "skim");
        husk.setHealth(5);
        Healing.apply(husk, 8);
        h.assertTrue(husk.getHealth() < 12 && p.getHealth() > 4, "A quarter of the healing is skimmed");

        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(2, 3, 2)))
            if (pos.getX() != 1 || pos.getZ() != 1 || pos.getY() == 0 || pos.getY() == 3) h.setBlock(pos, Blocks.STONE);
        h.assertTrue(ChaosMistPathwaySealedTable.isClosedRoom(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1))), "A closed room");
        h.setBlock(new BlockPos(1, 2, 0), Blocks.AIR);
        h.assertTrue(!ChaosMistPathwaySealedTable.isClosedRoom(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)), 2), "An open one");
        ItemStack answer = ChaosMistPathwaySealedTable.somethingWorth(ChaosMistPathwaySealedTable.KINDS.get("Gems"), 60);
        h.assertTrue(!answer.isEmpty() && answer.getItem() != Items.LAPIS_LAZULI, "Something of its worth: " + answer);
        h.succeed();
    }

    private static void holds(ServerPlayer p, ItemStack stack) {
        p.setItemInHand(InteractionHand.OFF_HAND, stack);
    }

    private static void goTo(GameTestHelper h, LivingEntity one, double x, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        one.setPos(at.x, at.y, at.z);
    }

    /** Every weaver near hears a prayer to the Uncertain Mist, and one of them answers it. */
    private static void prayer(GameTestHelper h) {
        ServerPlayer first = player(h, 3), second = player(h, 3), worshipper = player(h, 9);
        worshipper.giveExperienceLevels(20);
        ChaosMistPathwayVortex.prayed(worshipper, "circle_of_inevitability:the_uncertain_mist");
        h.assertTrue(SidePrompt.isAsked(first) && SidePrompt.isAsked(second) && !SidePrompt.isAsked(worshipper), "Both hear it");
        SidePrompt.answer(first, true);
        SidePrompt.answer(second, true);
        h.assertTrue(worshipper.experienceLevel == 15 && worshipper.hasEffect(MobEffects.STRENGTH), "Answered and paid for once: " + worshipper.experienceLevel);
        h.assertTrue(first.experienceLevel == 5 && second.experienceLevel == 0, "By the first of them");
        h.succeed();
    }

    /** What comes of an offer that is called off, or whose people leave: nothing is held, asked, given or lost. */
    private static void dealsOff(GameTestHelper h) {
        ServerPlayer p = player(h, 2), other = player(h, 9);
        Husk husk = husk(h, 1.5, 2.5);
        goTo(h, other, 0.5, 2.5);
        holds(p, new ItemStack(Items.DIAMOND, 2));
        face(p, husk);
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        h.assertTrue(Root.isRooted(husk) && Forgotten.isForgotten(husk, p), "It stands still and listens");
        AbilityList.handleChoice(p, "truth_offer", List.of());
        h.assertTrue(!ChaosMistPathwayTable.listens(p, husk) && !Root.isRooted(husk) && !Forgotten.isForgotten(husk, p), "The menu closed: it fights on");
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        h.assertTrue(ChaosMistPathwayTable.listens(p, husk) && !Root.isRooted(husk), "Empty offers do not hold it again and again");
        AbilityList.handleChoice(p, "truth_offer", List.of());

        Casts.mobCast(husk, h.getLevel(), new Casts.Cast(husk.getUUID(), "Husk", ChaosMistPathway.PATHWAY, 5, false, ChaosMistPathway.UNDER_TABLE, ChaosMistPathway.UNDER_TABLE.entry("third_chair"), null,
                h.getLevel().dimension().identifier().toString(), husk.position(), h.getLevel().getGameTime()));
        h.assertTrue(ChaosMistPathwayTable.blocked(p, husk, ChaosMistPathwayTable.Demand.LEND) != null, "What cannot be copied cannot be lent");
        for (MobAbility one : MobAbilities.all())
            if (one.pathway().equals(ChaosMistPathway.PATHWAY) && one.key() >= 4 && one.key() <= 6)
                h.assertTrue(AbilityCatalog.wheelFor(ChaosMistPathway.PATHWAY, one.entry()) != null, "A mob's " + one.name() + " is an entry that can be lent, not a whole key");

        goTo(h, husk, 2.8, 0.8);
        face(p, other);
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        ChaosMistPathwayTable.offer(p, other, other, ChaosMistPathwayTable.Demand.LET_GO);
        h.assertTrue(SidePrompt.isAsked(other), "Asked");
        ChaosMistPathwayTable.gone(p);
        h.assertTrue(!SidePrompt.isAsked(other) && p.getOffhandItem().getCount() == 2, "Who offered is gone: so is the question");
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        ChaosMistPathwayTable.offer(p, other, other, ChaosMistPathwayTable.Demand.LET_GO);
        SidePrompt.withdraw(other);
        h.assertTrue(!ChaosMistPathwayTable.listens(p, other) && p.getOffhandItem().getCount() == 2, "Who was asked is gone: the deal is off");
        cast(p, ChaosMistPathway.UNDER_TABLE, "make_an_offer");
        h.assertTrue(ChaosMistPathwayTable.listens(p, other), "That was no refusal");
        ChaosMistPathwayTable.offer(p, other, husk, ChaosMistPathwayTable.Demand.LEAVE);
        husk.discard();
        SidePrompt.answer(other, true);
        h.assertTrue(p.getOffhandItem().getCount() == 2, "The one who should comply is gone: nothing is paid");

        cast(p, ChaosMistPathway.UNDER_TABLE, "skim");
        var villager = h.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(2.5, 1, 2.5));
        ChaosMistPathwayTable.traded(villager, p);
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 0, "Your own trade is no one's to skim");
        ChaosMistPathwayTable.traded(villager, other);
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 1, "Another's is");
        h.succeed();
    }

    /** The table takes what the answer costs, gives it back when the room opens, and stone and bread buy little. */
    private static void sealedTable(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        goTo(h, p, 1.5, 1.5);
        BlockPos window = new BlockPos(1, 2, 0), eyes = h.absolutePos(new BlockPos(1, 2, 1));
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(2, 3, 2)))
            if (pos.getX() != 1 || pos.getZ() != 1 || pos.getY() == 0 || pos.getY() == 3) h.setBlock(pos, Blocks.STONE);
        var gate = Blocks.OAK_FENCE_GATE.defaultBlockState();
        h.setBlock(window, gate);
        h.assertTrue(ChaosMistPathwaySealedTable.isClosedRoom(h.getLevel(), eyes, 2), "A shut gate is a wall");
        h.assertTrue(ChaosMistPathwaySealedTable.laid(new ItemStack(Items.COBBLESTONE, 64)) < 4 && ChaosMistPathwaySealedTable.laid(new ItemStack(Items.COOKED_BEEF, 64)) < 40
                && ChaosMistPathwaySealedTable.laid(new ItemStack(Items.DIAMOND)) > 10, "Stone and food are worth little here");

        int[] given = {0};
        ChaosMistPathwaySealedTable.Answer answer = (who, level, worth) -> given[0]++;
        holds(p, new ItemStack(Items.DIAMOND, 5));
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.assertTrue(!ChaosMistPathwaySealedTable.begin(p, ChaosMistPathwaySealedTable.Request.ITEM, 1000, answer) && p.getOffhandItem().getCount() == 5, "Too little for that");
        h.assertTrue(ChaosMistPathwaySealedTable.begin(p, ChaosMistPathwaySealedTable.Request.FIND, 3, answer) && p.getOffhandItem().getCount() == 4, "One diamond is enough to find someone");
        ChaosMistPathwaySealedTable.gone(p);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 5 && given[0] == 0, "Who leaves has it back: " + p.getInventory().countItem(Items.DIAMOND));
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        holds(p, new ItemStack(Items.EMERALD, 5));
        h.assertTrue(ChaosMistPathwaySealedTable.begin(p, ChaosMistPathwaySealedTable.Request.ITEM, 1, answer) && p.getOffhandItem().isEmpty(), "All of it for something in return");
        h.setBlock(window, gate.setValue(net.minecraft.world.level.block.FenceGateBlock.OPEN, true));
        h.assertTrue(!ChaosMistPathwaySealedTable.isClosedRoom(h.getLevel(), eyes, 2), "An open gate is not");
        BlockPos sky = eyes.above(20), chest = sky.north();     // the test's own box has walls: out in the open is above it
        p.setPos(sky.getX() + 0.5, sky.getY() - 1, sky.getZ() + 0.5);
        p.tickCount = 20;
        ChaosMistPathwaySealedTable.tick(p, h.getLevel());
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 5 && given[0] == 0, "They left the room: it is given back");

        SoulCore.setSequence(p, 4);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> h.getLevel().removeBlock(chest, false));
        h.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        ((net.minecraft.world.Container) h.getLevel().getBlockEntity(chest)).setItem(3, new ItemStack(Items.GOLD_INGOT, 9));
        holds(p, new ItemStack(Items.DIAMOND));
        p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(chest));
        ChaosMistPathwaySealedTable.Offered offered = ChaosMistPathwaySealedTable.offered(p, h.getLevel());
        h.assertTrue(offered != null && offered.instant() && offered.stack().is(Items.GOLD_INGOT), "Without a room the chest goes before the hand: " + offered);
        h.assertTrue(ChaosMistPathwaySealedTable.begin(p, ChaosMistPathwaySealedTable.Request.ITEM, 1, answer) && given[0] == 1, "At once");
        h.succeed();
    }

    /** The duty: nothing small can hurt the overseer, three barriers stop the great, an innocent's blood ends it. */
    private static void overseer(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, ChaosMistPathway.OVERSIGHT, "all_secrets") == AbilityWheel.Result.REFUSED, "No area yet");
        h.assertTrue(cast(p, ChaosMistPathway.OVERSIGHT, "oversee") == AbilityWheel.Result.DONE && ChaosMistPathwayOverseer.covers(p, husk), "Overseen");
        float mine = p.getHealth(), its = husk.getHealth();
        hit(p, husk, 5);
        h.assertTrue(p.getHealth() == mine && husk.getHealth() < its, "The blow goes back");
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), p.damageSources().explosion(null, null), 10);
        h.assertTrue(p.getHealth() == mine, "Explosions do nothing");
        var warden = h.spawnWithNoFreeWill(EntityTypes.WARDEN, new Vec3(0.5, 1, 2.5));
        for (int i = 0; i < 3; i++) hit(p, warden, 5);
        h.assertTrue(p.getHealth() == mine && ChaosMistPathwayOverseer.barriers(p) == 0, "Three barriers, three strikes");
        hit(p, warden, 3);
        h.assertTrue(p.getHealth() < mine, "The fourth lands");
        warden.discard();

        Concealment.hide(husk, 200);
        cast(p, ChaosMistPathway.OVERSIGHT, "all_secrets");
        h.assertTrue(!Concealment.isHidden(husk), "Nothing stays hidden");
        boolean halted = false;
        for (int i = 0; i < 40 && !halted; i++) halted = ChaosMistPathwayOverseer.speak(p, h.getLevel(), husk, ChaosMistPathwayOverseer.Word.HALT);
        h.assertTrue(halted && Root.has(husk, RootRestriction.MOVE), "Halt");
        ChaosMistPathwayOverseer.speak(p, h.getLevel(), husk, ChaosMistPathwayOverseer.Word.RELEASE);
        h.assertTrue(!Root.has(husk, RootRestriction.MOVE), "Release");

        Cow cow = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 1.5));
        h.assertTrue(ChaosMistPathwayOverseer.isProtected(p), "Still protected");
        cow.hurtServer(h.getLevel(), p.damageSources().playerAttack(p), 1);
        h.assertTrue(!ChaosMistPathwayOverseer.isProtected(p), "An innocent was struck first");
        h.succeed();
    }

    /** The web: wounds, health, speed, strength and afflictions move, and five parties keep the weaver alive once. */
    private static void vortex(GameTestHelper h) {
        ServerPlayer p = player(h, 2);                            // not 0: there a blow may not happen
        Husk a = husk(h, 0.5, 2.5), b = husk(h, 1.5, 2.5), c = husk(h, 2.5, 2.5), d = husk(h, 2.5, 1.5);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        a.setHealth(20);
        b.setHealth(10);
        double speed = c.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(ChaosMistPathwayVortex.weave(p, List.of(new Line(p.getUUID(), a.getUUID(), Flow.WOUNDS), new Line(a.getUUID(), b.getUUID(), Flow.HEALTH),
                new Line(c.getUUID(), d.getUUID(), Flow.SPEED), new Line(d.getUUID(), c.getUUID(), Flow.STRENGTH), new Line(p.getUUID(), d.getUUID(), Flow.AFFLICTIONS))), "Woven");
        h.assertTrue(c.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "Speed left it");
        float mine = p.getHealth(), its = a.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 4);
        h.assertTrue(p.getHealth() == mine && a.getHealth() < its, "The wound is the goat's: " + p.getHealth() + "/" + mine + ", " + a.getHealth());
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        p.tickCount = 20;
        float before = b.getHealth();
        ChaosMistPathwayVortex.tick(p, h.getLevel());
        h.assertTrue(b.getHealth() > before, "Health flows");
        h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS) && d.hasEffect(MobEffects.WEAKNESS), "So does weakness");
        cast(p, ChaosMistPathway.OVERSIGHT, "close_the_vortex");
        h.assertTrue(!ChaosMistPathwayVortex.isOpen(p) && Math.abs(c.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "Closed: the speed is back");

        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        ChaosMistPathwayVortex.weave(p, List.of(new Line(a.getUUID(), p.getUUID(), Flow.SPEED), new Line(b.getUUID(), p.getUUID(), Flow.SPEED),
                new Line(c.getUUID(), p.getUUID(), Flow.SPEED), new Line(d.getUUID(), p.getUUID(), Flow.SPEED)));
        p.invulnerableTime = 0;
        h.assertTrue(ChaosMistPathwayVortex.isOpen(p) && List.of(a, b, c, d).stream().allMatch(LivingEntity::isAlive), "Five parties: " + List.of(a, b, c, d).stream().map(LivingEntity::getHealth).toList());
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 100000);
        h.assertTrue(p.isAlive() && p.getHealth() <= 2.01f, "Mist does not die: " + p.getHealth());

        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        a.setHealth(20);
        a.invulnerableTime = 0;
        ChaosMistPathwayVortex.weave(p, List.of(new Line(a.getUUID(), p.getUUID(), Flow.HEALTH), new Line(a.getUUID(), b.getUUID(), Flow.HEALTH), new Line(a.getUUID(), c.getUUID(), Flow.HEALTH),
                new Line(a.getUUID(), d.getUUID(), Flow.HEALTH)));
        p.tickCount = 20;
        ChaosMistPathwayVortex.tick(p, h.getLevel());
        h.assertTrue(a.getHealth() < 20 && a.getHealth() > 19.1f, "Four lines do not drain it four times as fast: " + a.getHealth());
        ChaosMistPathwayVortex.end(p, false);

        h.assertTrue(cast(p, ChaosMistPathway.OVERSIGHT, "weave_the_vortex") == AbilityWheel.Result.FREE, "The screen opens");
        List<LivingEntity> shown = ChaosMistPathwayVortex.parties(p, h.getLevel());
        var toC = new ChaosMistPathwayVortexActionPacket.Line(0, shown.indexOf(c), 0);
        Vec3 there = c.position();
        c.setPos(there.x, there.y + 90, there.z);
        ChaosMistPathwayVortex.drawn(p, List.of(toC, new ChaosMistPathwayVortexActionPacket.Line(0, 99, 0), new ChaosMistPathwayVortexActionPacket.Line(0, 0, 77)));
        h.assertTrue(!ChaosMistPathwayVortex.isOpen(p), "It left while the screen was open");
        c.setPos(there.x, there.y, there.z);
        ChaosMistPathwayVortex.drawn(p, List.of(toC));
        h.assertTrue(!ChaosMistPathwayVortex.isOpen(p), "One screen, one web");
        cast(p, ChaosMistPathway.OVERSIGHT, "weave_the_vortex");
        ChaosMistPathwayVortex.drawn(p, List.of(new ChaosMistPathwayVortexActionPacket.Line(0, ChaosMistPathwayVortex.parties(p, h.getLevel()).indexOf(c), 0)));
        h.assertTrue(ChaosMistPathwayVortex.isOpen(p), "Drawn and woven");

        BlockPos sky = h.absolutePos(new BlockPos(1, 22, 1));   // room for a step: a bridge above the test's own box
        List<BlockPos> bridge = BlockPos.betweenClosedStream(sky.offset(-1, -1, 0), sky.offset(1, -1, 9)).map(BlockPos::immutable).toList();
        for (BlockPos pos : bridge) h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        h.addCleanup(ok -> bridge.forEach(pos -> h.getLevel().removeBlock(pos, false)));
        Vec3 start = Vec3.atBottomCenterOf(sky);
        p.setPos(start.x, start.y, start.z);
        c.setPos(start.x, start.y, start.z + 6);
        face(p, c);
        ChaosMistPathwayVortex.jumped(p);
        h.assertTrue(p.position().distanceTo(start) < 0.1, "Not in the middle of the jump: the game would put it back");
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.distanceTo(c) < 3 && p.getZ() > c.getZ(), "Beside it: " + p.position() + ", it is at " + c.position());
            h.succeed();
        });
    }
}

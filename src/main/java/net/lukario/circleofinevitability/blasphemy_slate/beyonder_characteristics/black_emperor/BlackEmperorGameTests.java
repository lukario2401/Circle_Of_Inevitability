package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The meters and keys 1 to 5. Run: ./gradlew runGameTestServer -PonlyTests=black_emperor_pathway_* */
public final class BlackEmperorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("black_emperor_pathway_disorder", () -> BlackEmperorGameTests::disorder);
        FUNCTIONS.register("black_emperor_pathway_seed", () -> BlackEmperorGameTests::seed);
        FUNCTIONS.register("black_emperor_pathway_entropy", () -> BlackEmperorGameTests::entropy);
        FUNCTIONS.register("black_emperor_pathway_misfires", () -> BlackEmperorGameTests::misfires);
        FUNCTIONS.register("black_emperor_pathway_loopholes", () -> BlackEmperorGameTests::loopholes);
        FUNCTIONS.register("black_emperor_pathway_own_meter", () -> BlackEmperorGameTests::ownMeter);
        FUNCTIONS.register("black_emperor_pathway_objection", () -> BlackEmperorGameTests::objection);
        FUNCTIONS.register("black_emperor_pathway_cross_examine", () -> BlackEmperorGameTests::crossExamine);
        FUNCTIONS.register("black_emperor_pathway_precedent", () -> BlackEmperorGameTests::precedent);
        FUNCTIONS.register("black_emperor_pathway_after_you", () -> BlackEmperorGameTests::afterYou);
        FUNCTIONS.register("black_emperor_pathway_doubt", () -> BlackEmperorGameTests::doubt);
        FUNCTIONS.register("black_emperor_pathway_head_on", () -> BlackEmperorGameTests::headOn);
        FUNCTIONS.register("black_emperor_pathway_thrown_out", () -> BlackEmperorGameTests::thrownOut);
        FUNCTIONS.register("black_emperor_pathway_break_it_down", () -> BlackEmperorGameTests::breakItDown);
        FUNCTIONS.register("black_emperor_pathway_contempt", () -> BlackEmperorGameTests::contempt);
        FUNCTIONS.register("black_emperor_pathway_trial", () -> BlackEmperorGameTests::trial);
        FUNCTIONS.register("black_emperor_pathway_gifts", () -> BlackEmperorGameTests::gifts);
        FUNCTIONS.register("black_emperor_pathway_bribes", () -> BlackEmperorGameTests::bribes);
        FUNCTIONS.register("black_emperor_pathway_everyone", () -> BlackEmperorGameTests::everyone);
        FUNCTIONS.register("black_emperor_pathway_outbid", () -> BlackEmperorGameTests::outbid);
        FUNCTIONS.register("black_emperor_pathway_turn_it_aside", () -> BlackEmperorGameTests::turnItAside);
        FUNCTIONS.register("black_emperor_pathway_distort", () -> BlackEmperorGameTests::distort);
        FUNCTIONS.register("black_emperor_pathway_words", () -> BlackEmperorGameTests::words);
        FUNCTIONS.register("black_emperor_pathway_doors", () -> BlackEmperorGameTests::doors);
        FUNCTIONS.register("black_emperor_pathway_pass_it_on", () -> BlackEmperorGameTests::passItOn);
        FUNCTIONS.register("black_emperor_pathway_fifty_fifty", () -> BlackEmperorGameTests::fiftyFifty);
        FUNCTIONS.register("black_emperor_pathway_straight_ahead", () -> BlackEmperorGameTests::straightAhead);
        FUNCTIONS.register("black_emperor_pathway_presence", () -> BlackEmperorGameTests::presence);
        FUNCTIONS.register("black_emperor_pathway_corrosion", () -> BlackEmperorGameTests::corrosion);
        FUNCTIONS.register("black_emperor_pathway_out_of_order", () -> BlackEmperorGameTests::outOfOrder);
        FUNCTIONS.register("black_emperor_pathway_general_disorder", () -> BlackEmperorGameTests::generalDisorder);
        FUNCTIONS.register("black_emperor_pathway_few_steps", () -> BlackEmperorGameTests::fewSteps);
        FUNCTIONS.register("black_emperor_pathway_wrong_address", () -> BlackEmperorGameTests::wrongAddress);
        FUNCTIONS.register("black_emperor_pathway_lesson", () -> BlackEmperorGameTests::lesson);
        FUNCTIONS.register("black_emperor_pathway_majesty", () -> BlackEmperorGameTests::majesty);
        FUNCTIONS.register("black_emperor_pathway_house", () -> BlackEmperorGameTests::house);
        FUNCTIONS.register("black_emperor_pathway_die", () -> BlackEmperorGameTests::die);
        FUNCTIONS.register("black_emperor_pathway_frenzy", () -> BlackEmperorGameTests::frenzy);
        FUNCTIONS.register("black_emperor_pathway_riot", () -> BlackEmperorGameTests::riot);
        FUNCTIONS.register("black_emperor_pathway_blood", () -> BlackEmperorGameTests::blood);
        FUNCTIONS.register("black_emperor_pathway_things", () -> BlackEmperorGameTests::things);
        FUNCTIONS.register("black_emperor_pathway_sky", () -> BlackEmperorGameTests::sky);
        FUNCTIONS.register("black_emperor_pathway_burn_out", () -> BlackEmperorGameTests::burnOut);
        FUNCTIONS.register("black_emperor_pathway_spill", () -> BlackEmperorGameTests::spill);
    }

    private BlackEmperorGameTests() {}

    // ---------- setting up ----------

    static ServerPlayer player(GameTestHelper h, int sequence) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = someone(h, 1.5, .5);
        SoulCore.setPathway(p, BlackEmperorPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 100000);
        return p;
    }

    static ServerPlayer someone(GameTestHelper h, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("blemp-").at(x, 1, z).spawn();
        p.getAbilities().instabuild = false;
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        h.addCleanup(ok -> {
            DisorderMeter.clear(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double x, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, 100, 100);
        h.addCleanup(ok -> {
            DisorderMeter.clear(mob);
            mob.discard();
        });
        return mob;
    }

    static void near(GameTestHelper h, double is, double wanted, String what) {
        h.assertTrue(Math.abs(is - wanted) < .06, what + ": " + is + ", not " + wanted);
    }

    /** What a blow of 10 takes. */
    static float struck(LivingEntity by, LivingEntity who) {
        float before = who.getHealth();
        Misfires.quietly(() -> Spells.strike(by, who, 10));
        return before - who.getHealth();
    }

    // ---------- the meters ----------

    private static void disorder(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        DisorderMeter.add(p, zombie, 4);
        h.assertTrue(DisorderMeter.of(zombie) == 4, "4 points: " + DisorderMeter.of(zombie));
        DisorderMeter.take(zombie, 5);
        h.assertTrue(DisorderMeter.of(zombie) == 0, "a cleanse takes 5");
        ServerPlayer strong = someone(h, .5, 1.5);
        SoulCore.setPathway(strong, "Sun");
        SoulCore.setSequence(strong, 7);
        near(h, DisorderMeter.reaches(p, strong), .7, "two Sequences above, 30% less");
        DisorderMeter.set(strong, 19);
        DisorderMeter.add(null, strong, 3);
        near(h, strong.getHealth(), 50, "a full meter takes half of a player's health");
        h.assertTrue(DisorderMeter.of(strong) == 10, "and stands at 10 again: " + DisorderMeter.of(strong));
        DisorderMeter.set(zombie, 19);
        DisorderMeter.add(p, zombie, 1);
        h.assertTrue(!zombie.isAlive(), "a creature is destroyed at 20");
        Mob ravager = mob(h, EntityTypes.RAVAGER, 1.5, 2.4);
        TestKit.health(ravager, 400, 400);
        h.assertTrue(Spells.isBoss(ravager), "400 health is a boss");
        DisorderMeter.set(ravager, 19);
        DisorderMeter.add(p, ravager, 1);
        near(h, ravager.getHealth(), 300, "a boss loses a quarter");
        h.assertTrue(DisorderMeter.of(ravager) == 10, "and stands at 10");
        h.assertTrue(Misfires.every(1) == 200 && Misfires.every(5) == 120 && Misfires.every(10) == 80 && Misfires.every(15) == 40, "how often");
        h.succeed();
    }

    private static void seed(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        DisorderMeter.seed(p, zombie);
        h.runAfterDelay(50, () -> h.assertTrue(DisorderMeter.of(zombie) == 0, "not yet"));
        h.runAfterDelay(66, () -> {
            h.assertTrue(DisorderMeter.of(zombie) == 1, "one after 3 seconds: " + DisorderMeter.of(zombie));
            DisorderMeter.seed(p, zombie);
        });
        h.runAfterDelay(126, () -> {
            h.assertTrue(DisorderMeter.of(zombie) == 2, "a second seed does not hurry it: " + DisorderMeter.of(zombie));
            h.succeed();
        });
    }

    private static void entropy(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 2.4);
        DisorderMeter.set(husk, 15);
        DisorderMeter.find(husk).by = p.getUUID();
        DisorderMeter.set(p, 15);
        EntropyMeter.add(p, husk, 80);
        husk.setHealth(20);
        husk.heal(4);
        float healed = husk.getHealth();
        h.assertTrue(healed <= 22.01, "healing does half at most: " + healed);
        h.succeedWhen(() -> {
            h.assertTrue(EntropyMeter.of(p) == 0, "one's own meter does not turn into it");
            h.assertTrue(EntropyMeter.of(husk) >= 84, "2 a second from 15: " + EntropyMeter.of(husk));
            near(h, husk.getMaxHealth(), 75, "a quarter of its health is gone");
            h.assertTrue(DisorderMeter.of(other) >= 1, "it passes on its Disorder");
            EntropyMeter.take(husk, 20);
            near(h, husk.getMaxHealth(), 100, "whole again below 75");
            EntropyMeter.add(p, husk, 100);
            h.assertTrue(!husk.isAlive(), "destroyed at 100");
        });
    }

    private static void misfires(GameTestHelper h) {
        ServerPlayer p = player(h, 9), them = someone(h, .5, 1.5);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4), other = mob(h, EntityTypes.ZOMBIE, 2.4, 2.4);
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        for (LivingEntity who : new LivingEntity[]{zombie, them}) {
            for (Misfires.Misfire one : Misfires.all()) {
                Misfires.Moment moment = new Misfires.Moment(who, h.getLevel());
                moment.target = p;
                moment.amount = 2;
                Misfires.run(one, moment);                                  // none of them may throw
            }
            h.assertTrue(Loopholes.count(who) == Loopholes.MOST, "each leaves a loophole, 3 at most: " + Loopholes.count(who));
        }
        h.assertTrue(zombie.getHealth() < 100, "it struck itself");
        h.assertTrue(other.getHealth() < 100, "and its neighbour");
        h.assertTrue(Misfires.all().stream().noneMatch(one -> one.id.equals("hits_itself") && one.fits(zombie, Misfires.On.BLOW, 4)), "not below 5");
        Mob third = mob(h, EntityTypes.ZOMBIE, 2.4, 1);
        third.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlackEmperorPassives.hesitates(third, p, h.getLevel());              // its first strike has been and gone
        Root.remove(third);
        DisorderMeter.set(third, 3);
        DisorderMeter.find(third).armed = 1;
        h.assertTrue(!third.doHurtTarget(h.getLevel(), p) && p.getHealth() == 100, "the blow is lost: " + p.getHealth());
        h.assertTrue(Loopholes.count(third) == 1, "and leaves a loophole");
        // a player's cast
        SoulCore.setSpirituality(p, 1000);
        DisorderMeter.set(p, 3);
        DisorderMeter.find(p).armed = 1;
        h.assertTrue(BlackEmperorPathway.LAWYER_KEY.cast(p, BlackEmperorPathway.LAWYER_KEY.entry("reasonable_doubt")) == AbilityWheel.Result.DONE, "nothing comes of it");
        h.assertTrue(SoulCore.getSpirituality(p) < 1000, "and it is paid for");
        h.assertTrue(DisorderMeter.of(p) == 4 && Loopholes.count(p) == 1, "it fed the meter and left a loophole");
        SoulCore.setSequence(p, 6);
        near(h, Misfires.share(p), .5, "half as often from 6");
        SoulCore.setSequence(p, 2);
        near(h, Misfires.share(p), 0, "never from 2");
        h.succeed();
    }

    private static void loopholes(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        near(h, struck(p, zombie), 10, "a blow of 10");
        Loopholes.open(zombie, p);
        near(h, struck(p, zombie), 14, "through a loophole");
        h.assertTrue(Loopholes.count(zombie) == 0, "it is used up");
        for (int i = 0; i < 5; i++) Loopholes.open(zombie, p);
        p.setShiftKeyDown(true);
        near(h, struck(p, zombie), 22, "through three at once");
        p.setShiftKeyDown(false);
        zombie.setHealth(100);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float plain = struck(p, zombie);
        Loopholes.open(zombie, p);
        float through = struck(p, zombie);
        h.assertTrue(through > plain * 1.6, "armour counts half: " + plain + " and " + through);
        near(h, zombie.getArmorValue(), 20, "and is whole again");
        SoulCore.setSequence(p, 6);
        Loopholes.open(zombie, p);
        near(h, struck(p, zombie), 14, "from 6 not at all");
        h.succeed();
    }

    private static void ownMeter(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        float cost = Spells.costFor(p, 100);
        DisorderMeter.set(p, 10);
        near(h, Spells.costFor(p, 100), cost * .8, "20% cheaper at 10");
        h.assertTrue(Suppression.complete(p), "artifacts cannot touch you at 10");
        DisorderMeter.set(zombie, 5);
        near(h, struck(p, zombie), 11.5, "15 points between you, 15% more");
        near(h, struck(zombie, p), 10 * .8 * net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules.DAMAGE_TO_PLAYERS, "20% less taken");
        SoulCore.setSequence(p, 8);
        BlackEmperorPassives.second(p, h.getLevel());                       // a test player does not tick by itself
        h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= .5 && p.getMaxHealth() >= 104, "a strong body: " + p.getMaxHealth());
        h.succeed();
    }

    // ---------- key 1 ----------

    private static void objection(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 1.6);
        h.assertTrue(Lawyer.objection(p, h.getLevel()) == AbilityWheel.Result.DONE && Silence.isSilenced(p), "overruled: nobody was about to do anything");
        Silence.lift(p);
        zombie.setTarget(p);
        int until = Timing.until(zombie, h.getLevel());
        h.assertTrue(until >= 0 && until <= Timing.HALF_A_SECOND, "it is about to strike: " + until);
        h.assertTrue(Lawyer.objection(p, h.getLevel()) == AbilityWheel.Result.DONE && !Silence.isSilenced(p), "sustained");
        h.assertTrue(Root.has(zombie, RootRestriction.ATTACK), "its move is lost");
        h.assertTrue(DisorderMeter.of(zombie) == 2 && Loopholes.count(zombie) == 1, "2 Disorder and a loophole");
        zombie.doHurtTarget(h.getLevel(), p);
        near(h, p.getHealth(), 100, "it cannot strike");
        h.assertTrue(OnGuard.against(zombie, "objection"), "it is on guard now");
        h.runAfterDelay(35, () -> {
            h.assertTrue(!Root.has(zombie, RootRestriction.ATTACK), "a second and a half later it can");
            h.assertTrue(Lawyer.objection(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "not the same trick again so soon");
            h.succeed();
        });
    }

    private static void crossExamine(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        h.assertTrue(Lawyer.crossExamine(p, h.getLevel()) == AbilityWheel.Result.DONE, "looking at it");
        h.assertTrue(!Lawyer.sees(p, zombie), "not at once");
        h.runAfterDelay(25, () -> {
            h.assertTrue(Lawyer.sees(p, zombie), "after a second you see its meters");
            h.assertTrue(DisorderMeter.find(zombie) != null && DisorderMeter.find(zombie).seedLeft > 0, "and it carries a seed");
            h.succeed();
        });
    }

    private static void precedent(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.8);
        h.assertTrue(Lawyer.precedent(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing to go by");
        Lawyer.took(p, 7);
        Lawyer.took(p, 30);
        near(h, Lawyer.hardest(p), 10, "at most 10 at Sequence 9");
        h.assertTrue(Lawyer.precedent(p, h.getLevel()) == AbilityWheel.Result.DONE, "armed");
        near(h, Lawyer.hardest(p), 7, "each blow counts once");
        DisorderMeter.clear(p);
        p.attack(zombie);
        near(h, 100 - zombie.getHealth(), 10, "the blow of the precedent");
        h.succeed();
    }

    private static void afterYou(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 1.8);
        BlackEmperorPassives.hesitates(zombie, p, h.getLevel());
        Root.remove(zombie);
        h.assertTrue(Lawyer.afterYou(p, h.getLevel()) == AbilityWheel.Result.DONE, "it may go first");
        h.assertTrue(Turns.waits(p) && !Turns.waits(zombie), "its turn");
        p.attack(zombie);
        near(h, zombie.getHealth(), 100, "you wait");
        zombie.doHurtTarget(h.getLevel(), p);
        float after = p.getHealth();
        h.assertTrue(after < 100, "it strikes");
        h.runAfterDelay(2, () -> {
            h.assertTrue(!Turns.waits(p) && Turns.waits(zombie), "one move, and it is your turn");
            p.invulnerableTime = 0;
            zombie.doHurtTarget(h.getLevel(), p);
            near(h, p.getHealth(), after, "it waits");
            p.attack(zombie);
            h.assertTrue(zombie.getHealth() < 100, "you strike");
        });
        h.runAfterDelay(5, () -> h.assertTrue(Turns.waits(p), "its turn again"));
        h.runAfterDelay(92, () -> {
            h.assertTrue(!Turns.waits(p), "4 seconds, and the turn passes by itself");
            h.succeed();
        });
    }

    private static void doubt(GameTestHelper h) {
        ServerPlayer p = player(h, 9), friend = someone(h, .5, 2.4);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        zombie.setTarget(p);
        h.assertTrue(Lawyer.reasonableDoubt(p, h.getLevel()) == AbilityWheel.Result.DONE, "said");
        h.assertTrue(zombie.getTarget() != p && Root.has(zombie, RootRestriction.MOVE), "it forgets you and thinks");
        Mob second = mob(h, EntityTypes.HUSK, 1.5, 2);
        second.setTarget(p);
        struck(friend, second);
        Lawyer.reasonableDoubt(p, h.getLevel());
        h.assertTrue(second.getTarget() == friend, "it goes for whoever else struck it: " + second.getTarget());
        h.succeed();
    }

    // ---------- key 2 ----------

    private static void headOn(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        h.assertTrue(Barbarian.headOn(p, h.getLevel()) == AbilityWheel.Result.DONE, "running");
        h.assertTrue(Barbarian.fromTheFront(p, zombie), "it stands in front");
        h.assertTrue(Barbarian.isFlimsy(Blocks.GLASS.defaultBlockState()) && Barbarian.isFlimsy(Blocks.OAK_FENCE.defaultBlockState())
                && Barbarian.isFlimsy(Blocks.OAK_DOOR.defaultBlockState()) && !Barbarian.isFlimsy(Blocks.STONE.defaultBlockState())
                && !Barbarian.isFlimsy(Blocks.IRON_BARS.defaultBlockState()) && Barbarian.isFlimsy(Blocks.GLASS_PANE.defaultBlockState()), "what gives way");
        h.runAfterDelay(20, () -> {
            near(h, 100 - zombie.getHealth(), 8, "8 damage, once");
            h.assertTrue(!Barbarian.isRunning(p), "it ends");
            h.succeed();
        });
    }

    private static void thrownOut(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.6), other = mob(h, EntityTypes.HUSK, 1.5, 2.6);
        h.assertTrue(Barbarian.thrownOut(p, h.getLevel()) == AbilityWheel.Result.DONE, "thrown");
        h.runAfterDelay(45, () -> {
            near(h, 100 - zombie.getHealth(), 8, "8 to the one");
            near(h, 100 - other.getHealth(), 8, "and 8 to whoever they hit");
            h.succeed();
        });
    }

    private static void breakItDown(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        h.assertTrue(Barbarian.breakItDown(p, h.getLevel()) == AbilityWheel.Result.DONE, "a blow");
        near(h, 100 - zombie.getHealth(), 12, "12 damage");
        h.assertTrue(DeedBans.forbids(zombie, Deeds.BLOCKS), "no shield for 5 seconds");
        zombie.discard();
        BlockPos door = new BlockPos(1, 1, 1);
        h.setBlock(door, Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(door.above(), Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        Mob behind = mob(h, EntityTypes.HUSK, 1.5, 2.7);
        h.assertTrue(Barbarian.breakItDown(p, h.getLevel()) == AbilityWheel.Result.DONE, "a locked door");
        h.assertTrue(h.getBlockState(door).getValue(DoorBlock.OPEN) && h.getBlockState(door.above()).getValue(DoorBlock.OPEN), "flies open");
        near(h, 100 - behind.getHealth(), 10, "10 to whoever stands behind it");
        h.succeed();
    }

    private static void contempt(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        Root.apply(p, 100, RootRestriction.MOVE);
        h.assertTrue(Barbarian.contempt(p, h.getLevel()) == AbilityWheel.Result.DONE, "said");
        Root.apply(p, 100, RootRestriction.MOVE);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100));
        h.assertTrue(!Root.has(p, RootRestriction.MOVE) && !p.hasEffect(MobEffects.SLOWNESS) && Spells.cannotBeMoved(p), "nothing holds or slows");
        for (int i = 0; i < 6; i++) struck(zombie, p);
        float low = p.getHealth();
        p.heal(10);
        near(h, p.getHealth(), low, "no healing");
        near(h, struck(p, zombie), 20, "double at most");
        near(h, struck(p, zombie), 10, "once");
        h.succeed();
    }

    private static void trial(GameTestHelper h) {
        ServerPlayer p = player(h, 8), outsider = someone(h, .5, 1.5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        h.assertTrue(Trial.call(p, h.getLevel()) == AbilityWheel.Result.DONE && Trial.of(zombie) != null, "they stand trial");
        near(h, struck(outsider, zombie), 5, "half from outside");
        p.setHealth(50);
        Loopholes.open(zombie, p);
        near(h, struck(p, zombie), 14, "yours");
        zombie.setPos(zombie.getX() + 9, zombie.getY(), zombie.getZ());
        h.runAfterDelay(3, () -> {
            h.assertTrue(Trial.of(p) == null, "whoever leaves has lost");
            near(h, 100 - zombie.getHealth(), 5 + 14 + 20, "28 counted, 20 at most");
            near(h, p.getHealth(), 70, "and you heal as much");
            h.succeed();
        });
    }

    // ---------- key 3 ----------

    private static void gifts(GameTestHelper h) {
        ServerPlayer p = player(h, 7), them = someone(h, .5, 1.5);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 2.4);
        h.assertTrue(Briber.holds(zombie, ItemStack.EMPTY) == 160 && Briber.holds(zombie, new ItemStack(Items.DIRT)) == 160, "worth nothing: 8 seconds");
        h.assertTrue(Briber.holds(zombie, new ItemStack(Items.IRON_INGOT)) == 300 && Briber.holds(zombie, new ItemStack(Items.EMERALD)) == 300
                && Briber.holds(zombie, new ItemStack(Items.BREAD)) == 300, "worth something: 15 seconds");
        h.assertTrue(Briber.holds(zombie, new ItemStack(Items.DIAMOND)) == 600 && Briber.holds(zombie, new ItemStack(Items.ROTTEN_FLESH)) == 600
                && Briber.holds(zombie, new ItemStack(Items.CHICKEN)) == 600, "precious, or what it would like: 30 seconds");
        h.assertTrue(Briber.holds(them, new ItemStack(Items.EMERALD)) == 100, "a third for players");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.EMERALD, 2));
        h.assertTrue(Briber.give(p, h.getLevel(), Bribes.WEAKEN) == AbilityWheel.Result.DONE && p.getOffhandItem().getCount() == 1, "one emerald is thrown");
        h.runAfterDelay(12, () -> {
            h.assertTrue(Bribes.has(zombie, p, Bribes.WEAKEN) && Bribes.ticksLeft(zombie, p, Bribes.WEAKEN) > 280, "it is bought");
            h.assertTrue(DisorderMeter.find(zombie).seedLeft > 0, "every gift plants a seed");
            Later.run(h.getLevel(), 1, () -> Spells.execute(p, zombie));
        });
        h.runAfterDelay(16, () -> {
            h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, zombie.getBoundingBox().inflate(3), item -> item.getItem().is(Items.EMERALD)).isEmpty(), "it drops the gift");
            h.succeed();
        });
    }

    private static void bribes(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        var sl = h.getLevel();
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 2.4);
        float share = net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules.DAMAGE_TO_PLAYERS;
        Bribes.take(p, zombie, Bribes.WEAKEN, 200, 0, sl);
        near(h, struck(zombie, p), 6.5 * share, "Weaken: 35% less");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        Bribes.take(p, zombie, Bribes.ARROGANCE, 200, 0, sl);
        near(h, struck(p, zombie), 12.5, "Arrogance: 25% more");
        float low = zombie.getHealth();
        zombie.heal(10);
        near(h, zombie.getHealth(), low, "and it does not heal");
        zombie.setTarget(p);
        Bribes.take(p, zombie, Bribes.CHARM, 200, 0, sl);
        h.assertTrue(!Bribes.has(zombie, p, Bribes.WEAKEN) && Bribes.has(zombie, p, Bribes.ARROGANCE), "two at once, the oldest goes");
        h.assertTrue(zombie.getTarget() == null, "Charm: it is fond of you");
        zombie.setTarget(p);
        h.assertTrue(zombie.getTarget() == null, "and does not pick you");
        struck(p, zombie);
        h.assertTrue(!Bribes.has(zombie, p, Bribes.CHARM), "until you strike it");
        Bribes.take(p, other, Bribes.CONNECTION, 200, 0, sl);
        for (int y = 1; y < 3; y++) h.setBlock(new BlockPos(0, y, 1), Blocks.STONE);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, other.getBoundingBox().getCenter());
        h.assertTrue(Spells.aimEnemy(p, sl, 20) == other, "Connection: aimed through a wall: " + Spells.aimEnemy(p, sl, 20));
        // One Hand Washes the Other
        Mob third = mob(h, EntityTypes.HUSK, 2.4, .5);
        BlackEmperorPassives.hesitates(third, p, sl);
        Root.remove(third);
        h.assertTrue(Briber.oneHandWashesTheOther(p, sl) == AbilityWheel.Result.DONE, "somebody owes you");
        float mine = p.getHealth(), before = zombie.getHealth() + other.getHealth();
        p.invulnerableTime = 0;
        for (int i = 0; i < 2; i++) third.doHurtTarget(sl, p);
        near(h, p.getHealth(), mine, "two blows land on others");
        h.assertTrue(zombie.getHealth() + other.getHealth() < before, "on those you bought");
        third.doHurtTarget(sl, p);
        h.assertTrue(p.getHealth() < mine, "each takes one");
        h.runAfterDelay(4, () -> {
            h.assertTrue(p.getEffect(MobEffects.POISON) != null && p.getEffect(MobEffects.POISON).getDuration() <= 100, "Weaken: bad effects last half as long");
            h.succeed();
        });
    }

    private static void everyone(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 2.4), two = mob(h, EntityTypes.HUSK, .5, 2.4), three = mob(h, EntityTypes.HUSK, 2.5, 2.4);
        p.getPersistentData().putString("black_emperor_last_bribe", "arrogance");
        h.assertTrue(Briber.everyoneHasAPrice(p, h.getLevel()) == AbilityWheel.Result.DONE, "a compliment for all");
        h.runAfterDelay(25, () -> {
            for (Mob each : new Mob[]{one, two, three}) {
                int left = Bribes.ticksLeft(each, p, Bribes.ARROGANCE);
                h.assertTrue(left > 40 && left <= 80, "half the time: " + left);
            }
            h.succeed();
        });
    }

    private static void outbid(GameTestHelper h) {
        ServerPlayer p = player(h, 7), them = someone(h, 1.5, 2.2);
        Bribes.take(p, them, Bribes.WEAKEN, 200, 5, h.getLevel());
        ItemEntity item = new ItemEntity(h.getLevel(), p.getX() + .5, p.getY(), p.getZ() + .5, new ItemStack(Items.DIAMOND), 0, 0, 0);
        item.setNeverPickUp();
        item.setNoGravity(true);
        h.getLevel().addFreshEntity(item);
        h.addCleanup(ok -> item.discard());
        Briber.tossed(them, item, h.getLevel());
        h.runAfterDelay(20, () -> {
            h.assertTrue(!Bribes.has(them, p, null), "all your bribes on them end");
            near(h, Briber.holdsBack(p, them), .65, "and you hold back");
            h.succeed();
        });
    }

    // ---------- key 4 ----------

    static final float TO_PLAYERS = net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules.DAMAGE_TO_PLAYERS;

    /** Its hesitation before a first strike is over. */
    static void bold(GameTestHelper h, LivingEntity who, ServerPlayer p) {
        BlackEmperorPassives.hesitates(who, p, h.getLevel());
        Root.remove(who);
    }

    static void looksAt(ServerPlayer p, LivingEntity who) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, who.getBoundingBox().getCenter());
    }

    static final AbilityWheel.Result DONE = AbilityWheel.Result.DONE;

    private static void turnItAside(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        bold(h, zombie, p);
        h.assertTrue(Baron.turnItAside(p, h.getLevel()) == DONE && Baron.turnsLeft(p) == 3, "three attacks");
        zombie.doHurtTarget(h.getLevel(), p);
        h.assertTrue(p.getHealth() == 100 && Baron.turnsLeft(p) == 2, "a blow is only a push: " + p.getHealth());
        near(h, zombie.getHealth(), 100, "below 10 it does not go back");
        h.runAfterDelay(2, () -> {
            DisorderMeter.set(zombie, 10);
            Baron.turnsAside(p, zombie, h.getLevel().damageSources().mobAttack(zombie), 10, h.getLevel());       // asked directly: at 10 Disorder a blow often goes wrong by itself
            h.assertTrue(p.getHealth() == 100 && zombie.getHealth() < 100, "from 10 on it goes straight back: " + zombie.getHealth());
            h.succeed();
        });
    }

    private static void distort(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        var sl = h.getLevel();
        h.assertTrue(Distortions.wayFor(0).id.equals("fail") && Distortions.wayFor(5).id.equals("redirect") && Distortions.wayFor(14).id.equals("replace")
                && Distortions.wayFor(19).id.equals("itself"), "their Disorder decides how");
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9), other = mob(h, EntityTypes.HUSK, .5, 1.9);
        bold(h, zombie, p);
        looksAt(p, zombie);
        h.assertTrue(Distortions.distort(p, sl) == DONE, "distorted");
        h.assertTrue(Distortions.distort(p, sl) == AbilityWheel.Result.REFUSED, "it is on guard");
        zombie.doHurtTarget(sl, p);
        near(h, p.getHealth(), 100, "0: its blow comes to nothing");
        DisorderMeter.set(zombie, 5);
        Distortions.begin(p, zombie, sl);
        float struck = other.getHealth();
        h.assertTrue(struck < 100, "5: its neighbour is struck at once");
        zombie.doHurtTarget(sl, p);
        h.assertTrue(p.getHealth() == 100 && zombie.getHealth() == 100, "and with every blow");
        DisorderMeter.set(zombie, 10);
        Distortions.begin(p, zombie, sl);
        p.setHealth(50);
        zombie.setHealth(80);
        zombie.heal(10);
        near(h, zombie.getHealth(), 80, "10: its healing");
        near(h, p.getHealth(), 60, "is yours");
        DisorderMeter.set(zombie, 15);
        Distortions.begin(p, zombie, sl);
        h.assertTrue(zombie.getHealth() < 80, "15: it turns on itself");
        // creatures with abilities, and every kind of thing at once: none may throw
        ServerPlayer them = someone(h, 2.4, 1.5);
        for (int points : new int[]{0, 5, 10, 15}) for (LivingEntity one : new LivingEntity[]{zombie, them}) {
            one.setHealth(100);
            DisorderMeter.set(one, points);
            Distortions.begin(p, one, sl);
            for (Misfires.On on : Misfires.On.values()) {
                Misfires.Moment moment = new Misfires.Moment(one, sl);
                moment.amount = 2;
                Distortions.happens(moment, on);
            }
        }
        h.succeed();
    }

    private static void words(GameTestHelper h) {
        ServerPlayer p = player(h, 6), them = someone(h, .5, 1.5);
        h.assertTrue(TwistedWords.heard("Yes, HELP! He runs up here, stopping my friend").equals("No, ALL IS WELL! He runs down over there, stopping my enemy"),
                "heard: " + TwistedWords.heard("Yes, HELP! He runs up here, stopping my friend"));
        h.assertTrue(!TwistedWords.isTwisted(them), "not yet");
        looksAt(p, them);
        h.assertTrue(TwistedWords.twist(p, h.getLevel()) == DONE && TwistedWords.isTwisted(them), "a player speaks");
        Mob alone = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, alone);
        h.assertTrue(TwistedWords.twist(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nobody listens to a lonely one");
        h.succeed();
    }

    private static void doors(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        var sl = h.getLevel();
        // a room of 1 x 1 x 2 with a door towards you
        for (int x = 0; x < 3; x++) for (int z = 1; z < 4; z++) for (int y = 0; y < 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        h.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
        h.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
        h.setBlock(new BlockPos(1, 1, 1), door);
        h.setBlock(new BlockPos(1, 2, 1), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        Mob inside = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(at));
        h.assertTrue(Doors.openAndShut(p, sl) == DONE && sl.getBlockState(at).getValue(DoorBlock.OPEN), "a closed door opens");
        h.assertTrue(Doors.openAndShut(p, sl) == DONE && !sl.getBlockState(at).getValue(DoorBlock.OPEN), "an open one shuts");
        Doors.Room room = Doors.roomOf(inside);
        h.addCleanup(ok -> Doors.ROOMS.remove(room));
        h.assertTrue(room != null && Doors.roomOf(p) == null, "and what is behind it is sealed");
        h.assertTrue(room.air.size() == 2, "two blocks of air: " + room.air.size());
        h.assertTrue(!net.lukario.circleofinevitability.combat.Teleport.of(inside).go(sl, p.position()), "nobody teleports out");
        ServerPlayer outsider = someone(h, .5, .5);
        near(h, struck(outsider, inside), 0, "nobody strikes in");
        h.assertTrue(struck(p, inside) > 5, "except for you");
        inside.setPos(p.getX() + 1, p.getY(), p.getZ());
        h.runAfterDelay(3, () -> {
            h.assertTrue(Doors.roomOf(inside) == room, "it is put back: " + inside.position());
            h.assertTrue(Doors.openAndShut(p, sl) == DONE && Doors.roomOf(inside) == null, "you may open it");
            h.succeed();
        });
    }

    private static void passItOn(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob from = mob(h, EntityTypes.HUSK, 1.5, 2.4), one = mob(h, EntityTypes.HUSK, .5, 2.4), two = mob(h, EntityTypes.HUSK, 2.5, 2.4);
        looksAt(p, from);
        h.assertTrue(Baron.passItOn(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing to pass on");
        DisorderMeter.set(from, 12);
        h.assertTrue(Baron.passItOn(p, h.getLevel()) == DONE, "passed on");
        h.runAfterDelay(14, () -> {
            h.assertTrue(DisorderMeter.of(one) == 6 && DisorderMeter.of(two) == 6, "half each: " + DisorderMeter.of(one) + " and " + DisorderMeter.of(two));
            h.assertTrue(DisorderMeter.of(from) == 12, "and it keeps its own");
            // a third less on somebody you have bought
            h.assertTrue(Baron.costOnBought(p, 800) == 800, "800");
            Bribes.take(p, from, Bribes.WEAKEN, 200, 0, h.getLevel());
            h.assertTrue(Baron.costOnBought(p, 800) == 533, "bought: " + Baron.costOnBought(p, 800));
            h.succeed();
        });
    }

    private static void fiftyFifty(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, zombie);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200));
        h.assertTrue(Baron.fiftyFifty(p, h.getLevel()) == DONE, "signed");
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.getEffect(MobEffects.SLOWNESS).getDuration() <= 100 && zombie.hasEffect(MobEffects.SLOWNESS), "half of the sickness is its");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 20);
            near(h, p.getHealth(), 90, "half of the harm");
            near(h, zombie.getHealth(), 90, "and it takes the other");
            zombie.invulnerableTime = 0;
            zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 20);
            near(h, p.getHealth(), 90, "what hurts it is not in the contract");
            h.succeed();
        });
    }

    private static void straightAhead(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        for (int x = 0; x < 3; x++) for (int z = 0; z < 12; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y < 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.6);
        p.setYRot(180);                                                       // away from it: there is nobody to send
        p.setXRot(0);
        h.assertTrue(Baron.straightAhead(p, h.getLevel()) == DONE && Baron.isUnstoppable(p), "only forward");
        Root.apply(p, 100, RootRestriction.MOVE);
        h.assertTrue(!Root.has(p, RootRestriction.MOVE), "nothing holds you");
        looksAt(p, zombie);
        h.assertTrue(Baron.straightAhead(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "it stands still");
        h.succeed();
    }

    private static void presence(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9);
        bold(h, zombie, p);
        BlackEmperorPassives.second(p, h.getLevel());
        h.assertTrue(p.getAttributeValue(Attributes.STEP_HEIGHT) >= 1, "up a block without a jump");
        h.assertTrue(Standing.weight(p, zombie) >= 3 && Standing.weight(zombie, p) == 0, "weight: " + Standing.weight(p, zombie));
        zombie.setTarget(p);
        h.assertTrue(zombie.getTarget() == null, "it does not dare to pick you");
        zombie.doHurtTarget(h.getLevel(), p);
        near(h, p.getHealth(), 100, "nor to strike first");
        near(h, struck(p, zombie), 10, "you strike");
        zombie.setTarget(p);
        h.assertTrue(zombie.getTarget() == p, "now it does");
        near(h, struck(zombie, p), 10 * (1 - .05 * Standing.weight(p, zombie)) * TO_PLAYERS, "5% less for each point");
        SoulCore.setSequence(p, 6);
        zombie.setHealth(100);
        zombie.invulnerableTime = 0;
        zombie.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 4);
        near(h, 100 - zombie.getHealth(), 10, "fists like cannonballs");
        h.succeed();
    }

    private static void corrosion(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 2.4);
        ItemEntity item = new ItemEntity(h.getLevel(), zombie.getX(), zombie.getY(), zombie.getZ(), new ItemStack(Items.DIAMOND), 0, 0, 0);
        item.setNeverPickUp();
        h.getLevel().addFreshEntity(item);
        h.addCleanup(ok -> item.discard());
        for (int i = 0; i < 4; i++) BlackEmperorPassives.second(p, h.getLevel());
        h.assertTrue(!BlackEmperorPassives.isGreedy(zombie, p), "four seconds are not enough");
        for (int i = 0; i < 2; i++) BlackEmperorPassives.second(p, h.getLevel());
        h.assertTrue(BlackEmperorPassives.isGreedy(zombie, p) && BlackEmperorPassives.isGreedy(other, p), "greedy");
        h.assertTrue(net.lukario.circleofinevitability.status.Taunt.isTaunted(zombie), "they fight over what lies on the ground");
        h.succeed();
    }

    // ---------- key 5 ----------

    private static void outOfOrder(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, zombie);
        h.assertTrue(Mentor.outOfOrder(p, h.getLevel()) == DONE && DisorderMeter.of(zombie) == 4, "4 at once: " + DisorderMeter.of(zombie));
        h.succeed();
    }

    private static void generalDisorder(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        looksAt(p, zombie);
        h.assertTrue(Mentor.generalDisorder(p, h.getLevel()) == DONE, "a place");
        h.runAfterDelay(10, () -> h.assertTrue(DisorderMeter.of(zombie) == 2, "2 for walking in: " + DisorderMeter.of(zombie)));
        h.runAfterDelay(95, () -> {
            h.assertTrue(DisorderMeter.of(zombie) == 4, "1 more every 2 seconds: " + DisorderMeter.of(zombie));
            h.succeed();
        });
    }

    private static void fewSteps(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        for (int x = 0; x < 3; x++) for (int z = 0; z < 9; z++) for (int y = 0; y < 4; y++)
            h.setBlock(new BlockPos(x, y, z), y > 0 || z > 1 && z < 6 ? Blocks.AIR : Blocks.STONE);         // a gap of four blocks
        p.setYRot(0);
        p.setXRot(0);
        h.assertTrue(Mentor.aFewSteps(p, h.getLevel()) == DONE && Mentor.stepsLeft(p) == 8, "eight steps");
        Vec3 from = p.position();
        p.setPos(from.add(0, 0, .6));
        Mentor.walks(p, h.getLevel());
        h.assertTrue(p.getZ() - from.z > 5 && Mentor.stepsLeft(p) == 7, "one step, over the gap: " + (p.getZ() - from.z));
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, .8);
        double speed = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
        looksAt(p, zombie);
        h.assertTrue(Mentor.aFewSteps(p, h.getLevel()) == DONE, "and for it");
        h.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed / 8) < .002, "eight for one");
        h.runAfterDelay(105, () -> {
            h.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < .002, "for five seconds");
            h.succeed();
        });
    }

    private static void wrongAddress(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        h.assertTrue(Mentor.wrongAddress(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing is laid on you");
        Root.apply(p, 200, RootRestriction.MOVE, RootRestriction.ABILITIES);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        p.setRemainingFireTicks(100);
        net.lukario.circleofinevitability.status.Fear.apply(p, zombie, 100);
        p.getPersistentData().putString("black_emperor_majesty_last", "wrong_address");
        h.assertTrue(Mentor.goesThrough(p), "it can be cast while you are held");
        h.assertTrue(BlackEmperorPathway.MENTOR_KEY.cast(p, BlackEmperorPathway.MENTOR_KEY.entry("wrong_address")) == DONE, "sent on");
        h.assertTrue(!Burdens.any(p), "nothing is left on you");
        h.assertTrue(Root.has(zombie, RootRestriction.MOVE) && zombie.hasEffect(MobEffects.WEAKNESS) && zombie.getRemainingFireTicks() > 0, "all of it is its");
        h.succeed();
    }

    private static void lesson(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 1.9), other = mob(h, EntityTypes.HUSK, .5, 1.9);
        looksAt(p, zombie);
        h.assertTrue(Mentor.lesson(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "it is not yours to teach");
        Bribes.take(p, zombie, Bribes.WEAKEN, 200, 0, h.getLevel());
        h.assertTrue(Mentor.lesson(p, h.getLevel()) == DONE && Mentor.isPupil(zombie), "bought: it learns");
        for (int i = 0; i < 3; i++) Mentor.practises(zombie, other);
        h.assertTrue(DisorderMeter.of(other) == 0, "three blows");
        Mentor.practises(zombie, other);
        h.assertTrue(DisorderMeter.of(other) == 1, "the fourth");
        h.runAfterDelay(25, () -> {
            h.assertTrue(net.lukario.circleofinevitability.status.Taunt.targetOf(zombie) == other, "it practises on its own side");
            h.succeed();
        });
    }

    private static void majesty(GameTestHelper h) {
        ServerPlayer p = player(h, 5), them = someone(h, .5, 1.5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 5);
        h.assertTrue(Mentor.majesty(p, h.getLevel()) == DONE, "on your knees");
        h.assertTrue(Root.has(zombie, RootRestriction.MOVE) && Root.has(zombie, RootRestriction.ATTACK), "it kneels");
        h.assertTrue(!Root.isRooted(them), "an equal does not");
        h.assertTrue(Mentor.kneelsFor(zombie, 4) == 60 && Mentor.kneelsFor(them, 4) == 30, "0.75 seconds for each point, players half");
        DisorderMeter.set(p, 10);
        h.assertTrue(Standing.weight(p, them) == 2, "10 Disorder weigh 2");
        h.runAfterDelay(65, () -> {
            h.assertTrue(!Root.isRooted(zombie), "and gets up again");
            h.succeed();
        });
    }

    private static void house(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        for (int x = -1; x < 5; x++) for (int z = 5; z < 11; z++) for (int y = -2; y < 1; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        h.setBlock(new BlockPos(1, 1, 8), Blocks.CHEST);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        looksAt(p, zombie);
        h.assertTrue(Mentor.bringTheHouseDown(p, h.getLevel()) == DONE, "down it comes");
        h.runAfterDelay(14, () -> {
            h.assertTrue(zombie.getHealth() <= 60.1, "40 damage: " + zombie.getHealth());
            h.assertTrue(DisorderMeter.of(zombie) == 3 && Root.has(zombie, RootRestriction.MOVE), "3 Disorder, and buried");
            h.assertBlockPresent(Blocks.CHEST, new BlockPos(1, 1, 8));
            h.succeed();
        });
    }

    // ---------- Frenzy ----------

    private static Frenzy.Side side(String id) { return Frenzy.SIDES.stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow(); }

    private static void die(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        var sl = h.getLevel();
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, .5, 2.4);
        BlackEmperorPassives.struck(p, zombie);
        h.assertTrue(Frenzy.SIDES.stream().mapToInt(Frenzy.Side::weight).sum() == 100, "a whole die");
        h.assertTrue(Frenzy.USES.size() == 7 && BlackEmperorPathway.FRENZY_LIST.entries().size() == 7 && BlackEmperorPathway.FRENZY_LIST.entries().stream().allMatch(one -> one.cost() == Frenzy.COST), "seven uses, each paid for");
        int[] again = {0};
        for (Frenzy.Side one : Frenzy.SIDES) for (boolean yours : new boolean[]{true, false}) Frenzy.comesUp(one, yours, yours ? p : zombie, sl, p, () -> again[0]++);     // none may throw
        Root.remove(zombie);                                                 // it has looked up at the doves long enough
        // yours: twice the damage, a second one struck, 2 Disorder, healing
        Frenzy.comesUp(side("flowers"), true, p, sl, p, () -> {});
        near(h, Frenzy.strikes(p, zombie, 10, sl), 20, "doubled");
        p.setHealth(50);
        Frenzy.comesUp(side("heals"), true, p, sl, p, () -> {});
        near(h, Frenzy.strikes(p, zombie, 10, sl), 10, "as it is");
        near(h, p.getHealth(), 55, "half of it heals you");
        DisorderMeter.clear(zombie);
        Frenzy.comesUp(side("own_side"), true, p, sl, p, () -> {});
        Frenzy.strikes(p, zombie, 10, sl);
        Frenzy.strikes(p, zombie, 10, sl);
        h.assertTrue(DisorderMeter.of(zombie) == 2, "2 Disorder, once: " + DisorderMeter.of(zombie));
        // theirs: on their own side, or healing
        other.setHealth(100);
        Frenzy.comesUp(side("own_side"), false, zombie, sl, p, () -> {});
        h.assertTrue(Frenzy.lands(zombie, p, 10, sl), "it does not reach you");
        h.assertTrue(other.getHealth() < 100, "it strikes its own side: " + other.getHealth());
        Frenzy.comesUp(side("heals"), false, zombie, sl, p, () -> {});
        h.assertTrue(Frenzy.lands(zombie, p, 10, sl), "it heals whom it hits");
        near(h, p.getHealth(), 65, "you");
        h.assertTrue(Frenzy.comesUp(side("flowers"), false, zombie, sl, p, () -> {}).lost, "flowers");
        h.assertTrue(!Frenzy.lands(zombie, p, 10, sl), "nothing to land");
        h.runAfterDelay(65, () -> {
            h.assertTrue(again[0] == 2, "one of yours again, one of theirs late: " + again[0]);
            h.succeed();
        });
    }

    private static void frenzy(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        mob(h, EntityTypes.HUSK, .5, 2.4);
        DisorderMeter.set(zombie, 12);
        SoulCore.setSpirituality(p, 100000);
        h.assertTrue(BlackEmperorPathway.FRENZY_LIST.cast(p, BlackEmperorPathway.FRENZY_LIST.entry("frenzy")) == DONE, "Frenzy");
        h.assertTrue(SoulCore.getSpirituality(p) < 100000, "paid for");
        h.addCleanup(ok -> Frenzy.forget(p));
        h.runAfterDelay(4, () -> {
            h.assertTrue(Loopholes.count(zombie) > 0, "its Disorder misfires at once");
            for (int i = 0; i < 12; i++) BlackEmperorPathway.LAWYER_KEY.cast(p, BlackEmperorPathway.LAWYER_KEY.entry("reasonable_doubt"));  // each rolls the die
            h.succeed();
        });
    }

    private static void riot(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = someone(h, .5, 1.5);
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 2.4), two = mob(h, EntityTypes.HUSK, .5, 2.4);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 5);
        h.assertTrue(Frenzy.riot(p, h.getLevel()) == DONE && Frenzy.isRioting(one), "a riot");
        h.runAfterDelay(12, () -> {
            h.assertTrue(net.lukario.circleofinevitability.status.Taunt.isTaunted(one) && net.lukario.circleofinevitability.status.Taunt.isTaunted(two), "each goes for the nearest");
            float before = p.getHealth();
            h.assertTrue(Frenzy.strikesNearest(them, p, 10, h.getLevel()), "a player's blow goes to the nearest");
            near(h, p.getHealth(), before, "not to you");
            h.assertTrue(two.getHealth() < 100, "but to it: " + two.getHealth());
            h.succeed();
        });
    }

    private static void blood(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        double speed = p.getAttributeValue(Attributes.ATTACK_SPEED), walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Root.apply(p, 200, RootRestriction.MOVE);
        p.setXRot(-90);
        h.assertTrue(Frenzy.frenziedBlood(p, h.getLevel()) == DONE, "you");
        near(h, p.getAttributeValue(Attributes.ATTACK_SPEED), speed * 2, "twice as fast");
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > walk * 1.25, "and on foot");
        Root.apply(p, 200, RootRestriction.MOVE);
        h.assertTrue(!Root.isRooted(p) && DisorderMeter.of(p) == 5, "nothing holds you, for 5 Disorder");
        h.runAfterDelay(Frenzy.BLOOD + 3, () -> {
            near(h, p.getAttributeValue(Attributes.ATTACK_SPEED), speed, "for 15 seconds");
            h.succeed();
        });
    }

    private static void things(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = someone(h, .5, 1.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 5);
        net.lukario.circleofinevitability.combat.Wall.at(p.position().add(0, 0, 4), 0, 7, 4).lasts(200).raise(them, h.getLevel(), "test_wall");
        h.assertTrue(Frenzy.frenziedThings(p, h.getLevel()) == DONE, "they turn");
        h.runAfterDelay(5, () -> {
            h.assertTrue(!net.lukario.circleofinevitability.combat.Wall.isRaised(them, "test_wall"), "a wall falls");
            h.assertTrue(them.getHealth() < 100, "on whoever raised it");
            h.succeed();
        });
    }

    private static void sky(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4);
        TestKit.health(zombie, 1000, 1000);
        DisorderMeter.set(zombie, 15);
        looksAt(p, zombie);
        h.assertTrue(Frenzy.frenziedSky(p, h.getLevel()) == DONE, "it comes down");
        h.runAfterDelay(180, () -> {
            h.assertTrue(zombie.getHealth() < 900, "most often on whoever has the most: " + zombie.getHealth());
            near(h, p.getHealth(), 100, "never on you");
            h.succeed();
        });
    }

    private static void burnOut(GameTestHelper h) {
        ServerPlayer p = player(h, 3), them = someone(h, .5, 1.5);
        Mob zombie = mob(h, EntityTypes.HUSK, 1.5, 2.4), other = mob(h, EntityTypes.HUSK, 2.4, 2.4);
        looksAt(p, zombie);
        h.assertTrue(Frenzy.burnOut(p, h.getLevel()) == DONE, "burning");
        SoulCore.setPathway(them, BlackEmperorPathway.PATHWAY);
        SoulCore.setSequence(them, 7);
        SoulCore.setSpirituality(them, 5000);
        looksAt(p, them);
        h.assertTrue(Frenzy.burnOut(p, h.getLevel()) == DONE, "and a player");
        h.runAfterDelay(85, () -> {
            h.assertTrue(other.getHealth() < 100 || them.getHealth() < 100, "without abilities it lashes out");
            h.assertTrue(SoulCore.getSpirituality(them) < 5000, "a player's casts are their own expense");
            h.succeed();
        });
    }

    private static void spill(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 2.4), two = mob(h, EntityTypes.HUSK, .5, 2.4);
        h.assertTrue(Frenzy.spill(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing to spill");
        SoulCore.setSequence(p, 2);                                          // nothing of theirs goes wrong by itself any more
        DisorderMeter.set(p, 12);
        SoulCore.setSpirituality(p, 100000);
        h.assertTrue(BlackEmperorPathway.FRENZY_LIST.cast(p, BlackEmperorPathway.FRENZY_LIST.entry("spill")) == DONE, "spilt");
        h.assertTrue(DisorderMeter.of(one) == 12 && DisorderMeter.of(two) == 12 && DisorderMeter.of(p) == 0,
                "12 each, and none is left: " + DisorderMeter.of(one) + ", " + DisorderMeter.of(two) + ", " + DisorderMeter.of(p));
        h.succeed();
    }
}

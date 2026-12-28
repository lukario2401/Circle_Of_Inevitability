package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Craving and keys 1 to 4. Run: ./gradlew runGameTestServer -PonlyTests=patriarch_* */
public final class PatriarchGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("patriarch_coin_is_taken", () -> PatriarchGameTests::coinIsTaken);
        FUNCTIONS.register("patriarch_that_is_mine", () -> PatriarchGameTests::thatIsMine);
        FUNCTIONS.register("patriarch_table_scraps", () -> PatriarchGameTests::tableScraps);
        FUNCTIONS.register("patriarch_craving_rules", () -> PatriarchGameTests::cravingRules);
        FUNCTIONS.register("patriarch_let_down", () -> PatriarchGameTests::letDown);
        FUNCTIONS.register("patriarch_scents", () -> PatriarchGameTests::scents);
        FUNCTIONS.register("patriarch_own_desire", () -> PatriarchGameTests::ownDesire);
        FUNCTIONS.register("patriarch_wheels", () -> PatriarchGameTests::wheels);
        FUNCTIONS.register("patriarch_roles", () -> PatriarchGameTests::roles);
        FUNCTIONS.register("patriarch_spotlight", () -> PatriarchGameTests::spotlight);
        FUNCTIONS.register("patriarch_imitate", () -> PatriarchGameTests::imitate);
        FUNCTIONS.register("patriarch_shadow", () -> PatriarchGameTests::shadow);
        FUNCTIONS.register("patriarch_never_enough", () -> PatriarchGameTests::neverEnough);
        FUNCTIONS.register("patriarch_recipient", () -> PatriarchGameTests::recipient);
    }

    private PatriarchGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = TestKit.player(h).namePrefix("patri-").at(1.5, 1, 0.5).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, Patriarch.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 100000);
        OwnDesire.set(p, 40);                                       // neither satisfied nor restless
        h.addCleanup(ok -> {
            Craving.clear(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(1.5, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, 100, 100);
        h.addCleanup(ok -> {
            Craving.clear(mob);
            mob.discard();
        });
        return mob;
    }

    private static void coinIsTaken(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob pig = mob(h, EntityTypes.PIG, 2.4);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 1));
        p.setXRot(65);                                              // aims at the floor just ahead
        h.assertTrue(PatriarchScrooge.tossACoin(p, h.getLevel()) == AbilityWheel.Result.DONE, "thrown");
        h.assertTrue(p.getOffhandItem().isEmpty(), "the diamond left the hand");
        h.assertTrue(Craving.of(pig, Desire.GREED) == 70, "a diamond is 70 Greed: " + Craving.of(pig, Desire.GREED));
        h.succeedWhen(() -> {
            h.assertTrue(Debts.owes(pig, p.getUUID()), "the pig took it");
            h.assertTrue(Craving.of(pig, Desire.GREED) == 0, "and gave in");
        });
    }

    private static void thatIsMine(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        Debts.carriesOff(pig, p.getUUID(), new ItemStack(Items.EMERALD), h.getLevel());
        h.assertTrue(PatriarchScrooge.payUp(p, h.getLevel()) == AbilityWheel.Result.DONE, "pay up");
        h.assertTrue(TestKit.near(pig.getHealth(), 90), "10 on whoever owes: " + pig.getHealth());
        pig.invulnerableTime = 0;
        h.assertTrue(PatriarchScrooge.thatIsMine(p, h.getLevel()) == AbilityWheel.Result.DONE, "taken back");
        h.assertTrue(p.getInventory().countItem(Items.EMERALD) == 1, "the emerald is back");
        h.assertFalse(Debts.owes(pig, p.getUUID()), "nothing owed");
        h.assertTrue(pig.getHealth() < 90, "with interest");
        Debts.carriesOff(pig, p.getUUID(), new ItemStack(Items.EMERALD), h.getLevel());
        pig.invulnerableTime = 0;
        pig.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 500);
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, pig.getBoundingBox().inflate(2), item -> item.getItem().is(Items.EMERALD)).size() == 1,
                "a dead thief drops it");
        h.succeed();
    }

    private static void tableScraps(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob pig = mob(h, EntityTypes.PIG, 2.4);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.PUFFERFISH));
        p.setXRot(65);                                              // aims at the floor just ahead
        PatriarchScrooge.tableScraps(p, h.getLevel());
        h.assertTrue(Craving.of(pig, Desire.GLUTTONY) == 35, "hungry: " + Craving.of(pig, Desire.GLUTTONY));
        h.succeedWhen(() -> h.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "it ate the pufferfish"));
    }

    private static void cravingRules(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob pig = mob(h, EntityTypes.PIG, 2.5), zombie = mob(h, EntityTypes.ZOMBIE, 2.5);
        h.assertTrue(Craving.add(p, zombie, Desire.GREED, 40, 9) == 0, "the undead know only hunger");
        h.assertTrue(Craving.add(p, zombie, Desire.GLUTTONY, 40, 9) == 40, "hunger they do know");
        Craving.add(p, pig, Desire.GREED, 30, 9);
        Craving.add(p, pig, Desire.GLUTTONY, 30, 9);
        h.assertTrue(Craving.of(pig, Desire.GREED) == 0, "one desire at Sequence 9");
        pig.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 25);
        h.assertTrue(Craving.of(pig, Desire.GLUTTONY) == 15, "a hard blow halves it: " + Craving.of(pig, Desire.GLUTTONY));
        Craving.add(p, pig, Desire.GLUTTONY, 100, 9);
        h.assertTrue(Craving.isHelpless(pig), "Lost at 100");
        pig.setTarget(p);
        h.assertTrue(pig.getTarget() == null, "and it attacks nobody");
        SoulCore.setSequence(p, 4);
        h.assertTrue(Craving.add(p, zombie, Desire.GLUTTONY, 10, 9) > 17, "stronger five Sequences on");
        Craving.clear(pig);
        h.assertTrue(Craving.total(pig) == 0, "cleansed");
        h.succeed();
    }

    private static void letDown(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchHedonist.letDown(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nobody hopes yet");
        h.assertTrue(PatriarchHedonist.captivatingLook(p, h.getLevel()) == AbilityWheel.Result.DONE, "eyes met");
        h.assertTrue(Craving.of(pig, Desire.INFATUATION) == 40, "40: " + Craving.of(pig, Desire.INFATUATION));
        pig.invulnerableTime = 0;
        h.assertTrue(PatriarchHedonist.letDown(p, h.getLevel()) == AbilityWheel.Result.DONE, "let down");
        h.assertTrue(TestKit.near(pig.getHealth(), 95), "1 for every 8: " + pig.getHealth());
        h.assertTrue(Craving.total(pig) == 0, "gone");
        h.succeed();
    }

    private static void scents(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        Scent gas = Scent.ALL.getFirst();
        h.assertTrue(PatriarchHedonist.scent(p, h.getLevel(), gas) == AbilityWheel.Result.REFUSED, "no flower");
        p.getInventory().add(new ItemStack(Items.AZURE_BLUET));
        PatriarchHedonist.cloud(p, h.getLevel(), gas, pig.position());
        h.succeedWhen(() -> h.assertTrue(Slumber.isAsleep(pig), "asleep after 3 seconds"));
    }

    private static void ownDesire(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        OwnDesire.set(p, 80);
        h.assertTrue(TestKit.near(Craving.add(p, pig, Desire.GREED, 10, 9), 12), "Satisfied: a fifth stronger");
        h.assertTrue(OwnDesire.restless(p) == 0, "not restless");
        OwnDesire.set(p, 10);
        h.assertTrue(OwnDesire.restless(p) == 1, "restless");
        SoulCore.setDigestion(p, 50);
        h.assertTrue(TestKit.near(OwnDesire.restless(p), 0.5), "half digested, half as hard");
        SoulCore.setDigestion(p, 100);
        h.assertTrue(OwnDesire.restless(p) == 0, "digested");
        float max = p.getMaxHealth();
        OwnDesire.overflow(p, 20);
        h.assertTrue(TestKit.near(p.getMaxHealth(), max + 6), "three hearts at most: " + p.getMaxHealth());
        OwnDesire.slept(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), max), "until you sleep");
        h.succeed();
    }

    private static void wheels(GameTestHelper h) {
        h.assertTrue(Patriarch.SCROOGE_KEY.entriesFor(player(h, 9)).size() == 5, "Scrooge has 5");
        h.assertTrue(AbilityWheel.find("patriarch_hedonist") == Patriarch.HEDONIST_KEY, "registered");
        h.assertTrue(Patriarch.SCENT_KEY.showsAsList(), "scents are a list");
        h.succeed();
    }

    private static void roles(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        h.assertTrue(PatriarchActor.role(p).equals("nobody"), "nobody to begin with");
        h.assertTrue(PatriarchActor.take(p, h.getLevel(), Role.of("goat")) == AbilityWheel.Result.REFUSED, "not learned");
        for (int i = 0; i < 4; i++) PatriarchActor.learn(p, "goat", 25);
        h.assertTrue(PatriarchActor.take(p, h.getLevel(), Role.of("goat")) == AbilityWheel.Result.FREE, "learned");
        h.assertTrue(Spells.cannotBeMoved(p), "a goat is not pushed");
        for (Role role : Role.ALL) {
            PatriarchActor.ROLES.add(p, role.id(), 100);
            SoulCore.setSpirituality(p, 100000);
            p.getPersistentData().putString("patriarch_someone", "Somebody");
            h.assertTrue(PatriarchActor.take(p, h.getLevel(), role) == AbilityWheel.Result.FREE, role.id() + " is taken");
            PatriarchActor.tick(p, h.getLevel());
            pig.invulnerableTime = 0;
            PatriarchActor.inCharacter(p, h.getLevel());
        }
        PatriarchActor.take(p, h.getLevel(), Role.of("nobody"));
        pig.setHealth(100);
        pig.invulnerableTime = 0;
        PatriarchActor.nobody(p, h.getLevel());
        pig.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 5);
        h.assertTrue(TestKit.near(pig.getHealth(), 90), "the sure blow does double: " + pig.getHealth());
        h.succeed();
    }

    private static void spotlight(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchActor.spotlight(p, h.getLevel()) == AbilityWheel.Result.DONE, "lit");
        h.assertTrue(Craving.of(pig, Desire.APPLAUSE) == 50, "50 Applause: " + Craving.of(pig, Desire.APPLAUSE));
        h.succeedWhen(() -> h.assertTrue(Craving.of(pig, Desire.APPLAUSE) == 0, "it performed and is content"));
    }

    private static void imitate(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        String id = "wheel/patriarch_scrooge/tight_fist";
        h.assertTrue(PatriarchActor.imitate(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing seen");
        PatriarchActor.see(p, id);
        h.assertTrue(PatriarchActor.imitate(p, h.getLevel()) == AbilityWheel.Result.DONE, "theatre");
        h.assertFalse(PatriarchScrooge.holdsTight(p), "only theatre");
        for (int i = 0; i < 19; i++) PatriarchActor.see(p, id);
        h.assertTrue(PatriarchActor.imitate(p, h.getLevel()) == AbilityWheel.Result.DONE, "real");
        h.assertTrue(PatriarchScrooge.holdsTight(p), "it really is a tight fist");
        for (int i = 0; i < 10; i++) PatriarchActor.see(p, "other" + i);
        h.assertTrue(PatriarchActor.SEEN.data(p).keySet().size() == PatriarchActor.KEPT + 1, "eight and the choice");
        h.succeed();
    }

    private static void shadow(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchActor.anothersShadow(p, h.getLevel()) == AbilityWheel.Result.DONE, "down");
        h.assertTrue(Phase.isPhased(p), "unseen");
        h.runAfterDelay(5, () -> {
            h.assertTrue(PatriarchActor.anothersShadow(p, h.getLevel()) == AbilityWheel.Result.DONE, "up");
            h.assertFalse(Phase.isPhased(p), "seen");
            h.assertTrue(TestKit.near(pig.getHealth(), 84), "16 from behind: " + pig.getHealth());
            h.succeed();
        });
    }

    private static void neverEnough(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchRecipient.neverEnough(p, h.getLevel()) == AbilityWheel.Result.DONE, "cast");
        h.assertTrue(Craving.of(pig, Desire.FULFILMENT) == 60, "60: " + Craving.of(pig, Desire.FULFILMENT));
        h.assertTrue(Desire.Fulfilment.begun(pig) == p, "it has begun with you");
        for (int i = 0; i < 5; i++) Desire.Fulfilment.struck(pig, p);
        h.assertTrue(Craving.of(pig, Desire.FULFILMENT) == 0 && Desire.Fulfilment.content(pig), "five blows and it is content");
        h.succeed();
    }

    private static void recipient(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        h.assertTrue(Patriarch.RECIPIENT_KEY.entriesFor(p).size() == 5, "Recipient has 5");
        h.assertTrue(Patriarch.ACTOR_KEY.entriesFor(p).size() == 6, "Actor has 6");
        h.assertTrue(Patriarch.ROLE_KEY.showsAsList(), "roles are a list");
        p.setHealth(5);
        p.setXRot(-60);                                             // at nobody: it is for you
        PatriarchRecipient.wellDone(p, h.getLevel());
        h.assertTrue(TestKit.near(p.getHealth(), 17), "6 hearts: " + p.getHealth());
        h.assertFalse(Craving.canWant(pig, p, Desire.GREED), "no desire takes hold");
        PatriarchRecipient.receive(p, h.getLevel());
        p.setHealth(5);
        pig.setHealth(50);
        pig.heal(4);
        h.assertTrue(p.getHealth() >= 9, "received: " + p.getHealth());
        PatriarchRecipient.acclaim(p, h.getLevel());
        h.assertTrue(PatriarchRecipient.CROWD.get(p.getUUID()) >= 1, "watched");
        pig.setHealth(100);
        PatriarchRecipient.adrenalineRush(p, h.getLevel());
        pig.invulnerableTime = 0;
        pig.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 10);
        h.assertTrue(pig.getHealth() < 87, "the rush hits harder: " + pig.getHealth());
        h.succeed();
    }
}

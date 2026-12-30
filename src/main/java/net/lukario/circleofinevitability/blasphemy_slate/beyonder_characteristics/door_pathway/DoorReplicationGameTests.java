package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 4 of the Door Pathway. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_replication_* */
public final class DoorReplicationGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");
    private static final String KEYHOLE = "wheel/door_door/keyhole", BLAZE = "creature/minecraft:blaze";

    static {
        test("creature", DoorReplicationGameTests::creature);
        test("power", DoorReplicationGameTests::power);
        test("looks_back", DoorReplicationGameTests::looksBack);
        test("lock", DoorReplicationGameTests::lock);
        test("ink", DoorReplicationGameTests::ink);
        test("pages", DoorReplicationGameTests::pages);
        test("deeds", DoorReplicationGameTests::deeds);
        test("out_of_a_door", DoorReplicationGameTests::outOfADoor);
        test("state", DoorReplicationGameTests::state);
        test("states_all", DoorReplicationGameTests::allStates);
        test("understood", DoorReplicationGameTests::understood);
        test("person", DoorReplicationGameTests::person);
        test("player", DoorReplicationGameTests::met);
        test("scene_go", DoorReplicationGameTests::sceneGo);
        test("scene_bring", DoorReplicationGameTests::sceneBring);
        test("yourself", DoorReplicationGameTests::yourself);
        test("authority", DoorReplicationGameTests::authority);
        test("slam_page", DoorReplicationGameTests::slamPage);
        test("reader", DoorReplicationGameTests::reader);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_replication_" + name, () -> what); }

    private DoorReplicationGameTests() {}

    private static void shoots(GameTestHelper h, Mob mob) {
        SmallFireball ball = new SmallFireball(h.getLevel(), mob, new Vec3(0, 1, 0));
        ball.setPos(mob.getX(), mob.getEyeY() + 2, mob.getZ());
        h.getLevel().addFreshEntity(ball);
    }

    private static void creature(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob blaze = mob(h, EntityTypes.BLAZE, 1.5, 9.5);
        shoots(h, blaze);
        h.assertTrue(Book.leaves(p).isEmpty(), "nothing is written while you do not watch");
        done(h, p, "record");
        shoots(h, blaze);
        h.assertTrue(DoorLocks.isOpen(p, blaze, Authority.REPLICATION), "the Replication lock is open");
        for (int i = 0; i < 3; i++) shoots(h, blaze);
        h.assertTrue(Book.leaves(p).size() == 2 && Book.leaves(p).getFirst().what().equals(BLAZE), "one page for the watch and one for the open lock, " + Book.leaves(p));
        h.assertTrue(Book.what(BLAZE).colour() == ReplicationFx.Page.WHITE, "a white one");
        h.succeed();
    }

    private static void power(GameTestHelper h) {
        ServerPlayer p = player(h, 6), them = someone(h, 3.5, 3.5);
        SoulCore.setPathway(them, DoorPathway.PATHWAY);
        SoulCore.setSequence(them, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        done(h, p, "record");
        done(h, them, "keyhole");
        h.assertTrue(Book.leaves(p).size() == 1 && Book.leaves(p).getFirst().what().equals(KEYHOLE), "the Keyhole is written down: " + Book.leaves(p));
        Kept.choose(p, "page", KEYHOLE);
        husk.setHealth(1000);
        DoorLocks.LOCKS.shut(husk);
        done(h, p, "read_a_page");
        h.runAfterDelay(12, () -> {
            near(h, lost(husk), 4 * .9, "as its owner would have done it, 90% as strong");
            h.assertTrue(Book.leaves(p).isEmpty(), "the page is burnt");
            h.succeed();
        });
    }

    private static void looksBack(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        shoots(h, mob(h, EntityTypes.BLAZE, 1.5, 9.5));
        h.assertTrue(Book.leaves(p).isEmpty(), "not by itself yet");
        done(h, p, "record");
        h.assertTrue(Book.leaves(p).size() == 1, "what was done in the last 10 seconds counts");
        SoulCore.setSequence(p, 2);
        shoots(h, mob(h, EntityTypes.GHAST, 1.5, 14.5));
        h.assertTrue(Book.leaves(p).size() == 2, "from Sequence 2 on everything writes itself down: " + Book.leaves(p));
        h.succeed();
    }

    private static void lock(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob blaze = mob(h, EntityTypes.BLAZE, 1.5, 9.5);
        DoorLocks.open(p, blaze, Authority.REPLICATION);
        shoots(h, blaze);
        shoots(h, blaze);
        h.assertTrue(Book.leaves(p).size() == 1, "the next power it uses, and only that one: " + Book.leaves(p));
        h.succeed();
    }

    private static void ink(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Book.What small = new Book.What("test/a", "a", "", 7, 1, null), half = new Book.What("test/b", "b", "", 4, 1, null), god = new Book.What("test/c", "c", "", 0, 1, null);
        h.assertTrue(Book.ink(p, small) == 100 && Book.ink(p, half) == 10 && Book.ink(p, god) == 0, "the ink of a Scribe");
        Kept.count(p, "door_ink", "test/b", 3);
        h.assertTrue(Book.ink(p, half) == 25, "each time it does not hold the chance grows by 5: " + Book.ink(p, half));
        h.assertTrue(!Book.hasRoom(p, ReplicationFx.Page.BLACK), "no black pages yet");
        SoulCore.setSequence(p, 2);
        h.assertTrue(Book.ink(p, god) == 100, "from Sequence 2 on it always works");
        h.succeed();
    }

    private static void pages(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Book.What what = Book.what(KEYHOLE);
        for (int i = 0; i < 25; i++) Book.add(p, what, 9);
        h.assertTrue(Book.many(p, ReplicationFx.Page.WHITE) == 20, "20 white pages at Sequence 6: " + Book.many(p, ReplicationFx.Page.WHITE));
        h.assertTrue(Book.tear(p, KEYHOLE) && Book.many(p, ReplicationFx.Page.WHITE) == 19, "one is torn out");
        h.assertTrue(Book.read(p, Book.next(p, KEYHOLE)) && Book.many(p, ReplicationFx.Page.WHITE) == 18, "it burns when it is read");
        SoulCore.setSequence(p, 2);
        h.assertTrue(!Book.read(p, Book.next(p, KEYHOLE)) && !Book.read(p, Book.next(p, KEYHOLE)) && Book.read(p, Book.next(p, KEYHOLE)), "three readings at Sequence 2");
        SoulCore.setSequence(p, 0);
        for (int i = 0; i < 5; i++) h.assertTrue(!Book.read(p, Book.next(p, KEYHOLE)), "never at 0");
        near(h, Book.strength(ReplicationFx.Page.BLACK, 4), .35, "a black page at Sequence 4");
        near(h, Book.strength(ReplicationFx.Page.BLACK, 0), .9, "a black page at Sequence 0");
        h.succeed();
    }

    /** Every creature's page does something. */
    private static void deeds(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        h.killAllEntitiesOfClass(Projectile.class);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        int at = 0;
        for (Deeds.Deed deed : Deeds.ALL) {
            String id = Deeds.what(BuiltInRegistries.ENTITY_TYPE.getKey(deed.type()) instanceof Identifier name ? "creature/" + name : "").id();
            h.runAfterDelay(2 + 60 * at++, () -> {
                husk.setHealth(1000);
                husk.setPos(h.absoluteVec(new Vec3(1.5, 1, 4.5)));
                husk.setDeltaMovement(Vec3.ZERO);
                look(p, 0, 0);
                h.assertTrue(Deeds.reads(p, h.getLevel(), id, .9f), id + " goes off");
            });
            h.runAfterDelay(58 + 60 * (at - 1), () -> h.assertTrue(lost(husk) > 0, id + " hurts"));
        }
        h.runAfterDelay(60 * at + 4, h::succeed);
    }

    private static void outOfADoor(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 7.5, 9.5);
        Vec3 there = h.absoluteVec(new Vec3(1.5, 1, 9.5));
        StandingDoors.leave(p, h.getLevel(), there, 180);
        Book.add(p, Book.what(KEYHOLE), 9);
        Kept.choose(p, "page", KEYHOLE);
        done(h, p, "read_a_page");
        h.runAfterDelay(10, () -> {
            h.assertTrue(lost(husk) > 0, "the ray comes out of the Door and finds the one beside it");
            near(h, p.position().distanceTo(h.absoluteVec(new Vec3(1.5, 1, 1.5))), 0, "and you stand where you stood");
            h.succeed();
        });
    }

    private static void state(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        mob(h, EntityTypes.IRON_GOLEM, 1.5, 6.5);
        done(h, p, "copy_a_state");
        h.runAfterDelay(70, () -> {
            h.assertTrue(Book.next(p, "state/golem") != null, "the state is in the book: " + Book.leaves(p));
            h.assertTrue(Book.what("state/golem").colour() == ReplicationFx.Page.BROWN, "on a brown page");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10);
            float whole = lost(p);
            p.setHealth(100);
            p.invulnerableTime = 0;
            h.assertTrue(States.reads(p, "golem"), "read");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10);
            near(h, lost(p), whole / 2, "half the damage");
            h.succeed();
        });
    }

    private static void allStates(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        int at = 0;
        for (States.One one : States.ALL) {
            h.assertTrue(Book.what("state/" + one.state().id) != null, one.state().id + " is something a page can hold");
            h.runAfterDelay(2 + 10 * at++, () -> {
                look(p, 180, 0);
                h.assertTrue(States.reads(p, one.state().id), one.state().id + " for yourself");
                look(p, 0, 0);
                h.assertTrue(States.reads(p, one.state().id), one.state().id + " for whoever stands before you");
            });
        }
        h.runAfterDelay(10 * at + 30, () -> {
            h.assertTrue(p.isAlive() && husk.isAlive(), "nobody died of it");
            h.succeed();
        });
    }

    private static void understood(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 8.5);
        for (int i = 0; i < 4; i++) Book.seen(p, KEYHOLE);
        h.assertTrue(!Book.understands(p, KEYHOLE), "seen four times is not enough");
        Book.seen(p, KEYHOLE);
        h.assertTrue(Book.understands(p, KEYHOLE) && Book.understood(p).size() == 1, "five times is");
        Kept.choose(p, "power", KEYHOLE);
        done(h, p, "replicate_a_power");
        h.assertTrue(lost(husk) > DoorGrowth.KEYHOLE.at(2) * .7, "a Keyhole without a page: " + lost(husk));
        Book.felt(p, BLAZE);
        Book.felt(p, BLAZE);
        h.assertTrue(Book.understands(p, BLAZE), "felt twice");
        h.succeed();
    }

    private static void person(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 4.5, 3.5), husk = mob(h, EntityTypes.HUSK, 1.5, 5.5);
        Recording.meets(p, golem, null, 9);
        Recording.meets(p, husk, null, 9);
        golem.discard();
        h.assertTrue(Kept.of(p).getCompoundOrEmpty(Recording.PEOPLE).size() == 1, "a Husk does nothing worth calling it for");
        Kept.choose(p, "person", "minecraft:iron_golem");
        done(h, p, "replicate_a_person");
        h.runAfterDelay(ReplicationFx.PERSON_STANDS + 12, () -> h.assertTrue(lost(husk) > 0, "it does its worst"));
        h.runAfterDelay(100, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(16)).isEmpty(), "and is gone");
            h.succeed();
        });
    }

    private static void met(GameTestHelper h) {
        ServerPlayer p = player(h, 1), them = someone(h, 3.5, 3.5);
        SoulCore.setPathway(them, DoorPathway.PATHWAY);
        SoulCore.setSequence(them, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        done(h, them, "keyhole");
        husk.setHealth(1000);
        Kept.choose(p, "person", "player/" + them.getUUID());
        done(h, p, "replicate_a_person");
        h.runAfterDelay(100, () -> {
            h.assertTrue(lost(husk) >= 4 * 3 * .8, "a Keyhole for each of three deeds: " + lost(husk));
            h.succeed();
        });
    }

    private static void sceneGo(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob near = mob(h, EntityTypes.HUSK, 3.5, 3.5), far = mob(h, EntityTypes.HUSK, 1.5, 14.5);
        for (int x = -6; x <= 9; x++) for (int z = -6; z <= 9; z++) h.setBlock(new BlockPos(x, 30, z), Blocks.STONE);
        h.addCleanup(ok -> { for (int x = -6; x <= 9; x++) for (int z = -6; z <= 9; z++) h.setBlock(new BlockPos(x, 30, z), Blocks.AIR); });
        Vec3 there = h.absoluteVec(new Vec3(1.5, 31, 1.5));
        Coordinates.write(p, "up", h.getLevel(), there, 0);
        Kept.choose(p, "scene", "go|up");
        Root.apply(p, 200, RootRestriction.TELEPORT);
        done(h, p, "replicate_a_scene");
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.position().distanceTo(there) < 1, "you are there, through every ban: " + p.position());
            h.assertTrue(near.getY() > there.y - 2, "whoever stood near you too");
            h.assertTrue(far.getY() < there.y - 10, "the other one not");
            h.succeed();
        });
    }

    private static void sceneBring(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        for (int x = -2; x <= 5; x++) for (int z = -2; z <= 5; z++) h.setBlock(new BlockPos(x, 40, z), Blocks.GOLD_BLOCK);
        h.addCleanup(ok -> {
            BorrowedBlocks.giveBackAll(h.getLevel());
            for (int x = -2; x <= 5; x++) for (int z = -2; z <= 5; z++) h.setBlock(new BlockPos(x, 40, z), Blocks.AIR);
        });
        Coordinates.write(p, "gold", h.getLevel(), h.absoluteVec(new Vec3(1.5, 41, 1.5)), 0);
        Kept.choose(p, "scene", "bring|gold");
        done(h, p, "replicate_a_scene");
        BlockPos under = h.absolutePos(new BlockPos(1, 0, 1));
        h.runAfterDelay(40, () -> {
            h.assertTrue(h.getLevel().getBlockState(under).is(Blocks.GOLD_BLOCK), "the ground is the other place's: " + h.getLevel().getBlockState(under));
            h.assertTrue(BorrowedBlocks.isLent(h.getLevel(), under), "and only lent");
            BorrowedBlocks.giveBack(h.getLevel(), p.position());
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(h.getLevel().getBlockState(under).is(Blocks.STONE), "then everything is as it was: " + h.getLevel().getBlockState(under));
            h.succeed();
        });
    }

    private static void yourself(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        done(h, p, "replicate_yourself");
        h.runAfterDelay(ReplicationFx.TWINS_STAND + 5, () -> {
            h.assertTrue(Replicas.twins(p).size() == 3, "three more of you: " + Replicas.twins(p).size());
            done(h, p, "keyhole");
            float once = lost(husk);
            h.runAfterDelay(Replicas.AFTER + 3, () -> {
                h.assertTrue(lost(husk) > once + 10, "each repeats it a second later: " + once + ", " + lost(husk));
                p.invulnerableTime = 0;
                p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10000);
                h.assertTrue(p.isAlive() && p.getHealth() > 0, "one of the others was you");
                h.assertTrue(Replicas.twins(p).stream().filter(LivingEntity::isAlive).count() == 2, "and two are left");
                h.succeed();
            });
        });
    }

    private static void authority(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(Replicas.lent(p).isEmpty(), "nothing is borrowed");
        List<String> all = Replicas.authorities();
        h.assertTrue(all.size() > 10, "many Pathways can be named: " + all);
        Kept.choose(p, "authority", all.getFirst());
        done(h, p, "replicate_an_authority");
        h.assertTrue(!Replicas.lent(p).isEmpty(), "its Sequence 0 abilities are on your key");
        h.succeed();
    }

    private static void slamPage(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob blaze = mob(h, EntityTypes.BLAZE, 1.5, 6.5);
        blaze.setHealth(1);
        done(h, p, "slam_the_door");
        h.runAfterDelay(40, () -> {
            h.assertTrue(!blaze.isAlive(), "the Door slams");
            h.assertTrue(Book.next(p, BLAZE) != null, "and leaves a page: " + Book.leaves(p));
            h.succeed();
        });
    }

    private static void reader(GameTestHelper h) {
        ServerPlayer p = player(h, 6), them = someone(h, 1.5, 6.5);
        SoulCore.setPathway(them, "Black Emperor");
        SoulCore.setSequence(them, 5);
        String says = Readers.says(p, them);
        h.assertTrue(says.startsWith("Black Emperor, Sequence 5, bar ") && says.contains("You lack"), says);
        h.succeed();
    }
}

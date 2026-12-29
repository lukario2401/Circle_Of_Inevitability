package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Prediction;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Keys 1 and 3 of the Eternal Edict Pathway, status/FateThreads and the passives.
 * Run: ./gradlew runGameTestServer -PeternalEdictTests
 */
public final class EternalEdictGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_threads", () -> EternalEdictGameTests::threads);
        FUNCTIONS.register("blade_of_fate_fray", () -> EternalEdictGameTests::fray);
        FUNCTIONS.register("blade_of_fate_flow_and_pluck", () -> EternalEdictGameTests::flowAndPluck);
        FUNCTIONS.register("blade_of_fate_follow", () -> EternalEdictGameTests::follow);
        FUNCTIONS.register("blade_of_fate_change", () -> EternalEdictGameTests::change);
        FUNCTIONS.register("blade_of_fate_pry", () -> EternalEdictGameTests::pry);
        FUNCTIONS.register("blade_of_fate_read_ahead", () -> EternalEdictGameTests::readAhead);
        FUNCTIONS.register("blade_of_fate_foretell", () -> EternalEdictGameTests::foretell);
        FUNCTIONS.register("blade_of_fate_passives", () -> EternalEdictGameTests::passives);
        FUNCTIONS.register("blade_of_fate_descriptions", () -> EternalEdictGameTests::descriptions);
    }

    private EternalEdictGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            EternalEdict.clearState(p);
            FateThreads.drop(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        return husk;
    }

    static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return wheel.cast(p, wheel.entry(key), true);
    }

    static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    /** A player who strikes: a mob's blow does nothing to a player in this peaceful world. */
    private static ServerPlayer foe(GameTestHelper h) {
        ServerPlayer foe = player(h, 9);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 2.5));
        foe.setPos(at.x, at.y, at.z);
        return foe;
    }

    /** A blow of 'attacker' on 'victim'. True when it got through. */
    private static boolean blow(LivingEntity attacker, LivingEntity victim, float amount) {
        victim.invulnerableTime = 0;
        float health = victim.getHealth();
        victim.hurtServer((ServerLevel) victim.level(), attacker instanceof ServerPlayer one
                ? victim.damageSources().playerAttack(one) : victim.damageSources().mobAttack(attacker), amount);
        return victim.getHealth() < health;
    }

    /** Gathered up to what the Sequence allows, spent, taken and cut. */
    private static void threads(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Husk husk = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        h.assertTrue(FateThreads.gather(p, husk, 1) == 1 && FateThreads.count(p, husk) == 1, "One thread");
        h.assertTrue(EternalEdict.grip(p, husk) > 1.09f && EternalEdict.grip(p, other) == 1f, "It makes what is done to it stronger");
        int[][] caps = {{9, 3}, {8, 3}, {7, 5}, {5, 5}, {4, 7}, {2, 7}, {1, 9}, {0, 9}};
        for (int[] cap : caps) {
            SoulCore.setSequence(p, cap[0]);
            int held = FateThreads.gather(p, husk, 20);
            h.assertTrue(held == cap[1] && FateThreads.cap(p) == cap[1], "Sequence " + cap[0] + " holds " + cap[1] + ", not " + held);
        }
        h.assertTrue(FateThreads.spend(p, husk, 2) == 2 && FateThreads.count(p, husk) == 7, "Two used");
        FateThreads.gather(p, other, 2);
        h.assertTrue(FateThreads.targets(p, h.getLevel()).equals(List.of(husk, other)), "Most threads first");
        h.assertTrue(FateThreads.spend(p, other, 5) == 2 && FateThreads.hold(p, other.getUUID()) == null, "No more than there are");
        h.assertTrue(FateThreads.takeAll(p, husk) == 7 && FateThreads.of(p).isEmpty(), "All of them");
        FateThreads.gather(p, husk, 3);
        FateThreads.cut(husk);
        h.assertTrue(FateThreads.count(p, husk) == 0, "Cut");
        h.assertTrue(FateThreads.gather(p, p, 1) == 0, "Nobody holds their own");
        FateThreads.gather(p, husk, 3);
        husk.kill(h.getLevel());
        h.assertTrue(FateThreads.of(p).isEmpty(), "Death ends it");
        h.succeed();
    }

    /** Threads of someone far stronger fray soon, unless they are kept. */
    private static void fray(GameTestHelper h) {
        ServerPlayer loose = player(h, 9), keeps = player(h, 9);
        Husk strong = husk(h, 1.5, 2.5);
        BeyonderMobs.make(strong, EternalEdict.PATHWAY, 0);
        FateThreads.gather(loose, strong, 3);
        FateThreads.gather(keeps, strong, 3);
        FateThreads.keep(keeps, 400);
        FateThreads.keep(keeps, 5);                             // a shorter one never cuts a longer one
        h.runAfterDelay(185, () -> {
            h.assertTrue(FateThreads.count(loose, strong) == 2, "One frayed: " + FateThreads.count(loose, strong));
            h.assertTrue(FateThreads.count(keeps, strong) == 3, "None of the kept: " + FateThreads.count(keeps, strong));
            h.succeed();
        });
    }

    /** Feel the Flow gathers a thread of whoever is looked at; Pluck wounds, interrupts and gathers. */
    private static void flowAndPluck(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, EternalEdict.SENSATION, "feel_the_flow") == AbilityWheel.Result.DONE && FateThreads.count(p, husk) == 1, "Felt");
        h.assertTrue(EternalEdictSensation.flowRadius(p) == 24, "24 blocks: " + EternalEdictSensation.flowRadius(p));
        SoulCore.setSequence(p, 0);
        h.assertTrue(EternalEdictSensation.flowRadius(p) == 40, "40 at most: " + EternalEdictSensation.flowRadius(p));
        SoulCore.setSequence(p, 9);
        EternalEdictSensation.flow(p, h.getLevel());
        float health = husk.getHealth();
        h.assertTrue(cast(p, EternalEdict.SENSATION, "pluck_a_thread") == AbilityWheel.Result.DONE && husk.getHealth() < health
                && FateThreads.count(p, husk) == 2, "Plucked");
        h.assertTrue(Root.has(husk, RootRestriction.ABILITIES), "What it prepared is interrupted");
        var creeper = h.spawnWithNoFreeWill(EntityTypes.CREEPER, new Vec3(0.5, 1, 1.5));
        creeper.setSwellDir(1);
        EternalEdictSensation.pluck(p, creeper, h.getLevel());
        h.assertTrue(creeper.getSwellDir() < 0, "Its fuse burns backwards");
        ServerPlayer other = player(h, 9);
        EternalEdictSensation.pluck(p, other, h.getLevel());
        h.assertTrue(other.getHealth() < other.getMaxHealth() && Root.has(other, RootRestriction.ABILITIES)
                && FateThreads.count(p, other) == 1, "On a player too");
        husk.discard();
        creeper.discard();
        other.discard();
        p.setXRot(-90);
        h.assertTrue(cast(p, EternalEdict.SENSATION, "pluck_a_thread") == AbilityWheel.Result.REFUSED, "Nobody there");
        h.succeed();
    }

    /** A thread leads to a held creature, and ends beside it, or when it dies. */
    private static void follow(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Husk husk = husk(h, 1.5, 2.5);
        FateThreads.gather(p, husk, 2);
        var lead = EternalEdictSensation.leads(p).stream().filter(l -> l.name().equals(husk.getDisplayName().getString())).findFirst().orElse(null);
        h.assertTrue(lead != null && lead.detail().startsWith("2 threads"), "It can be followed: " + lead);
        h.assertTrue(cast(p, EternalEdict.SENSATION, "follow_the_thread") == AbilityWheel.Result.FREE, "Paid for when something is chosen");
        var place = lead.where().apply(p);
        h.assertTrue(place != null && place.at().distanceTo(husk.position()) < 0.1, "It leads to it");
        EternalEdictSensation.followLead(p, lead);
        h.assertTrue(!EternalEdictSensation.isFollowing(p), "There already");
        p.setPos(p.getX(), p.getY(), p.getZ() - 6);
        EternalEdictSensation.followLead(p, lead);
        h.assertTrue(EternalEdictSensation.isFollowing(p), "Led");
        husk.kill(h.getLevel());
        EternalEdictSensation.lead(p, true);
        h.assertTrue(!EternalEdictSensation.isFollowing(p), "It died: the thread is slack");
        var nether = new EternalEdictSensation.Lead("Far", "", x -> new EternalEdictSensation.Place(net.minecraft.world.level.Level.NETHER, Vec3.ZERO));
        EternalEdictSensation.followLead(p, nether);
        h.assertTrue(EternalEdictSensation.isFollowing(p), "Another world is not the end of it");
        h.succeed();
    }

    /** Feel the Change steps out of one blow at 9, two at 7, three at 4; not out of what is certain, nor while held. */
    private static void change(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ServerPlayer foe = foe(h);
        for (int[] step : new int[][]{{9, 1}, {7, 2}, {4, 3}}) {
            SoulCore.setSequence(p, step[0]);
            p.setHealth(p.getMaxHealth());
            FateThreads.drop(p);
            h.assertTrue(cast(p, EternalEdict.SENSATION, "feel_the_change") == AbilityWheel.Result.DONE, "Cast");
            for (int i = 0; i < step[1]; i++) h.assertTrue(!blow(foe, p, 2), "Stepped out of blow " + (i + 1) + " at Sequence " + step[0]);
            h.assertTrue(FateThreads.count(p, foe) == step[1], "A thread for each: " + FateThreads.count(p, foe));
            h.assertTrue(EternalEdictSensation.changeLeft(p) == 0 && blow(foe, p, 2), "And no more");
        }
        cast(p, EternalEdict.SENSATION, "feel_the_change");
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 1);
        h.assertTrue(p.getHealth() < p.getMaxHealth() && EternalEdictSensation.changeLeft(p) == 3, "Nobody struck: nothing to step out of");
        Root.applyOwned(p, "blade_of_fate_test", 100, RootRestriction.MOVEMENT);
        h.assertTrue(blow(foe, p, 2), "Held in place");
        Root.removeOwned(p, "blade_of_fate_test");
        EternalEdict.clearState(p);
        h.assertTrue(EternalEdictSensation.changeLeft(p) == 0, "Cleared");
        h.succeed();
    }

    /** The threads between creatures, and one of them read. */
    private static void pry(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Husk hunter = husk(h, 1.5, 2.5), prey = husk(h, 0.5, 2.5);
        hunter.setTarget(prey);                                 // (the test world is peaceful: nothing can hunt a player)
        var calf = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 1.5));
        calf.setBaby(true);
        var cow = h.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(2.5, 1, 2.5));
        face(p, hunter);
        h.assertTrue(cast(p, EternalEdict.PRYING, "pry_into_fate") == AbilityWheel.Result.DONE, "Pried");
        h.assertTrue(FateThreads.count(p, hunter) == 1, "A thread of the enemies in view");
        var ties = EternalEdictPrying.see(p, h.getLevel());
        h.assertTrue(ties.stream().anyMatch(t -> t.a() == hunter && t.b() == prey && t.name().equals("hunts")), "It hunts: " + ties);
        h.assertTrue(ties.stream().anyMatch(t -> t.a() == calf && t.b() == cow && t.name().equals("kin")), "Kin: " + ties);
        h.assertTrue(ties.size() <= EternalEdictPrying.PRY_THREADS, "Not too many: " + ties.size());
        h.assertTrue(EternalEdictPrying.wants(p, hunter, h.getLevel()).startsWith("to kill"), "Wants: " + EternalEdictPrying.wants(p, hunter, h.getLevel()));
        h.assertTrue(EternalEdictPrying.next(p, hunter, h.getLevel()).startsWith("it strikes"), "Next: " + EternalEdictPrying.next(p, hunter, h.getLevel()));
        for (LivingEntity one : List.of(hunter, prey, calf, cow, p)) {
            for (String line : List.of(EternalEdictPrying.wants(p, one, h.getLevel()), EternalEdictPrying.why(p, one, h.getLevel()),
                    EternalEdictPrying.from(p, one, h.getLevel()), EternalEdictPrying.next(p, one, h.getLevel())))
                h.assertTrue(line.length() > 3, "Something to read about " + one);
        }
        h.assertTrue(cast(p, EternalEdict.PRYING, "read_one_thread") == AbilityWheel.Result.DONE && FateThreads.count(p, hunter) == 3,
                "Read, and two threads: " + FateThreads.count(p, hunter));
        h.succeed();
    }

    /** With threads held a blow misses for one of them; from Sequence 4 it lands on the attacker's neighbour, or itself. */
    private static void readAhead(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        ServerPlayer foe = foe(h);
        h.assertTrue(cast(p, EternalEdict.PRYING, "read_ahead") == AbilityWheel.Result.DONE && Prediction.active(p), "Read ahead");
        h.assertTrue(blow(foe, p, 2), "No thread, no miss");
        FateThreads.gather(p, foe, 2);
        float its = foe.getHealth();
        h.assertTrue(!blow(foe, p, 2) && FateThreads.count(p, foe) == 1 && foe.getHealth() == its, "It misses, and a thread is used");
        SoulCore.setSequence(p, 4);
        h.assertTrue(!blow(foe, p, 6) && FateThreads.count(p, foe) == 0, "The last one");
        Husk near = husk(h, 0.5, 2.5);
        FateThreads.gather(p, foe, 1);
        its = foe.getHealth();
        float neighbours = near.getHealth();
        h.assertTrue(!blow(foe, p, 6) && near.getHealth() < neighbours && foe.getHealth() == its, "It lands on its neighbour");
        EternalEdict.clearState(p);
        FateThreads.gather(p, foe, 1);
        h.assertTrue(!Prediction.active(p) && blow(foe, p, 2) && FateThreads.count(p, foe) == 1, "Cleared");
        h.succeed();
    }

    /** Each guess comes true by the thing it names, and settles the fate of the target; one at a time. */
    private static void foretell(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        ServerLevel sl = h.getLevel();
        for (String guess : List.of("strike", "run", "power", "bleed")) {
            Husk husk = husk(h, 1.5, 2.5), victim = husk(h, 0.5, 2.5);
            face(p, husk);
            h.assertTrue(cast(p, EternalEdict.PRYING, "foretell") == AbilityWheel.Result.FREE, "Paid for when something is said");
            EternalEdictPrying.foretell(p, husk, guess);
            h.assertTrue(cast(p, EternalEdict.PRYING, "foretell") == AbilityWheel.Result.REFUSED, "One at a time");
            EternalEdictPrying.await(p, sl);
            h.assertTrue(EternalEdictPrying.hasForetold(p), guess + " has not happened yet");
            switch (guess) {
                case "strike" -> blow(husk, victim, 2);
                case "run" -> husk.setPos(husk.getX(), husk.getY(), husk.getZ() + 11);
                case "power" -> EternalEdictPrying.usedPower(husk);
                default -> husk.setHealth(husk.getHealth() - husk.getMaxHealth() * 0.2f);
            }
            float before = husk.getHealth();
            EternalEdictPrying.await(p, sl);
            h.assertTrue(!EternalEdictPrying.hasForetold(p) && husk.getHealth() < before && Root.has(husk, RootRestriction.MOVE)
                    && FateThreads.count(p, husk) == 2, guess + ": its fate is settled, " + before + " to " + husk.getHealth());
            husk.discard();
            victim.discard();
        }
        Husk dying = husk(h, 1.5, 2.5);
        EternalEdictPrying.foretell(p, dying, "run");
        dying.kill(sl);
        EternalEdictPrying.await(p, sl);
        h.assertTrue(!EternalEdictPrying.hasForetold(p), "Dead: nobody will know");
        Husk calm = husk(h, 1.5, 2.5);
        EternalEdictPrying.foretell(p, calm, "strike");
        h.runAfterDelay(EternalEdictPrying.FORETELL_TICKS + 2, () -> {
            float health = calm.getHealth();
            EternalEdictPrying.await(p, sl);
            h.assertTrue(!EternalEdictPrying.hasForetold(p) && calm.getHealth() == health, "Wrong: nothing");
            h.succeed();
        });
    }

    /** No dreams, no phantoms, the count on the screen, hidden ones heard, danger felt once, and no steps. */
    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        for (Slumber.Kind kind : Slumber.Kind.values()) h.assertTrue(!Slumber.put(p, 40, kind), "No " + kind + " takes a Dreamless");
        h.assertTrue(Slumber.put(husk, 40, Slumber.Kind.SLEEP), "It takes a husk");
        Slumber.wake(husk);
        BeyonderMobs.make(husk, EternalEdict.PATHWAY, 9);
        h.assertTrue(!Slumber.put(husk, 40, Slumber.Kind.SLEEP), "But not one of this Pathway");
        Phantom phantom = h.spawnWithNoFreeWill(EntityTypes.PHANTOM, new Vec3(1.5, 2, 1.5));
        phantom.setTarget(husk);
        h.assertTrue(phantom.getTarget() == null, "Phantoms leave a Dreamless alone");
        phantom.discard();
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);

        FateThreads.gather(p, husk, 2);
        face(p, husk);
        EternalEdictPassives.showThreads(p, sl);
        h.assertTrue(EternalEdictPassives.threadsShown(p) == 2, "The count shows");
        p.setXRot(-90);
        EternalEdictPassives.showThreads(p, sl);
        h.assertTrue(EternalEdictPassives.threadsShown(p) == 0, "And hides");

        SoulCore.setSequence(p, 8);
        h.assertTrue(!EternalEdictPassives.hidden(p, sl).contains(husk), "It does not hide");
        husk.setInvisible(true);
        h.assertTrue(EternalEdictPassives.hidden(p, sl).contains(husk), "Heard though unseen");

        SoulCore.setSequence(p, 7);
        var creeper = h.spawnWithNoFreeWill(EntityTypes.CREEPER, new Vec3(0.5, 1, 1.5));
        creeper.setSwellDir(1);
        h.assertTrue(EternalEdictPassives.premonition(p, sl), "A burning fuse is felt");
        h.assertTrue(!EternalEdictPassives.premonition(p, sl), "Once");
        creeper.discard();

        h.assertTrue(!EternalEdictPassives.isMuted(p, GameEvent.STEP.value()), "Not mute yet");
        SoulCore.setSequence(p, 6);
        h.assertTrue(EternalEdictPassives.isMuted(p, GameEvent.STEP.value()) && !EternalEdictPassives.isMuted(p, GameEvent.BLOCK_DESTROY.value())
                && !EternalEdictPassives.isMuted(husk, GameEvent.STEP.value()), "A Mute's steps are not heard");
        h.succeed();
    }

    /** Every entry says what it does and has its picture. */
    private static void descriptions(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        for (AbilityWheel wheel : EternalEdict.WHEELS) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            for (AbilityWheel.Entry entry : wheel.entries()) {
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.key() + " has hover text");
                String path = "/assets/circle_of_inevitability/textures/gui/" + entry.icon() + ".png";
                h.assertTrue(EternalEdictGameTests.class.getResource(path) != null, entry.key() + " has an icon: " + path);
            }
        }
        h.succeed();
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.FateWeave.Weave;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** The Loom, the Web, Woven Past and A New Fate of the Eternal Edict Pathway, and combat/FateWeave. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class EternalEdictLoomGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_weave", () -> EternalEdictLoomGameTests::weave);
        FUNCTIONS.register("blade_of_fate_weave_events", () -> EternalEdictLoomGameTests::events);
        FUNCTIONS.register("blade_of_fate_weave_checks", () -> EternalEdictLoomGameTests::checks);
        FUNCTIONS.register("blade_of_fate_weave_harm", () -> EternalEdictLoomGameTests::harm);
        FUNCTIONS.register("blade_of_fate_weave_help", () -> EternalEdictLoomGameTests::help);
        FUNCTIONS.register("blade_of_fate_loom", () -> EternalEdictLoomGameTests::loom);
        FUNCTIONS.register("blade_of_fate_web", () -> EternalEdictLoomGameTests::web);
        FUNCTIONS.register("blade_of_fate_woven_past", () -> EternalEdictLoomGameTests::wovenPast);
        FUNCTIONS.register("blade_of_fate_new_fates", () -> EternalEdictLoomGameTests::newFates);
    }

    private EternalEdictLoomGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        clean(p);
        h.addCleanup(ok -> {
            clean(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static void clean(ServerPlayer p) {
        EternalEdict.clearState(p);
        EternalEdictLoom.forget(p);
        FateWeave.byWeaver(p).forEach(FateWeave::unpick);
        FateWeave.clear(p);
        FateThreads.drop(p);
        FortuneBars.clear(p);
        DeathWard.disarm(p);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    /** A husk with nothing on its mind and nothing in its hands, strong enough to live through a test. */
    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, 100, 100);
        husk.setOnGround(true);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return EternalEdict.EDICT.cast(p, EternalEdict.EDICT.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static final String NOTHING = "test_nothing";

    /** A Then that only counts, so that a test of a When changes nothing else. */
    private static Weave counting(LivingEntity weaver, LivingEntity target, String when) {
        if (FateWeave.then(NOTHING) == null) FateWeave.addThen(new FateWeave.Then(NOTHING, "nothing happens", "nothing happens", "", "", 1, false, 0, h -> true));
        return FateWeave.on(target).by(weaver).when(when).then(NOTHING).lay();
    }

    private static void hit(LivingEntity attacker, LivingEntity victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), attacker instanceof ServerPlayer one ? victim.damageSources().playerAttack(one)
                : victim.damageSources().mobAttack(attacker), amount);
    }

    private static void weave(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Husk husk = husk(h, 1.5, 2.5);
        List<Object> heard = new ArrayList<>();
        FateWeave.addWhen(new FateWeave.When("test_told", "{it} is told", "I am told", "", "", 1, null));
        counting(p, husk, "test_told");
        FateWeave.clear(husk);
        Weave weave = FateWeave.on(husk).by(p).when("test_told").then(NOTHING).times(2).every(5).onTrue(x -> heard.add(x.target)).onEnd(heard::add).lay();
        h.assertTrue(weave != null && FateWeave.count(husk) == 1 && FateWeave.byWeaver(p).equals(List.of(weave)) && weave.timesLeft() == 2, "Woven");
        h.assertTrue(FateWeave.tell(husk, "test_told", null) && !FateWeave.tell(husk, "test_told", null) && weave.cameTrue() == 1, "Once, and not again at once");

        Weave same = counting(p, husk, "test_told");
        h.assertTrue(weave.isOver() && FateWeave.of(husk).equals(List.of(same)) && heard.equals(List.of(husk, FateWeave.End.UNPICKED)), "The same again replaces it: " + heard);
        h.assertTrue(FateWeave.unpick(same) && !FateWeave.unpick(same) && FateWeave.count(husk) == 0, "Unpicked once");

        husk.setHealth(20);
        Weave loop = FateWeave.on(husk).by(p).when("healed").then("heal").times(0).lay();
        husk.heal(1);
        h.assertTrue(loop.cameTrue() == 1 && husk.getHealth() >= 60 && loop.timesLeft() == -1, "What it does does not make it happen again: " + husk.getHealth());

        Husk weaver = husk(h, 0.5, 2.5);
        Weave orphan = counting(weaver, husk, "test_told");
        weaver.discard();
        h.assertTrue(!FateWeave.tell(husk, "test_told", null) && !orphan.isOver(), "Nothing comes true without its weaver, for a while");

        FateWeave.addWhen(new FateWeave.When(FateWeave.DIES, "{it} dies", null, "", "", 1, null));
        Weave last = counting(p, husk, FateWeave.DIES);
        hit(p, husk, 10000);
        h.assertTrue(last.cameTrue() == 1 && loop.isOver() && FateWeave.count(husk) == 0, "Its death is heard, and ends all of it");
        h.assertTrue(counting(p, husk, "test_told") == null, "The dead have no fate");

        FateWeave.When strikes = FateWeave.when("strikes_me"), half = FateWeave.when("half"), time = FateWeave.when("time");
        FateWeave.Then sky = FateWeave.then("sky"), heal = FateWeave.then("heal");
        String text = FateWeave.sentence(strikes, sky, "the Husk", false, false);
        h.assertTrue(text.equals("When the Husk strikes me, the sky falls on it."), text);
        text = FateWeave.sentence(half, heal, "You", true, true);
        h.assertTrue(text.equals("When I fall below half health, I am healed."), text);
        text = FateWeave.sentence(time, FateWeave.then("disarm"), "Steve", false, true);
        h.assertTrue(text.equals("When ten seconds pass, Steve's weapon slips."), text);
        h.succeed();
    }

    private static void events(GameTestHelper h) {
        ServerPlayer p = player(h, 3), foe = player(h, 9);
        Vec3 there = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        foe.setPos(there.x, there.y, there.z);
        Husk husk = husk(h, 1.5, 2.5), prey = husk(h, 0.5, 2.5), witness = husk(h, 2.5, 2.5);
        Weave me = counting(p, foe, "strikes_me"), anyone = counting(p, husk, "strikes"), power = counting(p, husk, "power"), healed = counting(p, husk, "healed");
        Weave jumps = counting(p, husk, "jumps"), kills = counting(p, husk, "kills"), near = counting(p, witness, "death_near");
        hit(foe, husk, 1);
        h.assertTrue(me.cameTrue() == 0, "It struck someone else");
        hit(foe, p, 1);
        h.assertTrue(me.cameTrue() == 1, "It strikes me");
        hit(husk, prey, 1);
        h.assertTrue(anyone.cameTrue() == 1 && kills.cameTrue() == 0, "It strikes anyone");
        husk.gameEvent(GameEvent.PROJECTILE_SHOOT);
        h.assertTrue(power.cameTrue() == 1, "It shoots");
        husk.setHealth(50);
        husk.heal(5);
        h.assertTrue(healed.cameTrue() == 1, "It is healed");
        husk.jumpFromGround();
        h.assertTrue(jumps.cameTrue() == 1, "It jumps");
        hit(husk, prey, 10000);
        h.assertTrue(kills.cameTrue() == 1 && near.cameTrue() == 1, "It kills, and something died near the other");
        h.succeed();
    }

    private static void checks(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ServerLevel sl = h.getLevel();
        // each its own husk: what one of them does is not seen on another
        Husk weak = husk(h, 0.5, 2.5), looker = husk(h, 1.5, 2.5), wet = husk(h, 2.5, 2.5), sunny = husk(h, 0.5, 1.5), dark = husk(h, 1.5, 1.5), quiet = husk(h, 2.5, 1.5), runner = husk(h, 1.5, 2.5);
        Spells.faceNow(looker, looker.getEyePosition().add(0, 0, 10));
        Weave half = counting(p, weak, "half"), looks = counting(p, looker, "looks"), water = counting(p, wet, "water"), sun = counting(p, sunny, "sun");
        Weave night = counting(p, dark, "night"), still = counting(p, quiet, "still"), time = counting(p, quiet, "time"), runs = counting(p, runner, "runs");
        boolean wasNight = sl.isDarkOutside(), rains = wet.isInWaterOrRain();
        BlockPos pool = new BlockPos(2, 1, 2);
        h.runAfterDelay(12, () -> {
            h.assertTrue(half.cameTrue() == 0 && looks.cameTrue() == 0 && still.cameTrue() == 0 && time.cameTrue() == 0 && runs.cameTrue() == 0
                    && night.cameTrue() == 0 && (rains || water.cameTrue() == 0), "Nothing yet");
            weak.setHealth(40);
            Spells.faceNow(looker, p.getEyePosition());
            Nocturnality.forceDay(sl, sunny.position(), 1, 60);
            Nocturnality.forceNight(dark, 60);
            runner.setPos(runner.position().add(0, 0, 4));
            TestKit.setBlock(h, pool, Blocks.WATER.defaultBlockState());
        });
        h.runAfterDelay(20, () -> TestKit.setBlock(h, pool, Blocks.AIR.defaultBlockState()));
        h.runAfterDelay(45, () -> {
            h.assertTrue(half.cameTrue() == 1, "Below half");
            h.assertTrue(looks.cameTrue() == 1, "It looks at me");
            h.assertTrue(water.cameTrue() == 1, "It is wet");
            h.assertTrue(sun.cameTrue() == 1, "The sun shines on it");
            h.assertTrue(wasNight || night.cameTrue() == 1, "Night fell");
            h.assertTrue(runs.cameTrue() == 1, "It ran");
            h.assertTrue(still.cameTrue() == 0, "Not for long enough yet");
        });
        h.runAfterDelay(80, () -> h.assertTrue(still.cameTrue() == 1 && time.cameTrue() == 0, "It stood still"));
        h.runAfterDelay(225, () -> {
            h.assertTrue(time.cameTrue() == 1 && time.isOver(), "Ten seconds have passed");
            h.succeed();
        });
    }

    /** Lays it and lets it come true at once. */
    private static boolean now(LivingEntity weaver, LivingEntity target, String then) {
        Weave weave = FateWeave.on(target).by(weaver).when("kills").then(then).lay();
        FateWeave.tell(target, "kills", null);
        boolean came = weave != null && weave.cameTrue() == 1;
        if (weave != null) FateWeave.unpick(weave);
        return came;
    }

    private static void harm(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk target = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        TestKit.health(target, 140, 140);

        h.assertTrue(now(p, target, "ground") && target.getHealth() < 100 && (Burial.isBuried(target) || Root.has(target, RootRestriction.MOVE)), "The ground takes it");
        Burial.release(target);
        Root.remove(target);
        target.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        h.assertTrue(now(p, target, "disarm") && target.getMainHandItem().isEmpty(), "Its weapon slips");
        h.assertTrue(now(p, target, "self") && Betrayal.weaponCharges(target) == 3, "Its next blows are its own");
        Betrayal.weapon(target, 0, 1);

        target.setHealth(140);
        FateWeave.on(target).by(p).when("strikes").then("self").lay();
        hit(target, other, 10);
        h.assertTrue(other.getHealth() == 100 && target.getHealth() < 100, "Its blow turns back: " + other.getHealth() + ", " + target.getHealth());

        target.setHealth(140);
        h.assertTrue(now(p, target, "backfire") && AbilityLock.isLocked(target) && target.getHealth() < 100, "Its power fails");
        AbilityLock.lift(target);
        h.assertTrue(now(p, target, "sleep") && Slumber.isAsleep(target), "It sleeps");
        Slumber.wake(target);
        h.assertTrue(now(p, target, "fear") && Fear.isAfraid(target), "It is afraid");
        Fear.end(target);
        target.setHealth(140);
        h.assertTrue(now(p, target, "wound") && Bleeding.isBleeding(target) && Vulnerable.extra(target) > 0.2f, "A wound opens");
        Bleeding.remove(target);
        Vulnerable.remove(target);
        double reach = FateWeave.ALLIES;
        FateWeave.ALLIES = 2;                                   // not the creatures of the tests beside this one
        boolean turned = now(p, target, "betray");
        FateWeave.ALLIES = reach;
        h.assertTrue(turned && Taunt.targetOf(other) == target, "Its allies turn");
        target.setHealth(140);
        Vec3 far = target.position().add(0, 0, 10);
        target.setPos(far.x, far.y, far.z);
        h.assertTrue(now(p, target, "brought") && (target.distanceTo(p) < 8 || target.getHealth() < 140), "It is brought, or suffers for it");

        target.setHealth(140);
        h.assertTrue(now(p, target, "heart") && target.getHealth() < 110 && target.getHealth() > 70, "Its heart stops: " + target.getHealth());
        TestKit.health(other, 2000, 10);
        h.assertTrue(now(p, other, "heart") && other.isAlive() && other.getHealth() < 10, "A boss does not die of it");
        TestKit.health(other, 100, 100);

        Husk under = husk(h, 1.5, 1.5);
        h.assertTrue(now(p, under, "sky") && under.getHealth() == 100, "The sky begins to fall");
        h.runAfterDelay(25, () -> {
            h.assertTrue(!under.isAlive() || under.getHealth() < 30, "And is there: " + under.getHealth() + " of " + under.getMaxHealth() + ", " + BeyonderMobs.pathway(under) + " " + under.getActiveEffects() + " " + under.position().subtract(p.position()));
            h.succeed();
        });
    }

    private static void help(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk friend = husk(h, 1.5, 2.5), enemy = husk(h, 0.5, 2.5);
        h.assertTrue(Marionette.control(friend, p, 400) && Spells.isFriend(p, friend), "A friend");
        friend.setHealth(20);
        h.assertTrue(now(p, friend, "heal") && friend.getHealth() >= 50, "Healed: " + friend.getHealth());
        h.assertTrue(now(p, friend, "live") && DeathWard.isArmed(friend) && !now(p, friend, "live"), "It does not die; another ward is not thrown away");
        friend.invulnerableTime = 0;
        friend.hurt(h.getLevel().damageSources().generic(), 500);
        h.assertTrue(friend.isAlive(), "Indeed not");
        h.assertTrue(now(p, friend, "luck") && FortuneBars.get(friend, FortuneBars.Bar.FORTUNE) > 0, "Good luck");
        h.assertTrue(now(p, friend, "shield") && friend.getAbsorptionAmount() > 0, "A shield");
        Vec3 stood = friend.position();
        boolean stepped = now(p, friend, "step");
        h.assertTrue(stepped == friend.position().distanceTo(stood) > 0.9, "It steps away, or stays and waits");

        Weave stumble = FateWeave.on(friend).by(p).when("strikes").then("stumble").lay();
        FateWeave.tell(friend, "strikes", friend);
        h.assertTrue(stumble.cameTrue() == 0, "Nobody did it");
        FateWeave.unpick(stumble);
        stumble = FateWeave.on(friend).by(p).when("kills").then("stumble").lay();
        FateWeave.tell(friend, "kills", enemy);
        h.assertTrue(stumble.cameTrue() == 1 && Root.has(enemy, RootRestriction.MOVE) && enemy.getHealth() < 100, "Whoever did it stumbles");
        h.succeed();
    }

    private static void loom(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(EternalEdictLoom.fates(p, h.getLevel()).equals(List.of(husk, p)), "The enemy looked at, and they themselves");
        h.assertTrue(cast(p, "the_loom") == AbilityWheel.Result.FREE, "It opens");
        float before = SoulCore.getSpirituality(p);
        EternalEdictLoom.woven(p, 0, "strikes_me", "disarm");
        h.assertTrue(FateWeave.count(husk) == 1 && EternalEdictLoom.held(p).size() == 1 && SoulCore.getSpirituality(p) <= before, "Woven");
        h.assertTrue(EternalEdictLoom.held(p).getFirst().sentence().equals("When the Husk strikes me, its weapon slips."), EternalEdictLoom.held(p).getFirst().sentence());
        EternalEdictLoom.woven(p, 0, "kills", "disarm");
        h.assertTrue(FateWeave.count(husk) == 1, "The screen is closed: nothing more is taken from it");

        for (String[] no : new String[][]{{"kills", "heart"}, {"kills", "heal"}, {"nonsense", "sky"}, {"kills", "nonsense"}})
            h.assertTrue(!EternalEdictLoom.weave(p, husk, no[0], no[1]), "Refused: " + String.join(", ", no));
        h.assertTrue(!EternalEdictLoom.weave(p, p, "strikes_me", "heal") && !EternalEdictLoom.weave(p, p, "kills", "sky"), "Not of oneself");
        cast(p, "the_loom");
        EternalEdictLoom.woven(p, 99, "kills", "disarm");
        cast(p, "the_loom");
        EternalEdictLoom.woven(p, -1, "kills", "disarm");
        h.assertTrue(EternalEdictLoom.held(p).size() == 1 && MaxHealthDrain.drained(p, EternalEdictLoom.BACKLASH_ID) == 0, "Nor for nobody");

        float full = p.getMaxHealth();
        h.assertTrue(EternalEdictLoom.weave(p, husk, "time", "sky") && MaxHealthDrain.drained(p, EternalEdictLoom.BACKLASH_ID) > 0, "Too great: it strikes back");
        h.assertTrue(Math.abs(p.getMaxHealth() - full * 0.85f) < 0.1f, "15%: " + p.getMaxHealth());
        net.lukario.circleofinevitability.combat.Timers.clear(p, "blade_of_fate_backlash");
        p.tickCount = 0;
        EternalEdictLoom.tick(p, h.getLevel());
        h.assertTrue(p.getMaxHealth() == full, "And it passes");

        h.assertTrue(EternalEdictLoom.held(p).size() == 2, "Two so far: " + EternalEdictLoom.held(p).stream().map(EternalEdictLoom.Held::sentence).toList());
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);      // three great weaves are more than one Sequence 3 can pay at once
        h.assertTrue(EternalEdictLoom.weave(p, p, "half", "heal"), "Of oneself: " + EternalEdictLoom.wrong(p, p, FateWeave.when("half"), FateWeave.then("heal")));
        h.assertTrue(!EternalEdictLoom.weave(p, husk, "kills", "disarm"), "Three at once at Sequence 3");
        EternalEdictLoom.unpicked(p, EternalEdictLoom.held(p).getFirst().id());
        h.assertTrue(EternalEdictLoom.held(p).size() == 3, "Only from the open screen");
        cast(p, "the_loom");
        EternalEdictLoom.unpicked(p, UUID.randomUUID());
        EternalEdictLoom.unpicked(p, EternalEdictLoom.held(p).getFirst().id());
        h.assertTrue(EternalEdictLoom.held(p).size() == 2, "Unpicked: " + EternalEdictLoom.held(p).size());
        EternalEdictLoom.closed(p);

        Vec3 far = p.position().add(0, 0, 90);
        husk.setPos(far.x, far.y, far.z);
        h.assertTrue(!EternalEdictLoom.weave(p, husk, "kills", "disarm"), "Out of reach");
        FateThreads.gather(p, husk, 5);
        h.assertTrue(EternalEdictLoom.weave(p, husk, "kills", "disarm"), "But not when a thread is held");
        Weave held = FateWeave.of(husk).getLast();
        h.assertTrue(held.strength() > 1.4f && held.ticksLeft() > 3400, "Five threads: stronger and longer, " + held.strength() + ", " + held.ticksLeft());
        EternalEdict.clearState(p);
        h.assertTrue(EternalEdictLoom.held(p).size() == 3, "A relog does not unravel it");
        h.assertTrue(EternalEdictLoom.slots(0) == 9 && EternalEdictLoom.times(0) == 0 && EternalEdictLoom.times(3) == 1, "More with every Sequence");
        for (FateWeave.When when : FateWeave.whens()) for (FateWeave.Then then : FateWeave.thens()) {
            int price = EternalEdictLoom.price(when, then, false);
            h.assertTrue(price >= 20000 && price <= 45000, when.id() + ", " + then.id() + ": " + price);
        }
        h.succeed();
    }

    private static void web(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Husk one = husk(h, 0.5, 2.5), two = husk(h, 1.5, 2.5), late = husk(h, 2.5, 2.5);
        late.setInvisible(true);
        net.lukario.circleofinevitability.status.Unnoticed.hide(late, 200);
        h.assertTrue(cast(p, "the_web") == AbilityWheel.Result.DONE, "The web is laid");
        List<LivingEntity> caught = EternalEdictLoom.web(p);
        h.assertTrue(caught.contains(one) && caught.contains(two) && !caught.contains(late) && !caught.contains(p), "All that can be found");
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        // (other tests' creatures may hang in it too: a When that does not come, and it is unpicked at once)
        h.assertTrue(EternalEdictLoom.weave(p, one, "kills", "disarm"), "One weave");
        h.assertTrue(FateWeave.count(one) == 1 && FateWeave.count(two) == 1 && FateWeave.count(late) == 0 && EternalEdictLoom.held(p).size() == 1, "On all of them, counted once");
        h.assertTrue(EternalEdictLoom.web(p).isEmpty(), "The web is used up");
        EternalEdictLoom.held(p).getFirst().left().forEach(FateWeave::unpick);
        h.assertTrue(FateWeave.count(two) == 0 && EternalEdictLoom.held(p).isEmpty(), "And unpicked as one");
        h.succeed();
    }

    private static void wovenPast(GameTestHelper h) {
        ServerPlayer p = player(h, 2), foe = player(h, 9);
        Vec3 there = h.absoluteVec(new Vec3(2.5, 1, 1.5));
        foe.setPos(there.x, there.y, there.z);
        Husk husk = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        h.assertTrue(EternalEdictPast.remember(p, husk, "wounded") != null && husk.getMaxHealth() == 75 && husk.getHealth() == 75, "Wounded long ago: " + husk.getHealth());
        h.assertTrue(EternalEdictPast.remember(p, husk, "lost") == null, "One false memory at a time");
        EternalEdictPast.release(husk);
        h.assertTrue(husk.getMaxHealth() == 100 && EternalEdictPast.remembers(husk) == null, "And then it is itself again");
        husk.setHealth(100);

        h.assertTrue(EternalEdictPast.remember(p, husk, "unlearnt") != null && AbilityLock.isLocked(husk), "Never learnt it");
        EternalEdictPast.release(husk);
        AbilityLock.lift(husk);
        h.assertTrue(EternalEdictPast.remember(p, husk, "feared") != null && Fear.isAfraid(husk), "Always feared you");
        EternalEdictPast.release(husk);
        Fear.end(husk);
        h.assertTrue(EternalEdictPast.remember(p, husk, "lost") != null && Falter.chance(husk) >= 0.5f, "Lost someone dear");
        EternalEdictPast.release(husk);
        Madness.clear(husk);
        h.assertTrue(Falter.chance(husk) == 0, "No more");
        h.assertTrue(EternalEdictPast.remember(p, husk, "friend") != null && Marionette.isMarionetteOf(husk, p), "You were friends");
        h.assertTrue(Marionette.ticksLeft(husk) > EternalEdictPast.ticks(p, husk, EternalEdictPast.allPasts().stream().filter(past -> past.id().equals("friend")).findFirst().orElseThrow()),
                "Its strings outlast the friendship: if they ran out first it would fall dead");
        EternalEdictPast.release(husk);
        h.assertTrue(!Marionette.isMarionette(husk), "Were you?");

        EternalEdictPast.Memory memory = EternalEdictPast.remember(p, foe, "friend");
        h.assertTrue(memory != null && memory.ticks <= 600 && !memory.serves, "A player only spares you");
        p.setHealth(p.getMaxHealth());
        hit(foe, p, 5);
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "No blow of theirs lands");
        hit(p, foe, 1);
        h.assertTrue(EternalEdictPast.remembers(foe) == null, "Until you strike them");

        other.setHealth(10);
        double speed = other.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(EternalEdictPast.remember(p, other, "rested") != null && other.getHealth() >= 50 && other.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "Rested well");
        EternalEdictPast.release(other);
        h.assertTrue(other.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "Its own step again");
        float plain = harmOf(husk, other, 20);
        EternalEdictPast.remember(p, husk, "trained");
        h.assertTrue(harmOf(husk, other, 20) > plain * 1.2f, "Trained for this");
        EternalEdictPast.release(husk);
        EternalEdictPast.remember(p, other, "survived");
        h.assertTrue(harmOf(husk, other, 20) < plain * 0.8f, "Survived worse");
        EternalEdictPast.release(other);

        face(p, husk);
        h.assertTrue(cast(p, "woven_past") == AbilityWheel.Result.FREE && AbilityList.openFor(p).rows().size() == 5, "Five pasts for an enemy");
        h.assertTrue(AbilityList.handleChoice(p, "blade_of_fate_past", List.of(0)) && "wounded".equals(EternalEdictPast.remembers(husk)), "Chosen");
        h.assertTrue(cast(p, "woven_past") == AbilityWheel.Result.REFUSED, "Not a second one");
        EternalEdictPast.release(husk);
        p.setXRot(-90);
        h.assertTrue(cast(p, "woven_past") == AbilityWheel.Result.FREE && AbilityList.openFor(p).rows().size() == 3, "Three for oneself");
        AbilityList.handleChoice(p, "blade_of_fate_past", List.of());
        h.succeed();
    }

    /** What a blow takes from someone at 100 health. */
    private static float harmOf(LivingEntity attacker, LivingEntity victim, float amount) {
        victim.setHealth(victim.getMaxHealth());
        hit(attacker, victim, amount);
        return victim.getMaxHealth() - victim.getHealth();
    }

    private static void newFates(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Husk one = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        double speed = one.getAttributeValue(Attributes.MOVEMENT_SPEED), scale = one.getScale(), push = one.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        h.assertTrue(EternalEdictPast.allFates().size() == 12, "Twelve of them");
        for (String fate : EternalEdictPast.allFates()) {
            EternalEdictPast.take(one, fate);
            h.assertTrue(fate.equals(EternalEdictPast.lives(one)), fate + " begins");
            EternalEdictPast.endFate(one);
            h.assertTrue(EternalEdictPast.lives(one) == null && one.getMaxHealth() == 100 && one.getHealth() <= 100 && one.getScale() == scale
                    && one.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed && one.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == push, fate + " ends, and nothing of it is left");
        }
        float plain = harmOf(one, other, 20);
        EternalEdictPast.take(other, "mountain");
        h.assertTrue(harmOf(one, other, 20) < plain * 0.6f, "The Mountain takes half");
        EternalEdictPast.take(other, "giant");
        h.assertTrue("giant".equals(EternalEdictPast.lives(other)) && other.getMaxHealth() == 140 && other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == push, "One after the other, not both");
        EternalEdictPast.endFate(other);
        one.setHealth(50);
        EternalEdictPast.take(one, "beggar");
        hit(one, other, 20);
        h.assertTrue(one.getHealth() > 50, "The Beggar is fed");
        EternalEdictPast.endFate(one);

        p.setXRot(-90);
        h.assertTrue(cast(p, "a_new_fate") == AbilityWheel.Result.FREE, "Three futures");
        List<AbilityList.Row> rows = AbilityList.openFor(p).rows();
        h.assertTrue(rows.size() == 3 && new HashSet<>(rows.stream().map(AbilityList.Row::name).toList()).size() == 3, "Three different ones");
        AbilityList.handleChoice(p, "blade_of_fate_new_fate", List.of());
        h.assertTrue(EternalEdictPast.lives(p) == null, "Closing takes none");
        cast(p, "a_new_fate");
        h.assertTrue(AbilityList.openFor(p).rows().equals(rows), "And does not shuffle them");
        EternalEdictPast.draw(p, one, h.getLevel());
        h.assertTrue(EternalEdictPast.draw(p, p, h.getLevel()).stream().map(fate -> fate.name).toList().equals(rows.stream().map(AbilityList.Row::name).toList()), "Nor does a look at someone else");
        h.assertTrue(AbilityList.handleChoice(p, "blade_of_fate_new_fate", List.of(1)) && EternalEdictPast.fateNamed(EternalEdictPast.lives(p)).name.equals(rows.get(1).name()), "Taken");
        EternalEdict.clearState(p);
        h.assertTrue(EternalEdictPast.lives(p) == null, "Over");

        other.discard();
        one.setHealth(100);
        EternalEdictPast.take(p, "storm");
        h.runAfterDelay(75, () -> {
            h.assertTrue(one.getHealth() < 70, "The Storm strikes the nearest: " + one.getHealth());
            EternalEdictPast.endFate(p);
            h.succeed();
        });
    }
}

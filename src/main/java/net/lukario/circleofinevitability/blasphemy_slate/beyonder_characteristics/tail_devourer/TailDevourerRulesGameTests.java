package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Absence;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Key 7 of the Tail Devourer Pathway: rules and concepts of the world, eaten and served back. Taken from one alone, so that no other test loses them. */
public final class TailDevourerRulesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_rule_morsel", () -> TailDevourerRulesGameTests::morsel);
        FUNCTIONS.register("tail_devourer_rule_digested", () -> TailDevourerRulesGameTests::digested);
        FUNCTIONS.register("tail_devourer_rule_blows", () -> TailDevourerRulesGameTests::blows);
        FUNCTIONS.register("tail_devourer_rule_healing", () -> TailDevourerRulesGameTests::healing);
        FUNCTIONS.register("tail_devourer_rule_place", () -> TailDevourerRulesGameTests::place);
        FUNCTIONS.register("tail_devourer_rule_edges_served", () -> TailDevourerRulesGameTests::edgesServed);
        FUNCTIONS.register("tail_devourer_concept_spirit", () -> TailDevourerRulesGameTests::spirit);
        FUNCTIONS.register("tail_devourer_concept_good_evil", () -> TailDevourerRulesGameTests::goodEvil);
        FUNCTIONS.register("tail_devourer_concept_consciousness", () -> TailDevourerRulesGameTests::consciousness);
        FUNCTIONS.register("tail_devourer_rule_floats", () -> TailDevourerRulesGameTests::floats);
        FUNCTIONS.register("tail_devourer_rule_mob", () -> TailDevourerRulesGameTests::mobEats);
    }

    private TailDevourerRulesGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        EatenRules.area = 4;                                                    // what one test serves must not land in the next
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getFoodData().setFoodLevel(10);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        h.addCleanup(ok -> {
            TailDevourer.clearState(p);
            Stomach.empty(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        return player(h, TailDevourer.PATHWAY, sequence, 1.5, 0.5);
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double x, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        mob.setHealth(100);
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.01;
    }

    private static boolean eat(ServerPlayer p, String rule, Mob from) {
        return TailDevourerRules.eat(p, (ServerLevel) p.level(), rule, from.position(), from);
    }

    /** It lies in the Stomach while it is gone. Served, or let go, the world has it back. */
    private static void morsel(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(TailDevourerRules.ALL.size() == 16 && TailDevourerRules.length(p, false) == 1200 && TailDevourerRules.length(p, true) == 2400, "Sixteen, a minute, two from one alone");
        h.assertTrue(eat(p, "gravity", husk), "Eaten");
        h.assertFalse(eat(p, "gravity", husk), "Not twice");
        h.assertTrue(Stomach.of(p).size() == 1 && Stomach.of(p).getFirst().kind == Morsels.RULE, "It lies in the Stomach");
        h.assertTrue(TailDevourerRules.serve(p, sl, "gravity", husk, husk.position()), "Served");
        h.assertTrue(Stomach.of(p).isEmpty() && !EatenRules.GRAVITY.isMissing(husk), "The world has it back");
        h.assertTrue(husk.getHealth() < 60, "Slammed down: " + husk.getHealth());
        h.assertTrue(eat(p, "light", husk) && EatenRules.LIGHT.isMissing(husk), "Another one");
        Stomach.empty(p);
        h.assertFalse(EatenRules.LIGHT.isMissing(husk), "Emptied, it is back");
        h.succeed();
    }

    /** Digested, it stays away twice as long, and cannot be served any more. */
    private static void digested(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(eat(p, "edges", husk), "Eaten");
        Absence gone = Absence.find(EatenRules.EDGES.law, p);
        h.assertTrue(gone.ticksLeft() == 4800, "2 minutes, twice for one alone: " + gone.ticksLeft());
        Stomach.digest(p, sl, Stomach.of(p).getFirst());
        h.assertTrue(gone.ticksLeft() == 9600 && EatenRules.EDGES.isMissing(husk), "Twice as long: " + gone.ticksLeft());
        h.assertFalse(TailDevourerRules.serve(p, sl, "edges", husk, husk.position()), "Nothing left to serve");
        h.succeed();
    }

    /** Fire, lightning and edges for one who has lost them, armour for one who relied on it. */
    private static void blows(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        ServerLevel sl = h.getLevel();
        Mob pillager = mob(h, EntityTypes.PILLAGER, 1.5, 2.5), husk = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        eat(p, "fire", pillager);
        pillager.hurtServer(sl, sl.damageSources().inFire(), 10);
        h.assertTrue(near(pillager.getHealth(), 100), "Fire does not burn it");
        eat(p, "disaster", pillager);
        pillager.hurtServer(sl, sl.damageSources().lightningBolt(), 10);
        h.assertTrue(near(pillager.getHealth(), 100), "No storm");
        eat(p, "edges", pillager);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        husk.hurtServer(sl, sl.damageSources().mobAttack(pillager), 20);
        h.assertTrue(near(husk.getHealth(), 95), "A quarter: " + husk.getHealth());
        Mob other = mob(h, EntityTypes.HUSK, 2.5, 2.5);
        other.getAttribute(Attributes.ARMOR).setBaseValue(20);
        eat(p, "armour", other);
        other.hurtServer(sl, sl.damageSources().mobAttack(husk), 10);
        h.assertTrue(near(other.getHealth(), 90), "Its armour counts for nothing: " + other.getHealth());
        h.succeed();
    }

    /** Nothing heals it, not even health that is simply set. Served, its eater is whole. */
    private static void healing(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        husk.setHealth(50);
        p.setHealth(10);
        eat(p, "healing", husk);
        husk.heal(20);
        h.assertTrue(near(husk.getHealth(), 50), "Not healed");
        h.runAfterDelay(5, () -> husk.setHealth(80));
        h.runAfterDelay(10, () -> {
            h.assertTrue(near(husk.getHealth(), 50), "Nor put back up: " + husk.getHealth());
            h.assertTrue(TailDevourerRules.serve(p, h.getLevel(), "healing", null, p.position()), "Served");
            h.assertTrue(p.getMaxHealth() >= 100 && near(p.getHealth(), p.getMaxHealth()), "Whole again: " + p.getHealth() + " of " + p.getMaxHealth());
            h.succeed();
        });
    }

    /** In a place: gone for an enemy inside, not for its eater, and not outside. */
    private static void place(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 1.5);
        Vec3 was = husk.position();
        Absence passage = TailDevourerRules.take(p, sl, "passage", was, 1.8, null, 100), light = TailDevourerRules.take(p, sl, "light", was, 1.8, null, 100);
        h.assertTrue(passage.holds(husk) && !passage.holds(p), "Its eater keeps it");
        h.assertFalse(Teleport.of(husk).ignoringTeleportRoots().go(sl, was.add(0, 0, 1)), "Here leads nowhere");
        h.assertTrue(Nocturnality.skyAt(sl, was, husk) == Nocturnality.Sky.DARK && Nocturnality.skyAt(sl, was, p) != Nocturnality.Sky.DARK, "Dark for it alone");
        light.end();
        passage.end();
        h.assertTrue(Teleport.of(husk).ignoringTeleportRoots().go(sl, was.add(0, 0, 1)), "And it leads there again");
        h.succeed();
    }

    /** Five blows through any armour, then no more. */
    private static void edgesServed(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        eat(p, "edges", husk);
        h.assertTrue(TailDevourerRules.serve(p, sl, "edges", husk, husk.position()) && EatenRules.blowsLeft(p) == 5, "Five");
        husk.hurtServer(sl, sl.damageSources().mobAttack(p), 10);
        h.runAfterDelay(2, () -> {
            h.assertTrue(husk.getHealth() <= 90.01 && EatenRules.blowsLeft(p) == 4, "Through it: " + husk.getHealth() + ", " + EatenRules.blowsLeft(p));
            h.succeed();
        });
    }

    /** No spirituality, and none that comes back. Served, its eater is full. */
    private static void spirit(GameTestHelper h) {
        ServerPlayer p = eater(h, 1), foe = player(h, "Sun", 5, 1.5, 2.5);
        TailDevourerRules.eat(p, h.getLevel(), "spirit", foe.position(), foe);
        h.runAfterDelay(3, () -> {
            h.assertTrue(SoulCore.getSpirituality(foe) < 1, "Nothing left: " + SoulCore.getSpirituality(foe));
            SoulCore.setSpiritualityQuietly(p, 0);
            h.assertTrue(TailDevourerRules.serve(p, h.getLevel(), "spirit", null, p.position()), "Served");
            h.assertTrue(SoulCore.getSpirituality(p) >= Spells.maxSpiritualityOf(p) - 1, "Full again");
            h.succeed();
        });
    }

    /** What was bad for its eater lands on the enemy, who can have nothing good. */
    private static void goodEvil(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        Mob pillager = mob(h, EntityTypes.PILLAGER, 1.5, 2.5);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
        pillager.addEffect(new MobEffectInstance(MobEffects.SPEED, 400));
        h.assertTrue(eat(p, "good_evil", pillager), "Eaten");
        h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS) && !pillager.hasEffect(MobEffects.SPEED), "Both gone");
        h.assertFalse(pillager.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100)), "Nothing good takes");
        h.assertTrue(TailDevourerRules.serve(p, h.getLevel(), "good_evil", pillager, pillager.position()) && pillager.hasEffect(MobEffects.WEAKNESS), "It lands there");
        h.succeed();
    }

    /** It stands empty. Served, nothing holds its eater. */
    private static void consciousness(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(eat(p, "consciousness", husk) && Statue.isHeld(husk), "It stands empty");
        h.assertTrue(Root.scaledTicks(husk, RootRestriction.MOVE, 40) == 80, "Every hold lasts twice as long");
        Root.apply(p, 200, RootRestriction.MOVE);
        h.assertTrue(TailDevourerRules.serve(p, h.getLevel(), "consciousness", null, p.position()) && !Root.has(p, RootRestriction.MOVE), "Freed");
        Root.apply(p, 200, RootRestriction.MOVE);
        h.assertFalse(Root.has(p, RootRestriction.MOVE), "And cannot be held");
        h.succeed();
    }

    /** A player who hangs in the air has no weight, or the server would kick them for flying; and it comes back with the rule. */
    private static void floats(GameTestHelper h) {
        ServerPlayer p = eater(h, 2), foe = player(h, "Sun", 5, 1.5, 2.5);
        double weight = foe.getGravity();
        h.assertTrue(TailDevourerRules.eat(p, h.getLevel(), "gravity", foe.position(), foe), "Eaten");
        h.runAfterDelay(3, () -> {
            h.assertTrue(foe.getGravity() < 1.0E-5 && foe.getDeltaMovement().y > 0, "It floats: " + foe.getGravity());
            Stomach.empty(p);
            h.assertTrue(near(foe.getGravity(), weight), "It weighs again: " + foe.getGravity());
            h.succeed();
        });
    }

    /** A mob of the Pathway eats one as well. */
    private static void mobEats(GameTestHelper h) {
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 0.5);
        ServerPlayer foe = player(h, "Sun", 5, 1.5, 2.5);
        BeyonderMobs.make(husk, TailDevourer.PATHWAY, 2);
        h.assertTrue(TailDevourerRules.eat(husk, h.getLevel(), "healing", foe.position(), foe), "Eaten");
        foe.setHealth(40);
        foe.heal(20);
        h.assertTrue(near(foe.getHealth(), 40), "Nothing heals them");
        husk.discard();
        h.runAfterDelay(3, () -> {
            h.assertFalse(EatenRules.HEALING.isMissing(foe), "It dies with its eater");
            h.succeed();
        });
    }
}

package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Colonies;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Strain;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Living Sand (part 2 of The Last Hourglass): the API, the glass's own disease and a Second Law player's own Strain
 * through it, what a hit does and when it all ends. Run with -PonlyTests=last_hourglass_sand*.
 */
public final class LivingSandGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_sand_api", () -> LivingSandGameTests::api);
        FUNCTIONS.register("last_hourglass_sand_glass", () -> LivingSandGameTests::glass);
        FUNCTIONS.register("last_hourglass_sand_undead", () -> LivingSandGameTests::undead);
        FUNCTIONS.register("last_hourglass_sand_own", () -> LivingSandGameTests::own);
        FUNCTIONS.register("last_hourglass_sand_dormant", () -> LivingSandGameTests::dormant);
        FUNCTIONS.register("last_hourglass_sand_hits", () -> LivingSandGameTests::hits);
        FUNCTIONS.register("last_hourglass_sand_gone", () -> LivingSandGameTests::gone);
        FUNCTIONS.register("last_hourglass_sand_friend", () -> LivingSandGameTests::friend);
        FUNCTIONS.register("last_hourglass_sand_rules", () -> LivingSandGameTests::rules);
    }
    private LivingSandGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final BlockPos NEAR = new BlockPos(1, 1, 1), FAR = new BlockPos(1, 1, 2);

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, String pathway, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, "sand-test");
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, 9);
        h.addCleanup(ok -> {
            LivingSand.release(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    /** A plain creature with 100 health: no Beyonder, whatever the dice said. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, BlockPos at) {
        T mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, 100, 100);
        return mob;
    }

    private static Case infect(GameTestHelper h, ServerPlayer p, LivingEntity victim) {
        h.assertTrue(LivingSand.infect(p, victim), "It catches it");
        return LivingSand.caseOf(p, victim);
    }

    /** Whether anything of the Second Law Pathway was saved with this player. */
    private static boolean hasLeftovers(ServerPlayer p) {
        var saved = p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        return saved.contains("coi_second_law_strain") || saved.contains("coi_second_law_colonies");
    }

    private static List<String> traits(Case c) {
        return c.traits().stream().map(trait -> trait.id).toList();
    }

    // =========================
    // The tests
    // =========================

    private static final List<String> HEARD = new ArrayList<>();
    private static boolean listening;

    private static void api(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND);
        if (!listening) {
            listening = true;
            LivingSand.onInfected((player, victim) -> HEARD.add("ill " + player.getUUID() + victim.getUUID()));
            LivingSand.onSickDeath((player, victim, source) -> HEARD.add("dead " + player.getUUID() + victim.getUUID()));
        }
        Mob near = mob(h, EntityTypes.HUSK, NEAR), cow = mob(h, EntityTypes.COW, FAR);
        h.assertTrue(!LivingSand.isSick(p, near) && LivingSand.sick(p, 8).isEmpty() && !LivingSand.toCrisis(p, near), "Nobody is sick");
        Case c = infect(h, p, near);
        h.assertTrue(!LivingSand.infect(p, near), "Not twice");
        h.assertTrue(LivingSand.isSick(p, near) && !LivingSand.isSick(p, cow), "It is sick, the cow is not");
        infect(h, p, cow);
        h.assertTrue(LivingSand.sick(p, 8).equals(List.of(near, cow)), "Both are found, the nearest first");
        h.assertTrue(LivingSand.toCrisis(p, near) && c.stage() == Case.Stage.CRISIS && !LivingSand.toCrisis(p, near), "To Crisis, once");
        Spells.strike(p, near, 1000);
        String who = p.getUUID().toString() + near.getUUID();
        h.assertTrue(HEARD.stream().filter(("ill " + who)::equals).count() == 1, "Told of the infection once");
        h.assertTrue(HEARD.stream().filter(("dead " + who)::equals).count() == 1, "And of the death once");
        HEARD.removeIf(heard -> heard.contains(p.getUUID().toString()));
        h.succeed();
    }

    /** A bearer of no Pathway gives Living Sand, and nothing of it stays with them. */
    private static void glass(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND);
        Mob cow = mob(h, EntityTypes.COW, NEAR);
        Case c = infect(h, p, cow);
        h.assertTrue(c.isLent() && c.name().equals(LivingSand.GLASS_DISEASE), "The glass's own: " + c.name());
        h.assertTrue(traits(c).equals(List.of("fever", "sores", "cough", "delirium")), "Four symptoms, at Sequence 9 too: " + traits(c));
        h.assertTrue(TestKit.near(c.scale(), 1), "Full strength in the hand: " + c.scale());
        Strain.of(p).save(p);
        Cases.toCrisis(c);
        Spells.strike(p, cow, 1000);
        h.assertTrue(Colonies.of(p) == 0, "No Colonies, neither for the case nor for the death");
        h.assertTrue(!hasLeftovers(p), "Nothing was saved with them");
        h.succeed();
    }

    /** It shows in what has no living flesh, whatever the bearer's Sequence. */
    private static void undead(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Case c = infect(h, p, husk);
        h.assertTrue(!c.silent, "It shows in the undead");
        LivingSand.toCrisis(p, husk);
        h.runAfterDelay(45, () -> {
            h.assertTrue(husk.getHealth() < 100, "The fever burns it: " + husk.getHealth());
            h.succeed();
        });
    }

    /** A Second Law player gives their own Strain, harder; without the glass it goes on as it was. */
    private static void own(GameTestHelper h) {
        ServerPlayer p = bearer(h, SecondLaw.PATHWAY, Hold.HAND);
        Strain strain = Strain.own(p);
        strain.name = "Test Pox";
        strain.setSymptoms(List.of("cough"));
        strain.save(p);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Case c = infect(h, p, husk);
        h.assertTrue(!c.isLent() && c.name().equals("Test Pox") && traits(c).equals(List.of("cough")), "Their own: " + c.name() + traits(c));
        h.assertTrue(!c.silent, "Through the glass it shows in the undead");
        h.assertTrue(TestKit.near(c.scale(), HourglassTuning.OWN_STRAIN), "1.5 times as hard: " + c.scale());
        h.assertTrue(Colonies.of(p) == 1, "It feeds their Colonies as ever: " + Colonies.of(p));
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(TestKit.near(c.scale(), 1), "Without the glass as before: " + c.scale());
        LivingSand.release(p);
        h.assertTrue(LivingSand.isSick(p, husk), "Their own Strain goes on");
        p.getInventory().setItem(20, glass);
        h.assertTrue(TestKit.near(c.scale(), 1.25), "Half the boost while it is only carried: " + c.scale());
        h.assertTrue(Strain.own(p).name.equals("Test Pox") && Strain.own(p).symptoms().equals(List.of("cough")), "The Strain itself is untouched");
        h.succeed();
    }

    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.NONE);
        p.getInventory().setItem(20, new ItemStack(U.item()));
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Case c = infect(h, p, husk);
        h.assertTrue(traits(c).size() == HourglassTuning.SAND_SYMPTOMS && TestKit.near(c.scale(), HourglassTuning.CARRIED_POWER), "The same disease, half as strong: " + c.scale());
        h.succeed();
    }

    /** A blow and an ability infect, once they really hurt. */
    private static void hits(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.NONE);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR), other = mob(h, EntityTypes.HUSK, FAR);
        husk.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1f);
        h.assertTrue(!Cases.isIll(husk), "Without the glass a blow is a blow");
        UniquenessTestKit.give(p, U, Hold.HAND, 0);
        husk.invulnerableTime = 0;
        husk.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1f);
        h.assertTrue(LivingSand.isSick(p, husk), "A blow infects");
        LivingSand.release(p);
        h.assertTrue(!Cases.isIll(other), "Nobody else was hit");
        Spells.strike(p, other, 1f);
        h.assertTrue(LivingSand.isSick(p, other), "An ability infects");
        h.succeed();
    }

    /** Moved about it goes on, gone it ends, and it leaves nothing behind. */
    private static void gone(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR), cow = mob(h, EntityTypes.COW, FAR);
        infect(h, p, husk);
        infect(h, p, cow);
        long now = h.getLevel().getGameTime();
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        LivingSand.look(p, now + 1000);
        h.assertTrue(LivingSand.isSick(p, husk), "In the bag it goes on");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        LivingSand.look(p, now + 1000 + HourglassTuning.SAND_GRACE_TICKS - 1);
        h.assertTrue(LivingSand.isSick(p, husk) && LivingSand.caseOf(p, husk).scale() == 0 && !LivingSand.infect(p, p), "For a moment it lingers, and does nothing");
        LivingSand.look(p, now + 1000 + HourglassTuning.SAND_GRACE_TICKS);
        h.assertTrue(!Cases.isIll(husk) && !Cases.isIll(cow), "Then it has left everyone");
        UniquenessTestKit.give(p, U, Hold.HAND, 0);
        infect(h, p, husk);                                                  // nobody is immune to what was taken away
        LastHourglass.end(p, LastHourglass.End.DIMENSION);
        h.assertTrue(!Cases.isIll(husk), "Another world: over");
        h.assertTrue(!hasLeftovers(p), "Nothing was saved with them");
        h.succeed();
    }

    private static void friend(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND);
        Mob servant = mob(h, EntityTypes.HUSK, NEAR);
        h.assertTrue(Marionette.summon(servant, p, 600), "It serves them");
        servant.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1f);
        h.assertTrue(!LivingSand.infect(p, servant) && !LivingSand.infect(p, p) && LivingSand.sick(p, 8).isEmpty(), "Neither they nor their servants catch it");
        h.succeed();
    }

    /** Whose Strain has the extras below. */
    private static final Set<UUID> CHANGED = new HashSet<>();
    private static boolean ruled;

    /** What Changing Sand builds on: a rule that adds symptoms over the slots and spares nobody, for a player's own Strain too. */
    private static void rules(GameTestHelper h) {
        if (!ruled) {
            ruled = true;
            Strain.addRule(new Strain.Rule() {
                @Override public List<String> more(LivingEntity owner, List<String> has) { return CHANGED.contains(owner.getUUID()) ? List.of("cough", "sores", "fatigue") : List.of(); }
                @Override public boolean sparesNobody(LivingEntity owner) { return CHANGED.contains(owner.getUUID()); }
            });
        }
        ServerPlayer p = bearer(h, SecondLaw.PATHWAY, Hold.HAND);
        h.addCleanup(ok -> CHANGED.remove(p.getUUID()));
        Strain strain = Strain.own(p);
        strain.setSymptoms(List.of("cough"));
        strain.save(p);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR), cow = mob(h, EntityTypes.COW, FAR);
        Case c = infect(h, p, husk);
        h.assertTrue(!Cases.infect(cow, p, false), "By itself it spares a cow");
        CHANGED.add(p.getUUID());
        Cases.remake(p);
        h.assertTrue(traits(c).equals(List.of("cough", "sores", "fatigue")), "More than its slots hold, none twice: " + traits(c));
        h.assertTrue(Cases.infect(cow, p, false), "It spares nobody now");
        Strain.of(p).save(p);
        CHANGED.remove(p.getUUID());
        h.assertTrue(Strain.of(p).symptoms().equals(List.of("cough")) && Strain.of(p).sparesHarmless, "Nothing of the rule was saved");
        Cases.remake(p);
        h.assertTrue(traits(c).equals(List.of("cough")), "And it is as it was: " + traits(c));
        h.succeed();
    }
}

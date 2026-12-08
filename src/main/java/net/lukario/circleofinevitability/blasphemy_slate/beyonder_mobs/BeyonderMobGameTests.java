package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGrazing;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Beyonder mobs (docs/BEYONDER_MOBS.md). Run: ./gradlew runGameTestServer -PbeyonderMobTests */
public final class BeyonderMobGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("beyonder_mob_every_pathway", () -> BeyonderMobGameTests::everyPathway);
        FUNCTIONS.register("beyonder_mob_kits_cast", () -> BeyonderMobGameTests::kitsCast);
    }

    private BeyonderMobGameTests() {}

    /** Every Pathway can be rolled for hostile mobs and bosses, and a mob of one with stealable powers has a soul worth grazing. */
    private static void everyPathway(GameTestHelper h) {
        java.util.List<String> empty = new java.util.ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            h.assertTrue(BeyonderMobRules.HOSTILE.pathways().contains(pathway), "Hostile mobs can be " + pathway);
            h.assertTrue(BeyonderMobRules.BOSS.pathways().contains(pathway), "Bosses can be " + pathway);
            Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 1.5));
            h.assertTrue(BeyonderMobs.make(mob, pathway, 5), "A Husk can be a " + pathway + " Beyonder");
            h.assertTrue(pathway.equals(BeyonderMobs.pathway(mob)) && BeyonderMobs.sequence(mob) == 5, pathway + " is saved on it");
            boolean takeable = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities.of(pathway)
                    .stream().anyMatch(a -> a.stealable() && a.sequence() >= 5);   // (all-own-Pathway ones, like Author, have none)
            if (takeable && ProfanePresbyterGrazing.soulOf(mob).abilities().isEmpty()) empty.add(pathway);
            mob.discard();
        }
        h.assertTrue(empty.isEmpty(), "These Pathways' mobs have nothing to graze: " + empty);
        h.succeed();
    }

    /**
     * Every Pathway has mob abilities, and each of them goes off (a Sequence 0 Husk at another Husk) without an error.
     * Its cast may refuse (when() aside, some need room or a hurt friend), but never throw.
     */
    private static void kitsCast(GameTestHelper h) {
        java.util.List<String> none = new java.util.ArrayList<>();
        java.util.List<String> broken = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.entity.Entity> spawned = new java.util.ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            java.util.List<MobAbility> kit = MobAbilities.of(pathway);
            if (kit.isEmpty()) {
                none.add(pathway);
                continue;
            }
            for (MobAbility ability : kit) {
                Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
                Husk target = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 2.5));
                BeyonderMobs.make(mob, pathway, 0);
                mob.setTarget(target);
                try {
                    ability.cast().run(mob, target, h.getLevel());
                } catch (RuntimeException e) {
                    broken.add(ability.id() + ": " + e);
                }
                spawned.add(mob);
                spawned.add(target);
            }
        }
        h.assertTrue(broken.isEmpty(), "Mob abilities that threw: " + broken);
        h.assertTrue(none.isEmpty(), "Pathways whose mobs cast nothing: " + none);
        // the delayed parts (storms, zones, prophecies) run out while they all still stand
        h.runAfterDelay(140, () -> {
            for (net.minecraft.world.entity.Entity one : spawned) one.discard();
            h.succeed();
        });
    }
}

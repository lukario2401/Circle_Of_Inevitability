package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** The Eternal Edict Pathway's mobs, its guide and its deity. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class EternalEdictMobGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_guide", () -> EternalEdictMobGameTests::guide);
        FUNCTIONS.register("blade_of_fate_mob_kit", () -> EternalEdictMobGameTests::mobKit);
        FUNCTIONS.register("blade_of_fate_mob_false_death", () -> EternalEdictMobGameTests::mobFalseDeath);
        FUNCTIONS.register("blade_of_fate_mob_loom", () -> EternalEdictMobGameTests::mobLoom);
        FUNCTIONS.register("blade_of_fate_mob_foretell", () -> EternalEdictMobGameTests::mobForetell);
        FUNCTIONS.register("blade_of_fate_goddess", () -> EternalEdictMobGameTests::goddess);
    }

    private EternalEdictMobGameTests() {}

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

    /** One of the Pathway at this Sequence, after 'target'. */
    private static Husk beyonder(GameTestHelper h, int sequence, LivingEntity target) {
        Husk mob = husk(h, 0.5, 0.5);
        BeyonderMobs.make(mob, EternalEdict.PATHWAY, sequence);
        TestKit.health(mob, 200, 200);
        mob.setTarget(target);
        AbilityLock.apply(mob, 1200);                            // it casts nothing of its own accord while it is tested
        return mob;
    }

    /** /sequence guide has a card for every entry, and no card is blank or without a picture. */
    private static void guide(GameTestHelper h) {
        AbilityGuide guide = AbilityGuide.PATHWAYS.get(EternalEdict.PATHWAY).get();
        Set<String> names = new HashSet<>();
        List<String> wrong = new ArrayList<>();
        for (var card : guide.cards()) {
            names.add(card.name());
            if (card.name().isBlank() || card.summary() == null || card.summary().isBlank() || card.details() == null) wrong.add("blank: " + card.name());
            if (EternalEdictGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") == null) wrong.add("no icon: " + card.icon());
        }
        for (AbilityWheel wheel : EternalEdict.WHEELS) for (var entry : wheel.entries()) {
            if (!names.contains(entry.name())) wrong.add("no card: " + entry.name());
            if (EternalEdictGuide.details(entry.key()).isBlank()) wrong.add("no details: " + entry.key());
        }
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    /** Every key has a normal and a sneak form of its own, each names an entry of its wheel, and each goes off without an error. */
    private static void mobKit(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        List<String> wrong = new ArrayList<>();
        List<Husk> spawned = new ArrayList<>();
        Set<String> forms = new HashSet<>();
        for (MobAbility ability : MobAbilities.of(EternalEdict.PATHWAY)) {
            forms.add(ability.key() + (ability.sneak() ? " sneak" : ""));
            if (AbilityCatalog.wheelFor(EternalEdict.PATHWAY, ability.entry()) == null) wrong.add(ability.name() + " is no entry of a wheel");
            Husk target = husk(h, 2.5, 2.5), mob = beyonder(h, 0, target);
            FateThreads.gather(mob, target, 5);
            try {
                ability.cast().run(mob, target, sl);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("An Eternal Edict mob ability failed: {}", ability, e);
                wrong.add(ability + ": " + e);
            }
            spawned.add(mob);
            spawned.add(target);
        }
        for (int key = 1; key <= 7; key++)
            for (String form : List.of("" + key, key + " sneak")) if (!forms.contains(form)) wrong.add("nothing on key " + form);
        h.assertTrue(wrong.isEmpty(), "Mob abilities: " + wrong);
        h.runAfterDelay(220, () -> {                             // what comes later (the symphony, the judgement) runs out too
            for (Husk one : spawned) one.discard();
            h.succeed();
        });
    }

    /** It lies there like a dead thing and rises behind its enemy; struck while it lies there, it is caught out. */
    private static void mobFalseDeath(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Husk target = husk(h, 2.5, 2.5), mob = beyonder(h, 5, target);
        mob.setHealth(50);
        mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 600));
        h.assertTrue(EternalEdictHigherMobs.falseDeath(mob, target, sl), "It falls");
        AbilityLock.apply(mob, 1200);                            // the false death washed it off
        h.assertTrue(mob.getPose() == Pose.SLEEPING && Unnoticed.isUnnoticed(mob) && Root.isRooted(mob) && !mob.hasEffect(MobEffects.SLOWNESS), "It lies there");
        h.assertTrue(!EternalEdictHigherMobs.falseDeath(mob, target, sl), "The dead do not die again");
        h.runAfterDelay(EternalEdictHigherMobs.LIES + 6, () -> {
            h.assertTrue(mob.getPose() == Pose.STANDING && !Unnoticed.isUnnoticed(mob), "It stands again");
            h.assertTrue(mob.getHealth() > 50 && target.getHealth() < 100, "And strikes: " + target.getHealth());
            mob.invulnerableTime = 0;
            float before = target.getHealth();
            EternalEdictHigherMobs.falseDeath(mob, target, sl);
            AbilityLock.apply(mob, 1200);
            mob.hurt(sl.damageSources().generic(), 5);
            h.runAfterDelay(12, () -> {
                h.assertTrue(mob.getPose() == Pose.STANDING && !Unnoticed.isUnnoticed(mob) && target.getHealth() == before, "Caught out: it only gets up: " + mob.getPose() + ", " + mob.getHealth() + ", " + target.getHealth() + " of " + before);
                h.succeed();
            });
        });
    }

    /** When you strike me, the sky falls on you: once for each blow, and only for a blow. */
    private static void mobLoom(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Husk target = husk(h, 2.5, 2.5), mob = beyonder(h, 3, target);
        EternalEdictHigherMobs.whenYouStrikeMe(mob, target, sl);
        h.runAfterDelay(FateWeave.SKY_TICKS + 5, () -> {
            h.assertTrue(target.getHealth() == 100, "Nothing falls on whoever keeps still");
            mob.hurt(sl.damageSources().mobAttack(target), 1);
            h.runAfterDelay(FateWeave.SKY_TICKS + 5, () -> {
                h.assertTrue(target.getHealth() < 100, "The sky falls: " + target.getHealth());
                h.succeed();
            });
        });
    }

    /** "You will strike": whoever does is wounded, and two threads of theirs are gathered. */
    private static void mobForetell(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Husk target = husk(h, 2.5, 2.5), mob = beyonder(h, 7, target);
        EternalEdictMobs.foretell(mob, target, sl);
        h.runAfterDelay(10, () -> {
            h.assertTrue(target.getHealth() == 100 && FateThreads.count(mob, target) == 0, "It has not struck yet");
            Spells.strike(target, mob, 1);
            h.runAfterDelay(6, () -> {
                h.assertTrue(target.getHealth() < 100 && FateThreads.count(mob, target) == 2, "It has: " + target.getHealth() + ", " + FateThreads.count(mob, target));
                h.succeed();
            });
        });
    }

    /** The Goddess of Fate can be worshipped at a Ritual Table. */
    private static void goddess(GameTestHelper h) {
        RitualDeity goddess = h.getLevel().registryAccess().lookupOrThrow(RitualDeity.REGISTRY)
                .getValue(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "the_goddess_of_fate"));
        h.assertTrue(goddess != null && goddess.name().equals("The Goddess of Fate"), "She is there");
        h.assertTrue(goddess.domain().contains("The Weaver of All Fates") && goddess.rotation().size() == 3, "With her honorific name and her tasks");
        h.assertTrue(EternalEdictGuide.class.getResource("/assets/circle_of_inevitability/" + goddess.icon().getPath()) != null, "And a picture");
        h.succeed();
    }
}

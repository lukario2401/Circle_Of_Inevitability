package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.StrainActionPacket;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Keys 4 and 5 (Rot Away, Dissolve) and the Mythical Forms of the Second Law Pathway. Run: ./gradlew runGameTestServer -PonlyTests=second_law_disease_* */
public final class SecondLawDiseaseGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("second_law_disease_release", () -> SecondLawDiseaseGameTests::release);
        FUNCTIONS.register("second_law_disease_sleep", () -> SecondLawDiseaseGameTests::sleep);
        FUNCTIONS.register("second_law_disease_mutate", () -> SecondLawDiseaseGameTests::mutate);
        FUNCTIONS.register("second_law_disease_zero", () -> SecondLawDiseaseGameTests::zero);
        FUNCTIONS.register("second_law_disease_call_back", () -> SecondLawDiseaseGameTests::callBack);
        FUNCTIONS.register("second_law_disease_rot_away", () -> SecondLawDiseaseGameTests::rotAway);
        FUNCTIONS.register("second_law_disease_dissolve", () -> SecondLawDiseaseGameTests::dissolve);
        FUNCTIONS.register("second_law_disease_swollen", () -> SecondLawDiseaseGameTests::swollen);
        FUNCTIONS.register("second_law_disease_time_giant", () -> SecondLawDiseaseGameTests::timeGiant);
        FUNCTIONS.register("second_law_disease_god", () -> SecondLawDiseaseGameTests::god);
    }

    private SecondLawDiseaseGameTests() {}

    public static void register(net.minecraftforge.eventbus.api.bus.BusGroup bus) {
        FUNCTIONS.register(bus);
    }

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("disease-").at(x, 1, z).leaveOnCleanup().spawn();
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAbilities().instabuild = false;
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.RELEASED);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    /** With as many Colonies as they can carry, facing the middle of the test. */
    private static ServerPlayer envoy(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, sequence, 1.5, 0.5);
        Colonies.add(p, Colonies.cap(p));
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, 200, 200);
        return mob;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        return wheel.cast(p, wheel.entry(key), true);
    }

    private static void strikeWith(LivingEntity victim, DamageSource source, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((net.minecraft.server.level.ServerLevel) victim.level(), source, amount);
    }

    private static boolean about(double is, double should) {
        return Math.abs(is - should) <= 0.05;
    }

    // =========================
    // Key 4
    // =========================

    private static void release(GameTestHelper h) {
        ServerPlayer p = envoy(h, 6);
        Husk husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        Colonies.spendAll(p);
        h.assertTrue(cast(p, SecondLaw.DISEASE, "release") == AbilityWheel.Result.REFUSED && !Cases.isIll(husk), "Not without Colonies");
        Colonies.add(p, SecondLawDisease.RELEASE_COLONIES);
        h.assertTrue(cast(p, SecondLaw.DISEASE, "release") == AbilityWheel.Result.DONE && Cases.of(husk, p) != null, "It catches it");
        h.assertTrue(SecondLawDisease.releaseRadius(p) == SecondLawDisease.RELEASE_RADIUS, "12 blocks");
        SoulCore.setSequence(p, 5);
        h.assertTrue(SecondLawDisease.releaseRadius(p) == SecondLawDisease.RELEASE_RADIUS_5, "18 at Sequence 5");
        SoulCore.setSequence(p, 4);
        h.assertTrue(SecondLawDisease.releaseRadius(p) == SecondLawDecline.radius(p), "As wide as Decline");
        h.succeed();
    }

    /** Those who are ill and those who fall ill later all sleep; the Outbreak wakes them, and who catches it then does not sleep. */
    private static void sleep(GameTestHelper h) {
        ServerPlayer p = envoy(h, 6);
        Cow before = mob(h, EntityTypes.COW, 0.5, 2.5), later = mob(h, EntityTypes.COW, 2.5, 2.5);
        Cases.infect(before, p, true);
        h.assertTrue(cast(p, SecondLaw.DISEASE, "let_it_sleep") == AbilityWheel.Result.DONE, "Cast");
        Cases.infect(later, p, true);
        Case one = Cases.of(before, p), other = Cases.of(later, p);
        Cases.pass(one, Cases.INCUBATION * 3);
        Cases.pass(other, Cases.INCUBATION * 3);
        h.assertTrue(one.stage() == Case.Stage.INCUBATION && other.stage() == Case.Stage.INCUBATION && Rot.of(before) == 0, "Nothing shows");
        h.assertTrue(cast(p, SecondLaw.DISEASE, "outbreak") == AbilityWheel.Result.DONE, "Outbreak");
        h.assertTrue(one.stage() == Case.Stage.CRISIS && other.stage() == Case.Stage.CRISIS, "All at once");
        Cases.end(other, Cases.End.RELEASED);
        Cases.infect(later, p, true);
        h.assertTrue(!Cases.of(later, p).isAsleep(), "The Sleep is over");
        h.succeed();
    }

    private static void mutate(GameTestHelper h) {
        ServerPlayer p = envoy(h, 6);
        Strain strain = Strain.of(p);
        strain.setSymptoms(List.of("fever", "cough"));
        strain.save(p);
        Cow cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Cases.infect(cow, p, true);
        StrainActionPacket swap = new StrainActionPacket(true, "", List.of("fever", "sores"), List.of(), false, false);

        h.assertTrue(cast(p, SecondLaw.DISEASE, "mutate") == AbilityWheel.Result.FREE, "The window opens");
        SoulCore.setSpiritualityQuietly(p, 0);
        SecondLawStrainMenu.saved(p, swap);
        h.assertTrue(Strain.of(p).has("cough") && Cases.of(cow, p).has("cough"), "What is not paid for does not happen");

        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        int colonies = Colonies.of(p);
        cast(p, SecondLaw.DISEASE, "mutate");
        h.assertTrue(Colonies.of(p) == colonies, "Opening it costs nothing");
        SecondLawStrainMenu.saved(p, swap);
        h.assertTrue(Cases.of(cow, p).has("sores") && !Cases.of(cow, p).has("cough"), "Its victims have the new one");
        h.assertTrue(Colonies.of(p) == colonies - SecondLawDisease.MUTATE_COLONIES, "And it is paid for");
        h.succeed();
    }

    private static void zero(GameTestHelper h) {
        ServerPlayer p = envoy(h, 6);
        Cow cow = mob(h, EntityTypes.COW, 1.5, 2.5), near = mob(h, EntityTypes.COW, 2.5, 2.5);
        h.assertTrue(SecondLawDisease.makeZero(p, cow, h.getLevel()), "It is Patient Zero");
        Case c = Cases.of(cow, p);
        Spells.cleanse(cow);
        Cases.pass(c, Cases.CRISIS * 2);
        h.assertTrue(Cases.of(cow, p) == c && c.stage() == Case.Stage.CRISIS, "No cleanse helps, and it does not pass");
        Case its = Cases.of(near, p);
        if (its != null) Cases.end(its, Cases.End.RELEASED);
        Spells.execute(p, cow);
        h.assertTrue(!cow.isAlive() && Cases.of(near, p) != null, "It bursts");
        h.succeed();
    }

    private static void callBack(GameTestHelper h) {
        ServerPlayer p = envoy(h, 6), sick = player(h, "none", 9, 2.5, 0.5);
        ServerPlayer other = player(h, SecondLaw.PATHWAY, 6, 0.5, 0.5);
        Colonies.spendAll(p);
        h.assertTrue(Cases.infect(sick, other, true), "Ill with someone else's Strain");
        sick.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        sick.addEffect(new MobEffectInstance(MobEffects.WITHER, 200));
        int things = SecondLawDisease.drawOut(p, sick, h.getLevel());
        h.assertTrue(things == 3 && !Cases.isIll(sick) && !sick.hasEffect(MobEffects.POISON) && !sick.hasEffect(MobEffects.WITHER), "All of it leaves: " + things);
        h.assertTrue(Colonies.of(p) == 3 * SecondLawDisease.CALL_BACK_COLONIES, "And feeds: " + Colonies.of(p));
        h.assertTrue(SecondLawDisease.drawOut(p, sick, h.getLevel()) == 0, "Nothing is left");
        h.succeed();
    }

    // =========================
    // Key 5
    // =========================

    private static void rotAway(GameTestHelper h) {
        ServerPlayer p = envoy(h, 5);
        Cow target = mob(h, EntityTypes.COW, 1.5, 2.5), near = mob(h, EntityTypes.COW, 2.5, 2.5);
        target.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.assertTrue(!SecondLawRotting.finishNow(target), "Not rotting yet");
        h.assertTrue(SecondLawRotting.startRotting(p, target, h.getLevel()) && !SecondLawRotting.startRotting(p, target, h.getLevel()), "Once at a time");
        SecondLawRotting.pass(target, 2);
        h.assertTrue(about(target.getHealth(), 200 - 4 - 5) && !target.getMainHandItem().isEmpty(), "4, then 5: " + target.getHealth());
        SecondLawRotting.pass(target, 3);
        h.assertTrue(target.getMainHandItem().isEmpty(), "Halfway it lets go");
        h.assertTrue(SecondLawRotting.finishNow(target), "The rest at once");
        h.assertTrue(about(target.getHealth(), 200 - 85) && about(Rot.of(target), SecondLawRotting.ROT_GAIN / 2), target.getHealth() + ", Rot " + Rot.of(target));
        h.assertTrue(!SecondLawRotting.finishNow(target) && !Cases.isIll(near), "It is over");

        SecondLawRotting.startRotting(p, target, h.getLevel());           // with 200 health it counts as a boss: half the Rot
        Spells.execute(p, target);
        h.assertTrue(!target.isAlive() && Cases.of(near, p) != null, "The body bursts");
        h.succeed();
    }

    private static void dissolve(GameTestHelper h) {
        ServerPlayer p = envoy(h, 5), foe = player(h, "none", 9, 2.5, 0.5);
        float tall = p.getBbHeight();
        Root.apply(p, 200, RootRestriction.EVERYTHING);
        SecondLawRotting.comeApart(p, h.getLevel());
        h.assertTrue(!Root.isRooted(p) && p.getBbHeight() < 0.3f, "Free, and small: " + p.getBbHeight());
        Root.apply(p, 200, RootRestriction.MOVE);
        h.assertTrue(!Root.has(p, RootRestriction.MOVE), "Nothing holds a cloud");
        p.setHealth(20);
        strikeWith(p, foe.damageSources().playerAttack(foe), 6);
        h.assertTrue(p.getHealth() == 20, "Blows do nothing");
        strikeWith(p, p.damageSources().onFire(), 2);
        h.assertTrue(about(p.getHealth(), 16), "Fire does double: " + p.getHealth());
        SecondLawRotting.gather(p);
        h.assertTrue(!SecondLawRotting.isDissolved(p) && about(p.getBbHeight(), tall), "Itself again");
        h.succeed();
    }

    // =========================
    // Mythical Forms
    // =========================

    private static void swollen(GameTestHelper h) {
        ServerPlayer p = envoy(h, 4), foe = player(h, "none", 9, 2.5, 0.5);
        h.assertTrue(cast(p, SecondLaw.PUTRID_BODY, "mythical_form") == AbilityWheel.Result.DONE && SecondLawForms.shapeOf(p) == SecondLawForms.Shape.SWOLLEN, "Swollen");
        h.assertTrue(GiantForm.scale(p) == SecondLawForms.SWOLLEN_SIZE && GiantForm.ticksLeft(p) == SecondLawForms.SWOLLEN_TICKS, "Twice the size, 30 seconds");
        p.setHealth(20);
        strikeWith(p, foe.damageSources().playerAttack(foe), 8);
        h.assertTrue(about(p.getHealth(), 16), "Half: " + p.getHealth());
        h.assertTrue(Cases.of(foe, p) != null, "The sore infects");
        h.assertTrue(cast(p, SecondLaw.PUTRID_BODY, "mythical_form") == AbilityWheel.Result.FREE && SecondLawForms.shapeOf(p) == null, "Ended for free");
        h.assertTrue(p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.SLOWNESS), "Weak and slow afterwards");
        h.succeed();
    }

    private static void timeGiant(GameTestHelper h) {
        ServerPlayer p = envoy(h, 2);
        Husk husk = mob(h, EntityTypes.HUSK, 1.5, 1.5);
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(about(SecondLawForms.speedAt(0), SecondLawForms.SLOWEST) && SecondLawForms.speedAt(SecondLawForms.TIME_REACH) == 1
                && SecondLawForms.speedAt(4) < SecondLawForms.speedAt(10), "Slower the nearer");
        SecondLawForms.start(p, h.getLevel(), SecondLawForms.Shape.TIME_GIANT);
        p.refreshDimensions();
        h.assertTrue(Math.abs(p.getBbHeight() - SecondLawForms.TIME_HEIGHT) < 0.1, "8 blocks tall: " + p.getBbHeight());
        SecondLawForms.slowAll();
        h.assertTrue(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.45, "Slow beside it");
        Arrow arrow = h.spawn(EntityTypes.ARROW, new Vec3(1.5, 2.5, 2.5));
        arrow.setOwner(husk);
        arrow.setDeltaMovement(0, 0, -2);
        SecondLawForms.hangShots();
        h.assertTrue(arrow.isNoGravity() && arrow.getDeltaMovement().length() < 0.01, "The shot hangs");
        SecondLawForms.end(p);
        SecondLawForms.slowAll();
        SecondLawForms.hangShots();
        h.assertTrue(about(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), speed) && !arrow.isNoGravity(), "Its own pace again, and the shot falls");
        arrow.discard();
        h.succeed();
    }

    /** The God of Decay ages whoever strikes it; a Second Law changes between the shapes and is never weak. */
    private static void god(GameTestHelper h) {
        ServerPlayer p = envoy(h, 0), foe = player(h, "none", 9, 2.5, 0.5);
        h.assertTrue(cast(p, SecondLaw.PUTRID_BODY, "mythical_form") == AbilityWheel.Result.FREE && SecondLawForms.shapeOf(p) == null, "First the choice");
        SoulCore.setSpiritualityQuietly(p, 0);
        SecondLawForms.choose(p, SecondLawForms.Shape.GOD_OF_DECAY);
        h.assertTrue(SecondLawForms.shapeOf(p) == null, "It has its price");
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        SecondLawForms.choose(p, SecondLawForms.Shape.GOD_OF_DECAY);
        h.assertTrue(SecondLawForms.shapeOf(p) == SecondLawForms.Shape.GOD_OF_DECAY && GiantForm.ticksLeft(p) == Integer.MAX_VALUE, "Until it is ended");
        p.setHealth(20);
        strikeWith(p, foe.damageSources().playerAttack(foe), 10);
        h.assertTrue(about(p.getHealth(), 14) && about(Rot.of(foe), SecondLawForms.AGES_ROT + SecondLawPassives.ENTROPY_ROT), p.getHealth() + ", Rot " + Rot.of(foe));
        SoulCore.setSpiritualityQuietly(p, 0);
        SecondLawForms.choose(p, SecondLawForms.Shape.HAND);
        h.assertTrue(SecondLawForms.isHandGrown(p), "Another shape for nothing");
        SecondLawForms.end(p);
        h.assertTrue(SecondLawForms.shapeOf(p) == null && !p.hasEffect(MobEffects.WEAKNESS), "And not weak");
        h.succeed();
    }
}

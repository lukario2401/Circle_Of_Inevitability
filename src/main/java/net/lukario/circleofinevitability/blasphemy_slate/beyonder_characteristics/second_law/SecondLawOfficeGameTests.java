package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Keys 2 and 3 of the Second Law Pathway, combat/Organisations and combat/FiledDamage. Tests run side by side, so a pack
 * here is always of a kind no other test uses.
 */
public final class SecondLawOfficeGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("second_law_office_filed", () -> SecondLawOfficeGameTests::filed);
        FUNCTIONS.register("second_law_office_pass_down", () -> SecondLawOfficeGameTests::passDown);
        FUNCTIONS.register("second_law_office_staff", () -> SecondLawOfficeGameTests::staff);
        FUNCTIONS.register("second_law_office_loophole", () -> SecondLawOfficeGameTests::loophole);
        FUNCTIONS.register("second_law_corruption_hollow", () -> SecondLawOfficeGameTests::hollow);
        FUNCTIONS.register("second_law_corruption_collapse", () -> SecondLawOfficeGameTests::collapse);
        FUNCTIONS.register("second_law_organisations", () -> SecondLawOfficeGameTests::organisations);
    }

    private SecondLawOfficeGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static ServerPlayer secretary(GameTestHelper h, int sequence) {
        return player(h, SecondLaw.PATHWAY, sequence, 1.5, 0.5);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        return mob;
    }

    private static boolean blow(ServerPlayer attacker, LivingEntity victim, float amount) {
        float health = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer(attacker.level(), victim.damageSources().playerAttack(attacker), amount);
        return victim.getHealth() < health;
    }

    /** A filed blow lands three seconds late, once; not on one who has moved, nor from one who is silenced. */
    private static void filed(GameTestHelper h) {
        ServerPlayer foe = player(h, "none", 9, 1.5, 2.5), silenced = player(h, "none", 9, 0.5, 2.5);
        ServerPlayer stays = secretary(h, 8), walks = secretary(h, 8), saved = secretary(h, 8);
        h.assertTrue(SecondLawOffice.file(stays, foe, h.getLevel()) == SecondLawOffice.PENDING_TICKS / 2, "Half as long without staff");
        SecondLawOffice.file(walks, foe, h.getLevel());
        SecondLawOffice.file(saved, silenced, h.getLevel());
        h.assertTrue(!blow(foe, stays, 4) && !blow(foe, walks, 4) && !blow(silenced, saved, 4), "Nothing lands yet");
        for (ServerPlayer one : List.of(stays, walks, saved)) h.assertTrue(FiledDamage.waiting(one).size() == 1, "One blow is filed for each");
        walks.setPos(walks.getX(), walks.getY() + 7, walks.getZ());
        Silence.apply(silenced, 200);
        float full = stays.getHealth();
        h.runAfterDelay(SecondLawOffice.PENDING_DUE + 5, () -> {
            h.assertTrue(stays.getHealth() < full, "It came due");
            h.assertTrue(FiledDamage.waiting(stays).isEmpty(), "And was not filed again");
            h.assertTrue(walks.getHealth() == full, "Denied: they had moved away");
            h.assertTrue(saved.getHealth() == full, "Denied: the attacker was silenced");
            h.succeed();
        });
    }

    /** Half goes to the healthiest of the staff, and never the last heart. */
    private static void passDown(GameTestHelper h) {
        ServerPlayer p = secretary(h, 8);
        LivingEntity strong = mob(h, EntityTypes.HUSK, 1.5, 2.5), weak = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        weak.setHealth(5);
        h.assertTrue(Hollow.make(p, strong) && Hollow.make(p, weak), "Two who work for them");
        h.assertTrue(SecondLawOffice.shared(p, 10) == 10, "Not before it is cast");
        SecondLawOffice.passDown(p, h.getLevel());
        h.assertTrue(SecondLawOffice.shared(p, 10) == 5 && strong.getHealth() == 15 && weak.getHealth() == 5, "Half to the healthiest: " + strong.getHealth());
        weak.setHealth(2);
        strong.setHealth(3);
        h.assertTrue(SecondLawOffice.shared(p, 10) == 9 && strong.getHealth() == 2, "One heart stays: " + strong.getHealth());
        h.assertTrue(SecondLawOffice.shared(p, 10) == 10 && strong.getHealth() == 2, "Then nothing goes down");
        h.succeed();
    }

    /** 4% more and 3% less for each, ten at most. */
    private static void staff(GameTestHelper h) {
        ServerPlayer p = secretary(h, 8);
        h.assertTrue(SecondLawOffice.staff(p).isEmpty() && SecondLawOffice.damageFactor(p) == 1 && SecondLawOffice.lasting(p, 200) == 100, "Nobody yet");
        for (int i = 0; i < 12; i++) {
            Hollow.make(p, mob(h, EntityTypes.HUSK, 0.5 + i % 3, 2.5));
            int counted = Math.min(10, i + 1);
            h.assertTrue(Math.abs(SecondLawOffice.damageFactor(p) - (1 + 0.04f * counted)) < 0.001f
                    && Math.abs(SecondLawOffice.shelterFactor(p) - (1 - 0.03f * counted)) < 0.001f, "With " + (i + 1) + ": " + SecondLawOffice.damageFactor(p));
        }
        h.assertTrue(SecondLawOffice.staff(p).size() == 12 && SecondLawOffice.lasting(p, 200) == 200, "All of them are staff");
        h.succeed();
    }

    /** Only something that would really bind them uses it up, and only that is slipped. */
    private static void loophole(GameTestHelper h) {
        ServerPlayer p = secretary(h, 8);
        SecondLawOffice.findLoophole(p, h.getLevel());
        h.assertFalse(Root.has(p, RootRestriction.MOVE) || SecondLawOffice.isSlipping(p, SecondLawOffice.HOLD), "Nothing binds them yet");
        Root.apply(p, 100, RootRestriction.MOVE);
        h.assertTrue(!Root.has(p, RootRestriction.MOVE) && SecondLawOffice.isSlipping(p, SecondLawOffice.HOLD), "The hold does not apply");
        h.assertFalse(Slumber.put(p, 100, Slumber.Kind.DEEP), "Nor does another");
        h.assertFalse(SecondLawOffice.slips(p, SecondLawOffice.CONTRACT), "But a contract does");
        h.succeed();
    }

    /** A hollow one never hunts whom it serves; players are never hollowed; one Counterpart at Sequence 7, two at 5. */
    private static void hollow(GameTestHelper h) {
        ServerPlayer p = secretary(h, 7), other = player(h, "none", 9, 0.5, 0.5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), second = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        // the test world is peaceful, where no mob can hunt a player: that a hollow one does not hunt whom it serves is
        // asked with the event a hunt begins with
        h.assertTrue(hunts(husk, p), "It would hunt them");
        h.assertTrue(Hollow.make(p, husk), "Hollowed");
        h.assertFalse(hunts(husk, p), "It never picks them again");
        h.assertTrue(hunts(husk, other), "Others it does");
        h.assertFalse(Hollow.make(p, other) || SecondLawCorruption.replace(p, other, h.getLevel()), "Not a player");
        h.assertTrue(SecondLawCorruption.replace(p, husk, h.getLevel()) && SecondLawCorruption.replace(p, second, h.getLevel()), "Both replaced");
        h.assertTrue(Hollow.counterparts(p).equals(List.of(second)) && Hollow.isHollowOf(husk, p), "The older one is only hollow now");
        SoulCore.setSequence(p, 5);
        h.assertTrue(SecondLawCorruption.replace(p, husk, h.getLevel()) && Hollow.counterparts(p).size() == 2, "Two from Sequence 5");
        h.succeed();
    }

    /** Whether nothing forbids this one to pick that one as its target. */
    private static boolean hunts(Mob mob, LivingEntity target) {
        var event = net.minecraftforge.event.ForgeEventFactory.onLivingChangeTargetMob(mob, target);
        return event != null && event.getNewTarget() == target;
    }

    /** It takes half of them; then the hollow die and the honest panic. */
    private static void collapse(GameTestHelper h) {
        ServerPlayer p = secretary(h, 7);
        List<Mob> pack = new ArrayList<>();
        for (int i = 0; i < 4; i++) pack.add(mob(h, EntityTypes.STRAY, 0.5 + i % 2, 2 + i / 2));
        Hollow.make(p, pack.get(0));
        AbilityWheel wheel = SecondLaw.CORRUPTION;
        h.assertTrue(wheel.cast(p, wheel.entry("collapse"), true) == AbilityWheel.Result.REFUSED && pack.get(0).isAlive(), "One of four is too few");
        Hollow.make(p, pack.get(1));
        int before = Colonies.of(p);
        h.assertTrue(wheel.cast(p, wheel.entry("collapse"), true) == AbilityWheel.Result.DONE, "Half is enough");
        h.assertTrue(!pack.get(0).isAlive() && !pack.get(1).isAlive(), "The hollow drop dead");
        h.assertTrue(pack.get(2).isAlive() && pack.get(3).isAlive(), "The honest live");
        h.assertTrue(Taunt.isTaunted(pack.get(2)) || Fear.isAfraid(pack.get(2)), "And panic");
        h.assertTrue(Colonies.of(p) == before + 4, "Two Colonies for each death: " + (Colonies.of(p) - before));
        h.succeed();
    }

    private static void organisations(GameTestHelper h) {
        ServerPlayer p = secretary(h, 8);
        Mob one = mob(h, EntityTypes.BOGGED, 0.5, 2.5), two = mob(h, EntityTypes.BOGGED, 1.5, 2.5);
        h.assertTrue(Organisations.of(one) == null, "Two are no pack");
        Mob three = mob(h, EntityTypes.BOGGED, 2.5, 2.5);
        var pack = Organisations.of(one);
        h.assertTrue(pack != null && pack.kind().equals(Organisations.PACK) && pack.members().size() == 3, "Three are");
        h.assertTrue(pack.id().equals(Organisations.of(two).id()) && pack.id().equals(Organisations.of(three).id()), "The same for each of them");
        h.assertTrue(Marionette.summon(three, two, 200), "One serves another");
        var court = Organisations.of(three);
        h.assertTrue(court != null && court.kind().equals(Organisations.COURT) && court.leader() == two && Organisations.of(two).id().equals(court.id()), "A court");
        var wolf = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, 1, 1.5));
        h.assertTrue(Organisations.of(wolf) == null, "A stray belongs to nobody");
        wolf.tame(p);
        var team = Organisations.of(wolf);
        h.assertTrue(team != null && team.kind().equals(Organisations.TEAM) && team.leader() == p && team.members().contains(p), "A pet is of its owner's team");
        h.assertFalse(Hollow.make(p, wolf), "And is never hollowed by them");
        h.succeed();
    }
}

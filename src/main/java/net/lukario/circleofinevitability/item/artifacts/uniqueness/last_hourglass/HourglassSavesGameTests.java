package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Colonies;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One Virus, Sand Selves and the order they save in (part 6 of The Last Hourglass). Most of them let the player really die, so
 * the whole chain of saves is asked. Run with -PonlyTests=last_hourglass.
 */
public final class HourglassSavesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_one_virus", () -> HourglassSavesGameTests::oneVirus);
        FUNCTIONS.register("last_hourglass_one_virus_dormant", () -> HourglassSavesGameTests::dormant);
        FUNCTIONS.register("last_hourglass_one_virus_nobody_sick", () -> HourglassSavesGameTests::nobodySick);
        FUNCTIONS.register("last_hourglass_one_virus_waits", () -> HourglassSavesGameTests::waits);
        FUNCTIONS.register("last_hourglass_one_virus_great", () -> HourglassSavesGameTests::great);
        FUNCTIONS.register("last_hourglass_selves_shaped", () -> HourglassSavesGameTests::shaped);
        FUNCTIONS.register("last_hourglass_selves_end", () -> HourglassSavesGameTests::ends);
        FUNCTIONS.register("last_hourglass_self_before_one_virus", () -> HourglassSavesGameTests::selfFirst);
        FUNCTIONS.register("last_hourglass_self_void", () -> HourglassSavesGameTests::fromTheVoid);
        FUNCTIONS.register("last_hourglass_saves_not_from_kill", () -> HourglassSavesGameTests::notFromKill);
        FUNCTIONS.register("last_hourglass_saves_one_per_blow", () -> HourglassSavesGameTests::onePerBlow);
    }
    private HourglassSavesGameTests() {}

    // =========================
    // Pieces
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = UniquenessTestKit.bearer(h, LastHourglass.UNIQUENESS, hold, mode, "hourglass-saves");
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> SandSelves.end(p));
        return p;
    }

    /** Someone who has this player's sand in them. */
    private static Husk sick(GameTestHelper h, ServerPlayer p, int x, int z, float max) {
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(x, 1, z));
        BeyonderMobs.roll(husk);
        BeyonderMobs.clear(husk);
        TestKit.health(husk, max, max);
        LivingSand.infect(p, husk);
        h.assertTrue(LivingSand.isSick(p, husk), "It is sick");
        return husk;
    }

    /** 'many' creatures nobody has met yet fall ill. */
    private static List<Husk> infections(ServerPlayer p, int many) {
        List<Husk> all = new ArrayList<>();
        for (int i = 0; i < many; i++) {
            Husk husk = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.MOB_SUMMONED);
            all.add(husk);
            SandSelves.infected(p, husk);
        }
        return all;
    }

    /** They die of it: the whole chain of saves is asked. (No real damage: another power of the glass would file it for later.) */
    private static void kill(ServerPlayer p, DamageSource source) {
        DeathSaves.endGrace(p);
        DeathSaves.noteBlow(p, p.getHealth(), 1000);
        p.setHealth(0);
        p.die(source);
    }

    private static List<SavedByTheGlass.By> listen(GameTestHelper h, ServerPlayer p) {
        List<SavedByTheGlass.By> told = new ArrayList<>();
        SavedByTheGlass.SavedListener fails = (player, by) -> {
            if (player == p) throw new IllegalStateException("On purpose: a listener that fails (test)");
        };
        SavedByTheGlass.SavedListener listens = (player, by) -> {
            if (player == p) told.add(by);
        };
        SavedByTheGlass.onSaved(fails);
        SavedByTheGlass.onSaved(listens);
        h.addCleanup(ok -> {
            SavedByTheGlass.forget(fails);
            SavedByTheGlass.forget(listens);
        });
        return told;
    }

    // =========================
    // One Virus
    // =========================

    /** In its place, at half health, and it dies of it. Told once. */
    private static void oneVirus(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        List<SavedByTheGlass.By> told = listen(h, p);
        Husk host = sick(h, p, 1, 2, 40);
        Vec3 its = host.position();
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), p.getMaxHealth() * .5f), "Half health: " + p.getHealth());
        h.assertTrue(!host.isAlive(), "It died of it");
        h.assertTrue(p.position().distanceTo(its) < 1, "Where it stood: " + p.position().distanceTo(its));
        h.assertTrue(!OneVirus.ready(p), "It waits now");
        h.assertTrue(told.equals(List.of(SavedByTheGlass.By.ONE_VIRUS)), "Told once, whoever failed before: " + told);
        h.succeed();
    }

    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, LastHourglass.SEALED);
        Husk host = sick(h, p, 1, 2, 40);
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), p.getMaxHealth() * .25f), "Carried, a quarter: " + p.getHealth());
        h.assertTrue(!host.isAlive(), "It died of it");
        h.succeed();
    }

    private static void nobodySick(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        Husk well = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 40, 40);
        List<SavedByTheGlass.By> told = listen(h, p);
        p.setHealth(0);
        h.assertFalse(SavedByTheGlass.save(p, h.getLevel().damageSources().generic()), "Nobody to stand up out of");
        h.assertTrue(OneVirus.ready(p) && p.getHealth() == 0 && well.getHealth() == 40 && told.isEmpty(), "Nothing spent");
        h.succeed();
    }

    /** Once every five minutes, whichever hourglass it is. */
    private static void waits(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        sick(h, p, 1, 2, 40);
        h.assertTrue(OneVirus.save(p, h.getLevel().damageSources().generic()), "The first");
        Husk second = sick(h, p, 1, 1, 40);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.give(p, LastHourglass.UNIQUENESS, Hold.HAND, LastHourglass.SEALED);
        p.setHealth(0);
        h.assertFalse(OneVirus.save(p, h.getLevel().damageSources().generic()), "Not again so soon, nor by another hourglass");
        h.assertTrue(second.isAlive() && p.getHealth() == 0, "Nobody died for nothing");
        h.succeed();
    }

    /** A boss gives a fifth of its health and lives. */
    private static void great(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        Husk boss = sick(h, p, 1, 2, 1000);
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && !OneVirus.ready(p), "They stand");
        h.assertTrue(boss.isAlive() && boss.getHealth() > 700 && boss.getHealth() < 900, "About a fifth of it: " + boss.getHealth());

        OneVirus.refresh(p);
        boss.setHealth(50);
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && !OneVirus.ready(p) && boss.isAlive(), "It never ends a boss: " + boss.getHealth());
        h.succeed();
    }

    // =========================
    // Sand Selves
    // =========================

    /** One for ten who were not sick before, three at most, and one more waits. */
    private static void shaped(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        int every = HourglassTuning.SELF_EVERY_INFECTIONS, most = HourglassTuning.SELVES_MOST;
        List<Husk> met = infections(p, every - 1);
        h.assertTrue(SandSelves.count(p) == 0, "Not yet");
        met.forEach(husk -> SandSelves.infected(p, husk));
        h.assertTrue(SandSelves.count(p) == 0, "The same creature again counts for nothing");
        infections(p, 1);
        h.assertTrue(SandSelves.count(p) == 1, "The tenth shapes one");
        Mob self = SandSelves.of(p).getFirst();
        h.assertTrue(SandSelves.isSelf(self) && Marionette.isMarionetteOf(self, p) && Likeness.faceOf(self) != null, "It is them, on their side");
        h.assertTrue(TestKit.near(self.getMaxHealth(), p.getMaxHealth() * HourglassTuning.SELF_HEALTH, .01)
                && TestKit.near(self.getAttributeValue(Attributes.ATTACK_DAMAGE), p.getAttributeValue(Attributes.ATTACK_DAMAGE) * HourglassTuning.SELF_DAMAGE, .01),
                "40% of their health, half of their blows: " + self.getMaxHealth());
        infections(p, every * (most + 2));
        h.assertTrue(SandSelves.count(p) == most, "Three at most: " + SandSelves.count(p));

        self.kill(h.getLevel());
        h.assertTrue(self.isRemoved() && SandSelves.count(p) == most - 1, "Killed, it is gone");
        SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == most, "The one that waited takes its place");
        SandSelves.of(p).getFirst().kill(h.getLevel());
        SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == most - 1, "But only one had waited");
        h.succeed();
    }

    /** Sealed: at once. In the bag: after five seconds. Not on them: at once. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        ItemStack glass = p.getMainHandItem();
        int every = HourglassTuning.SELF_EVERY_INFECTIONS;
        infections(p, every);
        Mob self = SandSelves.of(p).getFirst();
        LastHourglass.UNIQUENESS.setMode(glass, LastHourglass.SEALED);
        SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == 0 && self.isRemoved(), "Sealed: it crumbles");

        LastHourglass.UNIQUENESS.setMode(glass, LastHourglass.UNSEALED);
        infections(p, every);
        h.assertTrue(SandSelves.count(p) == 1, "Another");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        int looks = HourglassTuning.SELVES_AWAY_SECONDS * 20 / SandSelves.TEND_EVERY;
        for (int i = 1; i < looks; i++) SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == 1, "Put away for a moment: it stays");
        SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == 0, "For five seconds: it crumbles");

        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        infections(p, every);
        h.assertTrue(SandSelves.count(p) == 1, "A third");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        SandSelves.tend(p);
        h.assertTrue(SandSelves.count(p) == 0, "Not on them any more: at once");
        h.succeed();
    }

    // =========================
    // Which one saves
    // =========================

    /** A Self first, and they are as they were before the blow. One Virus only when none is left. */
    private static void selfFirst(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        List<SavedByTheGlass.By> told = listen(h, p);
        Husk host = sick(h, p, 1, 2, 40);
        infections(p, HourglassTuning.SELF_EVERY_INFECTIONS);
        h.assertTrue(SandSelves.count(p) == 1, "One stands by them");
        Vec3 mine = p.position();
        p.setHealth(7);
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), 7), "What they had before the blow: " + p.getHealth());
        h.assertTrue(SandSelves.count(p) == 0 && host.isAlive() && OneVirus.ready(p), "It cost the Self and nothing else");
        h.assertTrue(p.position().distanceTo(mine) < .1 && DeathSaves.inGrace(p), "Where they stood, and the volley misses");
        kill(p, h.getLevel().damageSources().generic());
        h.assertTrue(p.isAlive() && !host.isAlive() && !OneVirus.ready(p), "Then One Virus");
        h.assertTrue(told.equals(List.of(SavedByTheGlass.By.SAND_SELF, SavedByTheGlass.By.ONE_VIRUS)), "Told once for each: " + told);
        h.succeed();
    }

    private static void fromTheVoid(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        infections(p, HourglassTuning.SELF_EVERY_INFECTIONS);
        DeathSaves.noteBlow(p, 9, 30);
        p.setHealth(0);
        h.assertTrue(SandSelves.takeBlow(p, h.getLevel().damageSources().fellOutOfWorld()), "It falls in their place");
        h.assertTrue(TestKit.near(p.getHealth(), 9) && StandBack.safeHere(p) && SandSelves.count(p) == 0, "And they are out of it");
        h.succeed();
    }

    private static void notFromKill(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        ServerLevel sl = h.getLevel();
        Husk host = sick(h, p, 1, 2, 40);
        infections(p, HourglassTuning.SELF_EVERY_INFECTIONS);
        p.setHealth(0);
        h.assertFalse(SavedByTheGlass.save(p, sl.damageSources().genericKill()), "/kill is /kill");
        h.assertFalse(SavedByTheGlass.save(p, LastHourglass.UNIQUENESS.damage(sl)), "Nor does it spare its own price");
        h.assertTrue(SandSelves.count(p) == 1 && host.isAlive() && OneVirus.ready(p) && p.getHealth() == 0, "Nothing spent");
        h.succeed();
    }

    /** Its holder is the Second Law too: the glass saves first, and the Pathway keeps what it has for the next blow. */
    private static void onePerBlow(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        SoulCore.setPathway(p, SecondLaw.PATHWAY);
        SoulCore.setSequence(p, 0);
        Colonies.spendAll(p);
        Colonies.add(p, 60);
        h.addCleanup(ok -> Colonies.spendAll(p));
        p.setHealth(p.getMaxHealth());
        Husk host = sick(h, p, 1, 2, 40), other = sick(h, p, 1, 1, 40);
        DamageSource blow = h.getLevel().damageSources().generic();
        int before = Colonies.of(p);
        kill(p, blow);
        h.assertTrue(p.isAlive() && !OneVirus.ready(p) && host.isAlive() != other.isAlive(), "One Virus, out of one of them");
        h.assertTrue(Colonies.of(p) >= before, "And no Colony spent: " + before + " to " + Colonies.of(p));
        before = Colonies.of(p);
        kill(p, blow);
        h.assertTrue(p.isAlive() && Colonies.of(p) < before, "The next blow is the Pathway's own: " + Colonies.of(p));
        h.assertTrue(host.isAlive() != other.isAlive(), "And only that");
        h.succeed();
    }
}

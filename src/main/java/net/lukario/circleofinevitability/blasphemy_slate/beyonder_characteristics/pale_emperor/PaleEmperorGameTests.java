package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Gate;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** The Pale Emperor's rules and wheels (docs/pathways/pale_emperor/PALE_EMPEROR.md). Run: ./gradlew runGameTestServer -PpaleEmperorTests */
public final class PaleEmperorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("pale_emperor_legion", () -> PaleEmperorGameTests::legion);
        FUNCTIONS.register("pale_emperor_stow", () -> PaleEmperorGameTests::stow);
        FUNCTIONS.register("pale_emperor_gate", () -> PaleEmperorGameTests::gate);
        FUNCTIONS.register("pale_emperor_language", () -> PaleEmperorGameTests::language);
        FUNCTIONS.register("pale_emperor_wheels", () -> PaleEmperorGameTests::wheels);
        FUNCTIONS.register("pale_emperor_bodies", () -> PaleEmperorGameTests::bodies);
        FUNCTIONS.register("pale_emperor_passives", () -> PaleEmperorGameTests::passives);
    }

    private PaleEmperorGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, PaleEmperor.PATHWAY);
        SoulCore.setSequence(p, sequence);
        full(p);
        h.addCleanup(ok -> {
            for (Mob servant : Legion.members(p)) servant.discard();
            Legion.emptyStowed(p);
            Legion.forget(p);
            if (Form.current(p) != null) Form.end(p);
            DeathWard.disarm(p);
            Zone.close(p, PaleEmperorSpirits.FROST_ZONE);
            Zone.close(p, PaleEmperorSpirits.EYE_ZONE);
            Zone.close(p, PaleEmperorSpirits.LAKE_ZONE);
            Zone.close(p, PaleEmperorSpirits.EARTH_ZONE);
            PaleEmperorSight.clearState(p);
            PaleEmperorDead.clearState(p);
            p.discard();
        });
        return p;
    }

    private static void full(ServerPlayer p) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
    }

    private static void face(ServerPlayer p, Vec3 at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        return h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
    }

    private static Mob servant(GameTestHelper h, ServerPlayer p, double x, int ticks) {
        Mob mob = Marionette.spawnSummon(EntityTypes.SKELETON, p, h.getLevel(), h.absoluteVec(new Vec3(x, 1, 0.5)), 0f, ticks);
        h.assertTrue(mob != null, "A summon could be made");
        return mob;
    }

    /** The cap follows the Sequence; over it, the one with the least time goes; a Death Knight takes two slots. */
    private static void legion(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        h.assertTrue(Legion.cap(p) == 3, "Spirit Guide: a Legion of 3, not " + Legion.cap(p));
        SoulCore.setSequence(p, 7);
        h.assertTrue(Legion.cap(p) == 0, "Spirit Medium: no Legion yet");
        SoulCore.setSequence(p, 6);
        Mob shortest = servant(h, p, 0.5, 100);
        Legion.join(p, shortest, 1);
        Legion.join(p, servant(h, p, 1.5, 400), 1);
        Legion.join(p, servant(h, p, 2.5, 400), 1);
        h.assertTrue(Legion.count(p) == 3 && Legion.free(p) == 0, "Three in, the Legion full");
        Mob fourth = servant(h, p, 1.5, 400);
        Legion.join(p, fourth, 1);
        h.assertTrue(Legion.count(p) == 3 && !Legion.isServantOf(shortest, p) && Legion.isServantOf(fourth, p),
                "A fourth lets the one with the least time go");
        Mob knight = PaleEmperorUnderworld.deathKnight(p, h.getLevel(), h.absoluteVec(new Vec3(1.5, 1, 2.5)), 0f, 400);
        h.assertTrue(knight != null && knight.getMaxHealth() == PaleEmperorUnderworld.KNIGHT_HEALTH, "A Death Knight has its own body");
        Legion.join(p, knight, PaleEmperorUnderworld.KNIGHT_SLOTS, PaleEmperorUnderworld.KNIGHT);
        h.assertTrue(Legion.count(p) == 3 && Legion.members(p).size() == 2, "Two slots for the knight: " + Legion.members(p).size());
        h.assertTrue(Legion.rebel(fourth, 20) && Marionette.isTurned(fourth), "A servant can turn on its master");
        h.succeed();
    }

    /** Internal Underworld: servants stowed (gone, time kept), and out again where you aim, as many as fit. */
    private static void stow(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob one = servant(h, p, 0.5, 300);
        Mob two = servant(h, p, 2.5, 300);
        Legion.join(p, one, 1);
        Legion.join(p, two, 1);
        p.setXRot(90f);
        h.assertTrue(PaleEmperor.UNDERWORLD.cast(p, PaleEmperor.UNDERWORLD.entry("internal_underworld")) == AbilityWheel.Result.DONE,
                "Drawn in");
        h.assertTrue(!one.isAlive() && !two.isAlive() && Legion.stowedSlots(p) == 2 && Legion.count(p) == 0, "Both inside");
        h.assertTrue(Legion.stowed(p).get(0).ticks() >= 290, "Their time is kept: " + Legion.stowed(p).get(0).ticks());
        h.assertTrue(PaleEmperor.UNDERWORLD.cast(p, PaleEmperor.UNDERWORLD.entry("internal_underworld")) == AbilityWheel.Result.FREE,
                "Cast again: out, free");
        h.assertTrue(Legion.count(p) == 2 && Legion.stowedSlots(p) == 0, "Both out and in the Legion again: " + Legion.count(p));
        h.succeed();
    }

    /** The Gate keeps a weak mob and spits a strong one back with its toll. */
    private static void gate(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Husk weak = husk(h, 1.5, 1.5);
        Mob strong = h.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new Vec3(1.5, 1, 1.5));
        Vec3 ground = weak.position();
        Gate gate = Gate.at(ground, 10).lasts(10).behind(10).toll(0.35f).keeps(60f).takesWithin(3);
        h.assertTrue(gate.wouldKeep(weak) && !gate.wouldKeep(strong) && !gate.wouldKeep(p), "Who stays behind it");
        gate.open(p, h.getLevel());
        h.runAfterDelay(2, () -> h.assertTrue(Exile.isExiled(weak) && Exile.isExiled(strong), "Both taken behind the Gate"));
        h.runAfterDelay(20, () -> {
            h.assertTrue(!weak.isAlive(), "The weak one does not come back");
            h.assertTrue(strong.isAlive() && strong.getHealth() <= strong.getMaxHealth() * 0.66f, "The strong one paid: " + strong.getHealth());
            h.succeed();
        });
    }

    /** The Language of the Dead takes a weak mob into the Legion; a strong one is held, hurt and silenced. */
    private static void language(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Husk husk = husk(h, 1.5, 2.5);
        PaleEmperorDead.spoken(p, h.getLevel(), husk);
        h.assertTrue(Legion.isServantOf(husk, p) && Marionette.isMarionetteOf(husk, p), "The husk's spirit is yours");
        Mob golem = h.spawnWithNoFreeWill(EntityTypes.RAVAGER, new Vec3(1.5, 1, 0.5));
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200.0);   // over 150
        golem.setHealth(200f);
        float before = golem.getHealth();
        PaleEmperorDead.spoken(p, h.getLevel(), golem);
        h.runAfterDelay(12, () -> {
            h.assertTrue(!Legion.isServantOf(golem, p), "Too strong to take");
            h.assertTrue(golem.getHealth() < before && Root.has(golem, RootRestriction.MOVE), "Torn at and held");
            h.succeed();
        });
    }

    /** Entries with a target or none go off; toggles end free. */
    private static void wheels(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk.getEyePosition());
        h.assertTrue(PaleEmperor.SPIRITS.cast(p, PaleEmperor.SPIRITS.entry("grasping_spirits")) == AbilityWheel.Result.DONE, "Grasping Spirits");
        full(p);
        h.assertTrue(PaleEmperor.SPIRITS.cast(p, PaleEmperor.SPIRITS.entry("frost_shadow")) == AbilityWheel.Result.DONE
                && ConjuredArmor.isWorn(p, PaleEmperorSpirits.FROST_ARMOR) && ConjuredWeapon.isDrawn(p, PaleEmperorSpirits.FROST_SCYTHE),
                "Frost Shadow: the shell and the scythe");
        full(p);
        h.assertTrue(PaleEmperor.SPIRITS.cast(p, PaleEmperor.SPIRITS.entry("pale_girl")) == AbilityWheel.Result.DONE
                && PaleEmperorSpirits.hasGirl(p), "The Pale Girl clings to you");
        h.assertTrue(!Slumber.put(p, 100, Slumber.Kind.SLEEP) && !Fear.apply(p, husk, 100), "No sleep, no fear while she is there");
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "No blindness either");
        full(p);
        h.assertTrue(PaleEmperor.UNDERWORLD.cast(p, PaleEmperor.UNDERWORLD.entry("sealing")) == AbilityWheel.Result.DONE
                && Seal.isSealed(husk), "Sealed");
        full(p);
        h.assertTrue(PaleEmperor.DEAD.cast(p, PaleEmperor.DEAD.entry("spirit_swap")) == AbilityWheel.Result.REFUSED,
                "No servant: Spirit Swap costs nothing");
        h.succeed();
    }

    /** One body at a time; each ends free on a second press; Reincarnation refuses once the imprints are too many. */
    private static void bodies(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(PaleEmperor.BODY.cast(p, PaleEmperor.BODY.entry("zombie_disguise")) == AbilityWheel.Result.DONE
                && PaleEmperorBody.inForm(p, PaleEmperorBody.ZOMBIE_FORM), "In the zombie's guise");
        full(p);
        h.assertTrue(PaleEmperor.BODY.cast(p, PaleEmperor.BODY.entry("spirit_body")) == AbilityWheel.Result.DONE
                && PaleEmperorBody.inForm(p, PaleEmperorBody.SPIRIT_FORM) && !PaleEmperorBody.inForm(p, PaleEmperorBody.ZOMBIE_FORM),
                "The spirit body replaces it");
        h.assertTrue(PaleEmperor.BODY.cast(p, PaleEmperor.BODY.entry("spirit_body")) == AbilityWheel.Result.FREE
                && Form.current(p) == null, "Pressed again: back, free");
        full(p);
        h.assertTrue(PaleEmperor.BODY.cast(p, PaleEmperor.BODY.entry("reincarnation")) == AbilityWheel.Result.DONE
                && DeathWard.isArmed(p), "The second life waits");
        for (int i = 0; i < PaleEmperorBody.REBIRTH_IMPRINTS; i++) net.lukario.circleofinevitability.combat.Tellings.tell(p, PaleEmperorBody.REBIRTH_IMPRINT);
        full(p);
        h.assertTrue(PaleEmperor.BODY.cast(p, PaleEmperor.BODY.entry("reincarnation")) == AbilityWheel.Result.REFUSED,
                "Too many imprints: refused");
        net.lukario.circleofinevitability.combat.Tellings.forget(p, PaleEmperorBody.REBIRTH_IMPRINT);
        h.succeed();
    }

    /** Gloom, Aversion to Light (as undead), Undying's one heart. */
    private static void passives(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(Spells.isEvil(p), "Counts as undead for powers that burn the evil");
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        h.assertTrue(!p.hasEffect(MobEffects.WITHER), "Wither cannot take");
        Husk husk = husk(h, 1.5, 2.5);
        float before = SoulCore.getSpirituality(p);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(husk), 500f);
        h.assertTrue(p.isAlive() && p.getHealth() <= PaleEmperor.ONE_HEART + 0.01f, "Undying: one heart left, not " + p.getHealth());
        h.assertTrue(SoulCore.getSpirituality(p) < before, "...for a price");
        List<Mob> none = Legion.members(p);
        h.assertTrue(none.isEmpty(), "No servants yet");
        h.succeed();
    }
}

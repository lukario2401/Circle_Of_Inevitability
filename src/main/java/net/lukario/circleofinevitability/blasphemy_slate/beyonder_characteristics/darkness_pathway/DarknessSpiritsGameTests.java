package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.SeenBySome;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.*;

/** Key 4 of the Darkness Pathway, and the steps of keys 1 to 3 in which spirits help. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_spirits_* */
public final class DarknessSpiritsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("requiem", DarknessSpiritsGameTests::requiem);
        test("knell", DarknessSpiritsGameTests::knell);
        test("knell_leaves_a_soul", DarknessSpiritsGameTests::soul);
        test("seal", DarknessSpiritsGameTests::seal);
        test("wander", DarknessSpiritsGameTests::wander);
        for (SpiritsFx.Spirit spirit : SpiritsFx.Spirit.values()) test("tap_" + spirit.id, h -> tap(h, spirit));
        test("two_at_once", DarknessSpiritsGameTests::twoAtOnce);
        test("hunt", DarknessSpiritsGameTests::hunt);
        test("break_a_tooth", DarknessSpiritsGameTests::breaks);
        test("bloodlines", DarknessSpiritsGameTests::bloodlines);
        test("commander", DarknessSpiritsGameTests::commander);
        test("call_out", DarknessSpiritsGameTests::callsOut);
        test("sing_out_there", DarknessSpiritsGameTests::singOutThere);
        test("guard_the_body", DarknessSpiritsGameTests::guards);
        test("banshee_sings_along", DarknessSpiritsGameTests::singsAlong);
        test("mobs", DarknessSpiritsGameTests::mobs);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_spirits_" + name, () -> what); }

    private DarknessSpiritsGameTests() {}

    /** Their teeth are empty but for these. */
    static void teeth(GameTestHelper h, ServerPlayer p, SpiritsFx.Spirit... all) {
        for (SpiritsFx.Spirit one : SpiritsFx.Spirit.values()) while (Teeth.has(p, one)) Teeth.take(p, one);
        for (SpiritsFx.Spirit one : all) h.assertTrue(Teeth.add(p, one), "there is room for " + one.title);
        if (all.length > 0) Kept.choose(p, "spirit", all[0].id);
        h.addCleanup(ok -> Spirits.forget(p));
    }

    private static void requiem(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob dead = mob(h, EntityTypes.HUSK, 1.5, 7.5, 1000), alive = mob(h, 3.5, 7.5), far = mob(h, 8.5, 16.5);
        knows(dead, p);
        done(h, p, "requiem");
        h.runAfterDelay(20, () -> {
            for (Mob one : new Mob[]{dead, alive}) h.assertTrue(Root.has(one, RootRestriction.MOVE) && Moods.isCalm(one) && one.getTarget() == null, "laid to rest: " + one.getName().getString());
            h.assertTrue(!Root.has(far, RootRestriction.MOVE), "not who stands elsewhere");
            h.assertTrue(Requiem.atPeace(dead, p) && !Requiem.atPeace(alive, p), "the undead leave you alone afterwards");
            h.runAfterDelay(75, () -> {
                h.assertTrue(!Root.has(alive, RootRestriction.MOVE), "4 seconds");
                dead.setTarget(p);
                h.assertTrue(dead.getTarget() == null, "it wants nothing from you");
                Spells.strike(p, dead, 1);
                h.assertTrue(!Requiem.atPeace(dead, p), "until you strike it");
                h.succeed();
            });
        });
    }

    private static void knell(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob armoured = mob(h, 1.5, 7.5), calm = mob(h, 3.5, 7.5), awake = mob(h, -0.5, 7.5), dead = mob(h, EntityTypes.HUSK, 1.5, 9.5, 140);
        armoured.getAttribute(Attributes.ARMOR).setBaseValue(20);
        Moods.calm(p, calm, 200);
        Moods.horror(p, dead, 200);
        done(h, p, "knell");
        h.runAfterDelay(20, () -> {
            double one = DarknessGrowth.KNELL.at(6) * Night.times(p);
            near(h, lost(armoured), one, "armour does not matter");
            h.assertTrue(lost(calm) >= one - .2, "it goes on to whoever is calm: " + lost(calm));
            h.assertTrue(lost(dead) >= 2 * one - .4, "the undead take double: " + lost(dead));
            near(h, lost(awake), 0, "not to whoever is not");
            h.succeed();
        });
    }

    private static void soul(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 6.5, 2);
        done(h, p, "knell");
        h.runAfterDelay(20, () -> {
            h.assertTrue(!mob.isAlive(), "it died of it");
            var souls = WildSpirits.around(h.getLevel(), at(h, 1.5, 6.5), 3);
            h.assertTrue(souls.size() == 1 && WildSpirits.isSoul(souls.getFirst()), "and its spirit stands there");
            Spells.faceNow(p, souls.getFirst().getBoundingBox().getCenter());
            done(h, p, "seal_a_spirit");
            h.assertTrue(Teeth.has(p, SpiritsFx.Spirit.WRAITH) && !WildSpirits.isWild(souls.getFirst()), "now it sits in a tooth");
            h.succeed();
        });
    }

    private static void seal(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p);
        Mob hands = WildSpirits.comes(h.getLevel(), at(h, 1.5, 6.5), SpiritsFx.Spirit.SEVERED_HANDS, 1200, false);
        h.runAfterDelay(2, () -> {
            Spells.faceNow(p, hands.getBoundingBox().getCenter());
            h.assertTrue(cast(p, "seal_a_spirit") == AbilityWheel.Result.REFUSED, "too strong still");
            hands.setHealth(hands.getMaxHealth() * .2f);
            done(h, p, "seal_a_spirit");
            h.assertTrue(Teeth.count(p, SpiritsFx.Spirit.SEVERED_HANDS) == 1 && hands.isRemoved(), "in the tooth");
            SoulCore.setDigestion(p, 0);
            for (int i = 0; i < 3; i++) h.assertTrue(Teeth.add(p, SpiritsFx.Spirit.SHADOW), "room for four");
            h.assertTrue(!Teeth.add(p, SpiritsFx.Spirit.SHADOW), "and no more");
            SoulCore.setSequence(p, 4);
            for (int i = 4; i < 32; i++) h.assertTrue(Teeth.add(p, SpiritsFx.Spirit.SHADOW), "32 from Sequence 4 on");
            h.assertTrue(!Teeth.add(p, SpiritsFx.Spirit.SHADOW), "and no more than those");
            h.succeed();
        });
    }

    private static void wander(GameTestHelper h) {
        ServerPlayer p = player(h, 6), blind = someone(h, 3.5, 1.5);
        Mob one = WildSpirits.comes(h.getLevel(), at(h, 1.5, 7.5), SpiritsFx.Spirit.WRAITH, 1200, false);
        h.assertTrue(one != null && BodyKind.of(one) == BodyKind.SPIRIT, "a spirit");
        h.assertTrue(SeenBySome.sees(p, one) && !SeenBySome.sees(blind, one), "you see it, nobody else does");
        h.runAfterDelay(5, () -> {
            Spells.faceNow(p, one.getBoundingBox().getCenter());
            h.assertTrue(Spells.aimEnemy(p, h.getLevel(), 24) == one, "you can aim at it");
            blind.setPos(p.position().add(0, 0, .1));
            Spells.faceNow(blind, one.getBoundingBox().getCenter());
            h.assertTrue(Spells.aimEnemy(blind, h.getLevel(), 24) != one, "they cannot");
            Vec3 before = one.position();
            h.runAfterDelay(60, () -> {
                h.assertTrue(one.isAlive() && one.position().distanceTo(before) > .3, "it wanders");
                one.setPos(p.position().add(0, 0, 1.2));
                Spells.strike(p, one, 1);
                h.runAfterDelay(40, () -> {
                    h.assertTrue(lost(p) > 0, "struck, it strikes back");
                    WildSpirits.goes(one);
                    h.succeed();
                });
            });
        });
    }

    /** Each of them comes out, does what it does, and is back in its tooth in the end. */
    private static void tap(GameTestHelper h, SpiritsFx.Spirit spirit) {
        ServerPlayer p = player(h, 3);
        teeth(h, p, spirit);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        knows(mob, p);
        Spells.faceNow(mob, p.getEyePosition());
        BlockPos lamp = new BlockPos(4, 1, 4);
        h.setBlock(lamp, Blocks.TORCH);
        if (spirit == SpiritsFx.Spirit.SHADOW) h.setBlock(lamp, Blocks.AIR);
        Vec3 before = p.position();
        h.runAfterDelay(3, () -> {
            done(h, p, "tap_a_tooth");
            h.assertTrue(Spirits.out(p, spirit) != null, "it is out");
        });
        h.runAfterDelay(15, () -> {
            switch (spirit) {
                case SEVERED_HANDS -> h.assertTrue(Root.has(mob, RootRestriction.MOVE), "pale hands hold it");
                case MUD_SPIRIT -> h.assertTrue(p.getY() < before.y - 1 && p.getHealth() == p.getMaxHealth(), "you are in the ground: " + p.getY());
                case FEATHER_SPIRIT -> h.assertTrue(p.getAbilities().mayfly, "you fly");
                case SHAPESHIFTING_SPIRIT -> {
                    h.assertTrue(Substitute.isArmed(p), "it stands in your place");
                    p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(mob), 20);
                    h.assertTrue(lost(p) == 0, "the blow meets the spirit");
                    h.assertTrue(p.position().distanceTo(before) > 6, "and you stand behind them: " + p.position().distanceTo(before));
                }
                case TERROR_BANSHEE -> h.assertTrue(Moods.isInHorror(mob) && lost(mob) > 0, "she drinks its mind: " + lost(mob));
                case SHADOW -> h.assertTrue(net.lukario.circleofinevitability.status.HiddenBody.isHidden(p), "nobody sees you in the dark");
                case WRAITH -> h.assertTrue(Root.has(mob, RootRestriction.ATTACK), "it does not strike you");
                case EVIL_SPIRIT -> h.assertTrue(Spirits.out(p, spirit).body.isAlive() && Spells.isFriend(p, Spirits.out(p, spirit).body), "it fights for you");
                case INTANGIBLE_SPIRIT -> h.assertTrue(Phase.isPhased(p), "you are in the Mirror World");
                default -> {}
            }
        });
        h.runAfterDelay(60, () -> {
            if (spirit == SpiritsFx.Spirit.LAMPLIGHTER) h.assertTrue(lost(mob) > 0 && h.getBlockState(lamp).getLightEmission() == 0, "it threw the lights: " + lost(mob));
            if (spirit == SpiritsFx.Spirit.EVIL_SPIRIT) h.assertTrue(lost(mob) > 5, "it strikes: " + lost(mob));
            Spirits.Out out = Spirits.out(p, spirit);
            if (out != null && (spirit == SpiritsFx.Spirit.MUD_SPIRIT || spirit == SpiritsFx.Spirit.INTANGIBLE_SPIRIT)) h.assertTrue(cast(p, "tap_a_tooth") == AbilityWheel.Result.FREE, "a second tap costs nothing");
            else if (out != null) Spirits.goesBack(out);
            h.assertTrue(Spirits.out(p, spirit) == null && Teeth.has(p, spirit), "and it is back in its tooth");
            h.assertTrue(!Phase.isPhased(p) && p.getHealth() == p.getMaxHealth(), "nothing happened to you");
            h.succeed();
        });
    }

    private static void twoAtOnce(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p, SpiritsFx.Spirit.SHADOW, SpiritsFx.Spirit.FEATHER_SPIRIT, SpiritsFx.Spirit.SEVERED_HANDS);
        mob(h, 1.5, 7.5);
        done(h, p, "tap_a_tooth");
        Kept.choose(p, "spirit", SpiritsFx.Spirit.FEATHER_SPIRIT.id);
        done(h, p, "tap_a_tooth");
        Kept.choose(p, "spirit", SpiritsFx.Spirit.SEVERED_HANDS.id);
        h.assertTrue(cast(p, "tap_a_tooth") == AbilityWheel.Result.REFUSED, "no third one at Sequence 5");
        SoulCore.setSequence(p, 4);
        done(h, p, "tap_a_tooth");
        h.succeed();
    }

    private static void hunt(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p, SpiritsFx.Spirit.MUD_SPIRIT);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 10.5, 1000), aside = mob(h, 8.5, 10.5);
        done(h, p, "wild_hunt");
        h.runAfterDelay(50, () -> {
            h.assertTrue(lost(mob) >= 3 * DarknessGrowth.HUNT.at(5) - 1, "one spirit and two shades ride over it: " + lost(mob));
            h.assertTrue(Tide.points(mob) >= 1.5, "and leave their mark: " + Tide.points(mob));
            near(h, lost(aside), 0, "the lane is 5 blocks wide");
            h.assertTrue(Teeth.has(p, SpiritsFx.Spirit.MUD_SPIRIT), "it is back in its tooth");
            h.succeed();
        });
    }

    private static void breaks(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        teeth(h, p, SpiritsFx.Spirit.TERROR_BANSHEE);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), next = mob(h, EntityTypes.VINDICATOR, 5.5, 9.5, 1000);
        done(h, p, "break_a_tooth");
        h.runAfterDelay(20, () -> {
            for (Mob one : new Mob[]{mob, next}) h.assertTrue(lost(one) >= DarknessGrowth.TOOTH.at(4) - 1 && Moods.isInHorror(one), "it bursts, and leaves its mark: " + lost(one));
            h.assertTrue(!Teeth.has(p, SpiritsFx.Spirit.TERROR_BANSHEE), "the spirit is gone");
            h.succeed();
        });
    }

    private static void bloodlines(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(Bloodlines.ALL.size() == SpiritsFx.Blood.values().length, "every god has a blood");
        int n = 0;
        float[] burnt = {0};
        for (SpiritsFx.Blood blood : SpiritsFx.Blood.values()) h.runAfterDelay(2 + 30 * n++, () -> {
            Mob mob = mob(h, EntityTypes.HUSK, 1.5, 6.5, 140);                              // a new one each time: Death's serves you afterwards
            mob.setNoAi(true);
            Spells.faceNow(mob, p.getEyePosition());
            p.setPos(at(h, 1.5, 1.5));
            look(p, 0, 0);
            Bloodlines.gives(p, blood, 0);
            h.assertTrue(Bloodlines.of(p) == blood, "yours: " + blood.title);
            h.assertTrue(cast(p, "bloodline") == AbilityWheel.Result.DONE, blood.title + " answers");
            h.runAfterDelay(28, () -> {
                burnt[0] += lost(mob);
                mob.discard();
            });
        });
        h.runAfterDelay(30 * n + 10, () -> {
            h.assertTrue(burnt[0] > 40, "the sun and the storm burn it: " + burnt[0]);
            h.succeed();
        });
    }

    private static void commander(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        teeth(h, p);
        Mob dead = mob(h, EntityTypes.HUSK, 1.5, 7.5, 140), alive = mob(h, 3.5, 7.5);
        Mob wild = WildSpirits.comes(h.getLevel(), at(h, 5.5, 5.5), SpiritsFx.Spirit.SHADOW, 1200, false);
        done(h, p, "commander_of_spirits");
        h.assertTrue(Sleepers.isAsleep(dead) && !Sleepers.isAsleep(alive), "the dead fall asleep, the living do not");
        h.runAfterDelay(50, () -> {
            h.assertTrue(Marionette.isMarionetteOf(dead, p) && !Sleepers.isAsleep(dead), "it opens its eyes and is yours");
            h.assertTrue(Teeth.has(p, SpiritsFx.Spirit.SHADOW) && !wild.isAlive(), "wandering spirits go into your teeth");
            Marionette.release(dead);
            h.succeed();
        });
    }

    private static void callsOut(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        teeth(h, p);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "call_the_spirit_out");
        h.runAfterDelay(5, () -> {
            h.assertTrue(Root.has(mob, RootRestriction.ATTACK) && Root.has(mob, RootRestriction.MOVE), "nobody is in it");
            mob.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10);
            near(h, lost(mob), 30, "three times the damage");
            mob.invulnerableTime = 0;
            Spells.strike(p, mob, 200);
            h.assertTrue(!mob.isAlive() && Teeth.has(p, SpiritsFx.Spirit.SHADOW), "the body dies first: the spirit is yours");
            h.succeed();
        });
    }

    private static void singOutThere(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 17.5, 1000);
        done(h, p, "walk_in_dreams");
        h.runAfterDelay(15, () -> {
            p.setPos(at(h, 1.5, 11.5));
            look(p, 0, 0);
            h.runAfterDelay(2, () -> {
                done(h, p, "requiem");
                h.assertTrue(Elsewhere.isAway(p), "it does not wake you");
                h.runAfterDelay(15, () -> {
                    h.assertTrue(Root.has(mob, RootRestriction.MOVE), "your soul hums");
                    done(h, p, "knell");
                    h.runAfterDelay(15, () -> {
                        h.assertTrue(lost(mob) > 5 && Elsewhere.isAway(p), "and rings: " + lost(mob));
                        h.succeed();
                    });
                });
            });
        });
    }

    private static void guards(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p, SpiritsFx.Spirit.EVIL_SPIRIT);
        Mob near = mob(h, 1.5, 5.5), far = mob(h, 1.5, 15.5);
        done(h, p, "walk_in_dreams");
        h.runAfterDelay(60, () -> {
            h.assertTrue(Elsewhere.isAway(p) && lost(near) > 4, "two spirits guard your body: " + lost(near));
            near(h, lost(far), 0, "6 blocks around");
            h.succeed();
        });
    }

    private static void singsAlong(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        teeth(h, p);
        h.assertTrue(!Spirits.singsAlong(p), "nobody sings along");
        Teeth.add(p, SpiritsFx.Spirit.TERROR_BANSHEE);
        h.assertTrue(Spirits.singsAlong(p), "she does");
        SoulCore.setSequence(p, 6);
        h.assertTrue(!Spirits.singsAlong(p), "not before Sequence 5");
        h.succeed();
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 7.5, 1000);
        mob.setNoAi(true);
        BeyonderMobs.make(mob, DarknessPathway.PATHWAY, 5);
        mob.setTarget(p);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility tap = null, requiem = null, hunt = null;
        for (var one : MobAbilities.of(DarknessPathway.PATHWAY)) {
            if (one.name().equals("Tap a Tooth")) tap = one;
            if (one.name().equals("Requiem")) requiem = one;
            if (one.name().equals("Wild Hunt")) hunt = one;
        }
        requiem.cast().run(mob, p, h.getLevel());
        h.assertTrue(Root.has(p, RootRestriction.MOVE), "it hums, and you stand still");
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility taps = tap, rides = hunt;
        for (int i = 0; i < 5; i++) h.runAfterDelay(50 + 30 * i, () -> h.assertTrue(DarknessMobs.teeth(mob) > 0 && taps.cast().run(mob, p, h.getLevel()), "another one"));
        h.runAfterDelay(49, () -> {
            h.assertTrue(lost(p) > 5, "and then the bell: " + lost(p));
            p.setHealth(1000);
            rides.cast().run(mob, p, h.getLevel());
        });
        h.runAfterDelay(210, () -> {
            h.assertTrue(DarknessMobs.teeth(mob) == 0, "after the fifth it has nothing left");
            h.assertTrue(lost(p) > 20 && p.isAlive(), "all of them struck: " + lost(p));
            h.succeed();
        });
    }
}

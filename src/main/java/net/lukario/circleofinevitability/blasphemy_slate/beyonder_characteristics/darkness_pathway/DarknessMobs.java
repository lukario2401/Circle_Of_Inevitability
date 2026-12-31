package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.world.entity.player.Player;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.HashSet;

/**
 * Creatures of the Darkness Pathway, for what the seven keys can do. Each can be beaten by noticing one thing (DARKNESS.md says which). Another power: one
 * more register(...) with an .entry of its own.
 */
public final class DarknessMobs {

    static final int SWINGS = 4, BETWEEN = 50, BELL = 30;
    static final float TAP = 6;
    /** What sits in the teeth of a Spirit Warlock you meet, in the order in which it comes out. */
    static final SpiritsFx.Spirit[] TEETH = {SpiritsFx.Spirit.MUD_SPIRIT, SpiritsFx.Spirit.LAMPLIGHTER, SpiritsFx.Spirit.SEVERED_HANDS, SpiritsFx.Spirit.TERROR_BANSHEE, SpiritsFx.Spirit.EVIL_SPIRIT};
    private static final String TAPPED = "darkness_tapped";

    private DarknessMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAutoKit.handMadeOnly(DarknessPathway.PATHWAY);
        // the torch beside you goes out first: never rely on a single light
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Lights Out", 9, 200, 24).entry("lights_out").when((mob, target, sl) -> !LightsOut.near(sl, target.position(), 5, 1).isEmpty()).cast((mob, target, sl) -> {
            for (var pos : LightsOut.near(sl, target.position(), 5, 1)) Lamps.goesDark(mob, sl, net.minecraft.world.phys.Vec3.atCenterOf(pos), DarknessPathway.sequenceOf(mob));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Black Crescent", 9, 50, 16).entry("black_crescent").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            BlackCrescent.throwsOne(mob, sl);
            return true;
        }));
        // silver letters float round it: hit it
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 2, false, "Crimson Cry", 8, 100, 16).entry("crimson_cry").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            return CrimsonCry.cries(mob, sl);
        }));
        poem("lullaby", 8, 340);
        poem("the_threat_of_horror", 8, 400);
        poem("pacify", 6, 420);
        // your feet are wet, then your knees, and then it pulls: into the light in time
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 3, false, "Undertow", 7, 160, 24).entry("undertow").sight().when((mob, target, sl) -> Tide.of(target) >= 4).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Undertow.pulls(mob, sl, MobSpells.groundUnder(mob, sl, target));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 3, false, "Nightmare Limbs", 7, 700, 12).entry("nightmare_limbs").when((mob, target, sl) -> !NightmareLimbs.has(mob)).cast((mob, target, sl) -> {
            NightmareLimbs.grows(mob, sl, NightmareLimbs.LASTS);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Wolf's Jaws", 4, 120, 28).entry("wolfs_jaws").sight().cast((mob, target, sl) -> {
            WolfsJaws.bites(mob, sl, target, DarknessGrowth.JAWS.floatAt(DarknessPathway.sequenceOf(mob)), 1, new HashSet<>());
            return true;
        }));
        // darkness runs out of it like water: stay outside and shoot
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Night Domain", 4, 1000, 12).entry("night_domain").when((mob, target, sl) -> NightDomain.of(mob) == null).cast((mob, target, sl) -> {
            NightDomain.opens(mob, sl, NightFx.Water.BLACK);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Demonic Wolf", 4, 2400, 20).entry("demonic_wolf").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .6f && !DemonicWolf.is(mob)).cast((mob, target, sl) -> {
            DemonicWolf.grows(mob, sl);
            return true;
        }));
        // everybody hears it: one second for a ward or a lamp
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Sword of Darkness", 3, 700, 20).entry("sword_of_darkness").sight().when((mob, target, sl) -> !SwordOfDarkness.holds(mob)).cast(DarknessMobs::draws));
        // it hums, and your wolves lie down; then a bell rings beside you: do not stay calm, strike something
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 4, false, "Requiem", 6, 320, 16).entry("requiem").sight().cast((mob, target, sl) -> {
            SpiritsFx.requiem(Eyes.all(sl), mob, target, Requiem.WIDE);
            for (LivingEntity one : Spells.enemiesAround(mob, sl, target.position(), Requiem.WIDE)) Requiem.rests(mob, sl, one);
            Later.run(sl, BELL, () -> { if (mob.isAlive() && target.isAlive() && target.level() == sl) Knell.rings(mob, sl, target); });
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 4, false, "Knell", 6, 140, 24).entry("knell").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Knell.rings(mob, sl, target);
            return true;
        }));
        // it clicks its teeth, and every time something else comes out: count to five
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 4, false, "Tap a Tooth", 5, 120, 20).entry("tap_a_tooth").sight().when((mob, target, sl) -> teeth(mob) > 0).cast(DarknessMobs::taps));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 4, false, "Wild Hunt", 5, 600, 20).entry("wild_hunt").sight().when((mob, target, sl) -> teeth(mob) > 1).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            List<SpiritsFx.Spirit> riders = new ArrayList<>(List.of(TEETH).subList(TEETH.length - teeth(mob), TEETH.length));
            WildHunt.rides(mob, sl, mob.position(), target.position().subtract(mob.position()).multiply(1, 0, 1).normalize(), riders, .5f);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 5, false, "Dark Mist", 4, 700, 24).entry("dark_mist").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .7f && !DarkMist.isIn(mob)).cast((mob, target, sl) -> {
            DarkMist.closes(mob, sl, mob, DarknessPathway.sequenceOf(mob));
            return true;
        }));
        // it is not there, then your legs are not there either: look for pencil lines, it stands still while it draws one
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 5, false, "Erase a Part", 2, 500, 20).entry("erase_a_part").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            return ErasePart.gone(mob, sl, target, ConcealmentFx.Part.LEGS);
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 5, false, "Cross Out", 2, 160, 22).entry("cross_out").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Root.applyOwned(mob, "darkness_draws", CrossOut.DRAWS + 5, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
            CrossOut.draws(mob, sl);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 5, false, "Unwritten", 2, 400, 32).entry("unwritten").sight().when((mob, target, sl) -> target instanceof Player).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Unwritten.puts(mob, sl, target);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 5, false, "Reveal", 2, 400, 40).entry("reveal").when((mob, target, sl) -> Reveal.isHidden(target)).cast((mob, target, sl) -> {
            Reveal.reveals(mob, sl);
            return true;
        }));
        // a black star over your head: do not come near your friends with it, and be somewhere safe when it closes its hand
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 6, false, "Curse of Misfortune", 4, 700, 28).entry("curse_of_misfortune").sight().when((mob, target, sl) -> !Curse.hasStar(target)).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            return Curse.curses(mob, sl, target);
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 6, false, "Let It Happen", 4, 200, 28).entry("let_it_happen").sight().when((mob, target, sl) -> net.lukario.circleofinevitability.status.Misfortune.level(target) > 0).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Curse.letsHappen(mob, sl, List.of(target));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 6, false, "Ill-Fated Ground", 2, 900, 32).entry("ill_fated_ground").when((mob, target, sl) -> IllFated.where(mob) == null).cast((mob, target, sl) -> {
            IllFated.opens(mob, sl, MobSpells.groundUnder(mob, sl, target), IllFated.WIDE, IllFated.LASTS);
            return true;
        }));
        // you stumble, a stone falls, and it rides over you: the ground trembles for half a second, step to the side
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 6, false, "Black Charge", 1, 240, 28).entry("black_charge").sight().when((mob, target, sl) -> !BlackCharge.isRiding(mob)).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            net.minecraft.world.phys.Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
            if (way.lengthSqr() < .01) return false;
            BlackCharge.charges(mob, sl, way.normalize());
            return true;
        }));
        // it looks at you: stand still for three seconds, the hardest thing to do is the right one
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 7, false, "The Look", 3, 300, 24).entry("the_look").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            TheLook.looks(mob, sl, List.of(target));
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 7, false, "Your Deepest Fear", 3, 500, 24).entry("your_deepest_fear").sight().when((mob, target, sl) -> !DeepestFear.haunts(target)).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            DeepestFear.comes(mob, sl, target);
            return true;
        }));
        // stay in the light, and keep it burning
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 7, false, "Something in the Dark", 3, 900, 24).entry("something_in_the_dark").when((mob, target, sl) -> !InTheDark.isThere(mob)).cast((mob, target, sl) -> {
            InTheDark.comes(mob, sl);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 7, false, "Dead of Fright", 2, 240, 16).entry("dead_of_fright").when((mob, target, sl) -> Moods.isInHorror(target)).cast((mob, target, sl) -> {
            DeadOfFright.stops(mob, sl, DeadOfFright.afraid(mob, sl));
            return true;
        }));
        // something opens one eye: do not move while it looks
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 7, false, "The Night Looks Back", 0, 900, 40).entry("the_night_looks_back").when((mob, target, sl) -> !NightLooksBack.isOpen(mob)).cast((mob, target, sl) -> {
            NightLooksBack.opens(mob, sl, mob.position(), NightLooksBack.WIDE);
            return true;
        }));
        // the sun goes out: it is stronger in the dark, and cannot die in it. Bring light
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Nightfall", 0, 2600, 64).entry("nightfall").when((mob, target, sl) -> !Endings.isNight(mob)).cast((mob, target, sl) -> {
            Endings.falls(mob, sl, false);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 1, false, "Reap", 0, 500, 40).entry("reap").sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Endings.reaps(mob, sl);
            return true;
        }));
    }

    /** How many teeth it has left: five, and then it has nothing. */
    static int teeth(Mob mob) { return TEETH.length - mob.getPersistentData().getIntOr(TAPPED, 0); }

    /** The next spirit in its teeth flies at them, strikes once and leaves its mark. */
    static boolean taps(Mob mob, LivingEntity target, ServerLevel sl) {
        SpiritsFx.Spirit spirit = TEETH[TEETH.length - teeth(mob)];
        mob.getPersistentData().putInt(TAPPED, mob.getPersistentData().getIntOr(TAPPED, 0) + 1);
        MobSpells.face(mob, target);
        net.minecraft.world.phys.Vec3 beside = target.position().add(Spells.rightOf(target).scale(1.4));
        SpiritsFx.taps(Eyes.all(sl), mob, spirit, beside.add(0, 1, 0));
        Later.run(sl, SpiritsFx.TOOTH_ANSWERS, () -> SpiritsFx.spiritAt(Eyes.all(sl), beside, Spells.yawOf(target.position().subtract(beside)), spirit, 30, DarknessPathway.tag("tooth", mob)));
        Later.run(sl, SpiritsFx.TOOTH_ANSWERS + 14, () -> {
            if (!mob.isAlive() || !target.isAlive() || target.level() != sl || target.position().distanceTo(beside) > 4) return;                // it strikes where you stood: step away
            SpiritsFx.riderStrikes(Eyes.all(sl), target, Spells.yawOf(target.position().subtract(beside)));
            Spirits.One one = Spirits.ALL.get(spirit);
            Spirits.strikes(mob, target, TAP * one.blow);
            if (target.isAlive()) one.mark.on(mob, target, sl);
        });
        return true;
    }

    private static void poem(String id, int sequence, int cooldown) {
        Poems.Verse verse = Poems.POEMS.get(id);
        MobAbilities.register(MobKit.ability(DarknessPathway.PATHWAY, 2, false, verse.look.title, sequence, cooldown, 14).entry(id).sight().when((mob, target, sl) -> !Poems.isReciting(mob)).cast((mob, target, sl) -> {
            Poems.begins(mob, sl, verse, 1, 0);
            return true;
        }));
    }

    private static boolean draws(Mob mob, LivingEntity target, ServerLevel sl) {
        SwordOfDarkness.draws(mob, sl);
        for (int i = 0; i < SWINGS; i++) Later.run(sl, NightFx.SWORD_DRAWN + 10 + i * BETWEEN, () -> {
            if (!mob.isAlive() || !target.isAlive() || target.level() != sl || mob.level() != sl || mob.distanceTo(target) > 32) return;
            MobSpells.face(mob, target);
            SwordOfDarkness.swings(mob, sl);
        });
        Later.run(sl, NightFx.SWORD_DRAWN + 20 + SWINGS * BETWEEN, () -> SwordOfDarkness.ends(mob));
        return true;
    }
}

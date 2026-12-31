package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Creatures of the Fool Pathway, for what keys 1 to 3 can do. Each can be beaten by noticing one thing (FOOL.md says which). Another power: one more register(...)
 * with an .entry of its own.
 */
public final class FoolMobs {

    static final int READ = 30, SNAPS = 20;
    static final String PAPER = "fool_is_paper";

    private FoolMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAutoKit.handMadeOnly(FoolPathway.PATHWAY);
        // it shows you the card before it throws: read it
        add(1, "Throw a Card", "throw_a_card", 9, 70, 16, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            CardsFx.Card card = Deck.first(mob);
            Vec3 at = mob.getEyePosition().add(target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(.8));
            CardsFx.shows(Eyes.all(sl), card, at, mob.getYHeadRot(), .7f, READ, FoolPathway.tag("mob_card", mob));
            Later.run(sl, READ, () -> {
                if (!mob.isAlive() || !target.isAlive()) return;
                MobSpells.face(mob, target);
                Deck.next(mob);
                Deck.throwsOne(mob, sl, card, 1);
            });
            return true;
        });
        // it stands there and laughs, and nothing hurts it: do not strike it, the bill comes in four seconds
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 2, false, "Smile", 8, 400, 12).entry("smile").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .8f && !Smile.smiles(mob)).cast((mob, target, sl) -> {
            Root.applyOwned(mob, "fool_laughs", 80, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK));
            Smile.smiles(mob, sl);
            return true;
        }));
        add(2, "Paper Daggers", "paper_daggers", 8, 140, 18, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            PaperDaggers.throwsThem(mob, sl);
            return true;
        });
        // the next blow hits paper, and fingers snap behind you: fire burns the paper before
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 2, false, "Paper Figurine", 7, 500, 16).entry("paper_figurine").when((mob, target, sl) -> !mob.entityTags().contains(PAPER) && !mob.isOnFire()).cast((mob, target, sl) -> {
            mob.addTag(PAPER);
            PaperFx.folds(Eyes.all(sl), mob);
            return true;
        }));
        add(3, "Air Bullet", "air_bullet", 7, 60, 32, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            AirBullet.snaps(mob, sl, AirBullet.STRENGTHS.getFirst());
            return true;
        });
        // the more of your eyes are closed, the harder: stand still and think
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 2, false, "Reveal", 7, 200, 24).entry("reveal").sight().when((mob, target, sl) -> FiveEyes.of(target, mob) >= 2).cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Reveal.reveals(mob, sl, target);
            return true;
        }));
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 2, false, "False Thought", 4, 500, 24).entry("false_thought").sight().when((mob, target, sl) -> FiveEyes.of(target, mob) >= 1).cast((mob, target, sl) -> FalseThought.thinks(mob, target, FoolingFx.Thought.SAVE_MYSELF)));
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 1, false, "Jam Fate", 2, 700, 32).entry("jam_fate").sight().when((mob, target, sl) -> !JamFate.has(target, FateFx.Jam.HITS)).cast((mob, target, sl) -> {
            JamFate.jams(mob, target, FateFx.Jam.HITS);
            return true;
        }));
        // you run, and you are back where you began: stop running
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 3, false, "No Way Out", 1, 1400, 14).entry("no_way_out").when((mob, target, sl) -> !Enclosure.isOpen(mob, "fool_no_way_out")).cast((mob, target, sl) -> {
            NoWayOut.closes(mob, sl, mob.position(), NoWayOut.TICKS);
            return true;
        }));
        add(3, "Lend a Concept", "lend_a_concept", 1, 500, 28, (mob, target, sl) -> {
            LendAConcept.lends(mob, target, mob.getRandom().nextBoolean() ? GraftFx.Idea.HEAVY : GraftFx.Idea.BRITTLE, 200, sl);
            return true;
        });
        add(3, "No Distance", "no_distance", 1, 160, 40, (mob, target, sl) -> {
            NoDistance.strikes(mob, sl, target);
            return true;
        });
        // everybody is drawn to it: one hard blow puts it out in its own hands
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 3, false, "The Star", 0, 2400, 24).entry("the_star").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .5f && !TheStar.is(mob)).cast((mob, target, sl) -> {
            TheStar.shines(mob, sl);
            return true;
        }));
    }

    private static void add(int key, String name, String entry, int sequence, int rest, double range, MobAbility.Cast cast) { MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, key, false, name, sequence, rest, range).entry(entry).sight().cast(cast)); }

    /** You hit it, and it was paper. */
    static boolean takes(LivingEntity who, DamageSource source) {
        if (!(who instanceof Mob mob) || !(source.getEntity() instanceof LivingEntity by) || by == who || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !mob.removeTag(PAPER)) return false;
        ServerLevel sl = (ServerLevel) mob.level();
        if (mob.isOnFire()) return false;                                                                 // paper burns
        PaperFx.takesTheBlow(Eyes.all(sl), mob.position(), mob.getYRot(), 1, mob);
        Vec3 behind = Teleport.standNear(mob, sl, by.position().subtract(Spells.flatLook(by).scale(6)), 4);
        if (behind != null) Teleport.of(mob).go(sl, behind);
        Later.run(sl, SNAPS, () -> {
            if (!mob.isAlive() || !by.isAlive() || by.level() != sl) return;
            MobSpells.face(mob, by);
            AirBullet.snaps(mob, sl, AirBullet.STRENGTHS.getFirst());
        });
        return true;
    }
}

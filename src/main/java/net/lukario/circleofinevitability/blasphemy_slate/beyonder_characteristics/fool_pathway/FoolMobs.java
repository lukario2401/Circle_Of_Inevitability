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
 * Creatures of the Fool Pathway, for what keys 1 to 7 can do. Each can be beaten by noticing one thing (FOOL.md says which). Another power: one more register(...)
 * with an .entry of its own.
 */
public final class FoolMobs {

    static final int READ = 30, SNAPS = 20;
    static final String PAPER = "fool_is_paper";

    private FoolMobs() {}

    static final int GETS_UP = 4, HALL = 8, HALL_TICKS = 300;
    static final float HALL_STRIKES = 5;
    private static final String GOT_UP = "fool_got_up";

    /** Sequence 2 and stronger: it dies, and it gets up near its body. The fifth time it stays down. */
    static boolean getsUp(LivingEntity who, DamageSource source) {
        if (!(who instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !FoolPathway.isFool(mob, 2) || Puppets.is(mob) || CallItUp.is(mob) || Lies.is(mob) != null || net.lukario.circleofinevitability.status.Marionette.isSummoned(mob)) return false;
        int times = mob.getPersistentData().getIntOr(GOT_UP, 0);
        if (times >= GETS_UP || !net.lukario.circleofinevitability.combat.DeathSaves.allowed(mob, source, false)) return false;
        mob.getPersistentData().putInt(GOT_UP, times + 1);
        FormsFx.dies(Eyes.all(sl), mob);
        Vec3 near = Teleport.standNear(mob, sl, mob.position().add(mob.getRandom().nextInt(9) - 4, 0, mob.getRandom().nextInt(9) - 4), 4);
        mob.setHealth(mob.getMaxHealth() / 2);
        mob.clearFire();
        net.lukario.circleofinevitability.status.HiddenBody.hide(mob, 40);
        net.lukario.circleofinevitability.combat.DeathSaves.grace(mob, 50);
        Root.applyOwned(mob, "fool_dead", 50, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        Later.run(sl, 40, () -> {
            if (!mob.isAlive()) return;
            if (near != null) Teleport.of(mob).ignoringTeleportRoots().go(sl, near);
            FormsFx.returns(Eyes.all(sl), mob.position(), mob.getYRot(), 1);
        });
        return true;
    }

    /** A hall full of people, and all of them attack except one. The one who does not is the Fool. */
    static void hall(Mob mob, LivingEntity target, ServerLevel sl) {
        int own = mob.getRandom().nextInt(HALL + 1);
        Vec3 middle = target.position();
        for (int i = 0; i <= HALL; i++) {
            double way = Math.PI * 2 * i / (HALL + 1);
            Vec3 at = Teleport.standNear(mob, sl, middle.add(Math.cos(way) * 6, 0, Math.sin(way) * 6), 3);
            if (at == null) continue;
            if (i == own) {
                Teleport.of(mob).go(sl, at);
                continue;
            }
            Lies.Lie one = Images.stands(mob, sl, at, mob.getYRot(), "hall", HALL, HALL_TICKS, 4, true, null);
            if (one != null) one.free().every((lie, level) -> { if (lie.body != null && lie.body.isAlive() && target.isAlive() && lie.age() % 20 == 0 && lie.body.distanceTo(target) < 2.6) {
                lie.body.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                FoolPathway.strikeFlat(mob, target, HALL_STRIKES, FoolPathway.How.STILL);
            } }).onEnd(lie -> Images.gone(lie.body)).put();
        }
        Root.applyOwned(mob, "fool_watches", HALL_TICKS, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
    }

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
        // a villager you know waves at you: your wolf growls at it, and it has nothing to sell (wearsAFace)
        add(4, "Wipe the Face", "wipe_the_face", 6, 260, 16, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            WipeTheFace.wipes(mob, sl, target, true);
            return true;
        });
        // you get slower and do not know why: find the one who holds their hand as if there were strings in it, or let something hurt you
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 5, false, "Take the Threads", 5, 400, 24).entry("take_the_threads").sight().when((mob, target, sl) -> TakeThreads.by(mob).isEmpty() && !TakeThreads.taken(target) && TakeThreads.why(mob, target) == null && mob.distanceTo(target) <= TakeThreads.reach(mob)).cast((mob, target, sl) -> {
            TakeThreads.begins(mob, mob, target);
            return true;
        }));
        add(5, "Pull a Thread", "pull_a_thread", 5, 160, 24, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            PullAThread.pulls(mob, sl, target);
            return true;
        });
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 5, false, "Change Places", 4, 300, 24).entry("change_places").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .6f && mob.distanceTo(target) < 8).cast(ChangePlaces::mobs));
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 5, false, "Old Threads", 1, 900, 24).entry("old_threads").sight().cast((mob, target, sl) -> OldThreads.wakes(mob, sl, target.position()) > 0));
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
        // the lamps flicker, and your friend strikes you: leave the light
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 6, false, "Something Is Wrong", 4, 900, 14).entry("something_is_wrong").when((mob, target, sl) -> !SomethingIsWrong.has(mob)).cast((mob, target, sl) -> {
            SomethingIsWrong.makes(mob, sl, mob.position());
            return true;
        }));
        // it opens its sleeve: do not stand in front of it
        add(6, "Let Them Out", "let_them_out", 4, 200, 7, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            LetThemOut.out(mob, sl);
            return true;
        });
        add(6, "Struck by a Miracle", "struck_by_a_miracle", 2, 320, 30, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            StruckByAMiracle.strikes(mob, sl, target, MysteriesFx.Miracle.any(mob.getRandom()));
            return true;
        });
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 6, false, "The Curtain", 1, 1800, 10).entry("the_curtain").when((mob, target, sl) -> !TheCurtain.stands(mob)).cast((mob, target, sl) -> {
            TheCurtain.falls(mob, sl);
            return true;
        }));
        // it reaches into the fog, and what you have suffered lately opens again: heal, or stay out of its sight for a while
        add(7, "Old Wounds", "old_wounds", 3, 180, 32, (mob, target, sl) -> {
            MobSpells.face(mob, target);
            OldWounds.opens(mob, sl, target);
            return true;
        });
        // the last three bosses you have killed step out of the fog, all gray, and stay two minutes: you have to last
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 7, false, "Call It Up", 3, 3600, 24).entry("call_it_up").when((mob, target, sl) -> !CallItUp.is(mob) && CallItUp.of(mob).isEmpty()).cast(CallItUp::against));
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 7, false, "Fog and Frost", 3, 1400, 12).entry("fog_and_frost").when((mob, target, sl) -> !FogAndFrost.stands(mob)).cast((mob, target, sl) -> {
            FogAndFrost.pours(mob, sl, mob.position());
            return true;
        }));
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 7, false, "Borrow from Yesterday", 3, 1800, 24).entry("borrow_from_yesterday").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .5f && !Yesterday.is(mob)).cast((mob, target, sl) -> {
            Yesterday.borrows(mob, mob, sl, false);
            return true;
        }));
        // a piece of the past stands around it: a roof helps in the harbour, a lamp in the city, and outside nothing happens at all
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 7, false, "A Scene from the Past", 2, 1600, 14).entry("a_scene_from_the_past").when((mob, target, sl) -> Scenes.of(mob).isEmpty()).cast((mob, target, sl) -> {
            HistoryFx.Scene[] all = {HistoryFx.Scene.CONSULS, HistoryFx.Scene.BATTLEFIELD, HistoryFx.Scene.SILVER, HistoryFx.Scene.HARBOUR};
            Scenes.comes(mob, sl, all[mob.getRandom().nextInt(all.length)], mob.position());
            return true;
        }));
        // it falls apart into worms: keep 12 blocks away until it is over, it is weak afterwards
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 6, false, "Mythical Form", 4, 2400, 24).entry("mythical_form").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .5f && !FoolForms.is(mob) && !net.lukario.circleofinevitability.status.GiantForm.isGiant(mob)).cast((mob, target, sl) -> {
            FoolForms.grows(mob, sl);
            return true;
        }));
        // a hall full of people, and all of them attack you except one: that one is the Fool
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 2, false, "A Hall Full of People", 0, 1600, 24).entry("illusion").sight().when((mob, target, sl) -> !FoolForms.is(mob)).cast((mob, target, sl) -> {
            hall(mob, target, sl);
            return true;
        }));
        // everybody is drawn to it: one hard blow puts it out in its own hands
        MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, 3, false, "The Star", 0, 2400, 24).entry("the_star").when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * .5f && !TheStar.is(mob)).cast((mob, target, sl) -> {
            TheStar.shines(mob, sl);
            return true;
        }));
    }

    private static void add(int key, String name, String entry, int sequence, int rest, double range, MobAbility.Cast cast) { MobAbilities.register(MobKit.ability(FoolPathway.PATHWAY, key, false, name, sequence, rest, range).entry(entry).sight().cast(cast)); }

    /** Sequence 6 and stronger, as long as it has nothing to fight: a villager who waves at whoever comes near. It drops the face as soon as it fights. */
    static void wearsAFace(Mob mob) {
        if (!(mob.level() instanceof ServerLevel sl) || !FoolPathway.isFool(mob, 6) || Puppets.is(mob)) return;
        boolean wears = TakeAFace.wears(mob);
        if (mob.getTarget() != null || mob.getLastHurtByMob() != null) {
            if (wears) TakeAFace.off(mob, false);
            return;
        }
        if (!wears) {
            if (mob.getBbHeight() < 2.4f && sl.getNearestPlayer(mob, 48) != null) TakeAFace.mobWears(mob, sl, new net.lukario.circleofinevitability.combat.Guise.Look(net.lukario.circleofinevitability.combat.Guise.Kind.CREATURE, "minecraft:villager", "Villager", new net.minecraft.nbt.CompoundTag()));
        } else if (sl.getNearestPlayer(mob, 16) instanceof net.minecraft.world.entity.player.Player near) {
            mob.getLookControl().setLookAt(near);
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            for (net.minecraft.world.entity.animal.wolf.Wolf wolf : sl.getEntitiesOfClass(net.minecraft.world.entity.animal.wolf.Wolf.class, mob.getBoundingBox().inflate(12), net.minecraft.world.entity.animal.wolf.Wolf::isTame)) {
                wolf.getLookControl().setLookAt(mob);
                sl.playSound(null, wolf.blockPosition(), net.minecraft.sounds.SoundEvents.RAVAGER_ROAR, net.minecraft.sounds.SoundSource.NEUTRAL, .25f, 1.9f);
            }
        }
    }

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

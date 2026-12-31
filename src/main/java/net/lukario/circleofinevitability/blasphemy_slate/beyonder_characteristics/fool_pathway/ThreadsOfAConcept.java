package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Works;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Threads of a Concept: whatever an enemy's power has made within your reach is yours and turns on its maker (combat/Works: every field, law, dome, wall and cage). */
final class ThreadsOfAConcept {

    static final double REACH = 96;
    static final int IN_BODY = 60, CURSE = 4;

    private ThreadsOfAConcept() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        return turns(player, sl) == 0 ? FoolPathway.refuse(player, "No enemy's power is at work here") : AbilityWheel.Result.DONE;
    }

    /** How many things were theirs and are yours. */
    static int turns(LivingEntity you, ServerLevel sl) {
        Eyes all = Eyes.all(sl);
        int many = 0;
        for (Works.Work one : Works.near(sl, you.position(), REACH, owner -> Spells.isEnemy(you, owner))) {          // a storm, a field of ice, a barrier
            if (one.reading().reader() == you) continue;
            double radius = Math.clamp(one.radius(), 1, 24);
            if (one.counts()) ThreadsFx.conceptTaken(all, one.center(), radius, one.owner().position(), "fool_concept_" + many);
            Later.run(sl, ThreadsFx.CONCEPT_TURNS, () -> one.reading().favour(you));
            many++;
        }
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(you.position(), you.position()).inflate(REACH), shot -> shot.isAlive() && shot.getOwner() instanceof LivingEntity by && Spells.isEnemy(you, by))) {
            if (many < 24) ThreadsFx.thread(all, shot.position(), you.getEyePosition(), true, 10, "fool_shot_" + shot.getId());
            if (Graft.projectileBack(shot, shot.getOwner(), you)) many++;                                              // a falling star
        }
        List<LivingEntity> foes = Spells.enemiesAround(you, sl, you.position(), REACH);
        if (!foes.isEmpty()) {                                                                                            // a curse
            List<LivingEntity> side = new ArrayList<>(Spells.alliesAround(you, sl, you.position(), 16));
            if (!side.contains(you)) side.add(you);
            for (LivingEntity one : side) for (MobEffectInstance bad : List.copyOf(Spells.harmfulEffects(one))) {
                LivingEntity to = one.getLastHurtByMob() != null && foes.contains(one.getLastHurtByMob()) ? one.getLastHurtByMob() : Spells.nearest(foes, one.position());
                one.removeEffect(bad.getEffect());
                to.addEffect(new MobEffectInstance(bad.getEffect(), Math.max(200, bad.getDuration()), Math.min(CURSE, bad.getAmplifier())), you);
                many++;
            }
        }
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(you.position(), you.position()).inflate(REACH), one -> one != you && one.isAlive() && !one.isSpectator() && Phase.isPhased(one) && !Spells.isFriend(you, one))) {
            Phase.leave(one);                                                                                              // somebody who has turned into an idea
            Vec3 at = one.getBoundingBox().getCenter();
            ThreadsFx.conceptTaken(all, at, 2, at, FoolPathway.tag("concept", one));
            int ticks = FoolPathway.hold(you, one, "concept", 0, IN_BODY);
            if (ticks > 0) Root.applyOwned(one, "fool_concept", ticks, Set.of(RootRestriction.MOVE, RootRestriction.ABILITIES));
            many++;
        }
        if (many > 0) ThreadsFx.reaches(all, you, 40, FoolPathway.tag("reaches", you));
        return many;
    }
}

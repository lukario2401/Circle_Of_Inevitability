package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Sublunary Eye abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit), with the looks of the
 * player's (SublunaryEyeFx).
 *
 *   1  Territory (9: a pulse round it)            2  Held in Sight (8: it cannot move while seen)
 *   3  Earth Spikes (7), Water Lash (7, sneak)     4  Giant's Fist (7: a painted fist falls)
 *   5  Phase Step (5: steps out of the canvas beside its target)
 *   6  Riot (3: madness and faltering)            7  Painting World (1: the world round its target is paint)
 */
public final class SublunaryEyeMobs {

    private static final String P = SublunaryEye.PATHWAY;
    private static final int INK = 0x6C5CE7, PAINT = 0xC08A7A;

    private SublunaryEyeMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Territory", 9, 140, 5)
                .cast((mob, target, sl) -> {
                    SublunaryEyeFx.territoryPulse(sl, mob.position(), 5);
                    MobKit.burst(mob, sl, mob.position(), 5, MobKit.damage(9), INK,
                            enemy -> MobKit.effect(enemy, MobEffects.SLOWNESS, 60, 0));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Held in Sight", 8, 200, 16).weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    SublunaryEyeFx.heldInSight(sl, target);
                    Root.apply(target, Spells.holdLength(target, 40), RootRestriction.MOVE, RootRestriction.JUMP);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Earth Spikes", 7, 100, 14).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Vec3 way = target.position().subtract(mob.position());
                    SublunaryEyeFx.earthSpikes(sl, mob.position(), way, way.length());
                    SublunaryEyeFx.earthSpikeAt(sl, target.position());
                    MobSpells.strike(mob, target, MobKit.damage(7));
                    Spells.push(target, target.position().subtract(0, 1, 0), 0.2, 0.5);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Water Lash", 7, 80, 14).weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    SublunaryEyeFx.waterLash(sl, mob, MobSpells.chestOf(target));
                    MobSpells.strike(mob, target, MobKit.damage(7));
                    target.clearFire();
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Giant's Fist", 7, 200, 18).sight()
                .cast((mob, target, sl) -> {
                    Vec3 ground = MobSpells.groundUnder(mob, sl, target);
                    SublunaryEyeFx.giantsFist(sl, ground, 2.5);
                    MobKit.burst(mob, sl, ground, 2.5, MobKit.damage(7) + 3f, PAINT, null);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Phase Step", 5, 200, 20).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > 5 && !Root.has(mob, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null) return false;
                    SublunaryEyeFx.phaseOut(sl, mob);
                    if (!MobSpells.stepTo(mob, sl, spot)) return false;
                    SublunaryEyeFx.phaseIn(sl, mob);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Riot", 3, 300, 18).sight()
                .cast((mob, target, sl) -> {
                    SublunaryEyeFx.riot(sl, target, 100, "mob_" + mob.getId() + "_riot_" + sl.getGameTime());
                    int madness = Madness.add(mob, target, 4);
                    SublunaryEyeFx.madness(sl, target, Math.max(1, madness));
                    Falter.apply(target, "observer_riot", 0.35f, 100);
                    MobSpells.strike(mob, target, MobKit.damage(3) * 0.5f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Painting World", 1, 800, 24).sight()
                .cast((mob, target, sl) -> {
                    Vec3 center = target.position();
                    SublunaryEyeFx.paintingWorld(sl, center, 8, 120, true, "mob_" + mob.getId() + "_world_" + sl.getGameTime());
                    MobKit.zone(mob, sl, center, 8, 120, 20, MobKit.damage(1) / 6f, INK,
                            enemy -> MobKit.effect(enemy, MobEffects.SLOWNESS, 40, 1));
                    return true;
                }));
    }
}

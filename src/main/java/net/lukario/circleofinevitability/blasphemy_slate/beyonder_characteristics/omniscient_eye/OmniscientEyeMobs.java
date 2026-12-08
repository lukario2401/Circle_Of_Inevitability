package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.omniscient_eye;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.List;

/**
 * Omniscient Eye abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobKit).
 *
 *   1  Reading (9: its weakness read)          2  Deduction (8: a bolt where it will be)
 *   3  Reconstruction (7: when hurt)           4  Replication (6: casts one of its Beyonder target's own mob abilities)
 *   5  Mystic Arts (6: three bolts)            6  Fate and Cognizing (4: silenced and faltering)
 *   7  Omniscience (2: knowledge it cannot bear)
 */
public final class OmniscientEyeMobs {

    private static final String P = "Omniscient Eye";
    private static final int GOLD = 0xD1A94B, ARCANE = 0x9A7AE8;

    private OmniscientEyeMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Reading", 9, 200, 16).weight(12).sight()
                .cast((mob, target, sl) -> {
                    Vulnerable.add(target, 0.15f, 0.25f, 160);
                    MobKit.line(sl, mob.getEyePosition(), MobSpells.chestOf(target), GOLD, 0.8f);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Deduction", 8, 60, 18).weight(14).sight()
                .cast((mob, target, sl) -> MobKit.bolt(mob, target, sl, MobKit.damage(8), ARCANE, SoundEvents.ENCHANTMENT_TABLE_USE)));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Reconstruction", 7, 400, 16)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f))
                .cast((mob, target, sl) -> {
                    mob.heal(mob.getMaxHealth() * 0.25f);
                    MobKit.puff(sl, MobSpells.chestOf(mob), GOLD, 20, 0.5);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Replication", 6, 300, 24).sight()
                .when((mob, target, sl) -> !copyable(mob, target).isEmpty())
                .cast((mob, target, sl) -> {
                    List<MobAbility> copies = copyable(mob, target);
                    if (copies.isEmpty()) return false;
                    MobAbility copy = copies.get(sl.getRandom().nextInt(copies.size()));
                    MobKit.line(sl, MobSpells.chestOf(target), mob.getEyePosition(), GOLD, 1f);
                    return copy.cast().run(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Mystic Arts", 6, 120, 18).weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobKit.volley(mob, target, sl, 3, 6, t -> MobKit.bolt(mob, t, sl, MobKit.damage(6) * 0.5f, ARCANE, SoundEvents.EVOKER_CAST_SPELL));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Fate and Cognizing", 4, 300, 18).sight()
                .cast((mob, target, sl) -> {
                    Silence.apply(target, Spells.holdLength(target, 80));
                    Falter.apply(target, "omniscient_eye_cognizing", 0.3f, 120);
                    MobKit.puff(sl, target.getEyePosition(), GOLD, 16, 0.3);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Omniscience", 2, 500, 24).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Madness.add(mob, target, 5);
                    Blind.apply(target, Spells.holdLength(target, 60));
                    Spells.strikeTrue(mob, target, MobKit.damage(2));
                    MobKit.puff(sl, target.getEyePosition(), ARCANE, 30, 0.6);
                    return true;
                }));
    }

    /** Its target's Pathway's mob abilities that its target's Sequence knows (never another Replication). */
    private static List<MobAbility> copyable(Mob mob, LivingEntity target) {
        String pathway = Beyonders.pathwayOf(target);
        if (pathway.equals(Beyonders.NO_PATHWAY) || pathway.equals(P)) return List.of();
        int sequence = Beyonders.sequenceOf(target);
        return MobAbilities.of(pathway).stream()
                .filter(a -> sequence <= a.sequence() && a.cast() != null)
                .toList();
    }
}

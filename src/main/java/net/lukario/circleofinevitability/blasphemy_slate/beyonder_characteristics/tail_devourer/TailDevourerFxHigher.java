package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Looks and sounds of keys 5 and 6 and the Mythical Forms of the Tail Devourer Pathway. The abilities only call these. */
final class TailDevourerFxHigher {
    private TailDevourerFxHigher() {}

    /** The mouth stands open. */
    static void maw(LivingEntity caster, ServerLevel sl, int ticks, boolean allSides) {
    }

    static void mawShuts(LivingEntity caster, ServerLevel sl) {
    }

    /** Something went down. */
    static void swallowed(LivingEntity caster, ServerLevel sl, Vec3 from, int rgb) {
    }

    static void spit(LivingEntity caster, ServerLevel sl, Vec3 to, int rgb) {
    }

    static void digested(LivingEntity caster, ServerLevel sl, int rgb) {
    }

    /** The oldest morsel goes off inside. */
    static void overeats(LivingEntity caster, ServerLevel sl, int rgb) {
    }

    /** Torn out of it as shining scraps that hang between the two. */
    static void deprive(LivingEntity caster, LivingEntity target, ServerLevel sl, int abilities) {
    }

    /** Now and then while they still can be bitten. */
    static void deprived(LivingEntity caster, LivingEntity target, ServerLevel sl) {
    }

    static void abilityEaten(LivingEntity caster, LivingEntity target, ServerLevel sl, int rgb) {
    }

    static void abilityReturns(LivingEntity owner, ServerLevel sl) {
    }

    static void eatCorruption(LivingEntity caster, LivingEntity from, ServerLevel sl) {
    }

    /** Ground that turns like water. */
    static void maelstrom(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
    }

    static void maelstromEats(LivingEntity caster, LivingEntity target, ServerLevel sl) {
    }

    static void maelstromEnds(LivingEntity caster, ServerLevel sl) {
    }

    static void swallowWhole(LivingEntity caster, LivingEntity target, ServerLevel sl) {
    }

    static void spatOut(LivingEntity caster, LivingEntity thrown, ServerLevel sl) {
    }

    static void breachDives(LivingEntity caster, ServerLevel sl) {
    }

    /** Every tick: only the fin shows. */
    static void breachSwims(LivingEntity caster, ServerLevel sl, Vec3 at, Vec3 way) {
    }

    /** Mouth first. */
    static void breachUp(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
    }

    static void sealEaten(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
    }

    /** It digests so long. */
    static void eatsCharacteristic(LivingEntity caster, ServerLevel sl, int rgb, int ticks) {
    }

    static void headGrows(LivingEntity caster, ServerLevel sl, int slot, int rgb) {
    }

    /** It dies instead of its owner; two small ones come up. */
    static void headFalls(LivingEntity caster, ServerLevel sl, int slot) {
    }

    /** Every second in a fight from Sequence 3: shadowy heads on their necks behind the shoulders, 0 = one that fell. */
    static void heads(LivingEntity caster, ServerLevel sl, List<Integer> colours) {
    }

    static void nineStrikes(LivingEntity caster, ServerLevel sl) {
    }

    /** Slot 8: its own, the human head that is all mouth. */
    static void headStrikes(LivingEntity caster, ServerLevel sl, int slot, LivingEntity target, int rgb) {
    }

    /** 4 Sea Monster, 3 Hydra, 2 Angel of Devouring, 1 Chaos Gastric Juices, 0 Tail Devourer. */
    static void formBegins(LivingEntity one, ServerLevel sl, int sequence) {
    }

    /** Every tick it is worn. */
    static void formBeats(LivingEntity one, ServerLevel sl, int sequence, int ticks) {
    }

    static void formEnds(LivingEntity one, ServerLevel sl, int sequence) {
    }

    /** Sequence 0: the great ring bites its own tail. */
    static void ringCloses(LivingEntity one, ServerLevel sl, double radius) {
    }
}

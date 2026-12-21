package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Words of Order on the Mist Sphere (round 2, part C): its tooltip line, and the triggers that ride on the
 * Uniqueness's own hooks. Once a second: Halt! (surrounded) and Release! (held). Each blow taken: the count for Exile!.
 * Silence!, Guilty! and the Edict of Peace are listeners of their own (WordsOfOrder.connect). Goes on the sphere as
 * .boon(WordsOfOrderBoon.BOON).
 */
public final class WordsOfOrderBoon implements UniquenessBoon {

    public static final WordsOfOrderBoon BOON = new WordsOfOrderBoon();

    private WordsOfOrderBoon() {}

    @Override
    public Component describe() {
        return Component.literal("Words of Order: the Broker's words bind, and lower Sequences obey them. Halt! holds those"
                + " who surround you; Silence! stops a Beyonder's cast at you; Exile! throws away one who keeps striking you;"
                + " Guilty! sentences a foe at its full guilt; the Edict of Peace (under half health, " + Math.round(ChaosMistTuning.EDICT_GRAY)
                + " Gray) lets no hand be raised against you; Release! speaks you free of roots and silence. Higher"
                + " Sequences strain against them or defy them.");
    }

    @Override
    public void second(Wielder w) {
        if (WordRelease.tryNow(w.level(), w.player())) return;      // free first: a held Broker cannot halt anyone
        WordHalt.tryNow(w.level(), w.player());
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        LivingEntity attacker = Graft.attackerOf(source);
        if (attacker != null && amount > 0) WordExile.struck(w.level(), w.player(), attacker);
        return amount;
    }
}

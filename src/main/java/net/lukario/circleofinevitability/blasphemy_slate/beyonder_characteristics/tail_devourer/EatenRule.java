package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Absence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * One rule or concept of the world that an Angel of Devouring can eat: its row in the menu, what it means that it is missing (an
 * Absence.Law) and what it does when it is spat out again. EatenRules and EatenConcepts hold one block for each; a new one is one more block.
 */
final class EatenRule {

    /** Spat out, once. gone: its absence, which ends right after this. might: how strong. False: it stays inside. */
    @FunctionalInterface
    interface Served {
        boolean serve(LivingEntity owner, ServerLevel sl, Absence gone, @Nullable LivingEntity target, Vec3 at, float might);
    }

    final String id, name;
    final boolean concept;
    final int rgb;
    /** For the menu: what it means while it is eaten, and served back. For a player who has lost it: one line. */
    String eaten = "", back = "", felt = "";
    final Absence.Law law;
    Consumer<Absence> every = gone -> {}, returns = gone -> {};
    Served served = (owner, sl, gone, target, at, might) -> false;

    private EatenRule(String id, String name, boolean concept, int rgb) {
        this.id = id;
        this.name = name;
        this.concept = concept;
        this.rgb = rgb;
        law = Absence.law("tail_devourer_" + id).onPulse(gone -> {
            every.accept(gone);
            TailDevourerFxHighest.ruleMissing(gone.sl(), gone.centre(), TailDevourerRules.shownRadius(gone), id, rgb);
        }).onEnd((gone, why) -> {
            returns.accept(gone);
            TailDevourerRules.returned(this, gone);
        });
    }

    static EatenRule rule(String id, String name, int rgb) { return new EatenRule(id, name, false, rgb); }
    static EatenRule concept(String id, String name, int rgb) { return new EatenRule(id, name, true, rgb); }

    EatenRule texts(String eaten, String back, String felt) {
        this.eaten = eaten;
        this.back = back;
        this.felt = felt;
        return this;
    }

    /** Its lines of the Law. onPulse and onEnd are taken: use every and returns. */
    EatenRule while_(Consumer<Absence.Law> lines) { lines.accept(law); return this; }
    /** Every second while it is missing, once. */
    EatenRule every(Consumer<Absence> action) { every = action; return this; }
    /** The world has it back: take back what only it kept up. */
    EatenRule returns(Consumer<Absence> action) { returns = action; return this; }
    EatenRule served(Served action) { served = action; return this; }

    /** Which one may eat it. */
    int sequence() { return concept ? TailDevourer.JUICES : TailDevourer.ANGEL; }
    String icon() { return TailDevourerFx.SMALL + (concept ? "concept_" : "rule_") + id; }
    boolean isMissing(@Nullable LivingEntity one) { return Absence.isMissing(law, one); }
}

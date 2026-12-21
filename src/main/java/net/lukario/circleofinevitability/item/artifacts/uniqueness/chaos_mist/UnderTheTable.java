package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Under the Table, the R tap of the Mist Sphere: ChaosMistKeys aims (ChaosMistTuning.UNDER_THE_TABLE_RANGE), takes the
 * item in your other hand (ChaosMist.offered) and calls Hooks.underTheTable, set to offer(...) here in ChaosMistWiring.
 * Contracts decides and makes the deal; this says how it went and shows it (a thread of mist between your hand and the
 * mob, a chime for a deal, smoke for a refusal, a sneer for a swindle).
 */
public final class UnderTheTable {
    private UnderTheTable() {}

    /** The hook: 'player' offers 'stack' to 'target'. True when something changed hands (a deal, a renewal, a swindle). */
    public static boolean offer(ServerPlayer player, LivingEntity target, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel sl)) return false;
        if (!(target instanceof Mob mob)) {
            player.sendOverlayMessage(Component.literal(target.getDisplayName().getString() + " cannot be dealt with."));
            return false;
        }
        String what = stack.getHoverName().getString();
        Contracts.Offer offer = Contracts.offer(player, mob, stack);
        say(player, sl, mob, offer, what);
        return offer.terms().result() != Contracts.Result.REFUSED;
    }

    private static void say(ServerPlayer player, ServerLevel sl, Mob mob, Contracts.Offer offer, String what) {
        Contracts.Terms terms = offer.terms();
        String name = mob.getDisplayName().getString();
        String items = terms.taken() + " " + what;
        switch (terms.result()) {
            case DEAL -> {
                Contract contract = offer.contract();
                if (contract == null) return;
                int seconds = (contract.ticksLeft(sl.getGameTime()) + 19) / 20;
                String line = name + " takes " + items + ". " + contract.kind().label
                        + (offer.renewed() ? " renewed" : "") + ": " + time(seconds) + ".";
                player.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.GRAY));
                if (terms.hiddenCost())
                    player.sendSystemMessage(Component.literal("Something in the deal was not as it seemed. Your Hex grows.")
                            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                thread(sl, player, mob, ParticleTypes.CLOUD);
                sl.sendParticles(ParticleTypes.ENCHANT, mob.getX(), mob.getY() + mob.getBbHeight(), mob.getZ(), 16, .3, .3, .3, .4);
                Spells.sound(sl, mob.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, .7f);
            }
            case SWINDLED -> {
                player.sendSystemMessage(Component.literal(name + " takes " + items + " and gives nothing back. A swindler.")
                        .withStyle(ChatFormatting.DARK_RED));
                thread(sl, player, mob, ParticleTypes.SMOKE);
                sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() + .3, mob.getZ(), 3, .3, .1, .3, 0);
                Spells.sound(sl, mob.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 1.3f);
            }
            case REFUSED -> {
                Contracts.Refusal why = terms.refusal();
                String line = name + ": " + (why == null ? "No deal." : why.message);
                if (why == Contracts.Refusal.TOO_LITTLE || why == Contracts.Refusal.HAGGLED)
                    line += " It wants about " + Math.round(terms.price()) + " worth.";
                player.sendOverlayMessage(Component.literal(line));
                sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() + .2, mob.getZ(), 6, .2, .1, .2, .01);
            }
        }
    }

    /** "45 s", "2 min 30 s". */
    static String time(int seconds) {
        if (seconds < 60) return seconds + " s";
        int minutes = seconds / 60, rest = seconds % 60;
        return minutes + " min" + (rest == 0 ? "" : " " + rest + " s");
    }

    /** A line of particles from the player's hand to the mob: the item passing through the mist. */
    private static void thread(ServerLevel sl, ServerPlayer player, Mob mob, ParticleOptions particle) {
        Vec3 from = player.getEyePosition().add(0, -.4, 0);
        Vec3 to = mob.position().add(0, mob.getBbHeight() * .6, 0);
        int steps = Math.max(4, (int) (from.distanceTo(to) * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            sl.sendParticles(particle, at.x, at.y, at.z, 1, .02, .02, .02, 0);
        }
    }
}

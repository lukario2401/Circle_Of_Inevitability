package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;

/**
 * Downside 1, "Deals bind you too": what a breach does to the one who broke the deal. The shadows of the deal close on
 * them: BREACH_HEALTH_SHARE of their max health through armour (damage type chaos_mist_breach, which is in
 * minecraft:bypasses_armor), then Wither for BREACH_WITHER_SECONDS. Contracts.breach calls it; the deal itself is closed
 * there.
 */
public final class ContractBreach {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "chaos_mist_breach"));

    private ContractBreach() {}

    public static DamageSource source(ServerLevel sl) {
        return new DamageSource(sl.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
    }

    /** How much a breach takes from someone with this max health. */
    public static float damage(float maxHealth) {
        return (float) (maxHealth * ChaosMistTuning.BREACH_HEALTH_SHARE);
    }

    /** The shadows of the deal hurt the player who broke it. */
    public static void punish(ServerPlayer player, Mob mob) {
        ServerLevel sl = (ServerLevel) player.level();
        player.invulnerableTime = 0;
        player.hurtServer(sl, source(sl), damage(player.getMaxHealth()));
        if (ChaosMistTuning.BREACH_WITHER_SECONDS > 0)
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, ChaosMistTuning.BREACH_WITHER_SECONDS * 20,
                    ChaosMistTuning.BREACH_WITHER_AMPLIFIER));
        sl.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 30, .45, .7, .45, .04);
        sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() * .6, mob.getZ(), 12, .3, .3, .3, .02);
        Spells.sound(sl, player.position(), SoundEvents.WITHER_AMBIENT, .7f, .6f);
        player.sendSystemMessage(Component.literal("You broke your deal with " + mob.getDisplayName().getString()
                + ". The shadows of the deal close on you.").withStyle(ChatFormatting.DARK_GRAY));
    }
}

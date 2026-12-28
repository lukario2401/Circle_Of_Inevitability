package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The passives of Sequences 5 and 4, and their own desires: Possession, then Survival and Knowledge. */
final class TreePassives {

    private static final Identifier HEARTS = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_godhood");
    private static final String CHOSEN = "patriarch_chosen", BIOMES = "patriarch_biomes";

    private TreePassives() {}

    static void check(ServerPlayer player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(HEARTS) != null && !Patriarch.isPatriarch(player, Patriarch.SUPPLICANT)) {
            health.removeModifier(HEARTS);
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    /** Once a second, Sequence 5 or stronger. */
    static void second(ServerPlayer player, ServerLevel sl) {
        check(player);
        // Tree spirit: on earth and in daylight
        if (player.tickCount % 40 < 20 && player.onGround() && sl.getBlockState(player.getOnPos()).is(BlockTags.DIRT) && Spells.inDaylight(sl, player.blockPosition()))
            player.heal(1f);
        if (Patriarch.isPatriarch(player, Patriarch.SUPPLICANT)) {
            AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.addOrUpdateTransientModifier(new AttributeModifier(HEARTS, 8, AttributeModifier.Operation.ADD_VALUE));
            Spells.keepEffect(player, MobEffects.RESISTANCE, 0, 60);
        }
        int sequence = SoulCore.getSequence(player);
        LivingEntity chosen = chosen(player, sl);
        if (sequence == Patriarch.FALLEN_TREE && chosen != null && player.distanceToSqr(chosen) <= 64) OwnDesire.set(player, OwnDesire.satisfaction(player) + 0.5f);
        // moved on: you always know where they are and how they are
        if (sequence < Patriarch.FALLEN_TREE && chosen != null)
            HudCounter.show(player, "patriarch_chosen", "", chosen.getName().getString() + " " + Math.round((float) Math.sqrt(player.distanceToSqr(chosen))) + "m",
                    Math.round(chosen.getHealth()), Math.round(chosen.getMaxHealth()), 0xE98BB0);
        else HudCounter.hide(player, "patriarch_chosen");
        if (sequence == Patriarch.SUPPLICANT) {
            String biome = sl.getBiome(player.blockPosition()).getRegisteredName();
            String known = player.getPersistentData().getStringOr(BIOMES, "");
            if (!known.contains(biome + ";")) {
                player.getPersistentData().putString(BIOMES, known + biome + ";");
                OwnDesire.feed(player, Patriarch.SUPPLICANT, 25);
            }
            // restless under a third of your health: enemies that are not there
            if (OwnDesire.restless(player) > 0 && player.getHealth() < player.getMaxHealth() / 3) {
                Vec3 at = player.position().add(player.getRandom().nextInt(13) - 6, 0, player.getRandom().nextInt(13) - 6);
                PatriarchModels.Entry entry = PatriarchModels.entry("treant_dark_oak");
                if (entry != null) net.lukario.circleofinevitability.particles.fx.ParticleShapes.modelFor(player, entry.fx().lifetime(15).fade(3, 6), at, player.getYRot() + 180, 0f, 0f);
            }
        }
    }

    static void choose(ServerPlayer player, LivingEntity one) {
        if (!Patriarch.isPatriarch(player, Patriarch.FALLEN_TREE)) return;
        player.getPersistentData().putString(CHOSEN, one.getUUID().toString());
        Spells.tell(player, Component.literal(one.getName().getString() + " is yours now."));
    }

    static LivingEntity chosen(ServerPlayer player, ServerLevel sl) {
        String id = player.getPersistentData().getStringOr(CHOSEN, "");
        return !id.isEmpty() && sl.getEntity(UUID.fromString(id)) instanceof LivingEntity one && one.isAlive() ? one : null;
    }

    /** What this one's blows are multiplied by. */
    static float strength(ServerPlayer player, LivingEntity victim) {
        if (!Patriarch.isPatriarch(player, Patriarch.FALLEN_TREE) || !(player.level() instanceof ServerLevel sl)) return 1f;
        LivingEntity chosen = chosen(player, sl);
        if (chosen == null) return 1f;
        if (SoulCore.getSequence(player) == Patriarch.FALLEN_TREE)
            return player.distanceToSqr(chosen) > 48 * 48 ? 1 - 0.2f * OwnDesire.restless(player) : 1f;
        return chosen.getLastHurtByMob() == victim ? 1.25f : 1f;
    }

    static void read(ServerPlayer player) {
        OwnDesire.feed(player, Patriarch.SUPPLICANT, 10);
    }

    static void won(ServerPlayer player) {
        if (player.getHealth() > player.getMaxHealth() / 2) OwnDesire.feed(player, Patriarch.SUPPLICANT, 8);
    }

    /** Thorns, berries and cactus do nothing to a tree. */
    static boolean untouched(ServerPlayer player, DamageSource source) {
        return (source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypes.THORNS))
                && Patriarch.isPatriarch(player, Patriarch.FALLEN_TREE);
    }

    /** Among trees: under leaves nobody finds you from far off; Creakings and treants never strike you. */
    static boolean notFound(Player player, LivingEntity hunter) {
        if (!Patriarch.isPatriarch(player, Patriarch.SUPPLICANT) || hunter.getLastHurtByMob() == player) return false;
        if (hunter instanceof Creaking || Treants.treeOf(hunter) != null) return true;
        if (hunter.distanceToSqr(player) <= 16 * 16) return false;
        BlockPos.MutableBlockPos up = player.blockPosition().mutable();
        for (int i = 0; i < 16; i++) if (player.level().getBlockState(up.move(0, 1, 0)).is(BlockTags.LEAVES)) return true;
        return false;
    }
}

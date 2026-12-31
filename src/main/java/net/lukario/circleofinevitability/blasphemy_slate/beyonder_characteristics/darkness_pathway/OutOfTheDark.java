package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Servant of Darkness (Sequence 1): killed in the dark, you come back out of the dark. Each return costs a tenth of your full health until you see the sun,
 * so the tenth death of a night is a real one. At Sequence 0 you cannot die in the dark at all: whoever wants to kill you has to bring light. Creatures of
 * the Pathway do the same, three times at most.
 */
final class OutOfTheDark {

    static final int GONE = 60, MOST = 9, MOST_CREATURE = 3, LIT = 8, GRACE = 10;
    static final double NEAR = 8, FAR = 24;
    static final float COMES_WITH = .5f, TENTH = .1f;
    private static final String RETURNS = "darkness_returns";
    private static final net.minecraft.resources.Identifier COST = Physique.id("darkness_came_back");

    private OutOfTheDark() {}

    static void init() {}

    private static CompoundTag kept(LivingEntity who) { return who instanceof Player player ? Kept.of(player) : who.getPersistentData(); }

    static int returns(LivingEntity who) { return kept(who).getIntOr(RETURNS, 0); }

    /** Dark enough to be a part of it. Whoever holds the Permission of Darkness in full brings the night along: against them only a lamp is light. */
    static boolean isDark(LivingEntity who, ServerLevel sl, BlockPos pos) {
        boolean night = who instanceof Player player && DarknessPermissions.DARKNESS.holds(player, Authority.IN_FULL) || Nocturnality.isForcedNight(who);
        return (night ? sl.getBrightness(LightLayer.BLOCK, pos) : LightsOut.light(sl, pos)) < LIT;
    }

    static boolean saves(LivingEntity victim, DamageSource source) {
        if (!DarknessPathway.isDarkness(victim, 1) || !(victim.level() instanceof ServerLevel sl)) return false;
        boolean dark = isDark(victim, sl, BlockPos.containing(victim.position().add(0, victim.getBbHeight() / 2, 0))) && DeathSaves.allowed(victim, source, false);
        if (dark && DarknessPathway.sequenceOf(victim) == 0) {
            victim.setHealth(Math.max(1, victim.getMaxHealth() * TENTH));
            DeathSaves.grace(victim, GRACE);
            TideFx.splash(Eyes.all(sl), victim.position(), 1);
            Spells.tell(victim, Component.literal("You cannot die in the dark."));
            return true;
        }
        if (!dark || returns(victim) >= (victim instanceof Player ? MOST : MOST_CREATURE)) {
            kept(victim).remove(RETURNS);                                                                              // this one is real, and the next life begins whole
            return false;
        }
        goesInto(victim, sl);
        return true;
    }

    private static void goesInto(LivingEntity who, ServerLevel sl) {
        int returns = returns(who) + 1;
        kept(who).putInt(RETURNS, returns);
        who.setHealth(1);
        who.clearFire();
        who.fallDistance = 0;
        DeathSaves.grace(who, GONE + GRACE);
        Root.applyOwned(who, RETURNS, GONE, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        HiddenBody.hide(who, GONE);
        Phase.enter(who, GONE, RETURNS);
        TideFx.splash(Eyes.all(sl), who.position(), 1.5f);
        Vec3 from = who.position(), found = null;
        for (int i = 0; i < 24 && found == null; i++) {
            Vec3 spot = SafeSpots.randomStandSpot(sl, from, i < 12 ? NEAR : 0, FAR, who.getRandom());
            if (spot != null && isDark(who, sl, BlockPos.containing(spot))) found = spot;
        }
        Vec3 there = found == null ? from : found;
        float yaw = who.getYRot();
        Later.run(sl, GONE - FormsFx.RETURNED, () -> { if (who.isAlive() && who.level() == sl) FormsFx.returns(Eyes.all(sl), there, yaw); });
        Later.run(sl, GONE, () -> {
            if (!who.isAlive() || who.level() != sl) return;
            Root.removeOwned(who, RETURNS);
            Phase.leave(who);
            HiddenBody.show(who);
            if (there != from) Teleport.of(who).ignoringTeleportRoots().fallGuard(40).go(sl, there);
            costs(who);
            who.setHealth(who.getMaxHealth() * COMES_WITH);
            if (who instanceof ServerPlayer player) player.sendSystemMessage(Component.literal(returns >= MOST ? "You come back out of the dark. There is almost nothing left of you: the next time is the last, unless you see the sun."
                    : "You come back out of the dark. It has kept " + returns + (returns == 1 ? " tenth" : " tenths") + " of you, until you see the sun."));
        });
    }

    private static void costs(LivingEntity who) {
        int returns = returns(who);
        Physique.keep(who, Attributes.MAX_HEALTH, COST, -TENTH * returns, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, returns > 0);
    }

    static void second(ServerPlayer player) {
        if (returns(player) > 0 && Nocturnality.inDaySun(player)) {
            kept(player).remove(RETURNS);
            player.sendOverlayMessage(Component.literal("The sun gives back what the dark has kept."));
        }
        costs(player);
    }

    static void left(ServerPlayer player) { Physique.remove(player, Attributes.MAX_HEALTH, COST); }
}

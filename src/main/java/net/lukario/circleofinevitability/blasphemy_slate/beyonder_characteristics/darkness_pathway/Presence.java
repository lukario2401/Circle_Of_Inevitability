package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What being so far along the Pathway means for others: Half a god and Body of a Knight (what reaches you), Peace (creatures do not begin), Nobody copies you,
 * Sleepless at Sequence 0, and what you notice: hidden Beyonders, a hand on your luck, spirits inside others.
 */
final class Presence {

    static final float HALF_A_GOD = .8f, OF_DARKNESS = .5f;
    static final int PROVOKED = 600, SEES = 32, HUNTS = 128, TURNS = 600, STRIKES_BACK = 60, LUCK_AGAIN = 100, TOWN = 96;
    /** Whose power is made of darkness. One more: add its name. */
    static final Set<String> MADE_OF_DARKNESS = new HashSet<>(Set.of("Darkness", "Servant Of Concealment"));

    private static final Map<UUID, Long> TOUCHED = new HashMap<>();
    private static boolean strikesBack;

    private Presence() {}

    static void init() {
        FogVeil.addClearSight(player -> DarknessPathway.isDarkness(player, 7));
        Slumber.addImmunity(Presence::sleepsNever);
        FortuneBars.addListener((who, bar, before, after) -> { if (before != after) luck(who); });
        Likeness.addListener(Presence::copied);
    }

    // ---------- what reaches you ----------

    static float softens(LivingEntity victim, @Nullable LivingEntity attacker, float amount) {
        if (!DarknessPathway.isDarkness(victim, 4)) return amount;
        amount *= HALF_A_GOD;
        int sequence = DarknessPathway.sequenceOf(victim);
        if (attacker == null || sequence > 1 || !MADE_OF_DARKNESS.contains(String.valueOf(DarknessPathway.pathwayOf(attacker)))) return amount;
        return sequence == 0 ? 0 : amount * OF_DARKNESS;
    }

    /** At Sequence 0 you do not sleep: whoever tries it does. */
    private static boolean sleepsNever(LivingEntity one) {
        if (!DarknessPathway.isDarkness(one, 0)) return false;
        WhatHit.Use use = WhatHit.now();
        LivingEntity by = use == null ? null : use.caster();
        if (strikesBack || by == null || !by.isAlive() || !Spells.isEnemy(one, by)) return true;
        strikesBack = true;
        try {
            int ticks = DarknessPathway.holdFor(by, "sleepless", STRIKES_BACK);
            if (ticks > 0) Sleepers.put(one, by, ticks, false);
        } finally {
            strikesBack = false;
        }
        return true;
    }

    // ---------- Peace ----------

    /** Creatures do not begin a fight with you. */
    static boolean atPeace(LivingEntity mob, LivingEntity target) {
        if (!(mob instanceof Mob one) || !DarknessPathway.isDarkness(target, 2) || !(target instanceof Player) || Spells.isBoss(mob)) return false;
        if (Provoked.within(mob, target, PROVOKED) || Provoked.within(target, mob, PROVOKED) || DeclaredDead.masterOf(one) != null) return false;
        return !BeyonderMobs.isBeyonder(one) || DarknessPathway.sequenceOf(target) <= 1 && BeyonderMobs.sequence(one) > 4;
    }

    /** No monster comes by itself where somebody of Sequence 0 is at home. */
    static boolean isQuiet(ServerLevel sl, Mob mob, Vec3 at, EntitySpawnReason why) {
        if (!(mob instanceof Enemy) || why != EntitySpawnReason.NATURAL && why != EntitySpawnReason.PATROL && why != EntitySpawnReason.REINFORCEMENT) return false;
        for (ServerPlayer player : sl.getServer().getPlayerList().getPlayers()) {
            if (!DarknessPathway.isDarkness(player, 0) || player.getRespawnConfig() == null) continue;
            var home = player.getRespawnConfig().respawnData();
            if (home.dimension() == sl.dimension() && home.pos().distToCenterSqr(at) <= TOWN * TOWN && sl.isVillage(home.pos())) return true;
        }
        return false;
    }

    // ---------- Nobody copies you ----------

    private static void copied(Mob image, ServerPlayer player) {
        if (!DarknessPathway.isDarkness(player, 2) || !(image.level() instanceof ServerLevel sl)) return;
        Later.run(sl, 2, () -> {
            if (!image.isAlive()) return;
            UUID master = DeclaredDead.masterOf(image);
            if (player.getUUID().equals(master)) return;
            LivingEntity maker = master != null && sl.getEntity(master) instanceof LivingEntity one ? one : null;
            if (maker != null && !Spells.isEnemy(player, maker)) return;
            if (DarknessPathway.sequenceOf(player) == 0) {
                turns(image, maker, player);
                Spells.tell(player, Component.literal("Somebody wears your shape at " + image.blockPosition().toShortString() + ". It fights for you."));
                return;
            }
            Asked asked = Asked.of("copy_" + image.getId(), 600)
                    .option(DarknessPathway.icon("passive_nobody_copies_you"), "It stands still", "It does nothing more", you -> { if (image.isAlive()) image.setNoAi(true); })
                    .option(DarknessPathway.icon("erase"), "It vanishes", "Nothing is left of it", you -> { if (image.isAlive()) image.discard(); });
            if (maker != null) asked.option(DarknessPathway.icon("passive_peace"), "It turns round", "It fights whoever made it", you -> turns(image, maker, you));
            asked.ask(player, Component.literal("Somebody wears your shape at " + image.blockPosition().toShortString() + ". What does it do?"));
        });
    }

    private static void turns(Mob image, @Nullable LivingEntity maker, ServerPlayer you) {
        if (!image.isAlive()) return;
        if (maker == null || !maker.isAlive()) {
            image.discard();
            return;
        }
        if (!(image.level() instanceof ServerLevel sl)) return;
        Commander.serves(you, sl, image, TURNS, "darkness_copy", 8);
        Taunt.apply(image, maker, TURNS);
        image.setTarget(maker);
    }

    // ---------- what you notice ----------

    /** From Sequence 4 on you feel a hand on your luck. */
    private static void luck(LivingEntity who) {
        WhatHit.Use use = WhatHit.now();
        if (use == null || use.caster() == who || !(who instanceof ServerPlayer player) || !DarknessPathway.isDarkness(player, 4) || Spells.isFriend(player, use.caster())) return;
        long now = player.level().getGameTime();
        if (TOUCHED.getOrDefault(player.getUUID(), 0L) > now) return;
        TOUCHED.put(player.getUUID(), now + LUCK_AGAIN);
        DarknessHud.danger(player, use.caster().position(), 40);
        player.sendOverlayMessage(Component.literal("Somebody touches your luck."));
    }

    static void second(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        if (sequence <= 2) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(HUNTS), one -> one != player && one.isAlive() && Reveal.isHidden(one) && !one.isSpectator() && !Spells.isFriend(player, one) && !Erase.isGone(one))) {
            double far = one.distanceTo(player);
            if (far <= SEES) EntitySight.extend(player, one, 30);
            if (player.tickCount % 40 == 0 && far <= HUNTS && SequenceGap.sequenceOf(one) <= 2) DarknessHud.danger(player, one.position(), 30);
            if (sequence == 0 && far <= HUNTS && (one instanceof Mob mob && mob.getTarget() == player || Provoked.within(player, one, 1200))) Reveal.comesOut(one, 40);
        }
        if (sequence <= 6 && player.tickCount % 80 == 0) for (LivingEntity one : Spells.livingAround(player, sl, player.position(), 24))
            if (one != player && (Parasite.isHost(one) || one instanceof Player other && DarknessPathway.isDarkness(other, 5) && Teeth.total(other) > 0)) FormsFx.sign(Eyes.only(player), Authority.SPIRIT, one, player, false, 70);
    }

    static void forget(UUID who) { TOUCHED.remove(who); }

    static void stops() { TOUCHED.clear(); }
}

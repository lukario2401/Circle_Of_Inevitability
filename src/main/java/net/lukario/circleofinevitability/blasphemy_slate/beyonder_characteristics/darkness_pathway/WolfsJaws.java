package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Wolf's Jaws: the dark under an enemy opens. The shadow of the enemy itself is dark enough. */
final class WolfsJaws {

    static final double REACH = 32, WIDE = 2, HOWLS = 8, PACK = 48, SECOND = 12;
    static final int HANGS = 20, HORROR = 40, WOUND = 200, HUNGER = 6, DEEP = 6;

    private WolfsJaws() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        Set<LivingEntity> targets = new LinkedHashSet<>();
        LivingEntity aimed = Spells.aimEnemy(player, sl, DarknessPathway.grownReach(player, 4, REACH));
        if (aimed != null) targets.add(aimed);
        if (sequence == 0) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), PACK)) if (Moods.isInHorror(one) || Tide.of(one) >= DEEP) targets.add(one);
        if (targets.isEmpty()) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) DarknessPathway.grownReach(player, 4, REACH) + " blocks.");
        if (sequence <= 2 && targets.size() == 1) {
            LivingEntity first = targets.iterator().next();
            Spells.enemiesAround(player, sl, first.position(), SECOND).stream().filter(one -> one != first && one.distanceTo(first) > WIDE).findFirst().ifPresent(targets::add);
        }
        Set<UUID> bitten = new HashSet<>();
        for (LivingEntity one : targets) bites(player, sl, one, DarknessGrowth.JAWS.floatAt(sequence), 1, bitten);
        return AbilityWheel.Result.DONE;
    }

    /** One pair of jaws. 'bitten': whoever this cast has bitten already; nobody is bitten twice. */
    static void bites(LivingEntity you, ServerLevel sl, LivingEntity target, float damage, float size, Set<UUID> bitten) {
        int sequence = DarknessPathway.sequenceOf(you);
        NightFx.jaws(Eyes.all(sl), target, NightFx.jawsSize(target) * size, HANGS, DarknessPathway.tag("jaws", target));
        Later.run(sl, NightFx.JAWS_SHUT, () -> {
            if (!target.isAlive() || target.level() != sl || !you.isAlive()) return;
            Vec3 at = target.position();
            Set<LivingEntity> all = new LinkedHashSet<>(List.of(target));
            all.addAll(Spells.enemiesAround(you, sl, at, WIDE * size + target.getBbWidth() / 2));
            for (LivingEntity one : all) {
                if (!bitten.add(one.getUUID())) continue;
                DarknessPathway.strike(you, one, damage, DarknessPathway.How.PLAIN);
                if (!one.isAlive()) feeds(you, sl, one.position());
                else if (sequence <= 1) NoHeal.apply(one, DarknessPathway.great(one) ? WOUND / 2 : WOUND);
            }
            if (target.isAlive() && size >= 1 && DarknessPathway.holdFor(target, "jaws", HANGS) > 0) Root.applyOwned(target, "darkness_jaws", HANGS, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
            if (sequence > 3 || size < 1) return;
            NightFx.howl(Eyes.all(sl), at, HOWLS);
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, HOWLS)) Moods.horror(you, one, HORROR);
        });
    }

    private static void feeds(LivingEntity you, ServerLevel sl, Vec3 at) {
        NightFx.jawsFeed(Eyes.all(sl), at, you);
        Healing.apply(you, you.getMaxHealth() * .1f);
        if (you instanceof Player player) player.getFoodData().eat(HUNGER, .5f);
    }
}

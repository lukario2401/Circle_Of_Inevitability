package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Key 3, Degeneration: what belongs to them turns on them. Rebellious Flesh, Turncoat Servants, Traitor Weapon,
 * Backlash and Mass Degeneration. The reusable part is status/Betrayal.
 */
final class HangedManPathwayDegeneration {

    private HangedManPathwayDegeneration() {}

    static final double RANGE = 24.0;

    // Rebellious Flesh (Shadow Ascetic 7)
    static final int FLESH_SEQUENCE = HangedManPathway.SHADOW_ASCETIC;
    static final int FLESH_COST = 500;
    static final int FLESH_COOLDOWN = 160;
    static final int FLESH_SECONDS = 8;
    static final float FLESH_SHARE = 0.6f;                   // each second: this share of its own attack damage...
    static final float FLESH_LEAST = 2f;                     // ...and never less than this

    // Turncoat Servants (Shepherd 5)
    static final int TURNCOAT_SEQUENCE = HangedManPathway.SHEPHERD;
    static final int TURNCOAT_COST = 3000;
    static final int TURNCOAT_COOLDOWN = 400;
    static final double TURNCOAT_RADIUS = 14.0;
    static final int TURNCOAT_TICKS = 300;

    // Traitor Weapon (Black Knight 4)
    static final int WEAPON_SEQUENCE = HangedManPathway.BLACK_KNIGHT;
    static final int WEAPON_COST = 6000;
    static final int WEAPON_COOLDOWN = 400;
    static final int WEAPON_HITS = 3;
    static final int WEAPON_TICKS = 200;

    // Backlash (Trinity Templar 3)
    static final int BACKLASH_SEQUENCE = HangedManPathway.TRINITY_TEMPLAR;
    static final int BACKLASH_COST = 10000;
    static final int BACKLASH_COOLDOWN = 600;
    static final int BACKLASH_TICKS = 300;
    static final float BACKLASH_RETURN = 1.5f;               // the hit goes back this much stronger
    static final String BACKLASH_UNTIL = "dark_angel_backlash_until";

    // Mass Degeneration (Dark Angel 1)
    static final int MASS_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int MASS_COST = 30000;
    static final int MASS_COOLDOWN = 1200;
    static final double MASS_RADIUS = 20.0;
    static final int MASS_TICKS = 200;
    static final int MASS_MADNESS = 4;                        // players, who cannot be turned, go mad instead

    private static boolean backlashing;

    static AbilityWheel.Result rebelliousFlesh(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        float own = target.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
                ? (float) target.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0f;
        float perSecond = Math.max(FLESH_LEAST, own * FLESH_SHARE) * HangedManPathway.growth(player, FLESH_SEQUENCE);
        HangedManPathwayFx.degenerate(sl, player, target);
        for (int second = 1; second <= FLESH_SECONDS; second++) {
            Later.run(sl, second * 20, () -> {
                if (!target.isAlive() || !Spells.casterStillHere(player, sl)) return;
                HangedManPathway.hit(player, target, perSecond);
                HangedManPathwayFx.rebellingFlesh(sl, target);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result turncoatServants(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, RANGE);
        var center = target != null ? target.position() : Spells.aimPoint(player, sl, RANGE);
        int turned = 0;
        for (Mob servant : Betrayal.servantsAround(sl, center, TURNCOAT_RADIUS)) {
            LivingEntity owner = Betrayal.ownerOf(servant);
            if (owner == null || owner == player || Spells.isFriend(player, owner)) continue;    // never your own
            if (Betrayal.turnOnOwner(servant, TURNCOAT_TICKS)) {
                HangedManPathwayFx.turncoat(sl, servant, owner);
                turned++;
            }
        }
        if (turned == 0) {
            Spells.tell(player, Component.literal("No servant there would betray its master."));
            return AbilityWheel.Result.REFUSED;
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result traitorWeapon(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        Betrayal.weapon(target, WEAPON_HITS, WEAPON_TICKS);
        HangedManPathwayFx.degenerate(sl, player, target);
        HangedManPathwayFx.traitorWeapon(sl, target);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result backlash(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().putLong(BACKLASH_UNTIL, sl.getGameTime() + BACKLASH_TICKS);
        HangedManPathwayFx.backlash(sl, player, BACKLASH_TICKS);
        return AbilityWheel.Result.DONE;
    }

    /** Backlash: the first enemy hit while it waits is turned back on whoever dealt it. */
    static void hurt(LivingHurtEvent event) {
        if (backlashing || !(event.getEntity() instanceof ServerPlayer player) || !HangedManPathway.isActive(player, BACKLASH_UNTIL)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        float amount = event.getAmount();
        event.setAmount(0f);
        player.getPersistentData().remove(BACKLASH_UNTIL);
        backlashing = true;
        try {
            Spells.strikeThrough(player, attacker, amount * BACKLASH_RETURN);
        } finally {
            backlashing = false;
        }
        HangedManPathwayFx.backlashSprung(sl, player, attacker);
    }

    static AbilityWheel.Result massDegeneration(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), MASS_RADIUS);
        if (enemies.isEmpty()) {
            Spells.tell(player, Component.literal("There is no one here to degenerate."));
            return AbilityWheel.Result.REFUSED;
        }
        List<LivingEntity> mobs = new ArrayList<>();
        for (LivingEntity enemy : enemies) {
            if (enemy instanceof Mob mob) {
                if (!(Betrayal.ownerOf(mob) != null && Betrayal.turnOnOwner(mob, MASS_TICKS))) mobs.add(mob);
            } else if (enemy instanceof Player) {
                Madness.add(player, enemy, MASS_MADNESS);
                enemy.addEffect(new MobEffectInstance(MobEffects.NAUSEA, MASS_TICKS, 0));
            }
            HangedManPathwayFx.degenerate(sl, player, enemy);
        }
        Taunt.brawl(mobs, MASS_TICKS, sl.getRandom());
        HangedManPathwayFx.massDegeneration(sl, player, MASS_RADIUS);
        return AbilityWheel.Result.DONE;
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(BACKLASH_UNTIL);
    }

    private static LivingEntity aim(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, RANGE);
        if (target == null) Spells.tell(player, Component.literal("There is no one there to degenerate."));
        return target;
    }
}

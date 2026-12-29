package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Key 1, Profane Language: words that bind, rot, silence and make forget, the Profane Sermon, and Speak My Name
 * (words that name the Hanged Man make it stronger). Every number is right here.
 */
final class HangedManPathwayLanguage {

    private HangedManPathwayLanguage() {}

    static final double WORD_RANGE = 24.0;

    // Word of Binding (Secrets Suppliant 9): rooted and a small hurt
    static final int BINDING_SEQUENCE = HangedManPathway.SECRETS_SUPPLIANT;
    static final int BINDING_COST = LowSequenceCosts.SEQ9_HEAVY;
    static final int BINDING_COOLDOWN = 100;
    static final int BINDING_HOLD = 40;
    static final float BINDING_DAMAGE = 3f;

    // Word of Rot (Listener 8): armor wears, and it takes more damage
    static final int ROT_SEQUENCE = HangedManPathway.LISTENER;
    static final int ROT_COST = 150;                        // Sequence 8 holds 800
    static final int ROT_COOLDOWN = 160;
    static final int ROT_WEAR = 20;                          // durability off each armor piece
    static final float ROT_EXTRA = 0.2f;                    // 20% more damage...
    static final int ROT_TICKS = 160;                        // ...for 8 s

    // Word of Silence (Rose Bishop 6)
    static final int SILENCE_SEQUENCE = HangedManPathway.ROSE_BISHOP;
    static final int SILENCE_COST = 1200;
    static final int SILENCE_COOLDOWN = 300;
    static final int SILENCE_TICKS = 80;

    // Word of Forgetting (Black Knight 4)
    static final int FORGET_SEQUENCE = HangedManPathway.BLACK_KNIGHT;
    static final int FORGET_COST = 4000;
    static final int FORGET_COOLDOWN = 300;
    static final int FORGET_TICKS = 200;                     // a mob forgets you this long
    static final int FORGET_PLAYER_TICKS = 100;              // a player is blinded and sick this long

    // Profane Sermon (Profane Presbyter 2)
    static final int SERMON_SEQUENCE = HangedManPathway.PROFANE_PRESBYTER;
    static final int SERMON_COST = 15000;
    static final int SERMON_COOLDOWN = 200;
    static final double SERMON_RANGE = 14.0;
    static final double SERMON_ANGLE = 35.0;                 // half the cone, in degrees
    static final float SERMON_DAMAGE = 14f;
    static final int SERMON_MADNESS = 3;
    static final float SERMON_DRAIN = 0.5f;                  // this share of the damage heals you

    // Speak My Name (Profane Presbyter 2)
    static final int NAME_SEQUENCE = HangedManPathway.PROFANE_PRESBYTER;
    static final int NAME_COST = 10000;
    static final int NAME_COOLDOWN = 600;
    static final int NAME_TICKS = 400;
    static final float NAME_PER_STACK = 0.05f;
    static final int NAME_MOST = 10;

    static final String NAME_UNTIL = "dark_angel_name_until";
    static final String NAME_STACKS = "dark_angel_name_stacks";

    static AbilityWheel.Result wordOfBinding(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        int hold = Spells.holdLength(target, BINDING_HOLD);
        Root.apply(target, hold, RootRestriction.MOVE, RootRestriction.JUMP);
        HangedManPathway.hit(player, target, BINDING_DAMAGE * HangedManPathway.growth(player, BINDING_SEQUENCE));
        HangedManPathwayFx.binding(sl, player, target, hold);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result wordOfRot(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        Spells.wearArmor(target, ROT_WEAR);
        Vulnerable.add(target, ROT_EXTRA * HangedManPathway.growth(player, ROT_SEQUENCE), 0.5f, ROT_TICKS);
        HangedManPathwayFx.rot(sl, player, target);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result wordOfSilence(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        int ticks = Spells.holdLength(target, SILENCE_TICKS);
        Silence.apply(target, ticks);
        AbilityLock.apply(target, ticks);
        HangedManPathwayFx.silence(sl, player, target);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result wordOfForgetting(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = aim(player, sl);
        if (target == null) return AbilityWheel.Result.REFUSED;
        if (target instanceof Mob mob) {
            Forgotten.apply(mob, player, FORGET_TICKS);
            mob.setTarget(null);
        } else {
            int ticks = Spells.holdLength(target, FORGET_PLAYER_TICKS);
            Blind.apply(target, ticks);
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ticks, 0));
        }
        HangedManPathwayFx.forgetting(sl, player, target);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result profaneSermon(ServerPlayer player, ServerLevel sl) {
        float damage = SERMON_DAMAGE * HangedManPathway.growth(player, SERMON_SEQUENCE);
        float drained = 0f;
        for (LivingEntity enemy : Spells.enemiesInCone(player, sl, player.getEyePosition(), player.getLookAngle(), SERMON_RANGE, SERMON_ANGLE)) {
            HangedManPathway.hit(player, enemy, damage);
            Madness.add(player, enemy, SERMON_MADNESS);
            enemy.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
            HangedManPathwayFx.drained(sl, enemy, player);
            drained += damage * SERMON_DRAIN;
        }
        if (drained > 0f) player.heal(drained);
        HangedManPathwayFx.sermon(sl, player, player.getLookAngle(), SERMON_RANGE);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result speakMyName(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().putLong(NAME_UNTIL, sl.getGameTime() + NAME_TICKS);
        player.getPersistentData().putInt(NAME_STACKS, 0);
        HangedManPathwayFx.speakMyName(sl, player, NAME_TICKS);
        Spells.tell(player, Component.literal("Your name is spoken: every power you use now makes you stronger."));
        return AbilityWheel.Result.DONE;
    }

    /** After every Hanged Man wheel cast: one more stack while the name is spoken. */
    static void named(ServerPlayer player, ServerLevel sl, AbilityWheel.Entry entry) {
        if (!HangedManPathway.isActive(player, NAME_UNTIL) || entry.key().equals("speak_my_name")) return;
        int stacks = Math.min(NAME_MOST, player.getPersistentData().getIntOr(NAME_STACKS, 0) + 1);
        player.getPersistentData().putInt(NAME_STACKS, stacks);
        HangedManPathwayFx.nameStack(sl, player, stacks);
    }

    /** Speak My Name: all your damage grows by the stacks. */
    static void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || !HangedManPathway.isActive(player, NAME_UNTIL)) return;
        int stacks = player.getPersistentData().getIntOr(NAME_STACKS, 0);
        if (stacks > 0) event.setAmount(event.getAmount() * (1f + stacks * NAME_PER_STACK));
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(NAME_UNTIL);
        player.getPersistentData().remove(NAME_STACKS);
    }

    private static LivingEntity aim(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, WORD_RANGE);
        if (target == null) Spells.tell(player, Component.literal("There is no one to hear your words."));
        return target;
    }
}

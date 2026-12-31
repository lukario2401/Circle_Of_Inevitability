package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Construct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Somebody who is not there: a body that looks like you, or like a creature, and that creatures go for. Every one of them is a Lie (Lies): it comes true for whoever
 * strikes it. For a new image of any kind: Images.stands(...), then lie.whenTrue(...) and lie.every(...).
 */
final class Images {

    private Images() {}

    /** Null when it cannot stand there. 'face': whose face it wears, a player's or a creature's; null is your own. 'walks': it goes about and fights with 'damage'. */
    static Lies.@Nullable Lie stands(LivingEntity you, ServerLevel sl, Vec3 at, float yaw, String kind, int most, int ticks, float health, boolean walks, @Nullable LivingEntity face) {
        LivingEntity looks = face == null ? you : face;
        EntityType<? extends Mob> type = looks instanceof Mob mob ? kindOf(mob) : EntityTypes.HUSK;
        Lure lure = Lure.of(type).health(health).lasts(ticks).radius(24).leash(96).group("fool_" + kind, most);
        if (walks) lure.walks().alsoDraw(mob -> Spells.isEnemy(you, mob));
        Mob body = lure.spawn(you, sl, at, yaw);
        if (body == null) return null;
        for (EquipmentSlot slot : EquipmentSlot.values()) body.setDropChance(slot, 0);
        if (looks instanceof ServerPlayer player) Likeness.wear(body, player);
        else if (looks instanceof Mob) {
            body.removeEffect(MobEffects.INVISIBILITY);
            body.setInvisible(false);
            body.setCustomName(looks.getCustomName());
        }
        return Lies.of(you, body, kind).lasts(ticks);
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> kindOf(Mob mob) { return (EntityType<? extends Mob>) mob.getType(); }

    static void gone(@Nullable LivingEntity body) { if (body != null && Construct.isBuilt(body)) Construct.end(body); }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Key 6 of the Chaos Primogenitor Pathway, the group Madame.
 *
 *   Carriage       PrimogenitorCarriage
 *   Pomelo Sago    dew for eight seconds: friends are healed, washed, and get spirituality back
 *   Resurrection   a friend who died in the last minute stands again (PrimogenitorDead). Else whatever died there in the last five minutes
 *                  (combat/Fallen) gets up and serves for seven days (combat/Offspring, kept: it is there again after a relog or a death)
 *
 * Pomelo Sago and Resurrection take any creature as the caster, so Beyonder mobs use them too.
 */
final class PrimogenitorMadame implements PrimogenitorPart {

    // Pomelo Sago
    static final double DEW_RADIUS = 10;
    static final int DEW_TICKS = 160, DEW_BEAT = 20;
    /** Health a beat (8 of them), and the share of all their spirituality that comes back over all beats together. */
    static final float DEW_HEAL = 4, DEW_SPIRITUALITY = 0.3f;

    // Resurrection
    static final double GRAVE_RANGE = 24, GRAVE_RADIUS = 8;
    static final int DEAD_FOR = 6000, FRIEND_DEAD_FOR = PrimogenitorDead.KEEPS;
    /** Seven days of the game. */
    static final int SERVES = 7 * 24000;
    static final float FRIEND_HEALTH = 0.5f;
    /** It is part monster now: never less health and damage than this. */
    static final float LEAST_HEALTH = 40, LEAST_DAMAGE = 8;
    /** So many serve at once. One more, and the oldest lies down. */
    static final int SERVANTS = 4;
    private static final int SHOWN_EVERY = 100, SHOWN = 110;

    /** One that got up: it is as old as it has served, and grown up means that its time is over. */
    private static final Offspring.Kind SERVANT = Offspring.kind("chaos_primogenitor_servant")
            .born(1, SERVES).takes(1, 1)
            .belongs(master -> ChaosPrimogenitor.isPrimogenitor(master, ChaosPrimogenitor.MADAME))
            .every(SHOWN_EVERY, (servant, sl) -> {
                if (servant.body() != null) PrimogenitorFxHigher.revenant(servant.body(), sl, SHOWN);
            })
            .onStand((servant, sl) -> arm(servant.body()))
            .onGrown(PrimogenitorMadame::liesDown)
            .register();

    // =========================
    // Carriage
    // =========================

    static AbilityWheel.Result carriage(ServerPlayer player, ServerLevel sl) {
        return PrimogenitorCarriage.carriage(player, sl);
    }

    // =========================
    // Pomelo Sago
    // =========================

    static AbilityWheel.Result pomeloSago(ServerPlayer player, ServerLevel sl) {
        shake(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** The branch is shaken, and dew falls on this place, for anyone. */
    static void shake(LivingEntity caster, ServerLevel sl) {
        Vec3 at = caster.position();
        PrimogenitorFxHigher.pomelo(caster, sl, DEW_RADIUS, DEW_TICKS);
        Later.repeat(sl, DEW_BEAT, DEW_TICKS, tick -> {
            if (!Spells.casterStillHere(caster, sl)) return false;
            for (LivingEntity one : friendsAround(caster, sl, at, DEW_RADIUS)) dew(caster, one, sl);
            return true;
        });
    }

    /** One beat of it on one friend. */
    static void dew(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        wash(one);
        Healing.apply(caster, one, DEW_HEAL * ChaosPrimogenitor.growth(caster, ChaosPrimogenitor.MADAME));
        Spells.giveSpirituality(one, Spells.maxSpiritualityOf(one) * DEW_SPIRITUALITY * DEW_BEAT / DEW_TICKS);
        PrimogenitorFxHigher.dew(one, sl);
    }

    /** What is foul runs off: harmful effects, fire, every status that a cleansing takes, wounds, diseases and weakness. */
    private static void wash(LivingEntity one) {
        Spells.cleanse(one);
        PrimogenitorBlood.close(one);
        Bleeding.remove(one);
        Decay.cure(one);
        Rot.clear(one);
        NoHeal.remove(one);
        Enfeebled.clear(one);
        Vulnerable.remove(one);
    }

    /** The caster and every friend of theirs around that place. */
    static Set<LivingEntity> friendsAround(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        Set<LivingEntity> friends = new LinkedHashSet<>();
        if (caster.isAlive() && Spells.distanceToBody(caster, at) <= radius) friends.add(caster);
        for (LivingEntity one : Spells.livingAround(caster, sl, at, radius)) if (Spells.isFriend(caster, one)) friends.add(one);
        return friends;
    }

    // =========================
    // Resurrection
    // =========================

    static AbilityWheel.Result resurrection(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, GRAVE_RANGE);
        if (raise(player, sl, at) != null) return AbilityWheel.Result.DONE;
        return ChaosPrimogenitor.refuse(player, "Nothing that can get up has died there in the last five minutes.");
    }

    /** A friend who fell around that place stands again, or else something dead gets up and serves. Null: nobody does. For anyone. */
    static @Nullable LivingEntity raise(LivingEntity caster, ServerLevel sl, Vec3 at) {
        for (PrimogenitorDead.Friend friend : PrimogenitorDead.near(caster, sl, at, GRAVE_RADIUS, FRIEND_DEAD_FOR)) {
            LivingEntity back = PrimogenitorDead.stand(friend, caster, FRIEND_HEALTH);
            if (back == null) continue;
            PrimogenitorFxHigher.gravesOpen(sl, friend.where());
            PrimogenitorFxHigher.friendRises(back, sl);
            Spells.tell(back, Component.literal("You stand again where you fell."));
            return back;
        }
        for (Fallen.Body body : Fallen.near(sl, at, GRAVE_RADIUS, DEAD_FOR)) {
            Mob servant = serve(caster, body, sl);
            if (servant != null) return servant;
        }
        return null;
    }

    /** The dead one gets up where it fell, with the strength it had or a monster's, whichever is more. */
    @SuppressWarnings("unchecked")
    private static @Nullable Mob serve(LivingEntity caster, Fallen.Body body, ServerLevel sl) {
        if (sl.getEntity(body.id()) instanceof LivingEntity same && same.isAlive()) return null;     // its death was cheated
        if (!DefaultAttributes.hasSupplier(body.type())) return null;
        EntityType<? extends Mob> type = (EntityType<? extends Mob>) body.type();                    // Fallen writes down mobs only
        var attributes = DefaultAttributes.getSupplier(type);
        double damage = attributes.hasAttribute(Attributes.ATTACK_DAMAGE) ? attributes.getBaseValue(Attributes.ATTACK_DAMAGE) : 0;
        float growth = ChaosPrimogenitor.growth(caster, ChaosPrimogenitor.MADAME);
        Mob servant = Offspring.born(caster, type, Math.max(LEAST_HEALTH, body.maxHealth()) * growth, (float) Math.max(LEAST_DAMAGE, damage) * growth,
                "", sl, body.where(), SERVANT);
        if (servant == null) return null;
        Fallen.take(body);
        Offspring.keep(Offspring.get(servant), true);
        PrimogenitorFxHigher.gravesOpen(sl, body.where());
        List<Offspring.Child> all = Offspring.of(caster, SERVANT);
        for (Offspring.Child oldest : all.subList(0, Math.max(0, all.size() - SERVANTS))) liesDown(oldest, sl);
        return servant;
    }

    /** What it cannot fight without. */
    private static void arm(@Nullable Mob one) {
        if (one == null || !one.getMainHandItem().isEmpty()) return;
        ItemStack weapon = one instanceof WitherSkeleton ? new ItemStack(Items.STONE_SWORD) : one instanceof AbstractSkeleton ? new ItemStack(Items.BOW)
                : one instanceof Pillager ? new ItemStack(Items.CROSSBOW) : ItemStack.EMPTY;
        if (weapon.isEmpty()) return;
        one.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        one.setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    private static void liesDown(Offspring.Child servant, ServerLevel sl) {
        if (servant.body() != null && servant.body().level() instanceof ServerLevel its) PrimogenitorFxHigher.gravesOpen(its, servant.body().position());
        Offspring.letGo(servant);
    }

    static boolean isServant(@Nullable Entity one) {
        Offspring.Child servant = Offspring.get(one);
        return servant != null && servant.kind() == SERVANT;
    }

    // =========================
    // Events
    // =========================

    @Override public void setUp() {
        Fallen.KEEP_TICKS = Math.max(Fallen.KEEP_TICKS, DEAD_FOR);
    }

    /** Whatever could not fight when it lived strikes like a monster now. */
    @Override public void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob by) || event.getSource().getDirectEntity() != by || !isServant(by)) return;
        if (by.getAttribute(Attributes.ATTACK_DAMAGE) == null)
            event.setAmount(Math.max(event.getAmount(), LEAST_DAMAGE * ChaosPrimogenitor.growth(Offspring.get(by).parent(), ChaosPrimogenitor.MADAME)));
    }

    @Override public boolean dying(LivingDeathEvent event) {
        PrimogenitorDead.dying(event.getEntity());
        return false;
    }

    @Override public void died(LivingDeathEvent event) {
        PrimogenitorDead.died(event.getEntity());
    }

    @Override public void stops() {
        PrimogenitorDead.stops();
    }
}

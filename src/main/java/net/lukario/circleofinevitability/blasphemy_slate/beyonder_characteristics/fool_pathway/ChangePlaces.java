package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Cleansing;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Change Places: you are where your puppet was, and it is where you were. From Sequence 3 on by itself when a blow would kill you. */
final class ChangePlaces {

    static final double REACH = 256, TOGETHER = 48;

    private ChangePlaces() {}

    static boolean clothes(LivingEntity you) { return !(you instanceof ServerPlayer player) || !Kept.chosen(player, "change_places_clothes", "with").equals("without"); }

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "change_places", "");
        List<String> ids = new ArrayList<>(List.of("clothes", "enemies"));
        AbilityList list = AbilityList.create("fool_places_with").title("With whom?").hint("Or look at a puppet and press the key");
        list.row(FoolPathway.icon("change_places"), "What you wear", clothes(player) ? "Comes along" : "Changes too").description("When it changes too, the puppet stands there in your armour, and you have what it wore.").marked(!clothes(player));
        list.row(FoolPathway.icon("change_places"), "Two enemies", sequence > 0 ? "Sequence 0" : "").description("The enemy you look at changes places with the farthest of those around it.").locked(sequence > 0).marked(chosen.equals("enemies"));
        for (Mob one : Puppets.near(player, REACH)) {
            ids.add(one.getStringUUID());
            list.row(FoolPathway.icon("change_places"), one.getName().getString(), Math.round(one.distanceTo(player)) + " blocks").marked(one.getStringUUID().equals(chosen));
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            String id = ids.get(picks.getFirst());
            if (id.equals("clothes")) {
                Kept.choose(you, "change_places_clothes", clothes(you) ? "without" : "with");
                choose(you);
                return;
            }
            Kept.choose(you, "change_places", id);
            FoolPathway.fire(you, "change_places");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "change_places", "");
        if (sequence == 0) {
            LivingEntity target = Spells.aimLiving(player, sl, REACH, false, one -> one != player && !Spells.cannotBeMoved(one));
            if (chosen.equals("enemies") && target != null && Spells.isEnemy(player, target)) {
                LivingEntity other = null;
                for (LivingEntity one : FoolPathway.foes(player, sl, target.position(), TOGETHER)) if (one != target && !Spells.cannotBeMoved(one) && (other == null || one.distanceTo(target) > other.distanceTo(target))) other = one;
                if (other == null) return FoolPathway.refuse(player, "There is nobody it could change with");
                swaps(player, sl, target, other);
                return AbilityWheel.Result.DONE;
            }
            if (target != null) {
                swaps(player, sl, player, target);
                return AbilityWheel.Result.DONE;
            }
        }
        LivingEntity with = with(player, sl, chosen);
        if (with == null) return FoolPathway.refuse(player, sequence <= 2 ? "No puppet and no Lie of yours is near enough" : "None of your puppets is near enough");
        if (OneWay.stops(player, null)) return AbilityWheel.Result.REFUSED;
        swaps(player, sl, player, with);
        return AbilityWheel.Result.DONE;
    }

    /** The one you look at, the one you chose, the nearest, and from Sequence 2 on any of your Lies. */
    static @Nullable LivingEntity with(LivingEntity you, ServerLevel sl, String chosen) {
        Mob aimed = Puppets.aimed(you, sl, REACH);
        if (aimed != null) return aimed;
        List<Mob> near = Puppets.near(you, REACH);
        for (Mob one : near) if (one.getStringUUID().equals(chosen)) return one;
        if (!near.isEmpty()) return near.getFirst();
        if (FoolPathway.sequenceOf(you) <= 2) for (Lies.Lie lie : Lies.of(you)) if (lie.body != null && lie.body.isAlive() && lie.sl == sl) return lie.body;
        return null;
    }

    static void swaps(LivingEntity you, ServerLevel sl, LivingEntity one, LivingEntity other) {
        ThreadsFx.swaps(Eyes.all(sl), one, other);
        Later.run(sl, ThreadsFx.CHANGED, () -> { if (one.isAlive() && other.isAlive() && one.level() == sl && other.level() == sl) changes(you, sl, one, other); });
    }

    private static void changes(LivingEntity you, ServerLevel sl, LivingEntity one, LivingEntity other) {
        Vec3 here = one.position(), there = other.position();
        if (one == you) Root.remove(you);
        Teleport.of(one).ignoringTeleportRoots().fallGuard(40).go(sl, there);
        Teleport.of(other).ignoringTeleportRoots().fallGuard(40).go(sl, here);
        if (one != you) return;
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(here, here).inflate(24), mob -> mob.getTarget() == you)) if (mob.distanceTo(other) < mob.distanceTo(you)) mob.setTarget(other);
        if (Puppets.isOf(other, you) && !clothes(you)) for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack yours = you.getItemBySlot(slot).copy(), its = other.getItemBySlot(slot).copy();
            you.setItemSlot(slot, its);
            other.setItemSlot(slot, yours);
            if (other instanceof Mob mob) mob.setGuaranteedDrop(slot);
        }
        if (FoolPathway.sequenceOf(you) <= 1) woundsStay(you, sl, other);
    }

    /** Wounds and curses go along with your place, and stay there. */
    private static void woundsStay(LivingEntity you, ServerLevel sl, LivingEntity other) {
        float wound = you.getMaxHealth() - you.getHealth();
        for (MobEffectInstance bad : List.copyOf(Spells.harmfulEffects(you))) {
            other.addEffect(new MobEffectInstance(bad), you);
            you.removeEffect(bad.getEffect());
        }
        Cleansing.cleanseStatuses(you);
        if (you.isOnFire()) {
            other.igniteForTicks(you.getRemainingFireTicks());
            you.clearFire();
        }
        ThreadsFx.woundsStay(Eyes.all(sl), other);
        if (wound <= 0) return;
        you.setHealth(you.getMaxHealth());
        if (Puppets.isOf(other, you)) other.setHealth(Math.max(1, other.getHealth() - wound));
        else if (Spells.isEnemy(you, other)) FoolPathway.strikeFlat(you, other, wound, FoolPathway.How.TRUE);
    }

    /** From Sequence 3 on: the blow that would have killed you kills the one that stands there now, for three times the price. */
    static boolean saves(ServerPlayer you, DamageSource source) {
        if (!FoolPathway.isFool(you, 3) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(you.level() instanceof ServerLevel sl)) return false;
        List<Mob> near = Puppets.near(you, REACH);
        if (near.isEmpty()) return false;
        int price = 3 * FoolPathway.price(you, "change_places", 2000);
        if (Spells.spiritualityOf(you) < price || OneWay.stops(you, null)) return false;
        Mob puppet = near.getFirst();
        Spells.paySpirituality(you, price);
        you.setHealth(Math.max(1, net.lukario.circleofinevitability.combat.DeathSaves.healthBefore(you, 1)));
        ThreadsFx.swaps(Eyes.all(sl), you, puppet);
        changes(you, sl, you, puppet);
        Later.run(sl, 1, () -> { if (puppet.isAlive()) puppet.kill(sl); });
        return true;
    }

    /** A creature of this Pathway does it with somebody of its own side. */
    static boolean mobs(Mob mob, LivingEntity target, ServerLevel sl) {
        for (Mob one : sl.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(24), one -> one != mob && one.isAlive() && Spells.isFriend(mob, one) && one.distanceTo(target) > 8 && !Spells.cannotBeMoved(one))) {
            swaps(mob, sl, mob, one);
            return true;
        }
        return false;
    }
}

package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Key 6, what the Frenzied Mage (Sequence 3) puts on top: Have a Seat, and Stature. */
final class Rank {

    static final double SEATS_WITHIN = 24, SIZE = 2.5, FURTHER = 3;
    static final int SITS = 60, SITS_PLAYER = 30, SITS_BOSS = 20, TALL = 800;
    static final float PER_POINT = 15, HARDER = 1.4f;
    private static final Set<UUID> TALL_ONES = new HashSet<>();

    private Rank() {}

    // ---------- Have a Seat ----------

    static AbilityWheel.Result haveASeat(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> below = Spells.enemiesAround(player, sl, player.position(), SEATS_WITHIN).stream().filter(one -> Standing.weight(player, one) > 0).toList();
        if (below.isEmpty()) return BlackEmperorPathway.refuse(player, "Nobody here stands below you.");
        BlackEmperorFx.at(sl, BlackEmperorFx.run("majesty", 40), player.position().subtract(Spells.flatLook(player).scale(.8)), player.getYRot());
        BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.KNEEL, 1.4f, 1f);
        float growth = BlackEmperorPathway.growth(player, BlackEmperorPathway.MAGE);
        for (LivingEntity one : below) {
            int weight = Standing.weight(player, one);
            BlackEmperorFx.on(sl, BlackEmperorFx.still("weight", weight - 1, 30), one, .4, player);
            Spells.strike(player, one, PER_POINT * weight * growth * (one.is(EntityTypeTags.UNDEAD) ? 2 : 1));
            if (!one.isAlive() || OnGuard.against(one, "seat")) continue;
            int ticks = one instanceof Player ? SITS_PLAYER : Spells.isBoss(one) ? SITS_BOSS : SITS;
            OnGuard.fooled(one, "seat", ticks);
            Intentions.breakOff(one, sl, ticks);
            Seats.sit(one, player, sl, ticks);
        }
        return AbilityWheel.Result.DONE;
    }

    // ---------- Stature ----------

    static AbilityWheel.Result stature(ServerPlayer player, ServerLevel sl) {
        if (Forms.wears(player)) return BlackEmperorPathway.refuse(player, "You are more than tall enough in this shape.");
        TALL_ONES.add(player.getUUID());
        GiantForm.of(SIZE).reach(FURTHER).stepHeight(1).lasts(TALL)
                .everySecond((giant, madness) -> shadow(giant, 1))
                .onEnd((giant, why) -> {
                    TALL_ONES.remove(giant.getUUID());
                    if (giant instanceof Player one) HudTimer.hide(one, "black_emperor_stature");
                }).grow(player);
        TALL_ONES.add(player.getUUID());                                          // growing again ends the one before
        HudTimer.show(player, "black_emperor_stature", "Stature", TALL, BlackEmperorPathway.GOLD & 0xFFFFFF);
        shadow(player, 6);
        Spells.sound(sl, player.position(), SoundEvents.IRON_GOLEM_REPAIR, 1.2f, .5f);
        return AbilityWheel.Result.DONE;
    }

    /** What stands around you, and turns with you, for a second. */
    private static void shadow(LivingEntity who, int fadeIn) {
        ParticleShapes.modelOnTurning(who.level(), BlackEmperorModels.of("stature_shadow").glow().seeThrough().lifetime(23).fade(fadeIn, 3).unseenByWearer(), who, Vec3.ZERO, 0, 0, 0);
    }

    static boolean isTall(LivingEntity who) { return !TALL_ONES.isEmpty() && TALL_ONES.contains(who.getUUID()); }

    /** What it adds to your weight. */
    static int more(LivingEntity who) { return isTall(who) ? 1 : 0; }

    static void stops() { TALL_ONES.clear(); }

    /** Sitting: held where they are, on a chair that was not there before, their face to whoever asked them to sit. */
    static final class Seats {
        private static final String TAG = "black_emperor_seat";

        private Seats() {}

        static void sit(LivingEntity one, LivingEntity by, ServerLevel sl, int ticks) {
            float yaw = BlackEmperorFx.facing(one, by);
            Root.applyOwned(one, TAG, ticks, EnumSet.allOf(RootRestriction.class));
            BlackEmperorFx.at(sl, BlackEmperorFx.run("seat", ticks), one.position(), yaw);
            down(one, yaw, sl, ticks, .5);
            Later.run(sl, ticks, () -> Root.removeOwned(one, TAG));
        }

        /** A creature sits, 'height' blocks over the ground: on an empty display, which nobody sees. Players and bosses stay on their feet. */
        static void down(LivingEntity one, float yaw, ServerLevel sl, int ticks, double height) {
            if (!(one instanceof Mob) || one.isPassenger() || one.isVehicle() || Spells.isBoss(one)) return;
            Entity chair = EntityTypes.BLOCK_DISPLAY.create(sl, EntitySpawnReason.TRIGGERED);
            if (chair == null) return;
            Vec3 stood = one.position();
            one.setYRot(yaw);
            one.setYBodyRot(yaw);
            chair.addTag(TAG);
            chair.snapTo(stood.x, stood.y + height, stood.z, yaw, 0);
            sl.addFreshEntity(chair);
            one.startRiding(chair, true, false);
            Later.repeat(sl, 1, ticks, tick -> one.isAlive() && one.getVehicle() == chair, () -> {
                boolean sits = one.getVehicle() == chair;
                chair.discard();
                if (one.isAlive() && sits) one.teleportTo(stood.x, stood.y, stood.z);
            });
        }

        /** Gets up before the time is over. */
        static void up(LivingEntity one) { if (one.getVehicle() != null && isLeftOver(one.getVehicle())) { Vec3 at = one.getVehicle().position(); one.stopRiding(); one.teleportTo(at.x, at.y, at.z); } }

        /** A chair that was saved with the world: nobody will take it away any more. */
        static boolean isLeftOver(Entity entity) { return entity.entityTags().contains(TAG); }
    }
}

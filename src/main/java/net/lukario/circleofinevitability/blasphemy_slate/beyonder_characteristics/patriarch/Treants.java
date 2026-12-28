package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The spirits of the trees get up and fight: a hidden golem under the treant's model (the pale oak's is a Creaking). The wood stays. */
final class Treants {

    static final String GROUP = "patriarch_treant", TAG = "patriarch_treant_look";
    static final int TICKS = 1200;

    private static final class Treant {
        final Mob body;
        final LivingEntity owner;
        final PrayerTree tree;
        Creaking look;
        Vec3 last;
        int swing;

        Treant(Mob body, LivingEntity owner, PrayerTree tree) {
            this.body = body;
            this.owner = owner;
            this.tree = tree;
            this.last = body.position();
        }
    }

    private static final Map<UUID, Treant> STANDING = new HashMap<>();

    private Treants() {}

    static PrayerTree treeOf(Object body) {
        Treant treant = body instanceof Mob mob ? STANDING.get(mob.getUUID()) : null;
        return treant == null ? null : treant.tree;
    }

    /** The golem a Creaking look stands for, or null. */
    static Mob behind(LivingEntity look) {
        for (Treant treant : STANDING.values()) if (treant.look == look) return treant.body;
        return null;
    }

    static void swung(Mob body) {
        Treant treant = STANDING.get(body.getUUID());
        if (treant != null) treant.swing = 8;
    }

    static List<Mob> of(LivingEntity owner) {
        return Construct.ofOwner(owner, GROUP);
    }

    static int most(LivingEntity caster) {
        int sequence = Patriarch.sequenceOf(caster);
        return sequence <= 1 ? 8 : sequence <= 3 ? 5 : 3;
    }

    static AbilityWheel.Result call(ServerPlayer player, ServerLevel sl) {
        List<BlockPos> trunks = new ArrayList<>();
        BlockPos middle = player.blockPosition();
        for (BlockPos at : BlockPos.withinManhattan(middle, 24, 4, 24)) {
            if (trunks.size() >= most(player)) break;
            if (PrayerTree.by(sl.getBlockState(at).getBlock()) == null || !HostTree.isTree(sl, at)) continue;
            if (trunks.stream().anyMatch(other -> other.distSqr(at) < 16)) continue;
            trunks.add(at.immutable());
        }
        if (trunks.isEmpty()) return Patriarch.refuse(player, "No tree nearby will get up.");
        int made = 0;
        for (BlockPos trunk : trunks) {
            Vec3 feet = Spells.freeSpotNear(player, sl, Vec3.atBottomCenterOf(trunk), Vec3.atBottomCenterOf(trunk.south(2)), 2);
            if (raise(player, sl, PrayerTree.by(sl.getBlockState(trunk).getBlock()), feet, most(player)) != null) made++;
        }
        if (made == 0) return Patriarch.refuse(player, "They have no room to stand.");
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 1.5f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    static Mob raise(LivingEntity owner, ServerLevel sl, PrayerTree tree, Vec3 feet, int most) {
        float growth = Patriarch.growth(owner, Patriarch.SUPPLICANT);
        Mob body = Construct.of(EntityTypes.IRON_GOLEM).health(tree.treantHealth() * growth).damage(16 * growth).speed(tree.treantSpeed())
                .lasts(TICKS).limit(GROUP, most).onEnd((gone, why) -> end(gone)).build(owner, sl, feet, owner.getYRot());
        if (body == null) return null;
        Treant treant = new Treant(body, owner, tree);
        STANDING.put(body.getUUID(), treant);
        HiddenBody.hide(body, TICKS + 40);
        if (tree.id.equals("pale_oak")) {
            Creaking look = EntityTypes.CREAKING.create(sl, EntitySpawnReason.MOB_SUMMONED);
            if (look != null) {
                look.snapTo(feet.x, feet.y, feet.z);
                look.setNoAi(true);
                look.setNoGravity(true);
                look.setPersistenceRequired();
                look.addTag(TAG);
                sl.addFreshEntity(look);
                treant.look = look;
            }
        } else show(treant, sl, 5, 16);
        return body;
    }

    private static void show(Treant treant, ServerLevel sl, int frame, int ticks) {
        PatriarchModels.Entry entry = PatriarchModels.entry("treant_" + treant.tree.id);
        if (entry != null) ParticleShapes.modelOnTurning(sl, entry.fx().lifetime(ticks).tag(TAG).key(0, ModelFx.pose().frame(frame)), treant.body, Vec3.ZERO, 0f, 0f, 0f);
    }

    private static void end(LivingEntity body) {
        Treant treant = STANDING.remove(body.getUUID());
        if (treant == null) return;
        if (treant.look != null) treant.look.discard();
        if (body.level() instanceof ServerLevel sl) {
            ParticleShapes.clearModels(sl, body, TAG);
            PatriarchFx.at(sl, "falling_leaves", body.position().add(0, 1.5, 0), 0f, 20);
        }
    }

    /** Every tick. */
    static void tick() {
        for (Treant treant : List.copyOf(STANDING.values())) {
            Mob body = treant.body;
            if (body.isRemoved() || !body.isAlive() || !(body.level() instanceof ServerLevel sl)) {
                end(body);
                continue;
            }
            if (treant.look != null) {
                treant.look.snapTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), 0);
                treant.look.setYHeadRot(body.getYHeadRot());
                if (treant.owner instanceof ServerPlayer owner && body.tickCount % 5 == 0) {
                    boolean watched = Spells.enemiesAround(owner, sl, body.position(), 24).stream().anyMatch(one -> PatriarchPriest.looksAt(one, body));
                    if (watched) body.getNavigation().stop();
                }
            } else if (body.tickCount % 4 == 0 && body.tickCount > 12) {
                boolean moved = body.position().distanceToSqr(treant.last) > 0.01;
                treant.last = body.position();
                show(treant, sl, treant.swing > 4 ? 3 : treant.swing > 0 ? 4 : moved ? 1 + (body.tickCount / 8) % 2 : 0, 5);
                if (treant.swing > 0) treant.swing -= 4;
            }
            if (body.tickCount % 20 == 0) {
                treant.tree.treantSecond(body, treant.owner, sl);
                // jungle treants reach 6 blocks
                LivingEntity foe = body.getTarget();
                if (treant.tree.id.equals("jungle") && foe != null && foe.isAlive() && body.distanceTo(foe) > 2.5 && body.distanceTo(foe) <= 6
                        && body.hasLineOfSight(foe)) body.doHurtTarget(sl, foe);
            }
        }
    }

    // ---- what they are told

    static AbilityWheel.Result strike(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 48);
        if (target == null) return Patriarch.refuse(player, "Nobody is there to strike.");
        if (of(player).isEmpty()) return Patriarch.refuse(player, "No treant of yours is standing.");
        for (Mob one : of(player)) one.setTarget(target);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result wall(ServerPlayer player, ServerLevel sl) {
        List<Mob> mine = of(player);
        if (mine.isEmpty()) return Patriarch.refuse(player, "No treant of yours is standing.");
        Vec3 look = Spells.flatLook(player), right = Spells.rightOf(player);
        for (int i = 0; i < mine.size(); i++) {
            Vec3 at = player.position().add(look.scale(4)).add(right.scale((i - (mine.size() - 1) / 2.0) * 1.6));
            mine.get(i).setTarget(null);
            PatriarchPriest.stepTo(mine.get(i), sl, at);
            mine.get(i).setYRot(player.getYRot());
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result shoulder(ServerPlayer player, ServerLevel sl) {
        Mob near = Spells.nearest(of(player), player.position());
        if (near == null || near.distanceToSqr(player) > 12 * 12) return Patriarch.refuse(player, "No treant of yours is near.");
        player.teleportTo(near.getX(), near.getY() + near.getBbHeight() + 0.2, near.getZ());
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.7, Math.max(0.6, look.y * 1.7), look.z * 1.7);
        player.hurtMarked = true;
        net.lukario.circleofinevitability.status.FallGuard.protect(player, 160);
        swung(near);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result rock(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 48);
        if (target == null) return Patriarch.refuse(player, "Nobody is there to throw at.");
        List<Mob> mine = of(player);
        if (mine.isEmpty()) return Patriarch.refuse(player, "No treant of yours is standing.");
        float damage = 18f * Patriarch.growth(player, Patriarch.SUPPLICANT);
        for (Mob one : mine) {
            swung(one);
            Vec3 from = one.position().add(0, one.getBbHeight() + 0.5, 0);
            ROCK.onHit((hit, at) -> {
                hit.invulnerableTime = 0;
                Spells.strike(player, hit, damage);
                Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 0.6f, 1.4f);
            }).fire(player, sl, from, target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(from).normalize());
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result sleep(ServerPlayer player, ServerLevel sl) {
        List<Mob> mine = of(player);
        if (mine.isEmpty()) return Patriarch.refuse(player, "No treant of yours is standing.");
        Healing.apply(player, player, 8f * mine.size());
        for (Mob one : List.copyOf(mine)) Construct.end(one);
        return AbilityWheel.Result.DONE;
    }

    private static final net.lukario.circleofinevitability.combat.Shot ROCK =
            net.lukario.circleofinevitability.combat.Shot.of(PatriarchModels.of("treant_rock")).speed(1.6).range(52).width(0.9);

    static void stops() {
        STANDING.clear();
    }
}

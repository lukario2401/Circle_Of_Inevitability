package net.lukario.circleofinevitability.client.revolver;

import net.lukario.circleofinevitability.CircleOfInevitability;
import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.client.gear.GearDraw;
import net.lukario.circleofinevitability.client.gear.GearMesh;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The revolver in the hand: gear/revolver_&lt;tier&gt;.mesh.json (tools/model_gen/gear/revolver.py) moved by RevolverMotion, drawn through HandGear in
 * first and third person. The arm that holds it points where its holder looks for a while after a shot, and both arms are at the gun during a reload.
 * The item model (models/item/revolver_&lt;tier&gt;.json) is only what the inventory, the ground and item frames show.
 *
 * A new tier needs its mesh and texture from the generator, a line in RevolverMotion.FEELS and in RevolverFx.LOOKS, and nothing here.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RevolverClient {
    private RevolverClient() {}

    /** The points of the gun (its own pixels) that lie in the palm and on the trigger finger. */
    private static final Vector3f GRIP = new Vector3f(0, -5.2f, 5), FINGER = new Vector3f(0, -5, 1.2f);

    // in your own view: blocks right, up and toward you from the eye, how large, and how it is turned at rest (tools/model_gen/gear/film.py has the same)
    private static final float RIGHT = .43f, UP = -.37f, NEAR = -.66f, IN_VIEW = .68f, YAW = -4, PITCH = 2.5f;
    /** On a body: how large, where the palm is on the arm (pixels down it, and in front of its middle). */
    private static final float ON_BODY = .62f, PALM = 9.4f, FRONT = -.6f;
    /** How far the wrist bends the barrel up from the line of the arm: carried, being reloaded (degrees). Aiming it lies on that line. */
    private static final float CARRIED = 62, RELOADED = 50;
    /** How much of the kick your view follows. */
    private static final float VIEW_KICK = .09f;

    private static final class Held {
        final int tier;
        final RevolverMotion motion;
        /** The special bullet of the last shot, for the colour of its fire. */
        RevolverLooks.Bullet last;

        Held(int tier) {
            this.tier = tier;
            this.motion = new RevolverMotion(RevolverMotion.feel(tier));
        }
    }

    /** By holder: the right arm's, the left arm's. */
    private static final Map<Player, Held[]> HELD = new WeakHashMap<>();
    private static int slot = -1;
    /** Your main hand held no gun last tick: one that comes into it now is drawn (from the belt). */
    private static boolean bare;

    /** Client setup calls this once. */
    public static void register() {
        for (int tier = 1; tier <= RevolverItem.TIERS.size(); tier++) {
            int which = tier;
            HandGear.of(stack -> RevolverLooks.tier(stack) == which)
                    .texture("textures/item/gear/revolver_" + tier + ".png")
                    .size(1, 1)
                    .steady()
                    .shape(new HandGear.Shape() {
                        @Override
                        public void build(ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age, QuadMesh lit, QuadMesh glow) {}

                        @Override
                        public void build(Player holder, ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age, QuadMesh lit, QuadMesh glow) {
                            draw(holder, stack, rightArm, slim, firstPerson, age, lit, glow);
                        }
                    })
                    .register();
        }
    }

    private static GearMesh mesh(int tier) {
        return GearMesh.of("gear/revolver_" + tier + ".mesh.json");
    }

    // ---- what each held gun is doing

    /** The motion of the gun in this arm, or null when there is none. */
    static RevolverMotion motion(Player holder, boolean rightArm, float age) {
        ItemStack stack = HandGear.inArm(holder, rightArm);
        int tier = RevolverLooks.tier(stack);
        if (tier <= 0) return null;
        Held[] arms = HELD.computeIfAbsent(holder, p -> new Held[2]);
        int i = rightArm ? 0 : 1;
        if (arms[i] == null || arms[i].tier != tier) {
            arms[i] = new Held(tier);
            see(arms[i], stack, age);
        }
        return arms[i].motion;
    }

    /** It went off with this round. */
    static void fired(Player holder, boolean rightArm, Item round) {
        RevolverMotion motion = motion(holder, rightArm, holder.tickCount);
        if (motion == null) return;
        motion.fired(holder.tickCount);
        HELD.get(holder)[rightArm ? 0 : 1].last = RevolverLooks.bullet(round);
    }

    private static void see(Held held, ItemStack stack, float age) {
        held.motion.see(age, RevolverItem.reloading(stack), RevolverItem.rounds(stack),
                RevolverItem.RELOAD_OPEN_TICKS, RevolverItem.reloadRoundTicks(held.tier), RevolverItem.RELOAD_CLOSE_TICKS);
    }

    @SubscribeEvent
    public static void onRevolverTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            HELD.clear();
            return;
        }
        if (minecraft.isPaused()) return;
        int now = minecraft.player.getInventory().getSelectedSlot();
        boolean another = now != slot || bare;
        slot = now;
        bare = RevolverLooks.tier(minecraft.player.getMainHandItem()) <= 0;
        for (Player player : minecraft.level.players()) {
            for (boolean right : new boolean[]{true, false}) {
                RevolverMotion motion = motion(player, right, player.tickCount);
                if (motion == null) continue;
                if (another && player == minecraft.player && right == (player.getMainArm() == HumanoidArm.RIGHT)) motion.drawn();
                see(HELD.get(player)[right ? 0 : 1], HandGear.inArm(player, right), player.tickCount);
            }
        }
        RevolverFx.tick(minecraft.level);
    }

    static boolean rightArm(LivingEntity holder, InteractionHand hand) {
        return (hand == InteractionHand.MAIN_HAND) == (holder.getMainArm() == HumanoidArm.RIGHT);
    }

    // ---- drawing

    private static void draw(Player holder, ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float age, QuadMesh lit, QuadMesh glow) {
        int tier = RevolverLooks.tier(stack);
        GearMesh mesh = mesh(tier);
        RevolverMotion motion = motion(holder, rightArm, age);
        if (mesh == null || motion == null) return;
        RevolverMotion.Frame f = motion.at(age, holder.isSprinting() ? 1 : 0);
        Matrix4f place = firstPerson ? inView(f, rightArm, slim) : onArm(f, rightArm, slim);
        place.translate(FINGER.x, FINGER.y, FINGER.z).rotateX(rad(f.twirl)).translate(-FINGER.x, -FINGER.y, -FINGER.z);
        List<Item> loaded = RevolverItem.loaded(stack);
        loaded.add(RevolverLooks.next(holder));                                    // the one on its way in
        parts(mesh.pose(), f, loaded, HELD.get(holder)[rightArm ? 0 : 1].last, firstPerson ? PITCH + f.pitch : 0).build(place, lit, glow);
    }

    /** At rest on a part of the body (on the belt). 'place': from the gun's pixels to the part's; 'lift': how far its muzzle hangs down (degrees). */
    public static void hanging(PoseStack pose, SubmitNodeCollector collector, int light, ModelPart part, ItemStack stack, int tier, Matrix4f place, float lift) {
        GearMesh mesh = mesh(tier);
        if (mesh == null) return;
        RevolverMotion.Frame rest = new RevolverMotion.Frame();
        int rounds = RevolverItem.rounds(stack);
        for (int i = 0; i < RevolverMotion.CHAMBERS; i++) {
            rest.turn[i] = i;
            rest.cartridge[i] = rest.nose[i] = i < rounds;
        }
        GearDraw.onPart(pose, collector, light, part, mesh, parts(mesh.pose(), rest, RevolverItem.loaded(stack), null, -lift), place);
    }

    /** In your own view, already undone from the arm that HandGear draws on. */
    private static Matrix4f inView(RevolverMotion.Frame f, boolean rightArm, boolean slim) {
        float[] turn = HandPlace.Turn.mul(HandPlace.Turn.axisAngle(0, 1, 0, -(YAW + f.yaw)),
                HandPlace.Turn.mul(HandPlace.Turn.axisAngle(1, 0, 0, PITCH + f.pitch), HandPlace.Turn.axisAngle(0, 0, 1, -f.roll)));
        return GearMesh.place(HandPlace.inView(rightArm, slim, RIGHT + f.right, UP + f.up, NEAR + f.back, IN_VIEW, turn)).translate(-GRIP.x, -GRIP.y, -GRIP.z);
    }

    /** In the fist of an arm that others see. The arm itself does the aiming (pose). */
    private static Matrix4f onArm(RevolverMotion.Frame f, boolean rightArm, boolean slim) {
        float bend = Mth.lerp(f.busy, CARRIED * (1 - f.aim), RELOADED) + f.kick * .45f;
        Matrix4f place = new Matrix4f();
        if (!rightArm) place.scale(-1, 1, 1);
        // the gun's right is the arm's -x, its top the arm's front, its muzzle down the arm
        return place.translate(slim ? -.5f : -1, PALM, FRONT).rotateX(rad(-bend)).rotateY(rad(f.busy * -20))
                .mul(new Matrix4f(-1, 0, 0, 0, 0, 0, -1, 0, 0, -1, 0, 0, 0, 0, 0, 1))
                .rotateZ(rad(-f.busy * 25)).scale(ON_BODY).translate(-GRIP.x, -GRIP.y, -GRIP.z);
    }

    /** 'lift': how far the muzzle is up, so that what hangs on the gun hangs straight down. */
    private static GearMesh.Pose parts(GearMesh.Pose pose, RevolverMotion.Frame f, List<Item> loaded, RevolverLooks.Bullet last, float lift) {
        pose.turn("drum", 0, 0, f.drum).turn("hammer", f.hammer, 0, 0).turn("trigger", f.trigger, 0, 0).turn("crane", 0, 0, f.crane)
                .move("ejector", 0, 0, f.ejector).turn("charm", f.swing - lift, 0, f.sideways);
        for (int i = 0; i < RevolverMotion.CHAMBERS; i++) {
            pose.move("round_" + i, 0, 0, f.slide[i]);
            if (!f.cartridge[i]) pose.hide("round_" + i);
            if (!f.nose[i]) pose.hide("tip_" + i);
            RevolverLooks.Bullet special = f.nose[i] && f.turn[i] < loaded.size() ? RevolverLooks.bullet(loaded.get(f.turn[i])) : null;
            if (special != null) pose.skin("round_" + i, "skin_round_" + special.skin()).skin("tip_" + i, "skin_tip_" + special.skin());
        }
        int look = f.flashLook % 2;
        pose.hide("flash_" + (1 - look));
        if (f.flash <= 0) return pose.hide("flash_" + look);
        if (last != null) pose.skin("flash_" + look, "skin_flash_" + look + "_" + last.skin());
        float size = .75f + .55f * f.flash;
        return pose.turn("flash_" + look, 0, 0, 77 * f.flashLook).scale("flash_" + look, size, size, size);
    }

    private static float rad(float degrees) {
        return degrees * Mth.DEG_TO_RAD;
    }

    // ---- the arms that others see (RevolverPoseMixin, after the game has posed the player)

    public static void pose(PlayerModel model, AvatarRenderState state) {
        if (HELD.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getEntity(state.id) instanceof Player holder) || !HELD.containsKey(holder)) return;
        for (boolean right : new boolean[]{true, false}) {
            RevolverMotion motion = motion(holder, right, state.ageInTicks);
            if (motion == null) continue;
            RevolverMotion.Frame f = motion.at(state.ageInTicks, holder.isSprinting() ? 1 : 0);
            ModelPart arm = right ? model.rightArm : model.leftArm, other = right ? model.leftArm : model.rightArm;
            float side = right ? 1 : -1;
            toward(arm, f.aim, model.head.xRot - Mth.HALF_PI - rad(f.kick), model.head.yRot, 0);
            toward(arm, f.busy, -.95f, -.35f * side, 0);
            toward(other, f.busy, -1.12f - Mth.sin(state.ageInTicks * .45f) * .09f, .62f * side, 0);
        }
    }

    private static void toward(ModelPart arm, float much, float x, float y, float z) {
        if (much <= 0) return;
        arm.xRot = Mth.lerp(much, arm.xRot, x);
        arm.yRot = Mth.lerp(much, arm.yRot, y);
        arm.zRot = Mth.lerp(much, arm.zRot, z);
    }

    // ---- your view jumps a little with the gun (only what you see: where you aim stays)

    @SubscribeEvent
    public static void onRevolverKick(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player self = minecraft.player;
        if (self == null || HELD.isEmpty() || minecraft.getCameraEntity() != self || !minecraft.options.getCameraType().isFirstPerson()) return;
        float age = self.tickCount + (float) event.getPartialTick();
        for (boolean right : new boolean[]{true, false}) {
            RevolverMotion motion = motion(self, right, age);
            if (motion == null) continue;
            float kick = motion.at(age, self.isSprinting() ? 1 : 0).kick * VIEW_KICK;
            event.setPitch(event.getPitch() - kick);
            event.setRoll(event.getRoll() + kick * (right ? .35f : -.35f));
        }
    }

    // ---- where the muzzle is

    /** The muzzle in the world: where you see it in your own view, else where the outstretched arm holds it. 'kicked': as it is this moment, not at rest. */
    static Vec3 muzzle(LivingEntity shooter, boolean rightArm, int tier, float partialTick, boolean kicked) {
        GearMesh mesh = mesh(tier);
        Vector3f end = mesh == null ? null : mesh.pivot("flash_0");
        if (end == null) end = new Vector3f(0, 0, -11);
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 look = shooter.getViewVector(partialTick);
        float yaw = shooter.getViewYRot(partialTick) * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)), up = right.cross(look);
        float side = rightArm ? 1 : -1;
        if (shooter == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
            RevolverMotion.Frame f = new RevolverMotion.Frame();
            if (kicked) {
                float age = shooter.tickCount + partialTick;
                RevolverMotion motion = motion(minecraft.player, rightArm, age);
                if (motion != null) f = motion.at(age, 0);
            }
            Vector3f p = new Matrix4f().translate(RIGHT + f.right, UP + f.up, NEAR + f.back).rotateY(rad(-(YAW + f.yaw))).rotateX(rad(PITCH + f.pitch))
                    .rotateZ(rad(-f.roll)).scale(IN_VIEW / 16).translate(-GRIP.x, -GRIP.y, -GRIP.z).transformPosition(new Vector3f(end));
            // the hand is always drawn with a view 70 degrees high, the world with the player's own
            double wide = Math.tan(Math.toRadians(minecraft.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35));
            return shooter.getEyePosition(partialTick).add(look.scale(-p.z)).add(right.scale(p.x * side * wide)).add(up.scale(p.y * wide));
        }
        float body = Mth.lerp(partialTick, shooter.yBodyRotO, shooter.yBodyRot) * Mth.DEG_TO_RAD;
        double size = shooter.getBbHeight() / 1.8 * (shooter.isCrouching() ? 1.2 : 1);
        Vec3 shoulder = shooter.getPosition(partialTick).add(-Mth.cos(body) * .35 * side * size, (shooter.isCrouching() ? 1.05 : 1.29) * size, -Mth.sin(body) * .35 * side * size);
        double reach = (PALM + (GRIP.z - end.z) * ON_BODY) * .9375 / 16, above = -GRIP.y * ON_BODY * .9375 / 16;
        return shoulder.add(look.scale(reach * size)).add(up.scale(above * size));
    }
}

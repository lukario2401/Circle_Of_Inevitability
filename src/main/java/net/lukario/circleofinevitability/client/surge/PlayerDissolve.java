package net.lukario.circleofinevitability.client.surge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * A player coming apart into something else (darkness, by default), part by part: 0 is all of them, 1 is none. The
 * legs go first, then the arms, the body and last the head (with whatever armor and held items go on them), while
 * particles of the Style pour off the body, thicker the further it has gone; at FULL nothing of them is drawn at all.
 *
 *   PlayerDissolve.set(player.getId(), .6f, 20, PlayerDissolve.Style.DARKNESS);   // client side; lasts 20 ticks unless set again
 *
 * Drawing hooks: client/mixin/PlayerDissolveMixin (body parts) and ArmorDissolveMixin (armor). A new look is one more
 * Style. Used by the surge (ClientSurge); anything else can set it too.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PlayerDissolve {

    /** How far along each part is gone. */
    public static final float RIGHT_LEG = .12f, LEFT_LEG = .22f, RIGHT_ARM = .36f, LEFT_ARM = .46f, BODY = .62f, HEAD = .8f, FULL = .96f;

    /** What a dissolving body turns into. */
    public enum Style {
        DARKNESS(ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/dark_mist_2").color(0xF0020104).endColor(0x00000000)
                .size(.16f).endSize(.3f).sizeRandom(.35f).lifetime(10, 8).friction(.92f).randomRotation().spin(3),
                ParticleFx.of("fx/wisp").color(0xC0281040).endColor(0x00080010).size(.14f).endSize(.02f)
                        .lifetime(10, 8).friction(.9f).gravity(-.004f));

        final ParticleFx main, accent;

        Style(ParticleFx main, ParticleFx accent) {
            this.main = main;
            this.accent = accent;
        }

        public static Style of(int ordinal) {
            Style[] all = values();
            return all[Math.clamp(ordinal, 0, all.length - 1)];
        }
    }

    private record Entry(float amount, long until, Style style) {}

    private static final Map<Integer, Entry> DISSOLVING = new HashMap<>();

    private PlayerDissolve() {}

    /** 'amount' 0..1 (0 removes it); it lasts 'ticks' unless set again. */
    public static void set(int entityId, float amount, int ticks, Style style) {
        Minecraft minecraft = Minecraft.getInstance();
        if (amount <= 0 || minecraft.level == null) {
            DISSOLVING.remove(entityId);
            return;
        }
        DISSOLVING.put(entityId, new Entry(Math.min(1f, amount), minecraft.level.getGameTime() + ticks, style));
    }

    /** How far this entity has dissolved, 0..1. */
    public static float of(int entityId) {
        Entry entry = DISSOLVING.get(entityId);
        if (entry == null) return 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.getGameTime() > entry.until()) {
            DISSOLVING.remove(entityId);
            return 0;
        }
        return entry.amount();
    }

    // ---- drawing

    /** After the player model is posed: hide what is gone (the hat, sleeves and the rest ride on their parts). */
    public static void hideParts(PlayerModel model, AvatarRenderState state) {
        float amount = of(state.id);
        if (amount <= 0) return;
        if (amount >= RIGHT_LEG) model.rightLeg.visible = false;
        if (amount >= LEFT_LEG) model.leftLeg.visible = false;
        if (amount >= RIGHT_ARM) model.rightArm.visible = false;
        if (amount >= LEFT_ARM) model.leftArm.visible = false;
        if (amount >= BODY) model.body.visible = false;
        if (amount >= HEAD) model.head.visible = false;
    }

    /** True when the armor in 'slot' should not be drawn (its part has gone). */
    public static boolean hidesArmor(HumanoidRenderState state, EquipmentSlot slot) {
        if (!(state instanceof AvatarRenderState avatar)) return false;
        float amount = of(avatar.id);
        return switch (slot) {
            case FEET, LEGS -> amount >= LEFT_LEG;
            case CHEST -> amount >= BODY;
            case HEAD -> amount >= HEAD;
            default -> false;
        };
    }

    // Nothing left: skip the whole player. Otherwise drop the cape with the body, the items with the arms.
    @SubscribeEvent
    public static boolean onDissolveRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (DISSOLVING.isEmpty() || !(event.getState() instanceof AvatarRenderState state)) return false;
        float amount = of(state.id);
        if (amount <= 0) return false;
        if (amount >= FULL) return true;
        if (amount >= BODY) {
            state.showCape = false;
            state.parrotOnLeftShoulder = null;
            state.parrotOnRightShoulder = null;
        }
        if (amount >= RIGHT_ARM) state.rightHandItemState.clear();
        if (amount >= LEFT_ARM) state.leftHandItemState.clear();
        if (amount >= HEAD) state.headItem.clear();
        return false;
    }

    // In first person: the arm goes too.
    @SubscribeEvent
    public static boolean onDissolveHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        return player != null && of(player.getId()) >= RIGHT_ARM;
    }

    // ---- the darkness pouring off them

    @SubscribeEvent
    public static void onDissolveTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            DISSOLVING.clear();
            return;
        }
        if (minecraft.isPaused() || DISSOLVING.isEmpty()) return;
        RandomSource random = minecraft.level.getRandom();
        for (Iterator<Map.Entry<Integer, Entry>> it = DISSOLVING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Entry> e = it.next();
            if (minecraft.level.getGameTime() > e.getValue().until()) {
                it.remove();
                continue;
            }
            Entity entity = minecraft.level.getEntity(e.getKey());
            if (entity != null) pour(minecraft, entity, e.getValue(), random);
        }
    }

    private static void pour(Minecraft minecraft, Entity entity, Entry entry, RandomSource random) {
        float amount = entry.amount();
        boolean ownView = entity == minecraft.player && minecraft.options.getCameraType().isFirstPerson();
        // Thicker the further gone; where the body was, the darkness takes its shape (a column as tall as they are).
        int count = (int) (amount * (ownView ? 4 : 14) + random.nextFloat() + (ownView ? 0 : 1));
        // carried along a little (a trail that keeps close to them, not a wall of smoke behind)
        Vec3 motion = entity == minecraft.player ? entity.getDeltaMovement() : entity.position().subtract(entity.xo, entity.yo, entity.zo);
        double speed = motion.length();
        double height = entity.getBbHeight() * (ownView ? .55 : 1);
        double width = entity.getBbWidth() * .55;
        for (int i = 0; i < count; i++) {
            // most of it where the parts are already gone (from the feet up)
            double up = random.nextDouble() * Math.max(.3, Math.min(1, amount * 1.3)) * height;
            double x = entity.getX() + (random.nextDouble() - .5) * width * 2;
            double y = entity.getY() + up;
            double z = entity.getZ() + (random.nextDouble() - .5) * width * 2;
            double drift = .02 + amount * .03;
            ParticleFx fx = random.nextFloat() < .8f ? entry.style().main : entry.style().accent;
            if (speed > .3) fx = fx.lifetime((int) Math.max(3, 6 / speed), 3);     // fast: a short trail, not a cloud behind
            minecraft.level.addParticle(fx, x, y, z,
                    motion.x * .9 + (random.nextDouble() - .5) * drift,
                    motion.y * .9 + (random.nextDouble() - .5) * drift,
                    motion.z * .9 + (random.nextDouble() - .5) * drift);
        }
    }
}

package net.lukario.circleofinevitability.client.armor;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.phys.Vec3;

/**
 * The tapered, twelve-segment tentacles of the Inevitability armor, for any model: they grow out of the upper back
 * (in the body part's space) and all lash at the point of a TentacleCombat strike (ArmorRig.strike). Up to four;
 * with two, only the upper pair (by the shoulder blades) grows. Used by InevitabilityArmorModel and the Unlit Road's boots
 * (client/uniqueness/UnlitRoadBootsModel).
 */
public final class ArmorTentacles {
    public static final int MAX = 4, SEGMENTS = 12;

    private ArmorTentacles() {}

    /** Adds 'count' tentacles under 'parent' (the body, or a part posed like it): the flesh at texU,texV, the stripe at stripeU,stripeV. */
    public static void add(PartDefinition parent, int count, int texU, int texV, int stripeU, int stripeV) {
        for (int i = 0; i < Math.min(count, MAX); i++) for (int j = 0; j < SEGMENTS; j++) {
            float width = 2.9f - j * .205f;
            parent.addOrReplaceChild("tendril_" + i + "_" + j,
                    CubeListBuilder.create().texOffs(texU, texV).addBox(-width / 2, 0, -width / 2, width, 3, width)
                            .texOffs(stripeU, stripeV).addBox(-width * .3f, .6f, -width * .5f - .3f, width * .6f, .65f, .5f), PartPose.ZERO);
        }
    }

    /** The parts add put under 'parent', by tentacle and segment (null for a tentacle not grown). */
    public static ModelPart[][] find(ModelPart parent, int count) {
        ModelPart[][] tendrils = new ModelPart[MAX][SEGMENTS];
        for (int i = 0; i < Math.min(count, MAX); i++) for (int j = 0; j < SEGMENTS; j++)
            tendrils[i][j] = parent.getChild("tendril_" + i + "_" + j);
        return tendrils;
    }

    /** Poses every grown tentacle: idle, they sway behind the shoulders; at 'reach' 1 they all touch 'target'. */
    public static void animate(ModelPart[][] tendrils, HumanoidRenderState state, float reach, Vec3 target) {
        for (int i = 0; i < MAX; i++) {
            if (tendrils[i][0] == null) continue;
            double side = i % 2 == 0 ? -1 : 1;
            double height = i < 2 ? 2 : 8;
            double wave = Math.sin(state.ageInTicks * .075 + i * 1.7);
            Vec3 start = new Vec3(side * 3.8, height, 3.4);
            Vec3 idleTip = new Vec3(side * (13 + wave * 2), height - 10 + wave * 3, 7 + Math.cos(state.ageInTicks * .05 + i) * 4);
            // All of them lash toward the same authoritative strike point, with distinct curved paths.
            Vec3 end = idleTip.lerp(target, reach);
            Vec3 bend1 = start.add(side * (12 + reach * 4), -9 - wave * 2, 9);
            Vec3 bend2 = end.add(side * (7 * (1 - reach)), -8 * (1 - reach), 6 * (1 - reach));
            for (int j = 0; j < SEGMENTS; j++) {
                Vec3 a = bezier(start, bend1, bend2, end, j / (double) SEGMENTS);
                Vec3 b = bezier(start, bend1, bend2, end, (j + 1) / (double) SEGMENTS);
                Vec3 d = b.subtract(a);
                ModelPart part = tendrils[i][j];
                part.x = (float) a.x; part.y = (float) a.y; part.z = (float) a.z;
                part.xRot = (float) Math.acos(Math.clamp(d.y / Math.max(.001, d.length()), -1, 1));
                part.yRot = (float) Math.atan2(d.x, d.z); part.zRot = 0;
                part.yScale = (float) d.length() / 3 + .035f;
            }
        }
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double u = 1 - t;
        return a.scale(u * u * u).add(b.scale(3 * u * u * t)).add(c.scale(3 * u * t * t)).add(d.scale(t * t * t));
    }
}

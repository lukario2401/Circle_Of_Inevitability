package net.lukario.circleofinevitability.item.spirit_forge;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * /spiritmovefx: the looks and sounds of the forged weapons' moves and chains before you, without fighting, hurting or moving anyone. Game masters only.
 *
 *   /spiritmovefx all            every one after another, each named in chat (about a minute)
 *   /spiritmovefx crescent       just that one (TAB lists the names)
 *
 * It uses the creatures within 16 blocks, or you when there is none: put two or three zombies before you. The colour is that of the forged weapon in
 * your hand, else Sequence 5. The swing that goes with a look is /swinganim spirit_move_sword. To add one, add a Show to SHOWS.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class SpiritMoveFxPreview {

    private SpiritMoveFxPreview() {}

    @FunctionalInterface
    private interface Play {
        void play(ServerLevel sl, ServerPlayer you, LivingEntity target);
    }

    private record Show(String name, int ticks, Play play) {}

    // (each begins when its swing does, so the looks come at the swing's own ticks)
    private static final List<Show> SHOWS = List.of(
            new Show("shadow_step", 30, (sl, you, t) -> {
                Vec3 behind = t.position().add(flat(t.position().subtract(you.position())).scale(t.getBbWidth() * .5 + 1.1));
                Later.run(sl, 2, () -> SpiritMoveFx.shadowStep(sl, you, you.position(), behind, t, seq(you)));
            }),
            new Show("crescent", 36, (sl, you, t) -> Later.run(sl, 5, () -> {
                String tag = "preview_crescent" + you.getUUID() + sl.getGameTime();
                Vec3 dir = you.getLookAngle(), from = you.getEyePosition().add(0, -.35, 0).add(dir.scale(1.2));
                SpiritMoveFx.crescentStart(sl, you, from, dir, seq(you), tag);
                Later.times(sl, 1, 1, 10, i -> SpiritMoveFx.crescentAt(sl, tag, from.add(dir.scale(i + 1)), dir, seq(you), i + 1));
                Later.run(sl, 11, () -> SpiritMoveFx.crescentEnd(sl, tag, from.add(dir.scale(10.5)), dir, seq(you)));
            })),
            new Show("thousand_points", 32, (sl, you, t) -> {
                for (int i = 0; i < 5; i++) {
                    int index = i;
                    Later.run(sl, new int[]{3, 5, 7, 9, 12}[i], () -> SpiritMoveFx.thousandPoint(sl, you, t, index, seq(you)));
                }
            }),
            new Show("severing_line", 44, (sl, you, t) -> {
                Vec3 way = Spells.flatLook(you), from = you.position(), to = from.add(way.scale(8));
                Later.run(sl, 4, () -> SpiritMoveFx.severDash(sl, you, from, to, seq(you)));
                Later.run(sl, 11, () -> {
                    List<LivingEntity> foes = near(you);
                    for (LivingEntity one : foes) if (one == t || Math.abs(one.position().subtract(from).dot(Spells.rightOf(you))) < 1.6) SpiritMoveFx.severCut(sl, one, way, seq(you));
                });
            }),
            new Show("reaping", 44, (sl, you, t) -> {
                Later.run(sl, 2, () -> SpiritMoveFx.reapPull(sl, you, near(you), 9, seq(you)));
                Later.run(sl, 14, () -> SpiritMoveFx.reapSweep(sl, you, seq(you)));
            }),
            new Show("returning_lance", 54, (sl, you, t) -> Later.run(sl, 5, () -> {
                String tag = "preview_lance" + you.getUUID() + sl.getGameTime();
                Vec3 dir = t == you ? you.getLookAngle() : middle(t).subtract(you.getEyePosition()).normalize(), from = you.getEyePosition().add(dir.scale(.9)).add(Spells.rightOf(you).scale(.3));
                SpiritMoveFx.lanceThrow(sl, you, you.getMainHandItem(), from, dir, seq(you), tag);
                Later.times(sl, 1, 1, 8, i -> SpiritMoveFx.lanceAt(sl, tag, from.add(dir.scale(2 * (i + 1))), dir, seq(you), false));
                if (t != you) Later.run(sl, (int) Math.max(1, Math.round(middle(t).distanceTo(from) / 2)), () -> SpiritMoveFx.lanceHit(sl, t, dir, seq(you)));
                Later.times(sl, 9, 1, 8, i -> SpiritMoveFx.lanceAt(sl, tag, from.add(dir.scale(2 * (7 - i))), dir.scale(-1), seq(you), true));
                Later.run(sl, 17, () -> SpiritMoveFx.lanceCaught(sl, you, tag, seq(you)));
            })),
            new Show("impact", 16, (sl, you, t) -> SpiritMoveFx.impact(sl, t, seq(you))),
            new Show("chain_dagger", 60, (sl, you, t) -> chain(sl, you, t, WeaponType.DAGGER, 8)),
            new Show("chain_sword", 76, (sl, you, t) -> chain(sl, you, t, WeaponType.SWORD, 13)),
            new Show("chain_rapier", 46, (sl, you, t) -> chain(sl, you, t, WeaponType.RAPIER, 10)),
            new Show("chain_katana", 80, (sl, you, t) -> chain(sl, you, t, WeaponType.KATANA, 15)),
            new Show("chain_scythe", 96, (sl, you, t) -> chain(sl, you, t, WeaponType.SCYTHE, 23)),
            new Show("chain_spear", 96, (sl, you, t) -> chain(sl, you, t, WeaponType.SPEAR, 19)));

    /** A whole chain awake, a step every 'every' ticks, each of them landing. */
    private static void chain(ServerLevel sl, ServerPlayer you, LivingEntity target, WeaponType type, int every) {
        ForgedWeapon held = SpiritWeapons.of(you.getMainHandItem());
        ForgedWeapon weapon = held != null ? held : new ForgedWeapon(type, 5, Quality.SOUND, Optional.empty(), Hilt.LEATHER, "", "", true);
        List<AttackChains.Step> steps = AttackChains.CHAINS.get(type);
        Later.times(sl, 0, every, steps.size(), i -> {
            SpiritForgeSounds.swing(sl, you, type, i, true);
            ChainTrails.play(sl, you, type, i, weapon, true, steps.get(i).impact());
            Later.run(sl, steps.get(i).impact(), () -> {
                ChainTrails.impact(sl, you, target, type, i, weapon, true);
                SpiritForgeSounds.hit(sl, target, type, true, SpiritForgeSounds.last(type, i));
            });
        });
    }

    private static Vec3 flat(Vec3 way) {
        Vec3 f = way.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 middle(LivingEntity one) { return one.getBoundingBox().getCenter(); }

    private static int seq(ServerPlayer you) {
        ForgedWeapon held = SpiritWeapons.of(you.getMainHandItem());
        return held == null ? 5 : held.sequence();
    }

    private static List<LivingEntity> near(ServerPlayer you) {
        List<LivingEntity> all = new ArrayList<>(you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(16), one -> one != you && one.isAlive()));
        all.sort(Comparator.comparingDouble(you::distanceToSqr));
        return all;
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>(List.of("all"));
        for (Show show : SHOWS) names.add(show.name);
        return names;
    }

    private static void play(ServerLevel sl, ServerPlayer you, Show show) {
        List<LivingEntity> near = near(you);
        show.play.play(sl, you, near.isEmpty() ? you : near.getFirst());
    }

    private static void oneByOne(ServerLevel sl, ServerPlayer you) {
        int at = 0;
        for (Show show : SHOWS) {
            Later.run(sl, at, () -> {
                if (you.hasDisconnected() || you.level() != sl) return;
                you.sendSystemMessage(Component.literal(show.name));
                play(sl, you, show);
            });
            at += show.ticks + 10;
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("spiritmovefx")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(names(), builder))
                        .executes(ctx -> {
                            ServerPlayer you = ctx.getSource().getPlayerOrException();
                            ServerLevel sl = ctx.getSource().getLevel();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (name.equals("all")) {
                                oneByOne(sl, you);
                                return 1;
                            }
                            for (Show show : SHOWS) {
                                if (!show.name.equals(name)) continue;
                                play(sl, you, show);
                                return 1;
                            }
                            ctx.getSource().sendFailure(Component.literal("No look called " + name + ". There are: " + String.join(", ", names())));
                            return 0;
                        })));
    }
}

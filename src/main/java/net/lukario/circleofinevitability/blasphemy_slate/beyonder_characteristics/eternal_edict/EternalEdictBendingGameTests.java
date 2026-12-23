package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.GoodFortune;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Key 6 of the Eternal Edict Pathway, BentFate and the Destiny Thread. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class EternalEdictBendingGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_bend_fate", () -> EternalEdictBendingGameTests::bendFate);
        FUNCTIONS.register("blade_of_fate_bent_shots", () -> EternalEdictBendingGameTests::bentShots);
        FUNCTIONS.register("blade_of_fate_tie_fates", () -> EternalEdictBendingGameTests::tieFates);
        FUNCTIONS.register("blade_of_fate_fated_meeting", () -> EternalEdictBendingGameTests::fatedMeeting);
        FUNCTIONS.register("blade_of_fate_mythical_form", () -> EternalEdictBendingGameTests::mythicalForm);
        FUNCTIONS.register("blade_of_fate_destiny_thread", () -> EternalEdictBendingGameTests::destinyThread);
    }

    private EternalEdictBendingGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getInventory().clearContent();
        FortuneBars.clear(p);
        h.addCleanup(ok -> {
            if (EternalEdictForm.isInForm(p)) net.lukario.circleofinevitability.status.Form.end(p);
            EternalEdict.clearState(p);
            p.getInventory().clearContent();
            FortuneBars.clear(p);
            FateThreads.drop(p);
            SoulCore.setCorruption(p, 0);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, 100, 100);
        husk.setOnGround(true);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return EternalEdict.FATEBENDING.cast(p, EternalEdict.FATEBENDING.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static void bendFate(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, "bend_fate") == AbilityWheel.Result.DONE && BentFate.isWrong(husk) && !BentFate.isBent(p), "All goes wrong for it");
        h.assertTrue(Falter.chance(husk) >= 0.29f && Misfortune.level(husk) >= 3, "It misses, and ill luck finds it: " + Misfortune.level(husk));
        h.assertTrue(BentFate.right(husk, p, 100) && BentFate.isRight(husk) && !BentFate.isWrong(husk) && Falter.chance(husk) == 0, "One ends the other");
        BentFate.end(husk);
        h.assertTrue(!BentFate.isBent(husk), "Straight again");
        husk.discard();

        p.setXRot(-90);
        h.assertTrue(cast(p, "bend_fate") == AbilityWheel.Result.DONE && BentFate.isRight(p) && GoodFortune.level(p) >= 2, "Looking at nobody: all goes right for you");
        Husk foe = husk(h, 0.5, 2.5);
        int missed = 0, hard = 0;
        for (int i = 0; i < 200; i++) {
            if (BentFate.onBentFateAttacked(new LivingAttackEvent(p, sl.damageSources().mobAttack(foe), 5))) missed++;
            LivingHurtEvent blow = new LivingHurtEvent(foe, sl.damageSources().playerAttack(p), 8);
            BentFate.onBentFateHurt(blow);
            if (blow.getAmount() > 9.9f) hard++;
        }
        h.assertTrue(missed > 20 && missed < 90, "A quarter of the blows miss: " + missed);
        h.assertTrue(hard > 20 && hard < 90, "A quarter of theirs land hard: " + hard);
        h.assertTrue(!BentFate.onBentFateAttacked(new LivingAttackEvent(p, sl.damageSources().fellOutOfWorld(), 5)), "Not the void");
        h.assertTrue(BentFate.onBentFateFall(new LivingFallEvent(p, 30, 1)), "Falls are soft");
        EternalEdictBending.clearState(p);
        h.assertTrue(!BentFate.isBent(p), "Nothing is left over");
        h.succeed();
    }

    private static Arrow shoot(ServerPlayer p, ServerLevel sl, Vec3 way) {
        Arrow arrow = new Arrow(sl, p, new ItemStack(Items.ARROW), null);
        arrow.setNoGravity(true);
        arrow.setPos(p.getX(), p.getY() + 1, p.getZ());
        arrow.setDeltaMovement(way);
        sl.addFreshEntity(arrow);
        return arrow;
    }

    private static void bentShots(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Vec3 ahead = new Vec3(husk.getX() - p.getX(), 0, husk.getZ() - p.getZ()).normalize();
        h.assertTrue(BentFate.wrong(p, null, 200), "Wrong");
        Arrow away = shoot(p, sl, ahead.scale(0.25));
        h.runAfterDelay(3, () -> {
            double straight = away.getDeltaMovement().normalize().dot(ahead);
            h.assertTrue(straight < 0.99, "It curves away: " + straight);
            away.discard();
            BentFate.right(p, null, 200);
            Arrow in = shoot(p, sl, net.lukario.circleofinevitability.combat.Spells.turned(ahead, 25).scale(0.2));
            h.runAfterDelay(3, () -> {
                double now = in.getDeltaMovement().normalize().dot(husk.getBoundingBox().getCenter().subtract(in.position()).normalize());
                h.assertTrue(now > 0.92, "It curves in: " + now);
                in.discard();
                h.succeed();
            });
        });
    }

    private static void tieFates(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Husk one = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        face(p, one);
        h.assertTrue(cast(p, "tie_fates") == AbilityWheel.Result.FREE && !DamageLink.isShared(one), "Paid when it is chosen");
        float before = SoulCore.getSpirituality(p);
        EternalEdictBending.tieTheirs(p);
        h.assertTrue(DamageLink.sharedWith(one).contains(other) && SoulCore.getSpirituality(p) < before, "Tied to each other");
        one.hurt(sl.damageSources().magic(), 20);
        float first = 100 - one.getHealth(), second = 100 - other.getHealth();
        h.assertTrue(first > 5 && Math.abs(second - first / 2) < 0.6f, "Half of it is shared: " + first + ", " + second);
        EternalEdictBending.tieTheirs(p);
        h.assertTrue(SoulCore.getSpirituality(p) < before, "A second pick without a choice does nothing");

        DamageLink.unshare(one);
        DamageLink.unshare(other);
        TestKit.health(other, 100, 100);
        cast(p, "tie_fates");
        EternalEdictBending.tieMine(p);
        h.assertTrue(EternalEdictBending.tiedTo(p) == one, "Tied to you");
        EternalEdictBending.clearState(p);
        h.assertTrue(EternalEdictBending.tiedTo(p) == null && DamageLink.redirectTarget(p) == null, "And loose again");
        EternalEdictBending.tieMine(one, other, sl);
        TestKit.health(one, 100, 100);
        one.invulnerableTime = 0;
        one.hurt(sl.damageSources().magic(), 20);
        first = 100 - one.getHealth();
        second = 100 - other.getHealth();
        h.assertTrue(first > 5 && second > 3 && second < first, "Two fifths of it moves: " + first + ", " + second);
        h.succeed();
    }

    private static void choose(ServerPlayer p, LivingEntity one) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        EternalEdictBending.CHOSEN.put(p, new EternalEdictBending.Chosen(one.getUUID(), "it"));
    }

    private static void fatedMeeting(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        p.setXRot(-90);
        h.assertTrue(cast(p, "fated_meeting") == AbilityWheel.Result.REFUSED, "Nobody to meet");
        Husk husk = husk(h, 1.5, 2.5);
        FateThreads.gather(p, husk, 1);
        h.assertTrue(cast(p, "fated_meeting") == AbilityWheel.Result.FREE && EternalEdictBending.candidates(p, sl).size() == 1, "One it holds a thread of");

        Vec3 far = p.position().add(0, 0, 14);
        husk.setPos(far.x, far.y, far.z);
        Root.apply(husk, 40, RootRestriction.TELEPORT);
        choose(p, husk);
        EternalEdictBending.comes(p);
        h.assertTrue(husk.position().distanceTo(far) < 1, "Rooted: it stays");
        Root.remove(husk);
        choose(p, husk);
        float before = SoulCore.getSpirituality(p);
        String stays = EternalEdictBending.staysWhereItIs(p, husk.getUUID(), "it");
        h.assertTrue(stays == null, "Free to come: " + stays);
        EternalEdictBending.comes(p);
        h.assertTrue(husk.distanceTo(p) < 10 && husk.position().distanceTo(far) > 3 && SoulCore.getSpirituality(p) < before, "It comes: " + husk.distanceTo(p));

        TestKit.health(husk, 400, 400);
        husk.setPos(far.x, far.y, far.z);
        h.assertTrue(EternalEdictBending.staysWhereItIs(p, husk.getUUID(), "it") != null, "A boss does not come");
        Husk other = husk(h, 1.5, 2.5);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        EternalEdictBending.meet(p, husk.getUUID(), "it", other.getUUID(), "other");
        h.assertTrue(other.distanceTo(husk) < 10 && husk.position().distanceTo(far) < 1, "So the other goes to it: " + other.distanceTo(husk));
        choose(p, husk);
        EternalEdictBending.goes(p);
        h.assertTrue(p.distanceTo(husk) < 10, "And you can go to it: " + p.distanceTo(husk));
        husk.discard();
        choose(p, husk);
        EternalEdictBending.comes(p);                            // gone meanwhile: a word, and no crash
        h.succeed();
    }

    private static void mythicalForm(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        SoulCore.setCorruption(p, 0);
        String last = "";
        for (int sequence = 4; sequence >= 0; sequence--) {
            SoulCore.setSequence(p, sequence);
            String says = EternalEdictForm.description(p);
            h.assertTrue(!says.isBlank() && !says.equals(last), "Its own words at " + sequence);
            last = says;
            h.assertTrue(cast(p, "mythical_form") == AbilityWheel.Result.DONE && EternalEdictForm.isInForm(p) && EternalEdictForm.stage(p) == sequence, "Taken at " + sequence);
            h.assertTrue(HiddenBody.isHidden(p) && Flight.ticksLeft(p) > 0 == sequence <= 2, "Hidden, and flying from 2: " + sequence);
            EternalEdictForm.beat(p);
            EternalEdictForm.weave(p, sl);
            h.assertTrue(FateThreads.count(p, husk) > 0, "She weaves");
            LivingHurtEvent blow = new LivingHurtEvent(husk, sl.damageSources().playerAttack(p), 10);
            p.setHealth(5);
            EternalEdictForm.hurt(blow);
            h.assertTrue(blow.getAmount() > 10 == sequence <= 2, "The judge from 2: " + sequence);
            h.assertTrue(p.getHealth() > 5.5f == sequence <= 3, "The gatherer from 3: " + sequence + ", " + p.getHealth());
            h.assertTrue(cast(p, "mythical_form") == AbilityWheel.Result.FREE && !EternalEdictForm.isInForm(p) && !HiddenBody.isHidden(p), "Ended at " + sequence);
            h.assertTrue(Flight.ticksLeft(p) == 0 && p.getAbilities().getFlyingSpeed() == 0.05f && p.getScale() < 1.2f, "Nothing is left of it at " + sequence);
            h.assertTrue(SoulCore.getCorruption(p) == EternalEdictForm.CORRUPTION, "Only Sequence 4 pays: " + SoulCore.getCorruption(p));
        }
        TestKit.health(husk, 100, 7);
        h.assertTrue(EternalEdictForm.nearlyOver(husk), "Below 8%");
        TestKit.health(husk, 400, 20);
        h.assertTrue(!EternalEdictForm.nearlyOver(husk), "A boss holds on longer");
        h.succeed();
    }

    private static void destinyThread(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        h.assertTrue(cast(p, "destiny_thread") == AbilityWheel.Result.DONE, "Spun");
        ItemStack stack = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(ModItems.DESTINY_THREAD.get())) stack = p.getInventory().getItem(i);
        DestinyThread.Bound bound = DestinyThread.boundTo(stack);
        h.assertTrue(bound != null && bound.id().equals(husk.getUUID()) && bound.spinner().equals(p.getUUID()), "Bound to it");
        DestinyThread.beat(p, stack, true);
        String reads = DestinyThread.reading(p, bound, husk);
        h.assertTrue(!stack.isEmpty() && reads.contains("100 of 100 health") && reads.contains("↑"), "It is read: " + reads);
        h.assertTrue(DestinyThread.reading(p, bound, null).contains("last seen"), "Unloaded, its last place is known");
        h.assertTrue(DestinyThread.arrow(90).equals("→") && DestinyThread.arrow(-90).equals("←") && DestinyThread.arrow(-181).equals("↓"), "Arrows");
        h.assertTrue(DestinyThread.boundTo(new ItemStack(ModItems.DESTINY_THREAD.get())) == null, "A loose one is bound to nobody");
        DestinyThread.beat(p, new ItemStack(ModItems.DESTINY_THREAD.get()), true);
        husk.discard();
        DestinyThread.beat(p, stack, false);
        h.assertTrue(stack.isEmpty(), "It snaps with the creature, also in a pocket");
        h.succeed();
    }
}

package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayForm;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.ChaosPrimogenitor;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictForm;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Everlasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.Patriarch;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * LentForm: a player wears the Mythical Form of a Pathway that is not theirs, for a while. A stolen form, a wish, a potion:
 *
 *   LentForm.lend(player, "Door", 600)          // 30 seconds, at their own Sequence. False: it cannot be now
 *   LentForm.pathways()                         // which Pathways can lend theirs
 *   LentForm.is(player)     LentForm.of(player) // whose form it is, or ""     LentForm.end(player)
 *
 * It costs them nothing but what the form itself takes every second. It ends on logout, on death and with the form.
 *
 * One more Pathway: a public static method that puts the form on without asking for the Pathway, and one line in the static block below. If the
 * form ends itself when its wearer is not of that Pathway, let that check pass with "|| LentForm.is(player)".
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LentForm {

    @FunctionalInterface public interface Puts { void on(ServerPlayer player, ServerLevel sl); }

    private record Lent(String pathway, long until) {}

    private static final Map<String, Puts> FORMS = new LinkedHashMap<>();
    private static final Map<UUID, Lent> WORN = new HashMap<>();
    /** A form may take a moment to come (the Darkness howls first). */
    private static final int COMES = 60;

    static {
        FORMS.put(FoolPathway.PATHWAY, FoolPathway::lendsForm);
        FORMS.put(DoorPathway.PATHWAY, DoorPathway::lendsForm);
        FORMS.put(DarknessPathway.PATHWAY, DarknessPathway::lendsForm);
        FORMS.put(BlackEmperorPathway.PATHWAY, BlackEmperorPathway::lendsForm);
        FORMS.put(EternalAeon.PATHWAY, EternalAeon::lendsForm);
        FORMS.put(Everlasting.PATHWAY, Everlasting::lendsForm);
        FORMS.put(TailDevourer.PATHWAY, TailDevourer::lendsForm);
        FORMS.put(ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor::lendsForm);
        FORMS.put(SecondLaw.PATHWAY, SecondLaw::lendsForm);
        FORMS.put(EternalEdict.PATHWAY, EternalEdictForm::lendsForm);
        FORMS.put(ChaosMistPathway.PATHWAY, ChaosMistPathwayForm::lendsForm);
        FORMS.put(Patriarch.PATHWAY, Patriarch::lendsForm);
    }

    private LentForm() {}

    public static List<String> pathways() { return List.copyOf(FORMS.keySet()); }

    public static boolean lend(ServerPlayer player, String pathway, int ticks) {
        if (!FORMS.containsKey(pathway) || !(player.level() instanceof ServerLevel sl) || !player.isAlive() || is(player) || GiantForm.isGiant(player)) return false;
        WORN.put(player.getUUID(), new Lent(pathway, sl.getGameTime() + ticks));
        FORMS.get(pathway).on(player, sl);
        net.lukario.circleofinevitability.combat.Later.run(sl, COMES, () -> { if (is(player) && !wears(player)) WORN.remove(player.getUUID()); });
        return true;
    }

    public static boolean is(Entity who) { return !WORN.isEmpty() && who != null && WORN.containsKey(who.getUUID()); }

    public static String of(Entity who) { return is(who) ? WORN.get(who.getUUID()).pathway : ""; }

    private static boolean wears(ServerPlayer player) { return GiantForm.isGiant(player) || Form.current(player) != null; }

    public static void end(ServerPlayer player) {
        if (WORN.remove(player.getUUID()) == null) return;
        if (GiantForm.isGiant(player)) GiantForm.end(player);
        if (Form.current(player) != null) Form.end(player);
    }

    @SubscribeEvent
    public static void onLentFormTick(TickEvent.PlayerTickEvent.Post event) {
        if (WORN.isEmpty() || !(event.player() instanceof ServerPlayer player) || !(WORN.get(player.getUUID()) instanceof Lent lent)) return;
        if (!player.isAlive() || player.level().getGameTime() >= lent.until) end(player);
    }

    @SubscribeEvent
    public static void onLentFormLogout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer player) end(player); }

    @SubscribeEvent
    public static void onLentFormStopped(ServerStoppedEvent event) { WORN.clear(); }
}

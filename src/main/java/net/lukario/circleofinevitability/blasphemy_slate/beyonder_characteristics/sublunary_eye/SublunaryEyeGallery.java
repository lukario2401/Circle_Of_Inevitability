package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye.SublunaryEyeCanvas.Kind;
import net.lukario.circleofinevitability.combat.Painting;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.status.Scrolls;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * The Gallery (docs/pathways/sublunary_eye/SUBLUNARY_EYE.md, "Paintings"): the Painter's folded canvases, carried instead of hung.
 *
 * Casting any Canvas wheel entry (Riot of Colours, Itching House, Golden Sun, Boat in a Storm, Self Portrait, Giant's
 * Fist) while aiming at one of your own hung canvases within FOLD_RANGE folds that canvas into your Gallery: free and
 * instant, and it keeps the power and time it had left (a folded Painting does not fade). With a folded Painting of
 * that kind in your Gallery, casting the entry unfolds it where you aim: free and instant. The Gallery holds
 * GALLERY_SIZE, is kept through relogging and is burnt on death. Before Dimensional Shadow (2) another Sublunary Eye Beyonder's canvas
 * can be folded away too: into your Gallery if there is room and you could paint it yourself, otherwise it is just gone.
 *
 * The folded Paintings are status/Scrolls kinds (FOLDED + the entry's key) kept in a pouch of their own (POUCH), each
 * with a note of the life it had: "age/lasts" in ticks. Any Canvas kind added to SublunaryEyeCanvas.KINDS folds by itself.
 * Their pictures sit beside the hotbar while they are carried.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SublunaryEyeGallery {

    private SublunaryEyeGallery() {}

    /** How many folded Paintings the Gallery holds. */
    static final int GALLERY_SIZE = 3;
    /** A hung canvas this close to you (and aimed at) is folded instead of a new one painted. */
    static final double FOLD_RANGE = 4.0;
    /** The Scrolls pouch the folded Paintings are kept in. */
    static final String POUCH = "observer_gallery";
    /** The crosshair still counts as on a canvas this far past its edge, in blocks. */
    static final double FOLD_EDGE = 0.4;
    /** The Scrolls kind of a folded Painting: this + the entry's key ("observer_folded_riot_of_colours"). */
    static final String FOLDED = "observer_folded_";
    /** The pictures beside the hotbar: where the first one sits, how far apart they are and how big (as the scroll pouch). */
    static final int HUD_X = 103;
    static final int HUD_STEP = 18;
    static final int HUD_Y = -3;
    static final int HUD_SIZE = 16;
    private static final String HUD_ID = "observer_gallery_";

    static final Scrolls.Pouch GALLERY = Scrolls.pouch(POUCH);

    static {
        // each folded Painting is a scroll: read by anything that reads scrolls, it hangs a fresh one where the reader aims
        for (Kind kind : SublunaryEyeCanvas.KINDS) {
            Scrolls.register(FOLDED + kind.key(), kind.name(), kind.cost(), (reader, sl, power) -> kind.hanger().hang(reader, sl,
                    SublunaryEyeCanvas.spotFor(reader, sl), SublunaryEyeCanvas.strength(reader) * power, 0, 0) != null);
        }
        GALLERY.addListener(SublunaryEyeGallery::show);
    }

    // =========================
    // Asking
    // =========================

    /** How many folded Paintings of this Canvas entry the player carries. */
    static int folded(Player player, Kind kind) {
        return GALLERY.count(player, FOLDED + kind.key());
    }

    /** How many folded Paintings the player carries in all. */
    static int folded(Player player) {
        return GALLERY.size(player);
    }

    /** The wheel's .free(...) for a Canvas entry: true when casting it now would fold a canvas or unfold one. */
    static boolean freeCast(ServerPlayer player, Kind kind) {
        return foldTarget(player) != null || folded(player, kind) > 0;
    }

    /** The line each Canvas entry's description ends with: how folding works, and how many of it are folded now. */
    static String line(ServerPlayer player, Kind kind) {
        String fold = " Aimed at one of your canvases within " + (int) FOLD_RANGE + " blocks, it folds that canvas into your Gallery instead.";
        int folded = player == null ? 0 : folded(player, kind);
        if (folded <= 0) return fold;
        return fold + " Your Gallery holds " + folded + " of these: casting unfolds one where you aim, free and instant.";
    }

    /**
     * The hung canvas of a Canvas entry (anyone's) that 'player' is aiming at, within FOLD_RANGE and with nothing solid
     * in between, or null. The nearest one the crosshair meets.
     */
    static Painting.Hung foldTarget(Player player) {
        if (!(player.level() instanceof ServerLevel sl)) return null;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Painting.Hung best = null;
        double nearest = FOLD_RANGE;
        for (Painting.Hung hung : Painting.near(sl, eye, FOLD_RANGE + 2.0)) {
            Kind kind = SublunaryEyeCanvas.kindOfHung(hung.kind());
            if (kind == null || hung.isOver()) continue;
            double along = crosshairOn(eye, look, hung, kind);
            if (along < 0 || along > nearest) continue;
            Vec3 before = eye.add(look.scale(Math.max(0.0, along - 0.2)));
            if (sl.clip(new ClipContext(eye, before, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
                    != HitResult.Type.MISS) continue;
            nearest = along;
            best = hung;
        }
        return best;
    }

    /** How far along the look the crosshair meets this canvas (within its edges, give or take FOLD_EDGE), or -1. */
    private static double crosshairOn(Vec3 eye, Vec3 look, Painting.Hung hung, Kind kind) {
        Vec3 normal = hung.facing();
        double toward = look.dot(normal);
        if (Math.abs(toward) < 1.0e-4) return -1;                            // looking along its face
        double along = hung.spot().subtract(eye).dot(normal) / toward;
        if (along <= 0) return -1;                                           // behind you
        Vec3 off = eye.add(look.scale(along)).subtract(hung.spot());
        Vec3 across = new Vec3(-normal.z, 0, normal.x);
        across = across.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : across.normalize();
        Vec3 up = normal.cross(across).normalize();
        double halfWide = (kind.look().tall ? 2.0 : 3.0) / 2.0;              // a wide canvas is 3 x 2 blocks, a tall one 2 x 3
        double halfHigh = (kind.look().tall ? 3.0 : 2.0) / 2.0;
        if (Math.abs(off.dot(across)) > halfWide + FOLD_EDGE || Math.abs(off.dot(up)) > halfHigh + FOLD_EDGE) return -1;
        return along;
    }

    // =========================
    // Folding and unfolding
    // =========================

    /**
     * First thing in every Canvas entry: the canvas aimed at folds, or a folded one of this kind unfolds (both free).
     * Null when neither: the entry paints a new one.
     */
    static AbilityWheel.Result first(ServerPlayer player, ServerLevel sl, Kind kind) {
        Painting.Hung aimed = foldTarget(player);
        if (aimed != null) return fold(player, sl, aimed);
        if (folded(player, kind) > 0) return unfold(player, sl, kind);
        return null;
    }

    /** Folds 'hung' into the player's Gallery (or away, if it is someone else's). */
    static AbilityWheel.Result fold(ServerPlayer player, ServerLevel sl, Painting.Hung hung) {
        Kind kind = SublunaryEyeCanvas.kindOfHung(hung.kind());
        if (kind == null || hung.isOver()) return AbilityWheel.Result.REFUSED;
        LivingEntity painter = hung.owner();
        boolean mine = painter.getUUID().equals(player.getUUID());
        if (!mine && SublunaryEye.isSublunaryEye(painter, SublunaryEye.DIMENSIONAL_SHADOW)) {
            Spells.tell(player, Component.literal("This canvas was painted from a higher Dimension: only its painter can fold it."));
            return AbilityWheel.Result.REFUSED;
        }
        boolean keep = mine || SublunaryEye.grown(player, kind.sequence());     // a Painting beyond you is only folded away
        if (keep && GALLERY.isFull(player, GALLERY_SIZE)) {
            if (mine) {
                Spells.tell(player, Component.literal("Your Gallery already holds " + GALLERY_SIZE
                        + " Paintings: unfold one before you fold another."));
                return AbilityWheel.Result.REFUSED;
            }
            keep = false;
        }
        SublunaryEyeCanvas.Hanging hanging = SublunaryEyeCanvas.hanging(hung);
        String note = hung.age() + "/" + hung.lasts();
        Vec3 spot = hung.spot();
        hung.takeDown();
        SublunaryEyeFx.foldPainting(sl, kind.look(), spot, player, hanging == null ? "" : hanging.tag());
        if (keep) GALLERY.add(player, FOLDED + kind.key(), note, GALLERY_SIZE);
        String held = " (" + GALLERY.size(player) + "/" + GALLERY_SIZE + ").";
        String whose = mine ? "" : painter.getName().getString() + "'s ";
        if (keep) bar(player, "Folded " + whose + kind.name() + " into your Gallery" + held);
        else bar(player, "Folded " + whose + kind.name() + " away.");
        if (!mine && painter instanceof ServerPlayer owner) {
            Spells.tell(owner, Component.literal(player.getName().getString() + " folded your " + kind.name() + " away."));
        }
        return AbilityWheel.Result.FREE;
    }

    /** The oldest folded Painting of this kind hangs where the player aims, at once, with the life it had left. */
    static AbilityWheel.Result unfold(ServerPlayer player, ServerLevel sl, Kind kind) {
        Scrolls.Entry entry = GALLERY.take(player, FOLDED + kind.key());
        if (entry == null) return null;
        int aged = 0;
        int lasts = 0;
        String[] life = entry.note().split("/");
        try {
            if (life.length == 2) {
                aged = Math.max(0, Integer.parseInt(life[0]));
                lasts = Math.max(0, Integer.parseInt(life[1]));
            }
        } catch (NumberFormatException ignored) {
            aged = 0;                                                        // an unreadable note: a fresh canvas
            lasts = 0;
        }
        if (lasts > 0 && aged >= lasts) {
            bar(player, "Your folded " + kind.name() + " had no life left in it.");
            return AbilityWheel.Result.REFUSED;
        }
        SublunaryEyeCanvas.Spot spot = SublunaryEyeCanvas.spotFor(player, sl);
        Painting.Hung hung = kind.hanger().hang(player, sl, spot, SublunaryEyeCanvas.strength(player), aged, lasts);
        if (hung == null) {
            GALLERY.putBack(player, entry);
            Spells.tell(player, Component.literal("Your " + kind.name() + " cannot be unfolded here."));
            return AbilityWheel.Result.REFUSED;
        }
        SublunaryEyeFx.unfoldPainting(sl, kind.look(), spot.at(), player);
        bar(player, "Unfolded " + kind.name() + " (" + GALLERY.size(player) + "/" + GALLERY_SIZE + " left in your Gallery).");
        return AbilityWheel.Result.FREE;
    }

    private static void bar(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(text));
    }

    // =========================
    // The pictures beside the hotbar
    // =========================

    /** The Gallery changed: one picture per folded Painting, oldest first. */
    private static void show(Player player, List<String> keys) {
        for (int slot = 0; slot < GALLERY_SIZE; slot++) {
            String key = slot < keys.size() ? keys.get(slot) : "";
            Kind kind = key.startsWith(FOLDED) ? SublunaryEyeCanvas.kind(key.substring(FOLDED.length())) : null;
            if (kind != null) {
                ScreenImages.show(player, HUD_ID + slot, kind.icon(), ScreenAnchor.BOTTOM, HUD_X + slot * HUD_STEP, HUD_Y,
                        HUD_SIZE, ScreenImages.FOREVER);
            } else {
                ScreenImages.hide(player, HUD_ID + slot);
            }
        }
    }

    // =========================
    // Relogging and dying
    // =========================

    /**
     * Scrolls shows every pouch again when its keeper logs in. This runs before that and does nothing itself: calling it
     * loads this class, so the Gallery's pouch and kinds are known by then even if no Canvas was used yet.
     */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onGalleryLogin(PlayerEvent.PlayerLoggedInEvent event) {
    }

    /** Burnt on death: the old body's Gallery is not carried over (Scrolls), so say what was lost and show it. */
    @SubscribeEvent
    public static void onGalleryClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player)) return;
        int burnt = GALLERY.size(event.getOriginal());
        if (burnt <= 0) return;
        if (event.getOriginal().level() instanceof ServerLevel sl) SublunaryEyeFx.galleryBurns(sl, event.getOriginal(), burnt);
        Spells.tell(player, Component.literal("Your Gallery burned with you: " + burnt
                + (burnt == 1 ? " folded Painting is" : " folded Paintings are") + " lost."));
    }
}

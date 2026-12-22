package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Shared read/write gate for connections, prediction, dossiers and study. */
public final class Information {
    private static final List<Predicate<Entity>> BLOCKERS=new ArrayList<>();
    private static final List<Predicate<Entity>> HIDDEN=new ArrayList<>();
    private Information(){}
    public static void addBlocker(Predicate<Entity> rule){BLOCKERS.add(rule);}
    public static boolean blocked(Entity e){if(e==null)return false;for(var rule:BLOCKERS)if(rule.test(e))return true;return false;}
    /** One who cannot be read by others, and still reads them. */
    public static void addHidden(Predicate<Entity> rule){HIDDEN.add(rule);}
    public static boolean blocked(Entity reader,Entity target){
        if(blocked(reader)||blocked(target))return true;
        if(target!=null&&reader!=target)for(var rule:HIDDEN)if(rule.test(target))return true;
        return false;
    }
}

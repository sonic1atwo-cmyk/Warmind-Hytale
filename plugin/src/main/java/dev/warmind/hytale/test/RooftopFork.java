package dev.warmind.hytale.test;

import static dev.warmind.hytale.test.Course.*;

/** Same sight line and endpoints for both trials. No course coordinates go to the navigator. */
public final class RooftopFork {
    private RooftopFork() {}

    static Course course(boolean blocked) {
        Layout layout=new Layout().floor(-1)
            .box(0,0,0,5,2,8)       // run-up and turn toward the stairs
            .box(6,0,7,7,3,8)       // three one-block rises, two wide
            .box(8,0,7,9,4,8)
            .box(10,0,7,11,5,8)
            .box(12,0,0,15,5,8);     // shared roof
        if(!blocked) layout.box(8,0,0,11,2,3);
        return new Course(blocked?"fork-blocked":"fork",blocked?"Rooftop fork (missing landing)":"Rooftop fork",
            blocked?"Stay on the roof. The skeleton should take the side stairs without jumping into the pit."
                   :"Stay on the roof. Watch for the gap jump, a landing and a pull-up. The side stairs are also safe.",
            layout.solids,layout.ladders,new double[]{2.5,3,1.5},new double[]{13.5,6,1.5},
            new Area(12,15,0,3,6),35,s -> s.t()>.5 && s.y()<2.45 ? "fell below the fork" : null);
    }

    public static boolean matches(String name) { return "fork".equals(name) || "fork-blocked".equals(name); }

    /** Require actual contact on a route before a roof finish counts. */
    public static String contact(Sample s,boolean blocked) {
        if(!s.grounded()) return null;
        if(!blocked && s.x()>=8 && s.x()<12 && s.z()>=0 && s.z()<4 && Math.abs(s.y()-3)<.2)
            return "landing";
        if(s.x()>=6 && s.x()<12 && s.z()>=7 && s.z()<9 && Math.abs(s.y()-(4+Math.floor((s.x()-6)/2)))<.2)
            return "stairs";
        return null;
    }
}

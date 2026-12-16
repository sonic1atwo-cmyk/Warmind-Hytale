package dev.warmind.hytale.test;

import java.util.List;
import static dev.warmind.hytale.test.Course.*;

/** Geometry and independent scoring only. Never supplies waypoints to pursuit. */
public final class Switchback {
    public static final String NAME="switchback";
    public static final int GATE_X=9, GATE_Z=1, GATE_BOTTOM=4, GATE_TOP=6;
    private Switchback() {}

    static Course course() {
        Layout m=new Layout().floor(-1)
            // A blind pocket. Going west first opens both side passages.
            .box(2,0,3,4,2,3).box(2,0,5,4,2,5)
            .box(5,0,-1,8,3,9)
            .ladder(4,0,3,1).ladder(4,0,3,7)
            // Two-block trench, long bridge on one side and gated crossing on the other.
            .box(11,0,-1,15,3,9)
            .box(9,3,8,10,3,8).box(9,3,1,10,3,1)
            .box(GATE_X,GATE_BOTTOM,GATE_Z,GATE_X,GATE_TOP,GATE_Z)
            .ladder(10,0,3,5)
            // Offset fins leave a central jump and a turn after either bridge.
            .box(7,4,2,7,6,3).box(7,4,5,7,6,6)
            .box(12,4,0,12,6,2).box(12,4,6,12,6,8);
        return new Course(NAME,"Switchback",
            "Watch the retreat, ladder and trench crossing. The north gate opens on the first ascent. Stay at the goal.",
            m.solids,m.ladders,new double[]{3.5,0,4.5},new double[]{14.5,4,4.5},
            new Area(13,15,3,5,4),120,null);
    }

    /** Per-run state. Checkpoints allow either ladder, either bridge, jumping or recovery. */
    public static final class Progress {
        private int stage,stalls;
        private double distance,px,py,pz,anchorX,anchorY,anchorZ,lastMove;
        private boolean seen,stalled,fell;
        private double startHp=Double.NaN;
        public int stage(){return stage;}
        public boolean done(){return stage==3;}
        public boolean fell(){return fell;}
        public double distance(){return distance;}
        public int stalls(){return stalls;}
        public double lost(double health){return startHp-health;}
        public String sample(Sample s) {
            if(!s.alive() || !Double.isFinite(s.x()+s.y()+s.z())) return null;
            if(Double.isNaN(startHp)) startHp=s.health();
            if(seen) distance+=Math.sqrt(sq(s.x()-px)+sq(s.y()-py)+sq(s.z()-pz));
            px=s.x(); py=s.y(); pz=s.z();
            if(!seen || sq(px-anchorX)+sq(py-anchorY)+sq(pz-anchorZ)>.25) {
                seen=true; stalled=false; anchorX=px; anchorY=py; anchorZ=pz; lastMove=s.t();
            } else if(!stalled && s.t()-lastMove>=4) { stalls++; stalled=true; }
            if(stage==0 && px<2 && py<1 && s.grounded()) {stage++;return "retreat";}
            if(stage==1 && px>=5 && px<9 && Math.abs(py-4)<.2 && s.grounded()) {stage++;return "summit";}
            if(stage==2 && px>=9 && px<11 && py<2 && !fell) {fell=true;return "trench";}
            if(stage==2 && px>=11 && Math.abs(py-4)<.2 && s.grounded()) {stage++;return "crossed";}
            return null;
        }
        private static double sq(double v){return v*v;}
    }
}

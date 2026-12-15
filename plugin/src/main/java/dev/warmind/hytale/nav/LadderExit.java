package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.*;

/** Only use a continuous ladder with a real upper landing. */
public record LadderExit(int x,int bottom,int z,int top,int dx,int dz) {
    /** Only an existing climb can bridge vanilla's temporary return to Default. */
    public static boolean permits(String state, boolean sameTargetClimb) {
        return "Combat.Chase".equals(state) || (sameTargetClimb && "Combat.Default".equals(state));
    }

    public static LadderExit find(BlockSource blocks,JumpArc body,int x,int y,int z,
                                  double targetX,double targetZ,int limit) {
        int top=y;
        while(top-y<limit && rung(blocks.at(x,top,z))) top++;
        if(top==y || rung(blocks.at(x,top,z))) return null;
        for(int h=y;h<=top;h++) if(!body.open(x+.5,h,z+.5)) return null;
        LadderExit best=null;
        double score=Double.POSITIVE_INFINITY;
        for(int d=0;d<4;d++) {
            int dx=d==0?1:d==1?-1:0, dz=d==2?1:d==3?-1:0;
            double ex=x+.5+dx,ez=z+.5+dz;
            double dist=Math.hypot(targetX-ex,targetZ-ez);
            if(dist<score && body.supported(ex,top,ez) && body.open(ex,top,ez)) {
                best=new LadderExit(x,y,z,top,dx,dz);
                score=dist;
            }
        }
        return best;
    }
    public static boolean rung(Block b) { return b.loaded() && b.climbable() && b.bodySafe(); }
}

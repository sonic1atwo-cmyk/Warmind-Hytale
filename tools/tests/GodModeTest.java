import dev.warmind.hytale.feature.GodMode;
import java.util.UUID;

public class GodModeTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        UUID me = UUID.randomUUID(), other = UUID.randomUUID();
        check(!GodMode.enabled(me));
        check(GodMode.apply(me, "ON") && GodMode.apply(me, "on"));
        check(GodMode.apply(me, "status") && GodMode.enabled(me) && !GodMode.enabled(other));
        check(!GodMode.apply(me, "off someone") && GodMode.enabled(me));
        check(GodMode.apply(me, "off") && !GodMode.enabled(me));
        GodMode.apply(me, "on");
        GodMode.apply(other, "on");
        GodMode.disconnect(me);
        check(!GodMode.enabled(me) && GodMode.enabled(other));
        GodMode.clear();
        check(!GodMode.enabled(other));
        System.out.println("PASS god mode isolation, commands and session cleanup");
    }
}

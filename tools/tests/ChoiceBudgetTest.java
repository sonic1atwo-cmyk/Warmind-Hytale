import dev.warmind.hytale.nav.ChoiceBudget;

public class ChoiceBudgetTest {
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        var b=new ChoiceBudget();
        check(b.claim(1,false));
        b.charge(600_000);
        check(!b.claim(1,true));
        check(b.claim(1,false));
        check(b.claim(2,true));
        b.charge(1_428_300);
        check(!b.claim(2,true));
        check(b.claim(2,false));
        b.charge(85_000);
        check(!b.claim(2,false));
        check(b.claim(3,true));
        b.charge(2_995_000);
        check(!b.claim(3,false));
        for(int i=0;i<4;i++) check(b.claim(4,false));
        check(!b.claim(4,false));
        System.out.println("PASS route budget admission");
    }
}

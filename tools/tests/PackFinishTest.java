import dev.warmind.hytale.test.*;
import static dev.warmind.hytale.test.Course.Result.*;

public class PackFinishTest {
    static Course.Sample mob(double t,boolean grounded) {
        return new Course.Sample(t,true,grounded,13.62,6,4.08,70,70);
    }
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        for(String course:new String[]{"fork","fork-blocked"}) {
            Judge j=new Judge(Courses.ALL.get(course));
            check(j.judge(mob(1,true),13,6,5).result()==PENDING);
            check(j.judge(mob(2,true),13,6,5).result()==PENDING);
            j.judge(new Course.Sample(6.19,true,true,6.5,4,7.5,70,70));
            check(j.judge(mob(8,true)).result()==PENDING);
            check(j.judge(mob(10,true)).result()==PENDING);
            check(j.judge(mob(11,true),13,6,5).result()==PENDING);
            check(j.judge(mob(11.4,false),13,6,5).result()==PENDING);
            check(j.judge(mob(11.6,true),13,6,5).result()==PENDING);
            check(j.judge(mob(12.2,true),13,6,8).result()==PENDING);
            check(j.judge(mob(13,true),11.9,6,5).result()==PENDING);
            check(j.judge(mob(14,true),13,3,5).result()==PENDING);
            check(j.judge(mob(21.39,true),13.62,6,6.15).result()==PENDING);
            var finish=new Course.Sample(22.42,true,true,13.09,6,5.76,70,70);
            check(j.judge(finish,13.09,6,7.8).result()==PASS);
        }
        System.out.println("PASS pack roof pursuit and solo isolation");
    }
}

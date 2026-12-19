package dev.warmind.hytale.feature;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import java.util.UUID;
public class CheckGod {
 public static void main(String[] args) {
  UUID me=UUID.randomUUID(),other=UUID.randomUUID();
  Damage hit=new Damage(Damage.NULL_SOURCE,0,5000f);
  assert !GodModeSystem.filter(me,hit) && !hit.isCancelled();
  GodMode.apply(me,"on");
  assert !GodModeSystem.filter(other,hit) && !hit.isCancelled();
  assert GodModeSystem.filter(me,hit) && hit.isCancelled();
  assert !GodModeSystem.filter(me,hit) && hit.isCancelled();
  GodMode.apply(me,"off");
  assert !GodModeSystem.filter(me,new Damage(Damage.NULL_SOURCE,0,20f));
  System.out.println("PASS server Damage cancellation and isolation");
 }
}

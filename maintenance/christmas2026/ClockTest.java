import java.time.Instant;
import kr.abyss.helper.ChristmasClock;
class ClockTest {
 public static void main(String[] args) {
  String[] moments={"2026-12-24T14:59:59Z","2026-12-24T15:00:00Z","2026-12-25T14:59:59Z","2026-12-25T15:00:00Z","2026-12-31T14:59:59Z","2026-12-31T15:00:00Z","2027-12-24T15:00:00Z"};
  boolean[] expected={false,true,true,true,true,false,false};
  for(int i=0;i<moments.length;i++)if(ChristmasClock.active(Instant.parse(moments[i]).toEpochMilli())!=expected[i])throw new AssertionError(moments[i]);
  long day=Instant.parse("2026-12-25T00:00:00Z").toEpochMilli(), after=Instant.parse("2026-12-31T15:00:00Z").toEpochMilli();
  for(boolean light:new boolean[]{false,true})for(String role:new String[]{"background","surface","accent","onAccent","text","muted","border","link"}) {
   int original=0xff123456;
   if(ChristmasClock.colorAt(original,role,light,day)==original)throw new AssertionError(role);
   if(ChristmasClock.colorAt(original,role,light,after)!=original)throw new AssertionError("not restored "+role);
  }
  System.out.println("Android Christmas KST start/end and year boundaries passed");
 }
}

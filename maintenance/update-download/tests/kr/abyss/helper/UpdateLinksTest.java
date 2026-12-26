package kr.abyss.helper;import android.content.*;public class UpdateLinksTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  String valid="https://raw.githubusercontent.com/cjsrnsz12/-/123/AbyssHelper-latest.apk";
  check(UpdateLinks.link("  "+valid+" ").equals(UpdateLinks.OFFICIAL));
  for(String bad:new String[]{null,"","http://bad.example/a.apk","file:///tmp/a.apk","javascript:alert(1)","https://name:password@example.com/a.apk","https:///missing"})check(UpdateLinks.link(bad).equals(UpdateLinks.OFFICIAL));
  Intent[] shown={null};check(UpdateLinks.launch(valid,i->shown[0]=i));
  check(shown[0].action.equals("android.intent.action.CHOOSER"));check(shown[0].target.action.equals(Intent.ACTION_VIEW));check(shown[0].target.categories.contains(Intent.CATEGORY_BROWSABLE));check(shown[0].target.uri.toString().equals(UpdateLinks.OFFICIAL));
  check(!UpdateLinks.launch(valid,i->{throw new SecurityException("blocked");}));check(!UpdateLinks.launch(valid,i->{throw new IllegalStateException("no handler");}));
  Context context=new Context();for(long code:new long[]{76,91,92,1000}){context.packages.code=code;check(UpdateLinks.installedCode(context)==(int)code);}
  context.packages.code=Long.MAX_VALUE;check(UpdateLinks.installedCode(context)==Integer.MAX_VALUE);context.packages.fail=true;check(UpdateLinks.installedCode(context)==Integer.MAX_VALUE);
  System.out.println("UpdateLinks actual Java: fixed download center for all metadata links, explicit browsable chooser, blocked/no-handler recovery, and runtime version including future versions passed");
 }
}

package android.content;public class Intent {
 public static final String ACTION_VIEW="android.intent.action.VIEW",CATEGORY_BROWSABLE="android.intent.category.BROWSABLE";public String action,title;public android.net.Uri uri;public Intent target;public java.util.Set<String> categories=new java.util.HashSet<>();
 public Intent(String a,android.net.Uri u){action=a;uri=u;}public Intent addCategory(String c){categories.add(c);return this;}
 public static Intent createChooser(Intent i,CharSequence title){Intent chooser=new Intent("android.intent.action.CHOOSER",null);chooser.target=i;chooser.title=title.toString();return chooser;}
}

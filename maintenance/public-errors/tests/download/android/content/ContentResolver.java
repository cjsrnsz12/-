package android.content;import android.net.Uri;public class ContentResolver {
 public ContentValues inserted,published;public java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();public boolean noInsert,noStream,failPublish;public int deleted;public final java.util.List<String> steps=new java.util.ArrayList<>();
 public Uri insert(Uri collection,ContentValues values){steps.add("insert");inserted=values;return noInsert?null:Uri.parse("content://media/external_primary/downloads/1");}
 public java.io.OutputStream openOutputStream(Uri uri,String mode)throws java.io.FileNotFoundException{steps.add("write");if(!mode.equals("w"))throw new AssertionError();return noStream?null:bytes;}
 public int update(Uri uri,ContentValues values,String where,String[] args){steps.add("publish");published=values;return failPublish?0:1;}
 public int delete(Uri uri,String where,String[] args){steps.add("delete");deleted++;return 1;}
}

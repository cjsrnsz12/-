package kr.abyss.helper;
import org.json.*;import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;import android.content.*;
public class ErrorDownloadTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static Map<String,byte[]> contents(byte[] bytes)throws Exception{Map<String,byte[]> files=new HashMap<>();try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes))){ZipEntry e;while((e=in.getNextEntry())!=null){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] chunk=new byte[4096];int n;while((n=in.read(chunk))!=-1)b.write(chunk,0,n);files.put(e.getName(),b.toByteArray());}}return files;}
 static Map<String,byte[]> zip(JSONObject r)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();ErrorZip.write(r,out);return contents(out.toByteArray());}
 public static void main(String[] args)throws Exception{
  try{
   ByteArrayOutputStream image=new ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4,6,java.awt.image.BufferedImage.TYPE_INT_RGB),"jpg",image);
   JSONObject photo=new JSONObject().put("mime","image/jpeg").put("data",Base64.getEncoder().encodeToString(image.toByteArray())).put("width",4).put("height",6).put("captured_at","1798236347000").put("relation","last_game_frame");
   JSONObject r=new JSONObject().put("id",UUID.randomUUID().toString()).put("nickname","차차").put("platform","mobile").put("app_version","1.2.70").put("logs","입장하기 클릭\npassword=NEVER_SAVED\n"+new String(new char[9000]).replace('\0','x')).put("screenshot",photo).put("settings","PRIVATE_SETTINGS");
   Map<String,byte[]> files=zip(r);check(Arrays.equals(files.get("오류 화면.jpg"),image.toByteArray()));check(files.containsKey("진행 기록.txt"));
   JSONObject metadata=new JSONObject(new String(files.get("오류 정보.json"),java.nio.charset.StandardCharsets.UTF_8));check(metadata.getString("nickname").equals("차차"));check(!metadata.has("settings"));check(metadata.getString("logs").length()>8000);check(!metadata.getString("logs").contains("NEVER_SAVED"));
   check(!new String(files.get("오류 내용.txt"),java.nio.charset.StandardCharsets.UTF_8).contains("PRIVATE_SETTINGS"));
   JSONObject noPhoto=new JSONObject(r.toString());noPhoto.remove("screenshot");check(!zip(noPhoto).containsKey("오류 화면.jpg"));check(zip(noPhoto).containsKey("화면 안내.txt"));
   JSONObject badPhoto=new JSONObject(r.toString());badPhoto.put("screenshot",new JSONObject(photo.toString()).put("width",9600));check(!zip(badPhoto).containsKey("오류 화면.jpg"));
   JSONObject badName=new JSONObject(r.toString()).put("nickname","../../차차:*?");String name=ErrorZip.filename(badName);check(!name.contains("/")&&!name.contains("\\")&&!name.contains(":"));
   check(ErrorZip.filename(new JSONObject(r.toString()).put("nickname","🐱".repeat(20))).contains("🐱".repeat(20)));
   Context c=new Context(Files.createTempDirectory("nyacro-download-test").toFile());String saved=ErrorDownload.write(c,r);ContentResolver resolver=c.getContentResolver();
   check(saved.contains("차차")&&saved.endsWith(".zip"));check(resolver.inserted.data.get("mime_type").equals("application/zip"));check(resolver.inserted.data.get("relative_path").equals("Download/냐크로"));check(resolver.inserted.data.get("is_pending").equals(1));check(resolver.published.data.get("is_pending").equals(0));check(resolver.steps.equals(Arrays.asList("insert","write","publish")));check(contents(resolver.bytes.toByteArray()).containsKey("오류 화면.jpg"));
   for(int mode=0;mode<3;mode++){
    Context broken=new Context(Files.createTempDirectory("nyacro-download-fail").toFile());ContentResolver fail=broken.getContentResolver();fail.noInsert=mode==0;fail.noStream=mode==1;fail.failPublish=mode==2;
    boolean rejected=false;try{ErrorDownload.write(broken,r);}catch(Exception e){rejected=true;}check(rejected);check(fail.deleted==(mode==0?0:1));
   }
   System.out.println("Actual download code: ZIP photo/log/nickname, photo exclusion, redaction, Unicode filename, Downloads pending/write/publish and failure rollback checks passed");
  }catch(Throwable t){t.printStackTrace();System.exit(1);}System.exit(0);
 }
}

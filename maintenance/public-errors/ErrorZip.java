package kr.abyss.helper;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** A fixed-name, bounded ZIP with no settings or local paths. */
public final class ErrorZip {
    static String filename(JSONObject r){
        String nick=r.optString("nickname","사용자").replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]","_").trim();
        while(nick.endsWith(".")||nick.endsWith(" "))nick=nick.substring(0,nick.length()-1);
        if(nick.codePointCount(0,nick.length())>30)nick=nick.substring(0,nick.offsetByCodePoints(0,30));if(nick.isEmpty())nick="사용자";
        return "냐크로_오류_"+nick+"_"+UUID.fromString(r.optString("id")).toString().substring(0,8)+".zip";
    }
    private static void entry(ZipOutputStream zip,String name,byte[] data)throws IOException{
        zip.putNextEntry(new ZipEntry(name));zip.write(data);zip.closeEntry();
    }
    static byte[] photo(JSONObject p)throws IOException{
        try{
            if(!"image/jpeg".equals(p.optString("mime")))throw new IOException();
            String encoded=p.optString("data");if(encoded.length()>174764)throw new IOException();
            byte[] b=Base64.getDecoder().decode(encoded);int w=p.optInt("width"),h=p.optInt("height");
            if(b.length<20||b.length>131072||w<1||w>960||h<1||h>960||(b[0]&255)!=255||(b[1]&255)!=216||(b[b.length-2]&255)!=255||(b[b.length-1]&255)!=217)throw new IOException();
            int at=2;
            while(at+4<b.length){
                if((b[at]&255)!=255)throw new IOException();while(at<b.length&&(b[at]&255)==255)at++;
                if(at+3>=b.length)throw new IOException();int marker=b[at++]&255;int size=(b[at]&255)*256+(b[at+1]&255);
                if(size<2||at+size>b.length)throw new IOException();
                if(marker==192||marker==194){
                    if(size<8||(b[at+2]&255)!=8)throw new IOException();
                    int actualH=(b[at+3]&255)*256+(b[at+4]&255),actualW=(b[at+5]&255)*256+(b[at+6]&255);
                    if(actualW!=w||actualH!=h)throw new IOException();return b;
                }
                if(marker==218||marker==217)throw new IOException();at+=size;
            }
            throw new IOException();
        }catch(IllegalArgumentException e){throw new IOException("올바른 오류 사진이 아닙니다.",e);}
    }
    public static void write(JSONObject r,OutputStream target)throws Exception{
        JSONObject safe=new JSONObject();StringBuilder description=new StringBuilder();
        for(String key:new String[]{"id","nickname","platform","app_version","content","stop_reason","logs","occurred_at","received_at"}){
            String value=key.equals("nickname")?PublicErrors.nickname(r.optString(key)):PublicErrors.scrub(r.optString(key),key.equals("logs")?32000:key.equals("stop_reason")?240:80);
            safe.put(key,value);description.append(key).append(": ").append(value).append('\n');
        }
        try(ZipOutputStream zip=new ZipOutputStream(target,StandardCharsets.UTF_8)){
            entry(zip,"오류 정보.json",safe.toString(2).getBytes(StandardCharsets.UTF_8));
            entry(zip,"오류 내용.txt",description.toString().getBytes(StandardCharsets.UTF_8));
            entry(zip,"진행 기록.txt",safe.optString("logs").getBytes(StandardCharsets.UTF_8));
            JSONObject p=r.optJSONObject("screenshot");byte[] bytes=null;
            if(p!=null)try{bytes=photo(p);}catch(IOException ignored){}
            if(bytes!=null){
                JSONObject metadata=new JSONObject();for(String key:new String[]{"mime","width","height","captured_at","relation"})metadata.put(key,p.opt(key));
                entry(zip,"오류 화면.jpg",bytes);entry(zip,"화면 정보.json",metadata.toString(2).getBytes(StandardCharsets.UTF_8));
            }else entry(zip,"화면 안내.txt","이 기록에는 저장된 화면 사진이 없습니다. 사진을 선택하지 않았거나 저장된 사진이 없는 기록입니다.".getBytes(StandardCharsets.UTF_8));
        }
    }
}

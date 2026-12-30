package kr.abyss.helper;
import java.io.*;
import java.util.*;
class LearnClip {
 final TreeMap<Long,byte[]> frames=new TreeMap<>();
 int[] prev,last;int red,lastRed;long until=-1,cool;
 final File base;
 LearnClip(File b){base=b;}
 static int diff(int[] a,int[] b){
  if(b==null)return 0;
  long sum=0;
  for(int i=0;i<a.length;i++)for(int k=0;k<=16;k+=8)sum+=Math.abs((a[i]>>k&255)-(b[i]>>k&255));
  return (int)(sum/(3*a.length));
 }
 int add(long t,int[] a,byte[] img)throws IOException{
  int n=0;
  if(until>=0&&t>until)n=flush();
  if(until<0)while(!frames.isEmpty()&&frames.firstKey()<t-3000)frames.pollFirstEntry();
  int r=0;
  for(int p:a){int v=p>>16&255;if(v>94&&v>(p>>8&255)*1.42&&v>(p&255)*1.18)r++;}
  if(prev!=null&&until<0&&t>=cool&&((r>=46&&r-red>=22)||diff(a,prev)>=39)){until=t+3000;cool=t+11000;}
  prev=a;red=r;
  if(until==t+3000||frames.isEmpty()||diff(a,last)>=5||Math.abs(r-lastRed)>=22){frames.put(t,img);last=a;lastRed=r;}
  return n;
 }
 static void prune(File root,long need,long limit)throws IOException{
  if(need>limit)throw new IOException();
  File[] dirs=root.listFiles(f->f.isDirectory()&&f.getName().matches("auto-[0-9]{13}"));
  if(dirs==null)throw new IOException();
  Arrays.sort(dirs);
  Map<File,Long> sizes=new LinkedHashMap<>();long total=0;
  for(File d:dirs){
   long size=0;File[] files=d.listFiles();if(files==null)throw new IOException();
   for(File f:files){if(!f.getName().matches("[0-9]+[.]jpg")||!f.isFile())throw new IOException();size+=f.length();}
   total+=size;sizes.put(d,size);
  }
  for(File d:dirs){
   if(total+need<=limit)break;
   for(File f:d.listFiles())if(!f.delete())throw new IOException();
   if(!d.delete())throw new IOException();total-=sizes.get(d);
  }
 }
 int flush()throws IOException{
  int n=0;
  if(until>=0&&!frames.isEmpty()){
   if(!base.isDirectory()&&!base.mkdirs())throw new IOException();
   long size=0;for(byte[] b:frames.values())size+=b.length;
   prune(base,size,300000000);
   File dir=new File(base,"auto-"+System.currentTimeMillis());if(!dir.mkdir())throw new IOException();
   for(Map.Entry<Long,byte[]> e:frames.entrySet()){
    try(FileOutputStream o=new FileOutputStream(new File(dir,e.getKey()+".jpg"))){o.write(e.getValue());}n++;
   }
  }
  frames.clear();prev=last=null;until=-1;return n;
 }
}

package kr.abyss.helper;
import java.io.*;
public class Check{
 public static void main(String[] args)throws Exception{
  BufferedReader in=new BufferedReader(new InputStreamReader(System.in));String line;
  while((line=in.readLine())!=null){
   int[] rgb=new int[1681];for(int j=0;j<rgb.length;j++)rgb[j]=line.charAt(j)=='1'?0xcc1111:0;
   LearnJudge g=new LearnJudge();
   if(g.read(rgb)!=-1)throw new AssertionError();
   System.out.println(g.read(rgb));
  }
 }
}

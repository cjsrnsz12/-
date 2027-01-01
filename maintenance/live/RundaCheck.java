package kr.abyss.helper;
import java.io.*;
public class RundaCheck {
 public static void main(String[] args)throws Exception {
  BufferedReader in=new BufferedReader(new InputStreamReader(System.in));
  String line;
  while((line=in.readLine())!=null){
   int[] rgb=new int[1681];
   for(int j=0;j<rgb.length;j++)
    rgb[j]=line.charAt(j)=='G'?0xffc91e:line.charAt(j)=='R'?0xdd1111:0;
   LearnJudge g=new LearnJudge();g.stack=true;
   if(g.read(rgb)!=-1)throw new AssertionError();
   System.out.println(g.read(rgb,250));
  }
  LearnJudge g=new LearnJudge();
  int[] red=new int[1681];
  for(int i=0;i<41;i++)red[41*20+i]=0xcc1111;
  for(int i=0;i<10;i++){
   g.pending=1;g.read(red,1600);
  }
  if(g.bias[1]!=0)throw new AssertionError("ambiguous frame");
  for(int i=0;i<10;i++){
   g.pending=1;g.read(new int[1681],1600);
  }
  if(g.bias[1]!=4)throw new AssertionError("cap");
 }
}

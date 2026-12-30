package kr.abyss.helper;
import java.io.*;
import java.nio.file.*;
import java.util.*;
class TestClip{
 public static void main(String[] args)throws Exception{
  File root=Files.createTempDirectory("clip").toFile();
  File old=new File(root,"session-1700000000000");old.mkdir();
  LearnClip b=new LearnClip(root);
  int[] v=new int[1620];
  for(int t=0;t<5000;t+=500)b.add(t,v,new byte[20]);
  assert root.list().length==1;
  int[] red=v.clone();Arrays.fill(red,0,80,0xdd1111);
  b.add(5000,red,new byte[20]);
  b.add(5500,red,new byte[20]);
  b.add(6000,v,new byte[20]);
  assert b.add(8500,v,new byte[20])==3;
  assert root.list().length==2;
  LearnClip.prune(root,11,70);
  assert root.list().length==1&&old.exists();
  System.out.println("mobile pass");
 }
}

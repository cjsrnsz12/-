package kr.abyss.helper;
class LearnJudge {
 static final int[] X={0,1,1,1,0,-1,-1,-1},Y={-1,-1,0,1,1,1,0,-1};
 static final String[] arrows={"↑","↗","→","↘","↓","↙","←","↖"};
 int prev=-1;
 double density(boolean[] a,int x,int y){
  int n=0;for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)if(a[(20+y+j)*41+20+x+i])n++;
  return n/25.0;
 }
 int propose(boolean[] a){
  int n=0;for(boolean b:a)if(b)n++;
  if(n>1250||density(a,0,0)<.24)return -1;
  int best=-1;double score=-100;
  for(int i=0;i<8;i++){
   double k=Math.hypot(X[i],Y[i]),q=0;double[] f=new double[5];
   for(int j=0;j<5;j++){
    int d=3*(j+1);f[j]=density(a,(int)Math.round(X[i]*d/k),(int)Math.round(Y[i]*d/k));
    q+=f[j]*LearnWeights.W[j];
   }
   if(f[3]>.12||f[4]>.28||Math.max(f[1],f[2])>.88)continue;
   if(q>score){best=i;score=q;}
  }
  return best;
 }
 int read(int[] pixels){
  boolean[] a=new boolean[1681];
  for(int i=0;i<a.length;i++){
   int p=pixels[i],r=p>>16&255;
   a[i]=r>94&&r>(p>>8&255)*1.42&&r>(p&255)*1.18;
  }
  int k=propose(a),out=prev==k?k:-1;prev=k;return out;
 }
}

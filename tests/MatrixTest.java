package local.passkey.switcher;
import java.util.*;
public class MatrixTest {
 static int cases;
 static class Sim implements Config.IO {
  String[] values;
  int failAt,mode,writes;
  public String get(int i){return values[i];}
  public void put(int i,String v)throws Exception{
   boolean fault=++writes==failAt;
   if(fault&&mode==1)throw new Exception("denied");
   if(fault&&mode==2)return;
   values[i]=v;
   if(fault&&mode==3)throw new Exception("lost response");
  }
 }
 static void run(String[] a,String[] b,int pos,int mode,int length)throws Exception{
  Sim sim=new Sim();sim.values=a.clone();sim.failAt=pos;sim.mode=mode;
  boolean success=true;
  try{Config.apply(sim,a,b);}catch(Exception e){success=false;}
  if((pos==0)!=success||!Arrays.equals(sim.values,success?b:a)||(success&&sim.writes!=length))
   throw new AssertionError(Arrays.toString(a)+" -> "+Arrays.toString(b)+" position="+pos+" fault="+mode);
  cases++;
 }
 public static void main(String[] args)throws Exception{
  List<String[]> configs=new ArrayList<>();
  for(String active:new String[]{null,"","one/.Key","two/two.Key","one/.Key:two/two.Key"}){
   for(String primary:active==null||active.isEmpty()?new String[]{active}:active.split(":")){
    for(String fill:new String[]{null,"","one/.Fill","two/two.Fill"})configs.add(new String[]{active,primary,fill});
   }
  }
  for(String[] a:configs)for(String[] b:configs){
   int length=0;
   for(int i=0;i<3;i++)if(!Objects.equals(a[i],b[i]))length++;
   run(a,b,0,0,length);
   for(int pos=1;pos<=length;pos++)for(int mode=1;mode<=3;mode++)run(a,b,pos,mode,length);
  }
  System.out.println("PASS "+cases+" simulated transitions (including single-write faults)");
 }
}

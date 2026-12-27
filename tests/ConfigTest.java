package local.passkey.switcher;
import java.util.*;
public class ConfigTest {
 static final String[] MI={"mi/Old:other/Service","mi/Old","mi/Fill"}, G={"g/Key","g/Key","g/Fill"}, EMPTY={null,"",null};
 static class Fake implements Config.IO{
  String[] data=MI.clone();int writes;String fail="";
  public String get(int i){return data[i];}
  public void put(int i,String value)throws Exception{
   writes++;
   if(writes==1&&fail.equals("first"))throw new Exception("denied");
   if(writes==3&&fail.equals("third"))throw new Exception("denied");
   if(writes==2&&fail.equals("second"))throw new Exception("denied");
   if(writes==2&&fail.equals("silent"))return;
   if(writes==2&&fail.equals("external"))data[0]="other/Key";
   data[i]=value;
   if(writes==3&&fail.equals("thirdAfter"))throw new Exception("timeout");
   if(writes==2&&fail.equals("after"))throw new Exception("timeout");
  }
 }
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 static void rejected(Fake f,String[] before)throws Exception{
  try{Config.apply(f,before,G);throw new AssertionError("should reject");}catch(Exception expected){}
 }
 public static void main(String[] args)throws Exception{
  Fake f=new Fake();Config.apply(f,MI,G);check(Arrays.equals(f.data,G));
  Config.apply(f,G,G);check(f.writes==3);
  Config.apply(f,G,MI);check(Arrays.equals(f.data,MI));
  Config.apply(f,MI,EMPTY);check(Arrays.equals(f.data,EMPTY));
  Config.apply(f,EMPTY,G);Config.apply(f,G,EMPTY);check(Arrays.equals(f.data,EMPTY));
  for(String fail:new String[]{"first","second","silent","after","external","third","thirdAfter"}){
   f=new Fake();f.fail=fail;rejected(f,MI);
   check(Arrays.equals(f.data,fail.equals("external")?new String[]{"other/Key",MI[1],MI[2]}:MI));
  }
  f=new Fake();rejected(f,EMPTY);check(f.writes==0);
  check(Config.changed(G,MI));check(!Config.changed(G,G));check(!Config.changed(null,MI));
  System.out.println("PASS "+n+" checks");
 }
}

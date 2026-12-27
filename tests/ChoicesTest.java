package local.passkey.switcher;
import android.content.SharedPreferences;
import java.util.*;
public class ChoicesTest {
 static class Memory implements SharedPreferences,SharedPreferences.Editor{
  Map<String,Object> map=new HashMap<>(),pending=new HashMap<>();boolean fail;
  public boolean getBoolean(String k,boolean d){return (Boolean)map.getOrDefault(k,d);}
  public String getString(String k,String d){return (String)map.getOrDefault(k,d);}
  public Editor edit(){return this;}
  public Editor putBoolean(String k,boolean v){pending.put(k,v);return this;}
  public Editor putString(String k,String v){pending.put(k,v);return this;}
  public Editor remove(String k){pending.put(k,null);return this;}
  public boolean commit(){
   if(!fail)pending.forEach((k,v)->{if(v==null)map.remove(k);else map.put(k,v);});
   pending.clear();return !fail;
  }
 }
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("choice "+(n+1));n++;}
 static void eq(String[] a,String... b){check(Arrays.equals(a,b));}
 public static void main(String[] args)throws Exception{
  String a="one/one.Pass",b="two/two.Pass",f="one/one.Fill",g="two/two.Fill";
  String[] o={a,a,f};
  Set<String> ids=Choices.ids("one/.Pass:"+b+":"+a);
  check(ids.size()==2);check(Choices.ids(null).isEmpty());
  String[] m=Choices.credentials(o,ids,b);
  eq(m,a+":"+b,b,f);eq(Choices.fill(m,g),a+":"+b,b,g);
  eq(Choices.fill(m,""),a+":"+b,b,"");eq(Choices.clear(),"","","");
  eq(Choices.together(b,g),b,b,g);
  try{Choices.together(a,g);throw new AssertionError();}catch(IllegalArgumentException e){n++;}
  try{Choices.credentials(o,ids,"absent");throw new AssertionError();}catch(IllegalArgumentException e){n++;}
  check(Commands.command(10,2,true,g).contains("put secure autofill_service '"+g+"'"));
  ConfigTest.Fake fake=new ConfigTest.Fake();fake.data=o.clone();
  Config.apply(fake,o,Choices.fill(o,g));check(fake.writes==1);eq(fake.data,a,a,g);
  System.out.println("PASS "+n+" selection checks");
 }
}

package local.passkey.switcher;
import java.util.*;
public class ReleaseTest{
 static int count,fail;
 static void check(String name,boolean ok){
  count++;
  if(!ok){System.err.println("FAIL "+name);fail++;}
 }
 public static void main(String[] args)throws Exception{
  String[] orig={"one/.Pass:two/.Pass","one/.Pass","one/.Fill"};
  String[] untouched=Choices.credentials(orig,Choices.ids(orig[0]),"one/one.Pass");
  check("unchanged selection stays byte-identical",Arrays.equals(orig,untouched));
  String[] next=Choices.credentials(orig,Choices.ids(orig[0]),"two/two.Pass");
  check("changing default preserves provider list",orig[0].equals(next[0]));
  check("changing default preserves autofill",orig[2].equals(next[2]));
  ConfigTest.Fake f=new ConfigTest.Fake();f.data=orig.clone();
  Config.apply(f,orig,next);
  check("only one write for primary",f.writes==1);
  ChoicesTest.Memory mem=new ChoicesTest.Memory();
  mem.edit().putBoolean("paired",true).putString("identity","test").commit();
  for(String prefix:new String[]{"backup","previous","pending","target","expected"}){
   mem.edit().putBoolean(prefix,true).putBoolean(prefix+"Full",true)
     .putString(prefix+"0",orig[0]).putString(prefix+"1",orig[1]).putString(prefix+"2",orig[2]).commit();
  }
  ChangeCheck.migrate(mem);
  check("only pairing and digest",mem.map.keySet().equals(Set.of("identity","paired","verifiedDigest","historyRemoved")));
  check("keeps pairing",mem.getBoolean("paired",false)&&"test".equals(mem.getString("identity",null)));
  check("old value converted",ChangeCheck.digest(orig).equals(mem.getString("verifiedDigest",null)));
  check("change detected",!ChangeCheck.digest(orig).equals(ChangeCheck.digest(next)));
  check("empty distinct",!ChangeCheck.digest(new String[]{null}).equals(ChangeCheck.digest(new String[]{""})));
  ChangeCheck.migrate(mem);
  check("second launch",mem.map.size()==4);
  check("same autofill short name",Arrays.equals(orig,Choices.fill(orig,"one/one.Fill")));
  check("reselecting current providers",Arrays.equals(orig,Choices.credentials(orig,List.of("two/two.Pass","one/one.Pass"),"one/one.Pass")));
  check("changing enabled list preserves primary",Choices.credentials(orig,List.of("one/one.Pass"),"one/one.Pass")[1].equals(orig[1]));
  if(fail>0)throw new AssertionError(fail+" failed checks");
  System.out.println("PASS "+count+" release checks");
 }
}

package local.passkey.switcher;
import java.util.*;
public class AuditTest {
 static final String[] orig={"one/.Pass","one/.Pass","one/.Fill"};
 static final String[] next={"two/.Pass","two/.Pass","two/.Fill"};
 static int count,bad;
 static void ok(boolean result,String label){
  count++;if(!result){bad++;System.out.println("FAIL "+label);}
 }
 static class Device implements Config.IO{
  String[] data=orig.clone();
  List<Integer> writes=new ArrayList<>();
  int ignore=-1; boolean external=false;
  public String get(int i){return data[i];}
  public void put(int i,String value){
   writes.add(i);
   if(i!=ignore)data[i]=value;
   if(external&&i==1)data[0]="outside/.Pass";
  }
 }
 static void reject(Device d,String[] goal){
  boolean rejected=false;
  try{Config.apply(d,orig,goal);}catch(Exception e){rejected=true;}
  ok(rejected,"unexpected success");
 }
 public static void main(String[] args)throws Exception{
  for(int i=0;i<3;i++){
   Device d=new Device();d.ignore=i;reject(d,next);
   ok(Arrays.equals(d.data,orig),"rollback "+i);
   ok(Collections.max(d.writes)<=i,"continued writing after refusal at "+i);
  }
  Device d=new Device();d.external=true;reject(d,next);
  ok(!d.writes.contains(2),"autofill touched after provider changed externally");
  ok(d.data[0].equals("outside/.Pass"),"external provider overwritten");
  d=new Device();reject(d,new String[]{next[0],next[1],"bad value"});
  ok(d.writes.isEmpty(),"invalid target partly written");
  d=new Device();reject(d,new String[]{next[0],next[1]});
  ok(d.writes.isEmpty(),"truncated target partly written");
  try{ok(Commands.valid("a/B"+":c/D".repeat(3000)),"long valid list");}
  catch(StackOverflowError err){ok(false,"long list stack overflow");}
  for(String s:new String[]{"a/b:","a/b::c/d","a/b\nc/d","a/b:bad","a/b:/'","/b"})ok(!Commands.valid(s),"invalid list "+s);
  Set<String> creds=Set.of("two/two.Pass"),fills=Set.of("two/two.Fill");
  ok(Choices.missing(orig,next,creds,fills).isEmpty(),"installed");
  ok(Choices.missing(orig,next,creds,Set.of()).equals(fills),"missing autofill");
  ok(Choices.missing(orig,next,Set.of(),fills).equals(creds),"missing default");
  ok(Choices.missing(orig,orig,Set.of(),Set.of()).isEmpty(),"unchanged hidden");
  ok(Choices.missing(orig,Choices.clear(),Set.of(),Set.of()).isEmpty(),"clear stale");
  ok(PairInput.remaining(10000L,1L)==6500,"pair cap");
  ok(PairInput.remaining(10000L,9999L)==1,"queue time");
  try{PairInput.remaining(9000L,9001L);ok(false,"late request");}catch(java.io.IOException e){ok(true,"expired");}
  d=new Device();reject(d,new String[]{next[0],next[1],"a/A:b/B"});
  ok(d.writes.isEmpty(),"multi-autofill");
  Device race=new Device(){
   public String get(int i){
    String value=super.get(i);
    if(i==2&&writes.size()==2)data[0]="outside/.Pass";
    return value;
   }
  };
  reject(race,next);
  ok(!race.writes.contains(2),"autofill written after external change between two checks");
  ok(race.data[0].equals("outside/.Pass"),"external value lost");
  ok(race.data[1].equals(orig[1]),"own default not reverted");
  String[] both={"one/.Pass:two/.Pass","two/.Pass","one/.Fill"};
  String[] only={"two/.Pass","two/.Pass","one/.Fill"};
  ok(Choices.missing(both,only,Set.of(),fills).contains("two/two.Pass"),"selected provider disappeared");
  ok(Choices.missing(both,only,creds,Set.of()).isEmpty(),"unchanged fill hidden");
  ok(Choices.missing(both,Choices.fill(both,"two/.Fill"),Set.of(),fills).isEmpty(),"unrelated provider hidden");
  if(bad>0)throw new AssertionError(bad+" failed checks");
  System.out.println("PASS "+count+" audit checks");
 }
}

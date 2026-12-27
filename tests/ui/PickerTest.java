package local.passkey.switcher;
import java.util.*;
import android.app.AlertDialog;

// Stand-ins for service discovery and the activity boundary. Picker is production code.
class Catalog {
 final Map<String,String> providers=new LinkedHashMap<>(),fills=new LinkedHashMap<>();
 final Set<String> capable=new HashSet<>(),unsupported=new HashSet<>();
 final List<String> google=new ArrayList<>();
 String label(String id){return id;}
}
class Main {
 final Catalog catalog=new Catalog();
 boolean busy;
 String[] state,goal;
 boolean unified;
 void request(String[] next){request(next,false);}
 void request(String[] next,boolean both){goal=next;unified=both;busy=true;}
}
public class PickerTest {
 static final String G=Choices.GOOGLE_PASS,M=Choices.XIAOMI_OLD,F="com.google.android.gms/com.google.android.gms.autofill.service.AutofillService";
 static class Trace extends ConfigTest.Fake {
  int fillWrites;
  public void put(int i,String value)throws Exception{
   if(i==2)fillWrites++;
   super.put(i,value);
  }
 }
 static int checks;
 static void check(boolean ok){if(!ok)throw new AssertionError("picker "+checks);checks++;}
 static void confirm(){AlertDialog.shown.positive.run(new AlertDialog(),-1);}
 static void select(int i){AlertDialog.shown.select.run(new AlertDialog(),i);}
 static Main setup(String fill){
  AlertDialog.shown=null;
  Main u=new Main();u.state=new String[]{G+":"+M,M,fill};
  u.catalog.google.add(G);u.catalog.providers.put(G,"Google");u.catalog.fills.put(F,"Google");
  return u;
 }
 public static void main(String[] args)throws Exception{
  for(String fill:new String[]{null,"",F,"third/.Fill","other/other.Service"}){
   for(String fail:new String[]{"","first","second","silent","after"}){
    Main u=setup(fill);String[] original=u.state.clone();
    new Picker(u).google();check(AlertDialog.shown==null);
    check(Arrays.equals(u.goal,new String[]{G,G,fill}));
    Trace t=new Trace();t.data=original.clone();t.fail=fail;
    boolean failed=false;
    try{Config.apply(t,original,u.goal);}catch(Exception ex){failed=true;}
    check(failed==!fail.isEmpty());check(t.fillWrites==0);
    check(Arrays.equals(t.data,failed?original:u.goal));
   }
   Main u=setup(fill);Picker pending=new Picker(u);u.busy=true;pending.google();check(u.goal==null);
   u.busy=false;u.state[2]="changed/.Service";pending.google();check(u.goal==null);
   u=setup(fill);new Picker(u).providers();
   check(ServiceSheet.rows.equals(Arrays.asList(null,G)));
   check(u.goal==null&&Arrays.equals(u.state,new String[]{G+":"+M,M,fill}));
   select(1);check(Arrays.equals(u.goal,new String[]{G,G,fill}));
   Trace multi=new Trace();multi.data=u.state.clone();Config.apply(multi,u.state,u.goal);
   check(multi.fillWrites==0);
   u=setup(fill);new Picker(u).providers();select(0);
   check(Arrays.equals(u.goal,new String[]{"","",fill}));
   Trace off=new Trace();off.data=u.state.clone();Config.apply(off,u.state,u.goal);
   check(off.fillWrites==0);
   u=setup(fill);new Picker(u).unified();select(0);confirm();check(Arrays.equals(u.goal,new String[]{G,G,F}));
  }
  Main legacy=setup(F);
  String current="com.miui.passwords/com.miui.passwords.credential.provider.XiaomiCredentialProviderService";
  legacy.catalog.providers.put(current,"Xiaomi");
  new Picker(legacy).providers();
  check(ServiceSheet.rows.equals(Arrays.asList(null,G,current)));
  check(ServiceSheet.checked==-1);
  select(2);check(Arrays.equals(legacy.goal,new String[]{current,current,F}));
  legacy.state=legacy.goal;legacy.goal=null;legacy.busy=false;
  new Picker(legacy).providers();check(ServiceSheet.checked==2);
  select(2);check(legacy.goal==null);
  new Picker(legacy).providers();select(1);check(Arrays.equals(legacy.goal,new String[]{G,G,F}));
  legacy.state=new String[]{null,null,F};legacy.goal=null;legacy.busy=false;
  new Picker(legacy).providers();check(ServiceSheet.checked==0);
  select(0);check(legacy.goal==null);
  new Picker(legacy).providers();legacy.busy=true;select(1);check(legacy.goal==null);
  legacy.catalog.providers.put(M,"Registered");
  new Picker(legacy).providers();check(ServiceSheet.rows.contains(M));
  Main u=setup(F);new Picker(u).autofill();select(0);check(u.goal==null);confirm();
  check(Arrays.equals(u.goal,new String[]{G+":"+M,M,""}));
  for(String disabled:new String[]{null,""}){
   Main off=setup(disabled);new Picker(off).autofill();
   AlertDialog.Builder sheet=AlertDialog.shown;
   select(0);check(AlertDialog.shown==sheet&&off.goal==null);
  }
  Main stale=setup(F);new Picker(stale).autofill();select(0);
  stale.state[2]="third/.Fill";confirm();check(stale.goal==null);
  Main rapid=setup(F);Picker rp=new Picker(rapid);rp.google();rp.switchTo(null);
  check(Arrays.equals(rapid.goal,new String[]{G,G,F})&&!rapid.unified);
  Main both=setup(F);new Picker(both).unified();select(0);confirm();check(both.unified);
  Main list=setup(F);
  String third="third/third.Key";
  list.catalog.providers.put(third,"Third");list.catalog.providers.put("com.google.android.gms/g.Remote","G");
  new Picker(list).providers();check(ServiceSheet.rows.equals(Arrays.asList(null,G,third)));
  list.catalog.unsupported.add(third);select(2);check(list.goal==null);
  new Picker(list).providers();check(!ServiceSheet.rows.contains(third));
  list.catalog.unsupported.clear();list.catalog.capable.add(third);
  new Picker(list).providers();select(2);check(Arrays.equals(list.goal,new String[]{third,third,F}));
  Main duplicate=setup(F);
  String remote="com.google.android.gms/com.google.android.gms.auth.api.credentials.credman.service.RemoteService";
  String other="third/third.RemoteService";
  duplicate.catalog.providers.put(remote,"Google");
  duplicate.catalog.providers.put(other,"Third");
  duplicate.catalog.fills.put("third/third.Fill","Third");
  duplicate.catalog.capable.addAll(Arrays.asList(G,remote,other));
  new Picker(duplicate).providers();check(ServiceSheet.rows.equals(Arrays.asList(null,G,other)));
  new Picker(duplicate).unified();check(ServiceSheet.rows.equals(Arrays.asList(G,other)));
  select(0);confirm();check(Arrays.equals(duplicate.goal,new String[]{G,G,F}));
  duplicate.catalog.providers.remove(G);
  new Picker(duplicate).providers();check(ServiceSheet.rows.equals(Arrays.asList(null,other)));
  new Picker(duplicate).unified();check(ServiceSheet.rows.equals(Collections.singletonList(other)));
  System.out.println("Picker checks: "+checks);
 }
}

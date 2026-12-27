package local.passkey.switcher;
import java.util.*;

final class Choices {
 static String full(String id){
  int split=id.indexOf('/');
  return split>0&&id.startsWith(".",split+1)?id.substring(0,split+1)+id.substring(0,split)+id.substring(split+1):id;
 }
 static LinkedHashSet<String> ids(String raw){
  LinkedHashSet<String> out=new LinkedHashSet<>();
  if(raw!=null)for(String id:raw.split(":"))if(!id.isEmpty())out.add(full(id));
  return out;
 }
 static String activeDefault(String[] state){
  if(state[1]==null||state[1].isEmpty())return null;
  String id=full(state[1]);
  return ids(state[0]).contains(id)?id:null;
 }
 static List<String> selectable(Set<String> active,Collection<String> available){
  List<String> list=new ArrayList<>(active);list.retainAll(available);return list;
 }
 static String[] credentials(String[] base,Collection<String> active,String primary){
  Set<String> enabled=new LinkedHashSet<>(active);
  if(enabled.isEmpty()||!enabled.contains(primary))throw new IllegalArgumentException("请选择已启用的提供者");
  // Keep Android's original short component names and ordering for untouched fields.
  String list=enabled.equals(ids(base[0]))?base[0]:String.join(":",enabled);
  String chosen=base[1]!=null&&primary.equals(full(base[1]))?base[1]:primary;
  return new String[]{list,chosen,base[2]};
 }
 static String[] fill(String[] base,String service){
  if(service!=null&&base[2]!=null&&service.equals(full(base[2])))service=base[2];
  return new String[]{base[0],base[1],service};
 }
 // Recheck every retained target in the group being changed, including unchanged defaults.
 static Set<String> missing(String[] before,String[] goal,Collection<String> providers,Collection<String> fills){
  return missing(before,goal,providers,fills,false);
 }
 static Set<String> missing(String[] before,String[] goal,Collection<String> providers,Collection<String> fills,boolean unified){
  Set<String> missing=new LinkedHashSet<>();
  if(unified||!Objects.equals(before[0],goal[0])||!Objects.equals(before[1],goal[1])){
   missing.addAll(ids(goal[0]));missing.addAll(ids(goal[1]));missing.removeAll(providers);
  }
  if(unified||!Objects.equals(before[2],goal[2])){
   Set<String> targets=ids(goal[2]);targets.removeAll(fills);missing.addAll(targets);
  }
  return missing;
 }
 static List<String> eligible(Collection<String> providers,Set<String> unsupported,Set<String> capable){
  List<String> ids=new ArrayList<>(providers);ids.removeAll(unsupported);
  ids.removeIf(Choices::googleRemote);
  if(ids.contains(GOOGLE_PASS))
   ids.removeIf(id->pkg(id).equals(pkg(GOOGLE_PASS))&&!GOOGLE_PASS.equals(id)&&!capable.contains(id));
  return ids;
 }
 static final String XIAOMI_OLD="com.miui.contentcatcher/com.miui.credential.provider.XiaomiCredentialProviderService";
 static boolean googleRemote(String id){
  return "com.google.android.gms/com.google.android.gms.auth.api.credentials.credman.service.RemoteService".equals(full(id));
 }
 static final String GOOGLE_PASS="com.google.android.gms/com.google.android.gms.auth.api.credentials.credman.service.PasswordAndPasskeyService";
 static String pkg(String id){return id.substring(0,id.indexOf('/'));}
 static String[] together(String id,String fill){
  if(!pkg(id).equals(pkg(fill)))throw new IllegalArgumentException("服务不属于同一应用");
  return new String[]{id,id,fill};
 }
 static String[] clear(){return new String[]{"","",""};}

}

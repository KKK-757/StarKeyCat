package local.passkey.switcher;
import android.content.*;
import android.content.pm.*;
import android.content.res.XmlResourceParser;
import java.util.*;
final class Catalog {
 static final String GOOGLE="com.google.android.gms";
 static final String ACTION="android.service.credentials.";
 final Map<String,String> providers=new LinkedHashMap<>();
 final Map<String,String> fills=new LinkedHashMap<>();
 final Set<String> unsupported=new HashSet<>();
 final List<String> google=new ArrayList<>();
 final Set<String> capable=new HashSet<>();
 Catalog(PackageManager pm){
  for(String action:new String[]{"CredentialProviderService","system.CredentialProviderService"}){
   for(ResolveInfo info:pm.queryIntentServices(new Intent(ACTION+action),PackageManager.GET_META_DATA)){
    ServiceInfo s=info.serviceInfo;
    if(s==null||!s.exported||!"android.permission.BIND_CREDENTIAL_PROVIDER_SERVICE".equals(s.permission))continue;
    String id=new ComponentName(s.packageName,s.name).flattenToString();
    if(Choices.googleRemote(id)||providers.containsKey(id))continue;
    providers.put(id,s.applicationInfo.loadLabel(pm).toString());
    boolean known=false,unresolved=false;
    try(XmlResourceParser xml=s.loadXmlMetaData(pm,"android.credentials.provider")){
     if(xml!=null)while(xml.next()!=XmlResourceParser.END_DOCUMENT){
      if(xml.getEventType()!=XmlResourceParser.START_TAG||!"capability".equals(xml.getName()))continue;
      String cap=xml.getAttributeValue("http://schemas.android.com/apk/res/android","name");
      int ref=xml.getAttributeResourceValue("http://schemas.android.com/apk/res/android","name",0);
      if(cap==null&&ref==0){
       cap=xml.getAttributeValue(null,"name");
       ref=xml.getAttributeResourceValue(null,"name",0);
      }
      if(ref!=0)cap=pm.getResourcesForApplication(s.applicationInfo).getString(ref);
      if(cap==null||cap.startsWith("@")){unresolved=true;continue;}
      known=true;
      if(cap.endsWith(".TYPE_PUBLIC_KEY_CREDENTIAL"))capable.add(id);
     }
    }catch(Exception ignored){unresolved=true;}
    if(known&&!unresolved&&!capable.contains(id))unsupported.add(id);
    if(GOOGLE.equals(s.packageName)&&!unsupported.contains(id))google.add(id);
   }
  }
  for(ResolveInfo info:pm.queryIntentServices(new Intent("android.service.autofill.AutofillService"),0)){
   ServiceInfo s=info.serviceInfo;
   if(s==null||!s.exported||!"android.permission.BIND_AUTOFILL_SERVICE".equals(s.permission))continue;
   fills.put(new ComponentName(s.packageName,s.name).flattenToString(),s.applicationInfo.loadLabel(pm).toString());
  }
  if(google.contains(Choices.GOOGLE_PASS))google.removeIf(id->!Choices.GOOGLE_PASS.equals(id));
  else if(google.stream().anyMatch(capable::contains))google.removeIf(x->!capable.contains(x));
 }
 String label(String v){
  if(v==null||v.isEmpty())return "未指定";
  List<String> labels=new ArrayList<>();
  for(String id:v.split(":")){
   if(Choices.XIAOMI_OLD.equals(Choices.full(id))&&!providers.containsKey(Choices.XIAOMI_OLD)){
    labels.add("小米旧配置（未发现服务）");continue;
   }
   ComponentName c=ComponentName.unflattenFromString(id);
   labels.add(c==null?id:providers.getOrDefault(c.flattenToString(),fills.getOrDefault(c.flattenToString(),c.getPackageName())));
  }
  return String.join("、",labels);
 }
}

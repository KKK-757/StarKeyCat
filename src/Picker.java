package local.passkey.switcher;
import android.app.*;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;

final class Picker {
 final Main ui;
 final Catalog catalog;
 final String[] base;
 Picker(Main activity){ui=activity;catalog=ui.catalog;base=ui.state.clone();}
 AlertDialog.Builder dialog(String title){
  return new AlertDialog.Builder(ui).setTitle(title).setNegativeButton("取消",null);
 }
 void one(String title,String hint,List<String> ids,List<String> notes,int checked,IntConsumer action){
  if(ids.isEmpty()){
   dialog(title).setMessage("未发现可选服务，请先安装并启用兼容应用，再刷新。").show();return;
  }
  ServiceSheet.show(ui,title,hint,ids,notes,checked,action);
 }
 String shortName(String id){return id.substring(Math.max(id.lastIndexOf('.'),id.indexOf('/'))+1);}
 String note(String id){
  if(!catalog.providers.containsKey(id))return "当前配置中存在，系统未列出";
  return supports(id)?"支持通行密钥":catalog.unsupported.contains(id)?"未声明通行密钥":"凭据提供者";
 }
 boolean supports(String id){
  return !catalog.unsupported.contains(id)&&(catalog.capable.contains(id)||Choices.GOOGLE_PASS.equals(id)||
    id.equals("com.miui.passwords/com.miui.passwords.credential.provider.XiaomiCredentialProviderService"));
 }
 List<String> keys(){
  return Choices.eligible(catalog.providers.keySet(),catalog.unsupported,catalog.capable);
 }
 List<String> notes(List<String> ids){
  List<String> list=new ArrayList<>();
  for(String id:ids){
   String extra=ids.stream().filter(x->Choices.pkg(x).equals(Choices.pkg(id))).count()>1?" · "+shortName(id):"";
   list.add(note(id)+extra);
  }
  return list;
 }
 void providers(){
  List<String> ids=keys();
  List<String> labels=notes(ids);
  ids.add(0,null);labels.add(0,"停用所有通行密钥提供者");
  Set<String> enabled=Choices.ids(base[0]);
  String primary=Choices.activeDefault(base);
  int checked=enabled.isEmpty()?0:primary==null?-1:ids.indexOf(primary);
  String hint=checked<0?"当前没有可用的默认项。":"";
  one("通行密钥提供者",hint+"点选后立即切换，只启用所选应用。密码自动填充保持不变。",ids,labels,checked,i->switchTo(ids.get(i)));
 }
 void switchTo(String id){
  if(ui.busy||!Arrays.equals(ui.state,base)){
   Toast.makeText(ui,"状态已变化，请刷新后重试",Toast.LENGTH_LONG).show();return;
  }
  if(id!=null&&!keys().contains(id)){
   Toast.makeText(ui,"服务不可用，请刷新",Toast.LENGTH_LONG).show();return;
  }
  String[] next=id==null?new String[]{"","",base[2]}:Choices.credentials(base,Collections.singleton(id),id);
  if(Arrays.equals(base,next)||(id==null&&Choices.ids(base[0]).isEmpty()&&Choices.ids(base[1]).isEmpty())){
   Toast.makeText(ui,"当前已使用此设置",Toast.LENGTH_SHORT).show();return;
  }
  ui.request(next);
 }
 void autofill(){
  List<String> ids=new ArrayList<>(catalog.fills.keySet()),labels=new ArrayList<>();
  labels.add("关闭密码自动填充");
  for(String id:ids)labels.add(ids.stream().filter(x->Choices.pkg(x).equals(Choices.pkg(id))).count()>1?shortName(id):"自动填充服务");
  int check=base[2]==null||base[2].isEmpty()?0:ids.contains(Choices.full(base[2]))?ids.indexOf(Choices.full(base[2]))+1:-1;
  ids.add(0,null);
  one("选择密码管理器","仅更改密码自动填充。",ids,labels,check,i->{
   if(i==0&&check==0){
    Toast.makeText(ui,"自动填充已关闭",Toast.LENGTH_SHORT).show();return;
   }
   preview("更新自动填充",Choices.fill(base,i==0?"":ids.get(i)));
  });
 }
 void unified(){
  List<String[]> pairs=new ArrayList<>();List<String> ids=new ArrayList<>();
  for(String id:keys())for(String f:catalog.fills.keySet())if(Choices.pkg(id).equals(Choices.pkg(f))){
   pairs.add(Choices.fill(Choices.credentials(base,Collections.singleton(id),id),f));ids.add(id);
  }
  List<String> labels=notes(ids);
  for(int i=0;i<ids.size();i++)if(Collections.frequency(ids,ids.get(i))>1)labels.set(i,labels.get(i)+" · "+shortName(pairs.get(i)[2]));
  one("统一为一个应用","同时更改通行密钥和密码自动填充。",ids,labels,-1,i->preview("只使用此应用",pairs.get(i),true));
 }
 void google(){
  List<String> ids=catalog.google;
  IntConsumer go=i->switchTo(ids.get(i));
  if(ids.size()==1)go.accept(0);else one("Google Play 服务","选择一个凭据服务。",ids,notes(ids),-1,go);
 }
 String summary(String v){
  if(v==null||v.isEmpty())return "未指定";
  List<String> lines=new ArrayList<>();
  for(String id:Choices.ids(v)){
   String pkg=Choices.pkg(id);
   long count=java.util.stream.Stream.concat(catalog.providers.keySet().stream(),catalog.fills.keySet().stream())
    .filter(x->Choices.pkg(x).equals(pkg)&&catalog.fills.containsKey(x)==catalog.fills.containsKey(id)).count();
   lines.add(catalog.label(id)+" ("+pkg+")"+(count>1?" · "+shortName(id):""));
  }
  return String.join("、",lines);
 }
 void preview(String title,String[] next){preview(title,next,false);}
 void preview(String title,String[] next,boolean unified){
  if(Arrays.equals(next,base)){Toast.makeText(ui,"配置已一致，无需写入",Toast.LENGTH_SHORT).show();return;}
  Set<String> missing=Choices.missing(base,next,keys(),catalog.fills.keySet(),unified);
  if(!missing.isEmpty()){
   dialog("部分服务不可用").setMessage("无法确认这些服务仍然可用，未修改配置。请检查应用是否启用后刷新。\n\n"+String.join("\n",missing)).show();
   return;
  }
  String[] fields={"通行密钥提供者","默认提供者","密码自动填充"};
  StringBuilder change=new StringBuilder();
  for(int i=0;i<3;i++)if(!Objects.equals(base[i],next[i])){
   change.append(fields[i]).append("\n原来 · ").append(summary(base[i])).append("\n改为 · ").append(summary(next[i])).append("\n\n");
  }
  if(!Objects.equals(base[2],next[2])&&next[2]!=null&&!next[2].isEmpty())
   change.append("自动填充服务可接收表单信息，请核对包名并仅选择信任的应用。\n\n");
  if(!Objects.equals(base[0],next[0]))for(String id:Choices.ids(next[0]))if(!supports(id)){
   change.append("部分服务未确认支持通行密钥。\n\n");break;
  }
  change.append("仅更改以上系统设置，不迁移或删除已保存的密码和密钥。");
  dialog(title).setMessage(change).setPositiveButton("确认应用",(d,i)->{
   if(ui.busy||!Arrays.equals(ui.state,base)){
    Toast.makeText(ui,"状态已变化，请刷新后重新选择",Toast.LENGTH_LONG).show();return;
   }
   ui.request(next,unified);
  }).show();
 }
}

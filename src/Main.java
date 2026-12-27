package local.passkey.switcher;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;


public final class Main extends Activity  {
 static final int GREEN=0xff125747, INK=0xff162e29, MUTED=0xff526b64, WHITE=0xffffffff;
 final ExecutorService worker=PairReply.queue;
 final Handler handler=new Handler(Looper.getMainLooper());
 SharedPreferences prefs;
 String[] state;
 Catalog catalog;
 LinearLayout body;
 boolean busy;
 String message="";
 int dp(int v){return Math.round(getResources().getDisplayMetrics().density*v);}
 GradientDrawable bg(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
 LinearLayout card(int color){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(dp(18),dp(14),dp(18),dp(14));box.setBackground(bg(color,22));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);body.addView(box,lp);return box;
 }
 TextView text(LinearLayout box,String msg,int size,int color,boolean bold){
  TextView v=new TextView(this);v.setText(msg);v.setTextSize(size);v.setTextColor(color);
  if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
  v.setPadding(0,dp(4),0,dp(4));v.setLineSpacing(dp(2),1);box.addView(v);return v;
 }
 void action(LinearLayout box,String name,boolean primary,boolean enabled,Runnable r){
  Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextSize(16);
  b.setBackground(bg(primary?GREEN:0xffe4f3eb,15));b.setTextColor(primary?WHITE:GREEN);
  b.setElevation(0);b.setStateListAnimator(null);b.setEnabled(enabled&&!busy);b.setAlpha(b.isEnabled()?1f:.48f);
  b.setOnClickListener(v->r.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
  lp.topMargin=dp(10);b.setMinHeight(dp(52));box.addView(b,lp);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);prefs=getSharedPreferences("passkeys",MODE_PRIVATE);ChangeCheck.migrate(prefs);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xfff2f6f3);
  body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);setContentView(scroll);
  scroll.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   body.setPadding(dp(20)+i.left,dp(22)+i.top,dp(20)+i.right,dp(26)+i.bottom);return w;
  });
  catalog=new Catalog(getPackageManager());
 }
 final Runnable pairingResult=this::showPairingResult;
 protected void onResume(){
  super.onResume();
  PairReply.onResult=pairingResult;
  showPairingResult();
 }
 protected void onPause(){
  if(PairReply.onResult==pairingResult)PairReply.onResult=null;
  super.onPause();
 }
 void showPairingResult(){
  if(!PairReply.last.isEmpty()){
   message=PairReply.last;PairReply.last="";
   Toast.makeText(this,message,Toast.LENGTH_LONG).show();
  }
  refresh();
 }
 protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
 void refresh(){
  if(busy||isDestroyed())return;
  catalog=new Catalog(getPackageManager());
  if(prefs.getBoolean("paired",false))request(null);else draw();
 }
 void wireless(){
  if(checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
   requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;
  }
  try{PairReply.prompt(this);}catch(RuntimeException e){message="配对通知不可用，请开启通知或分屏手动配对";draw();return;}
  openWirelessSettings();
 }
 void openWirelessSettings(){
  String key=":settings:fragment_args_key";
  String preference="toggle_adb_wireless";
  Bundle args=new Bundle();
  args.putString(key,preference);
  Intent settings=new Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    .putExtra(key,preference).putExtra(":settings:show_fragment_args",args);
  try{startActivity(settings);}
  catch(ActivityNotFoundException|SecurityException e){
   Toast.makeText(this,"请在开发者选项中打开无线调试",Toast.LENGTH_LONG).show();
   try{startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}
   catch(ActivityNotFoundException|SecurityException ignored){message="请手动打开系统设置";draw();}
  }
 }
 public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request!=1)return;
  if(results.length>0&&results[0]==0)wireless();else{message="通知未启用，请分屏手动配对";draw();}
 }
 EditText field(LinearLayout l,String hint,boolean secret){
  EditText f=new EditText(this);f.setHint(hint);f.setSaveEnabled(false);
  f.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  f.setInputType(secret?18:2);l.addView(f);return f;
 }
 void manual(boolean pairing){
  LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(22),dp(10),dp(22),0);
  EditText p=field(form,pairing?"弹窗中的配对端口":"无线调试首页的连接端口",false);
  EditText pin=pairing?field(form,"六位配对码",true):null;
  AlertDialog inputDialog=new AlertDialog.Builder(this).setTitle(pairing?"分屏配对":"连接端口").setView(form)
    .setMessage(pairing?"保持系统配对弹窗打开，仅填写冒号后面的数字和六位码。":"只连接本机。填写首页地址冒号后的数字，留空恢复自动发现。")
    .setNegativeButton("取消",null).setPositiveButton("确定",null).show();
  inputDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
     if(busy){Toast.makeText(this,"正在连接，请稍后再试",Toast.LENGTH_SHORT).show();return;}
     if(isDestroyed())return;
     String port=p.getText().toString();
     if(!pairing&&port.isEmpty()){inputDialog.dismiss();prefs.edit().remove("port").apply();refresh();return;}
     if(Commands.port(port)<0){p.setError("请输入 1024 到 65535 之间的端口");p.requestFocus();return;}
     if(pairing&&!pin.getText().toString().matches("[0-9]{6}")){
      pin.setError("请输入六位配对码");pin.requestFocus();return;
     }
     inputDialog.dismiss();
     if(!pairing){prefs.edit().putInt("port",Commands.port(port)).apply();refresh();return;}
     PairReply.cancel(this);
     String input=port+" "+pin.getText();pin.setText("");
     busy=true;message="正在与本机配对…";draw();
     worker.execute(()->{
      try{
       PairReply.pair(getApplicationContext(),input);
       handler.post(()->{busy=false;refresh();});
      }catch(Exception|LinkageError e){
       handler.post(()->{if(isDestroyed())return;busy=false;message="配对失败，请检查端口和六位码 · "+e.getClass().getSimpleName();draw();});
      }
     });
    });
 }
 void forget(){
  new AlertDialog.Builder(this).setTitle("清除本机配对凭据？")
   .setMessage("只清除星钥猫的配对凭据，不改变通行密钥和自动填充设置。清除后应用将退出，请在系统无线调试中同时忘记 PasskeySwitch。")
   .setNegativeButton("取消",null).setPositiveButton("清除并退出",(d,i)->{
    PairReply.cancel(this);
    busy=true;draw();
    worker.execute(()->{
     try{
      LocalAdb.keys().deleteEntry(LocalAdb.ALIAS);
      if(!prefs.edit().remove("paired").remove("hasKey").remove("identity").remove("port").commit())throw new IllegalStateException();
      handler.post(()->{finishAndRemoveTask();android.os.Process.killProcess(android.os.Process.myPid());});
     }catch(Exception e){handler.post(()->{busy=false;message="清除失败，请重试";draw();});}
    });
   }).show();
 }
 LocalAdb connectLocal(int port)throws Exception{
  LocalAdb adb=new LocalAdb(getApplicationContext());
  try{
   if(!adb.connect(LocalAdb.HOST,port))throw new java.io.IOException("本机连接失败");
   return adb;
  }catch(Exception|LinkageError e){
   try{adb.close();}catch(Exception ignored){}
   throw e;
  }
 }
 void request(String[] goal){request(goal,false);}
 void request(String[] goal,boolean unified){
  if(busy||isDestroyed()||(goal!=null&&state==null))return;
  String[] before=state;
  busy=true;message=goal==null?"正在连接本机并核对配置…":"正在写入并校验…";draw();
  worker.execute(()->{
   try{
    int port=prefs.getInt("port",0);
    String[] result;
    boolean[] discovered={false};
    try(LocalAdb adb=PortRetry.open(port,()->{
     discovered[0]=true;
     return new Discovery(getApplicationContext()).find(false);
    },this::connectLocal)){
     result=Config.read(adb);
     if(port!=0&&discovered[0])prefs.edit().remove("port").apply();
     if(goal!=null){
      if(!Arrays.equals(result,before))throw new Exception("当前配置已经变化，请刷新重试");
      Catalog latest=new Catalog(getPackageManager());
      Set<String> unavailable=Choices.missing(before,goal,Choices.eligible(latest.providers.keySet(),latest.unsupported,latest.capable),latest.fills.keySet(),unified);
      if(!unavailable.isEmpty())
       throw new Exception("部分目标服务已不可用，未修改配置");
      Config.apply(adb,before,goal);
      result=Config.read(adb);
      if(!Arrays.equals(result,goal))throw new Exception("系统已更改配置，请刷新核对");
      prefs.edit().putString("verifiedDigest",ChangeCheck.digest(result)).apply();
     }
    }
    final String[] verified=result;
    handler.post(()->{
     if(isDestroyed())return;
     busy=false;state=verified;message="";
     if(goal!=null)Toast.makeText(this,"已切换",Toast.LENGTH_SHORT).show();
     draw();if(goal!=null)handler.postDelayed(()->{if(hasWindowFocus()&&state==verified)refresh();},2000);
    });
   }catch(Exception|LinkageError e){
    String error=e.getMessage();
    String detail=error!=null&&error.matches(".*[一-龥].*")?error:"请检查无线调试、连接端口或重新配对 · "+e.getClass().getSimpleName();
    handler.post(()->{if(!isDestroyed()){busy=false;state=null;message=detail;draw();}});
   }
  });
 }
 void statusRow(LinearLayout parent,String title,String value){
  LinearLayout row=new LinearLayout(this);
  row.setGravity(Gravity.CENTER_VERTICAL);
  parent.addView(row,-1,-2);
  TextView key=text(row,title,14,0xffc0edd9,false);
  key.setPadding(0,dp(7),dp(12),dp(7));
  key.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
  TextView label=text(row,value,16,WHITE,true);
  label.setGravity(Gravity.END);
  label.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
 }
 Button guideButton(String title,Runnable click){
  Button b=new Button(this);b.setText(title);b.setTextSize(14);b.setTextColor(GREEN);
  b.setBackground(bg(0xffdcefe6,24));b.setElevation(0);b.setStateListAnimator(null);
  b.setPadding(dp(14),dp(6),dp(14),dp(6));b.setMinHeight(dp(48));
  b.setOnClickListener(v->click.run());return b;
 }
 void heading(){
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
  body.addView(row,-1,-2);
  text(row,"PASSKEY   /   V1.0   /   Android 14+",12,GREEN,true)
    .setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  row.addView(guideButton("使用教程",this::showGuide),-2,-2);
 }
 void guideItem(LinearLayout box,String title,String detail){
  TextView t=text(box,title,16,INK,true);t.setPadding(0,dp(12),0,0);
  text(box,detail,15,MUTED,false);
 }
 void showGuide(){
  Dialog guide=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
  page.setBackgroundColor(0xfff2f6f3);
  page.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(dp(18)+i.left,dp(10)+i.top,dp(18)+i.right,i.bottom);return w;
  });
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);
  text(bar,"使用教程",23,INK,true).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
  bar.addView(guideButton("关闭",guide::dismiss),-2,-2);page.addView(bar,-1,-2);
  ScrollView scroll=new ScrollView(this);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(0,dp(10),0,dp(24));scroll.addView(content);
  text(content,"适用于 Android 14 及以上版本。无需 Root、Shizuku 或电脑。",14,MUTED,false);
  LinearLayout first=guideCard(content,"01   首次使用");
  for(String step:new String[]{
   "1. 手机连接可信的 Wi-Fi，开启开发者选项。",
   "2. 回到星钥猫，点「开始无线配对」，允许发送通知。",
   "3. 在开发者选项中打开「无线调试」并开启开关。",
   "4. 点「使用配对码配对设备」，保持弹窗打开。",
   "5. 下拉通知栏，在星钥猫通知中回复六位配对码。请勿将配对码发给他人。",
   "6. 返回星钥猫，等待首页显示当前配置。若仍在等待，点「检查配对结果」。"
  })text(first,step,15,INK,false);
  LinearLayout keys=guideCard(content,"02   切换通行密钥");
  guideItem(keys,"通行密钥提供者","点选后立即切换，只启用所选应用并设为默认。选「无」会停用全部通行密钥提供者。");
  guideItem(keys,"密码自动填充","单独切换或关闭密码自动填充，不影响通行密钥。");
  guideItem(keys,"统一为一个应用","选择同时支持两项服务的应用，确认后一起切换。");
  guideItem(keys,"快捷切换到 Google","只切换通行密钥，保留原来的自动填充设置。");
  LinearLayout faq=guideCard(content,"03   常见问题");
  guideItem(faq,"切换后可以关闭无线调试吗？","可以。切换成功后无需让星钥猫在后台运行。");
  guideItem(faq,"每次都要重新配对吗？","通常不用。点「打开无线调试设置」，开启无线调试后返回，点「重试连接」或「刷新配置」。");
  guideItem(faq,"连接失败怎么办？","检查 Wi-Fi 和无线调试。若自动发现失败，点「填写连接端口」，输入无线调试首页 IP 地址冒号后的数字。不要填配对弹窗里的端口。");
  guideItem(faq,"会删除已有的密码或通行密钥吗？","不会。星钥猫只调整系统服务设置，不读取、迁移或删除已保存的密码和通行密钥。");
  text(content,"系统升级后配置可能被重置。刷新配置，按需重新选择即可。",14,MUTED,false);
  guide.setContentView(page);guide.show();
  WindowInsetsController controller=guide.getWindow().getInsetsController();
  if(controller!=null)controller.setSystemBarsAppearance(
    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
 }
 LinearLayout guideCard(LinearLayout parent,String title){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
  box.setBackground(bg(WHITE,20));box.setPadding(dp(16),dp(12),dp(16),dp(16));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);parent.addView(box,lp);
  text(box,title,18,GREEN,true);return box;
 }
 void draw(){
  if(isDestroyed())return;
  body.removeAllViews();
  heading();
  text(body,"星钥猫 · 通行密钥管理",24,INK,true);
  LinearLayout top=card(GREEN);
  if(state==null){
   text(top,"等待连接",20,WHITE,true);
  }else{
   String id=Choices.activeDefault(state);
   String provider=Choices.ids(state[0]).isEmpty()?"未启用":
    id==null?"未指定默认项":!Choices.eligible(catalog.providers.keySet(),catalog.unsupported,catalog.capable).contains(id)?"默认服务未找到":catalog.label(id);
   statusRow(top,"通行密钥",provider);
   statusRow(top,"密码管理器",catalog.label(state[2]));
   String expected=prefs.getString("verifiedDigest",null);
   if(expected!=null&&!expected.equals(ChangeCheck.digest(state)))
    text(top,"配置与上次设置不同",14,0xffffd796,true);
  }
  if(!message.isEmpty())text(top,message,14,WHITE,false);
  if(state!=null)action(top,"刷新配置",false,true,this::refresh);
  boolean paired=prefs.getBoolean("paired",false);
  if(!paired)text(top,"①  开启无线调试，点「使用配对码配对设备」\n②  保持弹窗打开，下拉通知输入六位码\n③  返回应用检查连接",14,WHITE,false);
  if(state==null)action(top,paired?"重试连接":"开始无线配对",false,true,paired?this::refresh:this::wireless);
  if(paired&&state==null)action(top,"填写连接端口",false,true,()->manual(false));
  if(!paired){
   action(top,"分屏手动配对",false,true,()->manual(true));
   action(top,"检查配对结果",false,true,()->{
    if(!prefs.getBoolean("paired",false)){message="尚未确认配对，请查看通知";draw();}else refresh();
   });
  }
  boolean ready=state!=null;
  LinearLayout box=card(WHITE);
  text(box,"服务设置",19,INK,true);
  text(box,"点选后立即切换，只启用所选应用。",14,MUTED,false);
  action(box,"通行密钥提供者",true,ready,()->new Picker(this).providers());
  action(box,"密码自动填充",false,ready,()->new Picker(this).autofill());
  action(box,"统一为一个应用",false,ready,()->new Picker(this).unified());
  if(!catalog.google.isEmpty())action(box,"快捷切换到 Google",false,ready,()->new Picker(this).google());
  text(box,"快捷切换保留自动填充。统一设置会同时更改两类服务。",13,MUTED,false);
  {
   LinearLayout conn=card(WHITE);
   text(conn,"本机无线调试",18,INK,true);
   text(conn,"127.0.0.1   /   "+(prefs.contains("port")?"手动端口 "+prefs.getInt("port",0):"自动发现端口"),14,MUTED,false);
   action(conn,"打开无线调试设置",false,true,this::openWirelessSettings);
   if(paired){
    action(conn,"重新配对",false,true,this::wireless);
    action(conn,"分屏手动配对",false,true,()->manual(true));
   }
   if(paired&&state!=null)action(conn,"设置连接端口",false,true,()->manual(false));
   if(paired||prefs.getBoolean("hasKey",false))action(conn,"清除本机配对凭据",false,true,this::forget);
  }
  text(body,"打开页面或刷新时检查配置是否发生变化。",13,MUTED,false);
 }
}

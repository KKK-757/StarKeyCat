package local.passkey.switcher;
import android.app.*;
import android.content.*;
import android.os.*;
import java.util.concurrent.*;
public final class PairReply extends BroadcastReceiver{
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static final String CHANNEL="wireless_setup";
 static final int ID=202;
 static Intent replyIntent(Context c){return new Intent(c,PairReply.class).setAction("local.passkey.switcher.PAIR");}
 static void cancel(Context c){
  PendingIntent p=PendingIntent.getBroadcast(c,1,replyIntent(c),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_ONE_SHOT);
  if(p!=null)p.cancel();
  c.getSystemService(NotificationManager.class).cancel(ID);
 }
 // All result delivery and activity registration happen on the main thread.
 static String last="";
 static Runnable onResult;
 private static void deliver(String status){
  new Handler(Looper.getMainLooper()).post(()->{
   last=status;
   if(onResult!=null)onResult.run();
  });
 }
 static Notification.Builder note(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel(CHANNEL,"无线调试配对",NotificationManager.IMPORTANCE_HIGH));
  return new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_lock)
    .setVisibility(Notification.VISIBILITY_PRIVATE).setLocalOnly(true);
 }
 static void prompt(Context c){
  long until=SystemClock.elapsedRealtime()+PairInput.WINDOW;
  PendingIntent reply=PendingIntent.getBroadcast(c,1,replyIntent(c).putExtra("until",until),
   PendingIntent.FLAG_CANCEL_CURRENT|PendingIntent.FLAG_MUTABLE|PendingIntent.FLAG_ONE_SHOT);
  RemoteInput input=new RemoteInput.Builder("code").setLabel("六位码 或 配对端口 空格 六位码").build();
  Notification.Action action=new Notification.Action.Builder(android.R.drawable.ic_lock_lock,"输入配对码",reply)
    .addRemoteInput(input).setAuthenticationRequired(true).build();
  NotificationManager manager=c.getSystemService(NotificationManager.class);
  Notification.Builder builder=note(c);
  if(!manager.areNotificationsEnabled()||manager.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE){
   cancel(c);throw new IllegalStateException("通知未启用");
  }
  manager.notify(ID,builder.setContentTitle("本机无线调试配对")
   .setContentText("保持配对窗口打开，下拉通知输入六位码").setTimeoutAfter(120000).addAction(action).build());
 }
 static void pair(Context c,String input)throws Exception{
  pair(c,input,SystemClock.elapsedRealtime()+12500L);
 }
 private static void pair(Context c,String input,long deadline)throws Exception{
  PairInput.remaining(deadline,SystemClock.elapsedRealtime());
  PairInput entry=new PairInput(input);
  int port=entry.port==0?new Discovery(c).find(true):entry.port;
  boolean ok=Reply.limit(()->{
   try(LocalAdb adb=new LocalAdb(c)){
    return adb.pair(LocalAdb.HOST,port,entry.code);
   }
  },PairInput.remaining(deadline,SystemClock.elapsedRealtime()));
  if(!ok)throw new Exception("配对失败");
  if(!c.getSharedPreferences("passkeys",0).edit().putBoolean("paired",true).remove("port").commit())throw new IllegalStateException();
 }
 public void onReceive(Context c,Intent i){
  Bundle b=RemoteInput.getResultsFromIntent(i);
  if(b==null||b.getCharSequence("code")==null||!PairInput.fresh(i.getLongExtra("until",0),SystemClock.elapsedRealtime()))return;
  String value=String.valueOf(b.getCharSequence("code"));
  long deadline=SystemClock.elapsedRealtime()+8000L;
  PendingResult pending=goAsync();
  Handler handler=new Handler(Looper.getMainLooper());
  java.util.concurrent.atomic.AtomicBoolean finished=new java.util.concurrent.atomic.AtomicBoolean();
  Runnable finish=()->{if(finished.compareAndSet(false,true))pending.finish();};
  handler.postDelayed(finish,8500L);
  Context app=c.getApplicationContext();
  queue.execute(()->{
   try{
    String status;
    if(finished.get())return;
    try{pair(app,value,deadline);status="配对成功，返回应用刷新";}
    catch(Exception|LinkageError e){status="配对失败，请重试或手动输入端口与配对码";}
    PendingIntent back=PendingIntent.getActivity(app,0,new Intent(app,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
    deliver(status);
    try{app.getSystemService(NotificationManager.class).notify(ID,note(app).setContentTitle(status).setContentText("点击返回星钥猫").setAutoCancel(true).setContentIntent(back).build());}catch(SecurityException ignored){}
   }finally{handler.removeCallbacks(finish);finish.run();}
  });
 }
}

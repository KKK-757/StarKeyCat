package local.passkey.switcher;
import android.content.Context;
import android.net.nsd.*;
import android.os.SystemClock;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;

// One discovery session per operation. Callbacks enqueue events, only the worker mutates state.
final class Discovery implements NsdManager.DiscoveryListener {
 private final NsdManager nsd;
 private final BlockingQueue<Runnable> events=new LinkedBlockingQueue<>();
 private final Deque<NsdServiceInfo> candidates=new ArrayDeque<>();
 private boolean failed,resolving;
 private NsdServiceInfo active;
 private boolean lost;
 private static boolean same(NsdServiceInfo a,NsdServiceInfo b){
  return Objects.equals(a.getServiceName(),b.getServiceName())&&Objects.equals(a.getNetwork(),b.getNetwork());
 }
 private int port;
 Discovery(Context c){nsd=c.getSystemService(NsdManager.class);}
 private void resolve(NsdServiceInfo info){
  resolving=true;active=info;lost=false;
  nsd.resolveService(info,new NsdManager.ResolveListener(){
   public void onResolveFailed(NsdServiceInfo s,int error){events.offer(()->resolving=false);}
   public void onServiceResolved(NsdServiceInfo s){
    events.offer(()->{
     resolving=false;
     if(lost||s.getPort()<1024||s.getPort()>65535)return;
     for(InetAddress a:s.getHostAddresses()){
      try{
       if(a.isLoopbackAddress()||NetworkInterface.getByInetAddress(a)!=null){
        port=s.getPort();return;
       }
      }catch(SocketException ignored){}
     }
    });
   }
  });
 }
 int find(boolean pairing)throws Exception{
  String type=pairing?"_adb-tls-pairing._tcp":"_adb-tls-connect._tcp";
  long end=SystemClock.elapsedRealtime()+4300;
  nsd.discoverServices(type,NsdManager.PROTOCOL_DNS_SD,this);
  try{
   while(true){
    if(failed)throw new IOException("端口发现未启动，请手动填写端口");
    if(port!=0)return port;
    long left=end-SystemClock.elapsedRealtime();
    if(left<=0)break;
    if(!resolving&&!candidates.isEmpty())resolve(candidates.removeFirst());
    Runnable event=events.poll(left,TimeUnit.MILLISECONDS);
    if(event==null)break;
    event.run();
   }
   throw new IOException("未发现本机"+(pairing?"配对":"连接")+"端口，请手动填写");
  }finally{try{nsd.stopServiceDiscovery(this);}catch(Exception ignored){}}
 }
 public void onServiceFound(NsdServiceInfo s){events.offer(()->candidates.addLast(s));}
 public void onServiceLost(NsdServiceInfo s){events.offer(()->{
  candidates.removeIf(info->same(info,s));
  if(resolving&&same(active,s))lost=true;
 });}
 public void onStartDiscoveryFailed(String t,int e){events.offer(()->failed=true);}
 public void onStopDiscoveryFailed(String t,int e){}
 public void onDiscoveryStarted(String t){}
 public void onDiscoveryStopped(String t){}
}

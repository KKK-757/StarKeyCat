package local.passkey.switcher;
import android.content.Context;
import android.net.nsd.*;
import java.io.*;
import java.util.concurrent.*;
class TransportTest {
 static int n,bad;
 static void check(boolean ok,String name){n++;if(!ok){bad++;System.out.println("FAIL "+name);}}
 static class Network extends NsdManager {
  String type;boolean stopped,slow;
  Network(boolean s){slow=s;}
  public void discoverServices(String t,int protocol,DiscoveryListener l){
   type=t;
   l.onServiceFound(new NsdServiceInfo(37001,"192.0.2.10"));
   l.onServiceFound(new NsdServiceInfo(22,"127.0.0.1"));
   l.onServiceFound(new NsdServiceInfo(40777,"127.0.0.1"));
  }
  public void stopServiceDiscovery(DiscoveryListener l){stopped=true;}
  public void resolveService(NsdServiceInfo s,ResolveListener l){
   if(slow&&s.getPort()==40777)CompletableFuture.delayedExecutor(1500,TimeUnit.MILLISECONDS).execute(()->l.onServiceResolved(s));
   else l.onServiceResolved(s);
  }
 }
 static void reject(String raw,String msg){
  try{Commands.parse(raw,false);check(false,msg);}catch(IOException expected){check(true,msg);}
 }
 public static void main(String[] args)throws Exception{
  for(boolean slow:new boolean[]{false,true}){
   Network net=new Network(slow);int p=-1;
   try{p=new Discovery(new Context(net)).find(slow);}catch(IOException ignored){}
   check(p==40777,slow?"late local reply discarded":"local port");
   check(net.stopped,"discovery cleanup");
   check(net.type.equals(slow?"_adb-tls-pairing._tcp":"_adb-tls-connect._tcp"),"service type");
  }
  reject("__PK_DONE__\r\n","read with no result line");
  reject("   \n__PK_DONE__\n","whitespace treated as empty");
  reject("one/.A\rB\n__PK_DONE__\n","invalid component silently rewritten");
  reject("\n\n__PK_DONE__\n","ambiguous blank lines");
  check("".equals(Commands.parse("\r\n__PK_DONE__\r\n",false)),"empty setting");
  check(Commands.parse("null\r\n__PK_DONE__\r\n",false)==null,"unset setting");
  check(Commands.parse("__PK_DONE__\r\n",true)==null,"write ack");
  try{RegressionTest.read("one/.A\rB\n__PK_DONE__\n",false);check(false,"stream removed embedded CR");}catch(IOException expected){check(true,"bad line");}
  check("app/.X".equals(RegressionTest.read("app/.X\r\n__PK_DONE__\r\n",false)),"split stream");
  Network vanished=new Network(false){
   DiscoveryListener callback;
   public void discoverServices(String t,int protocol,DiscoveryListener l){
    callback=l;
    l.onServiceFound(new NsdServiceInfo(40775,"127.0.0.1"));
    l.onServiceFound(new NsdServiceInfo(40776,"127.0.0.1"));
    l.onServiceFound(new NsdServiceInfo(40777,"127.0.0.1"));
    l.onServiceLost(new NsdServiceInfo(40776,"127.0.0.1"));
   }
   public void resolveService(NsdServiceInfo s,ResolveListener l){
    if(s.getPort()==40775)callback.onServiceLost(new NsdServiceInfo(40775,"127.0.0.1"));
    l.onServiceResolved(s);
   }
  };
  check(new Discovery(new Context(vanished)).find(false)==40777,"lost records ignored");
  Network denied=new Network(false){
   public void discoverServices(String t,int protocol,DiscoveryListener l){l.onStartDiscoveryFailed(t,1);}
  };
  try{new Discovery(new Context(denied)).find(true);check(false,"discovery start failure");}
  catch(IOException e){check(denied.stopped,"cleanup failed discovery");}
  String old=Choices.XIAOMI_OLD,google=Choices.GOOGLE_PASS;
  String[] backup={google+":"+old,old,"g/.Fill"},current={google,google,"g/.Fill"};
  java.util.Set<String> missing=Choices.missing(current,backup,java.util.Set.of(google),java.util.Set.of());
  check(missing.equals(java.util.Set.of(old)),"old ROM service absent from catalog");
  if(bad!=0)throw new AssertionError(bad+" transport failures");
  System.out.println("PASS "+n+" transport checks");
 }
}

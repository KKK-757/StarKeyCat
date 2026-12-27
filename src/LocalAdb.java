package local.passkey.switcher;
import io.github.muntashirakon.adb.*;
import android.security.keystore.*;
import android.os.Build;
import java.io.*;
import java.security.*;
import java.security.cert.Certificate;
import java.util.concurrent.*;
final class LocalAdb extends AbsAdbConnectionManager implements Config.IO {
 static final String HOST="127.0.0.1", ALIAS="passkey.adb.v2";
 private final PrivateKey key;
 private final Certificate cert;
 private final int user=android.os.Process.myUid()/100000;
 static KeyStore keys()throws Exception{
  KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;
 }
 LocalAdb(android.content.Context context)throws Exception{
  Identity id=new Identity(context.getSharedPreferences("passkeys",0));
  key=id.key;cert=id.cert;
  setApi(Build.VERSION.SDK_INT);setTimeout(6,TimeUnit.SECONDS);setThrowOnUnauthorised(true);
 }
 protected PrivateKey getPrivateKey(){return key;}
 protected Certificate getCertificate(){return cert;}
 protected String getDeviceName(){return "PasskeySwitch";}
 public void close()throws IOException{disconnect();}
 private String exec(int i,boolean write,String value)throws Exception{
  String cmd=Commands.command(user,i,write,value);
  return Reply.limit(()->{
   try(AdbStream stream=openStream("shell:"+cmd)){
    return Reply.read(stream::read,write);
   }
  },7000);
 }
 public String get(int i)throws Exception{return exec(i,false,null);}
 public void put(int i,String v)throws Exception{exec(i,true,v);}
}

package android.net.nsd;
import java.net.*;
import java.util.*;
public class NsdServiceInfo {
 final int port;final String ip;
 public NsdServiceInfo(int port,String ip){this.port=port;this.ip=ip;}
 public String getServiceName(){return "test"+port;}
 public Object getNetwork(){return null;}
 public int getPort(){return port;}
 public List<InetAddress> getHostAddresses(){
  try{return List.of(InetAddress.getByName(ip));}catch(Exception e){throw new AssertionError(e);}
 }
}

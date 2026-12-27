package android.net.nsd;
public abstract class NsdManager {
 public static final int PROTOCOL_DNS_SD=1;
 public interface DiscoveryListener {
  void onServiceFound(NsdServiceInfo s);
  void onServiceLost(NsdServiceInfo s);
  void onStartDiscoveryFailed(String t,int e);
 }
 public interface ResolveListener {
  void onResolveFailed(NsdServiceInfo s,int e);
  void onServiceResolved(NsdServiceInfo s);
 }
 public abstract void discoverServices(String type,int protocol,DiscoveryListener listener);
 public abstract void stopServiceDiscovery(DiscoveryListener listener);
 public abstract void resolveService(NsdServiceInfo s,ResolveListener listener);
}

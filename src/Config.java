package local.passkey.switcher;
import java.util.*;
final class Config {
 static final String[] KEYS={"credential_service","credential_service_primary","autofill_service"};
 interface IO {String get(int i)throws Exception; void put(int i,String s)throws Exception;}
 static String[] read(IO io)throws Exception {return new String[]{io.get(0),io.get(1),io.get(2)};}
 static boolean changed(String[] expected,String[] now){
  return expected!=null&&now!=null&&!Arrays.equals(expected,now);
 }
 static void validate(String[] values){
  if(values==null||values.length!=KEYS.length)throw new IllegalArgumentException("配置缺项，已停止");
  for(String value:values)if(!Commands.valid(value))throw new IllegalArgumentException("配置格式异常，已停止");
  if(values[2]!=null&&values[2].contains(":"))throw new IllegalArgumentException("仅支持一个自动填充服务");
 }
 static void apply(IO io,String[] old,String[] goal)throws Exception {
  validate(old);validate(goal);
  String[] expected=old.clone();
  if(!Arrays.equals(read(io),old))throw new Exception("配置已变化，请刷新后重试");
  boolean[] attempted=new boolean[KEYS.length];
  try{
   for(int i=0;i<KEYS.length;i++){
    if(Objects.equals(old[i],goal[i]))continue;
    // Check the other fields first and the field about to be written last.
    for(int j=0;j<KEYS.length;j++)if(j!=i&&!Objects.equals(io.get(j),expected[j]))
     throw new Exception("写入前其他设置发生变化");
    if(!Objects.equals(io.get(i),old[i]))throw new Exception("系统配置发生变化");
    attempted[i]=true;
    io.put(i,goal[i]);
    expected[i]=goal[i];
    // Stop before touching any other service if this write was ignored or a peer changed a value.
    String[] actual=read(io);
    if(!Objects.equals(actual[i],goal[i]))throw new Exception("系统未保留 "+KEYS[i]);
    if(!Arrays.equals(actual,expected))throw new Exception("写入期间其他设置发生变化");
   }

  }catch(Exception e){
   for(int i=KEYS.length-1;i>=0;i--)try{
    if(attempted[i]&&Objects.equals(io.get(i),goal[i]))io.put(i,old[i]);
   }catch(Exception ignored){}
   boolean ok=false;
   try{ok=Arrays.equals(read(io),old);}catch(Exception ignored){}
   throw new Exception(e.getMessage()+(ok?"，已核对原配置":"，无法确认恢复，请刷新检查"));
  }
 }
}

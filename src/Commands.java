package local.passkey.switcher;
import java.io.IOException;
final class Commands {
 static int port(String s){
  if(!s.matches("[0-9]{4,5}"))return -1;
  int p=Integer.parseInt(s);return p>=1024&&p<=65535?p:-1;
 }
 private static final java.util.regex.Pattern COMPONENT=java.util.regex.Pattern.compile("[a-zA-Z0-9_.$]++/[a-zA-Z0-9_.$]++");
 static boolean valid(String v){
  if(v==null||v.isEmpty())return true;
  if(v.length()>16350)return false;
  int start=0;
  java.util.regex.Matcher matcher=COMPONENT.matcher(v);
  while(true){
   int end=v.indexOf(':',start);
   if(!matcher.region(start,end<0?v.length():end).matches())return false;
   if(end<0)return true;
   start=end+1;
  }
 }
 static String command(int user,int key,boolean write,String v)throws IOException{
  if(!valid(v)||user<0)throw new IOException("配置格式异常");
  String op=!write?"get":v==null?"delete":"put";
  return "/system/bin/settings --user "+user+" "+op+" secure "+Config.KEYS[key]+
    (write&&v!=null?" '"+v+"'":"")+" && echo __PK_DONE__";
 }
 static String parse(String output,boolean write)throws IOException{
  String end=Reply.END;
  String s=output.replace("\r\n","\n");
  if(s.endsWith("\n"))s=s.substring(0,s.length()-1);
  if(write&&s.equals(end))return null;
  if(!s.endsWith("\n"+end))throw new IOException("系统回包缺少结果行，请刷新核对");
  String value=s.substring(0,s.length()-end.length()-1);
  if(write){
   if(!value.isEmpty()&&!value.matches("Deleted [0-9]+ rows?\\.?"))throw new IOException("系统拒绝写入");
   return null;
  }
  if("null".equals(value))return null;
  if(!valid(value))throw new IOException("配置格式异常，已停止");
  return value;
 }
}

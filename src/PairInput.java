package local.passkey.switcher;
final class PairInput {
 static final long WINDOW=120000L;
 static boolean fresh(long until,long now){return until>now&&until-now<=WINDOW;}
 static long remaining(long deadline,long now)throws java.io.IOException{
  if(deadline<=now)throw new java.io.IOException("本次配对已超时，请重试");
  return Math.min(6500L,deadline-now);
 }
 final int port;
 final String code;
 PairInput(String raw)throws Exception{
  String[] parts=raw.trim().split("\\s+");
  if(parts.length>2||!parts[parts.length-1].matches("[0-9]{6}"))throw new Exception("请输入六位配对码");
  port=parts.length==1?0:Commands.port(parts[0]);
  if(port<0)throw new Exception("配对端口无效");
  code=parts[parts.length-1];
 }
}

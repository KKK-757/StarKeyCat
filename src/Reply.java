package local.passkey.switcher;
import java.io.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

final class Reply {
 static final String END="__PK_DONE__";
 interface Source {int read(byte[] buf,int start,int count)throws IOException;}
 static String read(Source source,boolean write)throws IOException{
  ByteArrayOutputStream data=new ByteArrayOutputStream();
  byte[] buf=new byte[1024];
  while(true){
   int n=source.read(buf,0,buf.length);
   if(n<=0)throw new EOFException("调试连接提前结束，请刷新核对");
   if(data.size()+n>16384)throw new IOException("系统响应过长");
   data.write(buf,0,n);
   // ADB may report an error on the read *after* a valid command reply.
   if(buf[n-1]=='\n'){
    String raw=new String(data.toByteArray(),StandardCharsets.UTF_8);
    if(raw.endsWith(END+"\n")||raw.endsWith(END+"\r\n"))return Commands.parse(raw,write);
   }
  }
 }
 static <T> T limit(Callable<T> task,long millis)throws Exception{
  FutureTask<T> work=new FutureTask<>(task);
  Thread t=new Thread(work,"passkey-io");t.setDaemon(true);t.start();
  try{return work.get(millis,TimeUnit.MILLISECONDS);}
  catch(TimeoutException e){throw new IOException("调试响应超时，请刷新核对");}
  catch(ExecutionException e){
   Throwable cause=e.getCause();
   if(cause instanceof Exception)throw (Exception)cause;
   if(cause instanceof Error)throw (Error)cause;
   throw new IOException(cause);
  }finally{work.cancel(true);}
 }
}

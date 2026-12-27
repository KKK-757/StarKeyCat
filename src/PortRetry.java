package local.passkey.switcher;

import java.io.IOException;

final class PortRetry {
 interface Lookup { int find() throws Exception; }
 interface Dial<T> { T connect(int port) throws Exception; }
 // Retry only while opening a connection. Reads and writes never run in this block.
 static <T> T open(int manual,Lookup lookup,Dial<T> dial)throws Exception{
  if(manual==0)return dial.connect(lookup.find());
  try{return dial.connect(manual);}
  catch(IOException failed){
   int current;
   try{current=lookup.find();}
   catch(IOException unavailable){
    throw new IOException("手动端口连接失败，请核对无线调试首页的连接端口",failed);
   }
   if(current==manual)throw failed;
   return dial.connect(current);
  }
 }
}

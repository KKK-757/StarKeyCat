package local.passkey.switcher;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;
public class RegressionTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("regression "+(n+1));n++;}
 static String read(String raw,boolean write)throws Exception{
  InputStream in=new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8));
  return Reply.read((buf,start,count)->{
   if(in.available()==0)throw new IOException("Stream closed.");
   return in.read(buf,start,Math.min(count,3));
  },write);
 }
 static void invalid(String raw,boolean write)throws Exception{
  try{read(raw,write);throw new AssertionError("accepted "+raw.length());}catch(IOException ok){n++;}
 }
 public static void main(String[] args)throws Exception{
  check("pkg/.Key".equals(read("pkg/.Key\r\n__PK_DONE__\r\n",false)));
  check(read("null\n__PK_DONE__\n",false)==null);
  check(read("__PK_DONE__\r\n",true)==null);
  check(read("Deleted 1 rows\n__PK_DONE__\n",true)==null);
  check(read("\n__PK_DONE__\n",false).isEmpty());
  invalid("app/.Key\n__PK_D",false);
  invalid("app/.Key__PK_DONE__\n",false);
  invalid("Deleted error\n__PK_DONE__\n",true);
  invalid("error\n__PK_DONE__\n",false);
  invalid("a".repeat(16385),false);
  check(Reply.limit(()->37,1000)==37);
  try{Reply.limit(()->{Thread.sleep(5000);return true;},50);throw new AssertionError();}catch(IOException e){n++;}
  try{Reply.limit(()->{throw new EOFException();},1000);throw new AssertionError();}catch(EOFException e){n++;}
  check(PairInput.fresh(120030,30));check(!PairInput.fresh(0,1));check(!PairInput.fresh(120030,120030));check(!PairInput.fresh(140000,10));
  PairInput pin=new PairInput(" 001234 ");check(pin.port==0&&pin.code.equals("001234"));
  pin=new PairInput("43210  001234");check(pin.port==43210&&pin.code.equals("001234"));
  for(String bad:new String[]{"", "333","1234567","1111 test","88888 000123","1 2 000123"}){
   try{new PairInput(bad);throw new AssertionError();}catch(Exception expected){n++;}
  }
  check(Choices.selectable(Choices.ids("a/.A:b/.B"),List.of("b/b.B","c/c.C")).equals(List.of("b/b.B")));
  check(Choices.selectable(Choices.ids("a/.A"),List.of("b/b.B")).isEmpty());
  check(Choices.activeDefault(new String[]{"","a/.A",null})==null);
  check(Choices.activeDefault(new String[]{"b/.B","a/.A",null})==null);
  check("a/a.A".equals(Choices.activeDefault(new String[]{"b/.B:a/.A","a/a.A",null})));
  check(Choices.activeDefault(new String[]{"a/.A",null,null})==null);
  List<Integer> calls=new ArrayList<>();
  PortRetry.Dial<Integer> dial=p->{calls.add(p);if(p==34567)throw new IOException("closed");return p;};
  check(PortRetry.open(34567,()->45678,dial)==45678);
  check(calls.equals(List.of(34567,45678)));calls.clear();
  check(PortRetry.open(45678,()->{throw new AssertionError();},dial)==45678);
  check(calls.equals(List.of(45678)));calls.clear();
  try{PortRetry.open(34567,()->34567,dial);throw new AssertionError();}catch(IOException ok){}
  check(calls.equals(List.of(34567)));calls.clear();
  try{PortRetry.open(0,()->34567,dial);throw new AssertionError();}catch(IOException ok){}
  check(calls.equals(List.of(34567)));calls.clear();
  try{PortRetry.open(34567,()->{throw new IOException();},dial);throw new AssertionError();}catch(IOException ok){}
  check(calls.equals(List.of(34567)));
  try{PortRetry.open(34567,()->{throw new AssertionError();},p->{throw new SecurityException();});throw new AssertionError();}
  catch(SecurityException ok){n++;}
  System.out.println("PASS "+n+" regression checks");
 }
}

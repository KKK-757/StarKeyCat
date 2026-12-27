package local.passkey.switcher;
public class CommandsTest {
 static int n;
 static void ok(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 static void fail(String s)throws Exception{
  try{Commands.parse(s,false);throw new AssertionError();}catch(java.io.IOException e){n++;}
 }
 public static void main(String[] args)throws Exception{
  for(String p:new String[]{"","0","65536","127.0.0.1:1234","12;3","999999999999","-1357"})ok(Commands.port(p)==-1);
  ok(Commands.port("34002")==34002);ok(Commands.port("65535")==65535);
  String component="com.example/.Outer$Inner:mi.test/mi.test.A";
  ok(Commands.parse(component+"\r\n__PK_DONE__\r\n",false).equals(component));
  ok(Commands.parse("null\n__PK_DONE__\n",false)==null);
  ok(Commands.parse("\n__PK_DONE__",false).isEmpty());
  ok(Commands.parse("Deleted 1 rows\n__PK_DONE__",true)==null);
  ok(Commands.command(10,0,true,component).contains(" --user 10 put secure credential_service '"+component+"'"));
  ok(Commands.command(0,1,true,null).contains("delete secure credential_service_primary"));
  ok(Commands.command(0,0,true,"").contains("credential_service ''"));
  ok(!Commands.valid("foo/Bar; other"));ok(!Commands.valid("foo/$()"));ok(!Commands.valid("foo/Bar'"));
  fail("null");fail("SecurityException: denied\n__PK_DONE__");fail("");
  System.out.println("PASS "+n+" command/port checks");
 }
}

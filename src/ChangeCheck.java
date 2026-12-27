package local.passkey.switcher;
import android.content.SharedPreferences;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class ChangeCheck {
 static String digest(String[] values){
  try{
   MessageDigest hash=MessageDigest.getInstance("SHA-256");
   for(String value:values){
    hash.update((byte)(value==null?0:1));
    if(value!=null)hash.update(value.getBytes(StandardCharsets.UTF_8));
    hash.update((byte)0);
   }
   return Base64.getEncoder().encodeToString(hash.digest());
  }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
 }
 static void migrate(SharedPreferences prefs){
  if(prefs.getBoolean("historyRemoved",false))return;
  SharedPreferences.Editor e=prefs.edit();
  if(prefs.getBoolean("expected",false)&&prefs.getBoolean("expectedFull",false))
   e.putString("verifiedDigest",digest(new String[]{prefs.getString("expected0",null),prefs.getString("expected1",null),prefs.getString("expected2",null)}));
  for(String prefix:new String[]{"backup","previous","pending","target","expected"})
   for(String suffix:new String[]{"","Full","0","1","2"})e.remove(prefix+suffix);
  e.putBoolean("historyRemoved",true).apply();
 }
}

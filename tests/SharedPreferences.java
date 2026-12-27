package android.content;
// Minimal test double. Only used by the desktop test runner.
public interface SharedPreferences {
 boolean getBoolean(String k,boolean d);
 String getString(String k,String d);
 Editor edit();
 interface Editor{
  Editor putBoolean(String k,boolean v);
  Editor putString(String k,String v);
  Editor remove(String k);
  boolean commit(); default void apply(){commit();}
 }
}

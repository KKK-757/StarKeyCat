package local.passkey.switcher;
import android.app.AlertDialog;
import java.util.*;
import java.util.function.IntConsumer;
class ServiceSheet {
 static List<String> rows; static int checked;
 static void show(Main ui,String title,String hint,List<String> ids,List<String> notes,
                  int selected,IntConsumer choose){
  rows=new ArrayList<>(ids);
  if(ids.size()!=notes.size())throw new AssertionError("row count");
  AlertDialog.Builder b=new AlertDialog.Builder(ui);
  checked=selected;
  b.setSingleChoiceItems(new String[ids.size()],selected,(d,i)->choose.accept(i));
  b.show();
 }
}

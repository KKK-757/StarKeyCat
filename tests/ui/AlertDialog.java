package android.app;
public class AlertDialog {
 public interface Click { void run(AlertDialog d,int i); }
 public interface Toggle { void run(AlertDialog d,int i,boolean checked); }
 public static Builder shown;
 public void dismiss(){shown=null;}
 public static class Builder {
  public Click positive,select;
  public Toggle toggle;
  public Builder(Object owner){}
  public Builder setTitle(String title){return this;}
  public Builder setMessage(CharSequence msg){return this;}
  public Builder setNegativeButton(String label,Click c){return this;}
  public Builder setPositiveButton(String label,Click c){positive=c;return this;}
  public Builder setSingleChoiceItems(String[] names,int checked,Click c){select=c;return this;}
  public Builder setMultiChoiceItems(String[] names,boolean[] checked,Toggle t){toggle=t;return this;}
  public void show(){shown=this;}
 }
}

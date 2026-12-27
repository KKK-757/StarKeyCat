package local.passkey.switcher;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;
import static local.passkey.switcher.Main.*;

final class ServiceSheet {
 static void show(Main ui,String title,String hint,List<String> ids,List<String> notes,
                  int selected,IntConsumer choose){
  Dialog dialog=new Dialog(ui,android.R.style.Theme_Material_Light_NoActionBar);
  Window w=dialog.getWindow();
  w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  w.setDimAmount(.34f);
  FrameLayout root=new FrameLayout(ui);
  root.setOnClickListener(v->dialog.cancel());
  root.setOnApplyWindowInsetsListener((v,in)->{
   android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(i.left,i.top+ui.dp(12),i.right,0);
   return in;
  });
  ScrollView scroll=new ScrollView(ui);
  scroll.setClickable(true);
  GradientDrawable surface=ui.bg(0xfff8fbf9,0);
  float r=ui.dp(26);
  surface.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
  scroll.setBackground(surface);scroll.setClipToOutline(true);
  root.addView(scroll,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
  LinearLayout box=new LinearLayout(ui);box.setOrientation(LinearLayout.VERTICAL);
  box.setClickable(true);
  box.setPadding(ui.dp(18),ui.dp(12),ui.dp(18),ui.dp(20));
  box.setOnApplyWindowInsetsListener((v,in)->{
   int bottom=in.getInsets(WindowInsets.Type.systemBars()).bottom;
   v.setPadding(ui.dp(18),ui.dp(12),ui.dp(18),ui.dp(20)+bottom);return in;
  });
  scroll.addView(box);
  FrameLayout handle=new FrameLayout(ui);
  handle.setBackground(ui.bg(0xff879993,3));
  LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(ui.dp(34),ui.dp(4));
  hl.gravity=Gravity.CENTER_HORIZONTAL;hl.bottomMargin=ui.dp(16);box.addView(handle,hl);
  ui.text(box,title,21,INK,true);
  ui.text(box,hint,14,MUTED,false);
  for(int index=0;index<ids.size();index++){
   final int i=index;
   String id=ids.get(i);
   LinearLayout row=new LinearLayout(ui);row.setGravity(Gravity.CENTER_VERTICAL);
   row.setPadding(0,ui.dp(12),0,ui.dp(12));
   row.setBackgroundResource(android.R.drawable.list_selector_background);
   ImageView icon=new ImageView(ui);
   row.addView(icon,ui.dp(42),ui.dp(42));
   if(id!=null){
    try{icon.setImageDrawable(ui.getPackageManager().getApplicationIcon(Choices.pkg(id)));}
    catch(Exception missing){icon.setImageResource(android.R.drawable.sym_def_app_icon);}
   }else{
    icon.setBackground(ui.bg(0xffdceee7,14));icon.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
    icon.setColorFilter(GREEN);int p=ui.dp(9);icon.setPadding(p,p,p,p);
   }
   LinearLayout labels=new LinearLayout(ui);labels.setOrientation(LinearLayout.VERTICAL);
   labels.setPadding(ui.dp(12),0,ui.dp(6),0);
   row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
   String name=id==null?"无":ui.catalog.label(id);
   String note=notes.get(i);
   ui.text(labels,name,17,INK,true).setPadding(0,0,0,ui.dp(2));
   if(id!=null)ui.text(labels,Choices.pkg(id),13,MUTED,false).setPadding(0,0,0,0);
   if(!note.isEmpty())ui.text(labels,note,13,MUTED,false).setPadding(0,0,0,0);
   RadioButton mark=new RadioButton(ui);
   mark.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{GREEN,MUTED}));
   mark.setClickable(false);mark.setFocusable(false);mark.setChecked(selected==i);
   row.addView(mark);row.setOnClickListener(v->{if(dialog.isShowing()){dialog.dismiss();choose.accept(i);}});
   box.addView(row,new LinearLayout.LayoutParams(-1,-2));
   if(id==null){
    View line=new View(ui);line.setBackgroundColor(0xffd9e4de);box.addView(line,-1,ui.dp(1));
   }
  }
  ui.action(box,"取消",false,true,dialog::cancel);
  dialog.setContentView(root);dialog.show();
 }
}

package com.autocheck.app;

import android.app.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;

final class Popup extends AlertDialog.Builder {
 final Main m;
 boolean sheet;
 Popup(Main owner){super(owner);m=owner;}
 Popup sheet(){sheet=true;return this;}
 @Override public Popup setItems(CharSequence[] entries,android.content.DialogInterface.OnClickListener click){
  setAdapter(new ArrayAdapter<CharSequence>(m,android.R.layout.simple_list_item_1,entries){
   public View getView(int position,View convert,ViewGroup parent){
    LinearLayout holder=m.stack(false);holder.setPadding(m.dp(16),m.dp(3),m.dp(16),m.dp(3));
    String label=String.valueOf(getItem(position));
    boolean danger=label.matches(".*(删除|清除|停止).*");
    int accent=danger?m.negative():m.blue;
    LinearLayout line=m.stack(true);line.setMinimumHeight(m.dp(52));line.setPadding(m.dp(14),m.dp(6),m.dp(14),m.dp(6));
    line.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33888888),m.shape(m.pale,12),m.shape(-1,12)));
    ImageView icon=new ImageView(m);icon.setImageResource(danger?R.drawable.ic_alert:R.drawable.ic_list);
    icon.setColorFilter(accent);line.addView(icon,m.dp(19),m.dp(19));m.gap(line,10);
    m.flex(line,m.txt(label,15,danger?accent:m.ink,true));line.addView(m.txt("  ›",21,accent,true));holder.addView(line);return holder;
   }
  },click);
  return this;
 }
 @Override public AlertDialog create(){
  AlertDialog d=super.create();
  Window w=d.getWindow();
  if(sheet)w.setGravity(Gravity.BOTTOM);
  w.getDecorView().addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewDetachedFromWindow(View v){}
   public void onViewAttachedToWindow(View v){
    v.removeOnAttachStateChangeListener(this);
    View heading=v.findViewById(m.getResources().getIdentifier("alertTitle","id","android"));
    if(heading instanceof TextView){
     TextView title=(TextView)heading;
     String label=title.getText().toString();
     boolean bad=label.matches(".*(失败|异常|删除|未完成|错过|到期未确认).*");
     boolean warn=label.matches(".*(待确认|风险|待检查|需要检查|等待|检查与诊断).*");
     boolean done=label.endsWith("完成")||label.contains("已就绪")||label.contains("成功");
     if(bad||warn||done){
      title.setCompoundDrawablesRelativeWithIntrinsicBounds(bad||warn?R.drawable.ic_alert:R.drawable.ic_check,0,0,0);
      title.setCompoundDrawableTintList(ColorStateList.valueOf(bad?m.negative():warn?m.caution():m.good()));
      title.setCompoundDrawablePadding(m.dp(8));
     }
    }
    if(sheet)w.setLayout(-1,-2);
    for(int i=-3;i<=-1;i++){
     Button b=d.getButton(i);if(b!=null)style(b,i);
    }
   }
  });
  return d;
 }
 void style(Button b,int which){
  boolean danger=b.getText().toString().matches(".*(删除|清除|停止|取消本轮).*");
  int accent=danger?m.negative():m.blue;
  boolean solid=which==-1;
  GradientDrawable bg=m.shape(solid?accent:m.card,12);
  if(!solid)bg.setStroke(m.dp(1),accent);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44888888),bg,m.shape(-1,12)));
  b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff888888,solid?(m.dark?m.bg:-1):accent}));
  b.setMinHeight(m.dp(46));b.setPadding(m.dp(12),0,m.dp(12),0);b.setAllCaps(false);
  if(b.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)((ViewGroup.MarginLayoutParams)b.getLayoutParams()).setMarginStart(m.dp(5));
  m.spring(b);
 }
}

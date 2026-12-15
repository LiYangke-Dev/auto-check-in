package com.autocheck.app;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.text.*;
import static com.autocheck.app.Timer.p;

final class UnlockSettings {
    final Main m;
    UnlockSettings(Main activity){m=activity;}
    static String mode(Context c){return p(c).getString("unlockMode",p(c).contains("pin")?"pin":"manual");}
    static String summary(Context c){
        String mode=mode(c);
        String name="pattern".equals(mode)?"九宫格图案":"pin".equals(mode)?"数字密码":"swipe".equals(mode)?"滑动解锁":"手动解锁";
        return name+(p(c).getBoolean("unlockBlocked",false)?" · 请重新配置":"");
    }
    void show(){
        String[] actions={"手动解锁","滑动解锁","数字密码解锁","九宫格图案解锁","位置校准与兼容设置"};
        new AlertDialog.Builder(m).setTitle("选择解锁方式 · "+summary(m)).setItems(actions,(d,i)->{
            if(i==0||i==1){
                Vault.clear(m);p(m).edit().putString("unlockMode",i==0?"manual":"swipe").commit();m.draw();
            }
            if(i==2)edit();
            if(i==3)pattern();
            if(i==4)advanced();
        }).show();
    }
    void advanced(){
        String[] options={"九宫格位置校准","上滑距离","数字输入后确认","亮屏兼容方式","全屏通知权限"};
        new AlertDialog.Builder(m).setTitle("校准与兼容").setItems(options,(d,i)->{
            if(i==0)calibrate();
            if(i==1)m.choose("swipe","上滑方式",new String[]{"自动记住有效手势","标准上滑","长距离上滑","短距离上滑"},0);
            if(i==2)m.choose("enter","输入后确认",new String[]{"系统自动确认","点系统键盘的确认键"},0);
            if(i==3)m.choose("wake","亮屏兼容模式",new String[]{"自动（普通唤醒和亮屏页）","仅普通唤醒","增强（再尝试全屏通知）"},0);
            if(i==4){
                if(!m.getSystemService(NotificationManager.class).areNotificationsEnabled()){m.open(2);return;}
                if(android.os.Build.VERSION.SDK_INT<34){m.toast("已允许通知");return;}
                try{m.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        android.net.Uri.parse("package:"+m.getPackageName())));}
                catch(RuntimeException ex){m.open(4);}
            }
        }).show();
    }
    void calibrate(){
        EditText e=new EditText(m);e.setSingleLine();e.setText(p(m).getString("patternGrid",""));
        e.setHint("例如 25,50,75,75");
        AlertDialog d=new AlertDialog.Builder(m).setTitle("九宫格位置校准")
         .setMessage("默认自动识别系统九宫格。识别失败时填写 1 号点和 9 号点中心的屏幕百分比，顺序为横、纵、横、纵。例值仅用于说明。留空恢复自动识别。校准适用于当前竖屏。")
         .setView(e).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{
         try{UnlockRule.grid(e.getText().toString());p(m).edit().putString("patternGrid",e.getText().toString().trim()).commit();d.dismiss();}
         catch(Exception ex){e.setError("请输入有效的四个百分比");}
        }));d.show();
    }
    void pattern(){
        LinearLayout column=m.stack(false);column.setPadding(m.dp(20),0,m.dp(20),0);
        TextView guide=m.txt("点位编号\n1    2    3\n4    5    6\n7    8    9",21,m.ink,true);
        guide.setGravity(Gravity.CENTER);column.addView(guide);
        EditText first=field("按连线顺序输入编号"),again=field("再次输入相同顺序");
        column.addView(first);column.addView(again);
        AlertDialog d=new AlertDialog.Builder(m).setTitle("九宫格图案解锁")
         .setMessage("填写手机已有图案，按编号输入 4–9 个点。跨过中间点时会按系统规则补全。保存后可在运行菜单单独测试解锁。")
         .setView(column).setNegativeButton("取消",null).setPositiveButton("保存并使用",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.setOnDismissListener(v->{first.getText().clear();again.getText().clear();});
        d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{
         try{
          String a=UnlockRule.pattern(first.getText().toString()),z=UnlockRule.pattern(again.getText().toString());
          if(!a.equals(z)){again.setError("两次图案不一致");return;}
          Vault.savePattern(m,a);d.dismiss();m.draw();
         }catch(IllegalArgumentException ex){first.setError(ex.getMessage());}
          catch(Exception ex){first.setError("无法加密保存，请重试");}
        }));d.show();
    }

    EditText field(String hint){
        EditText e=new EditText(m);
        e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setSingleLine();e.setHint(hint);e.setSaveEnabled(false);
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return e;
    }
    void edit(){
        LinearLayout column=m.stack(false);
        column.setPadding(m.dp(20),0,m.dp(20),0);
        EditText first=field("输入 4–10 位数字"),again=field("再次输入");
        column.addView(first);column.addView(again);
        AlertDialog d=new AlertDialog.Builder(m).setTitle("本机数字密码")
          .setMessage("开启后，本应用可在任务运行时自动解锁手机。仅在自己的设备上使用。字母密码和生物识别请选手动解锁。")
          .setView(column).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.setOnDismissListener(x->{first.getText().clear();again.getText().clear();});
        d.show();
        d.getButton(-1).setOnClickListener(v->{
            if(!TextUtils.equals(first.getText(),again.getText())){again.setError("两次输入不一致");return;}
            if(!RunType.validPin(first.getText().toString())){first.setError("请输入 4–10 位数字");return;}
            try{Vault.save(m,first.getText().toString());d.dismiss();m.draw();}
            catch(Exception ex){m.toast("本机密钥不可用，未保存");}
        });
    }
}
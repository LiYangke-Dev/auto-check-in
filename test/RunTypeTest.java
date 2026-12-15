package com.autocheck.app;
import java.util.HashSet;

public class RunTypeTest {
    static void check(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        check(RunType.supported("legacy",""));
        check(!RunType.supported("unexpected","com.example"));
        check(!RunType.supported("open",""));
        check(!RunType.supported("open","intent://example"));
        check(!RunType.supported("open","org.example.app2"));

        for(int i=0;i<=12;i++)check(RunType.validPin(new String(new char[i]).replace((char)0,'2'))==(i>=4&&i<=10));
        check(!RunType.validPin("a234"));
        for(int mode=0;mode<=12;mode++)for(int choice=-1;choice<=3;choice++){
            int expected=mode==0&&(choice==1||choice==2)?choice:0;
            check(RunType.finishAction(mode,true,false,true,choice)==expected);
            check(RunType.finishAction(mode,false,false,true,choice)==0);
            check(RunType.finishAction(mode,true,true,true,choice)==0);
            check(RunType.finishAction(mode,true,false,false,choice)==0);
        }
        System.out.println("RunTypeTest OK");
    }
}

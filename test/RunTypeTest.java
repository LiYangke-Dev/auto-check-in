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
        System.out.println("RunTypeTest OK");
    }
}

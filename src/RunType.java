package com.autocheck.app;

final class RunType {
    static final String ORIGINAL="legacy";
    static boolean supported(String kind,String pkg){
        return ORIGINAL.equals(kind);
    }
    static String key(String kind,String pkg){
        return ORIGINAL;
    }
    static int finishAction(int mode,boolean success,boolean cancelled,boolean confirmed,int choice){
        return mode==0&&success&&!cancelled&&confirmed&&(choice==1||choice==2)?choice:0;
    }
    static boolean validPin(String s){return s!=null && s.matches("[0-9]{4,10}");}
}

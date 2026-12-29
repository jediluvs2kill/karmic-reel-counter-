package com.reelscounter;

final class ScanPolicy {
    private long deadline=Long.MAX_VALUE;
    private int failures;
    boolean earlier(long now,int delay){
        if(now+delay>=deadline)return false;
        deadline=now+delay;
        return true;
    }
    void dispatched(){deadline=Long.MAX_VALUE;}
    void reset(){dispatched();failures=0;}
    int retry(){return new int[]{150,300,600,1200,2400,4000}[Math.min(5,failures++)];}
    void detected(){failures=0;}
    static String status(boolean enabled,boolean permitted,boolean bound){
        if(!enabled)return "Tracking paused";
        if(!permitted)return "Accessibility permission needed";
        if(!bound)return "Service disconnected · Open Settings";
        return "Service connected · See Settings for activity";
    }
}

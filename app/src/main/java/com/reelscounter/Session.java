package com.reelscounter;
import java.util.HashSet;

// Times are monotonic milliseconds. Session identifiers never leave RAM.
final class Session {
    interface Sink { void save(long start, long duration, boolean fresh); }
    private final Sink sink;
    private final HashSet<String> seen = new HashSet<>();
    private String active, pending;
    private long since, first, candidate, last;
    boolean reminded;
    Session(Sink sink) { this.sink=sink; }
    boolean running(){return active!=null;}
    int count(){return seen.size();}
    boolean due(long now,int minutes){return running() && !reminded && minutes>0 && now-first>=minutes*60000L;}
    static boolean watched(long ms){return ms>=3000;}
    void sample(String id,long now){
        if(id==null || (running() && now-last>2000)){
            end(Math.min(now,last+500));
            if(id==null)return;
        }
        last=now;
        if(id.equals(active)){pending=null;return;}
        if(!id.equals(pending)){pending=id;candidate=now;return;}
        if(now-candidate<100)return;
        if(running())finish(candidate); else first=candidate;
        active=id; since=candidate; pending=null; fresh=seen.add(id);
    }
    private boolean fresh;
    private void finish(long until){
        sink.save(since,Math.max(0,until-since),fresh);
    }
    void end(long now){
        if(running())finish(Math.min(now,last+500));
        active=pending=null; seen.clear(); reminded=false;
    }
}

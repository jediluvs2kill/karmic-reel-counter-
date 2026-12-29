package com.reelscounter;

import java.util.*;
import java.time.*;

// Input is ordered by local database timestamp. A bout tolerates brief interruptions.
final class Patterns {
    final int days;
    final LocalDate today;
    final ZoneId zone;
    int visits,unique,watched,deep,skipsInRow,maxSkips,bouts,returns,activeDays;
    long total,lifetime,previous,longest,afterFive,night,previousEnd=-1,current;
    final long[] hours=new long[24],bins=new long[4],daily=new long[30];
    final int[] counts=new int[4];
    final ArrayList<Long> durations=new ArrayList<>();
    Patterns(int days,LocalDate today,ZoneId zone){this.days=days;this.today=today;this.zone=zone;}
    void add(long at,long ms,int fresh){
        ZonedDateTime local=Instant.ofEpochMilli(at).atZone(zone);
        int age=(int)(today.toEpochDay()-local.toLocalDate().toEpochDay());
        if(age<0)return;
        if(age<30)daily[29-age]+=ms;
        if(age>=days){if(age<2*days)previous+=ms;return;}
        long gap=at-previousEnd;
        if(previousEnd<0||gap>=60000){
            if(previousEnd>=0&&gap<=600000)returns++;
            bouts++;current=0;skipsInRow=0;
        }
        previousEnd=at+ms;
        afterFive+=Math.min(ms,Math.max(0,current+ms-300000));
        current+=ms;longest=Math.max(longest,current);
        int h=local.getHour();hours[h]+=ms;
        if(h>=23||h<6)night+=ms;
        int bin=ms<3000?0:ms<10000?1:ms<30000?2:3;
        bins[bin]+=ms;counts[bin]++;
        visits++;unique+=fresh;total+=ms;
        if(Session.watched(ms)){watched++;skipsInRow=0;}
        else maxSkips=Math.max(maxSkips,++skipsInRow);
        if(ms>=10000)deep++;
        durations.add(ms);
    }
    void finish(){
        Collections.sort(durations);
        for(int i=30-days;i<30;i++)if(daily[i]>0)activeDays++;
    }
    long percentile(int p){return visits==0?0:durations.get((int)Math.ceil(p*visits/100.0)-1);}
    int peak(){int p=0;for(int i=1;i<24;i++)if(hours[i]>hours[p])p=i;return p;}
    static String pct(long a,long b){return b==0?"—":Math.round(100.0*a/b)+"%";}
}

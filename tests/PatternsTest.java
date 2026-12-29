package com.reelscounter;
import java.time.*;
public class PatternsTest {
 public static void main(String[] a){
    LocalDate day=LocalDate.of(2026,12,29);
    Patterns p=new Patterns(1,day,ZoneOffset.UTC);
    long t=day.atTime(23,0).toInstant(ZoneOffset.UTC).toEpochMilli();
    assert p.percentile(50)==0 && Patterns.pct(0,0).equals("—");
    p.add(t-86400000,4000,1);
    p.add(t,1000,1);p.add(t+1000,2999,1);p.add(t+4000,3000,0);
    p.add(t+7000,300000,1);p.add(t+367000,10000,1);p.add(t+1000000,30000,1);
    p.finish();
    assert p.bouts==3&&p.returns==1&&p.previous==4000;
    assert p.longest==306999&&p.afterFive==6999&&p.maxSkips==2;
    assert p.percentile(50)==3000&&p.percentile(90)==300000;
    assert p.peak()==23&&p.night==p.total&&p.daily[29]==p.total;
    assert p.unique==5&&p.watched==4&&p.deep==3&&p.activeDays==1;
    assert p.counts[0]==2&&p.counts[1]==1&&p.counts[2]==1&&p.counts[3]==2;
    System.out.println("Pattern checks passed");
 }
}

package com.reelscounter;
public class ScanPolicyTest {
 public static void main(String[] args){
    ScanPolicy s=new ScanPolicy();
    assert s.earlier(0,375);
    assert s.earlier(5,35);
    for(int i=6;i<=40;i++)assert !s.earlier(i,35);
    s.dispatched();assert s.earlier(40,35);
    assert s.retry()==150&&s.retry()==300;
    for(int i=0;i<100;i++)assert s.retry()<=4000;
    s.reset();assert s.retry()==150;
    assert ScanPolicy.status(true,true,false).contains("disconnected");
    assert ScanPolicy.status(false,true,true).contains("paused");
    System.out.println("Retry, scroll burst and status checks passed");
 }
}

package com.reelscounter;
public class ReelSignalsTest{
 public static void main(String[] args){
    ReelSignals s=new ReelSignals();
    s.author="alice";s.like=s.comment=s.share=true;
    assert s.key()==null;
    s.byline=true;
    assert s.key()!=null;
    s.byline=false;s.viewer=true;
    s.blocked=ReelSignals.block("comment_composer",true,false);
    assert s.key()!=null;
    s.blocked=ReelSignals.block("comment_composer",true,true);
    assert s.key()==null;
    assert ReelSignals.block("comments_recycler",false,false);
    s.blocked=false;s.author="";
    assert s.key()==null;
    s.caption="next";
    assert s.key()!=null;
    System.out.println("Viewer, comment field and missing-label checks passed");
 }
}

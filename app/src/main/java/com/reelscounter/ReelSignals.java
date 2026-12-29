package com.reelscounter;

// Only viewer-specific evidence can qualify a screen. Never use a swipe as a visit.
class ReelSignals {
    boolean viewer,selected,like,comment,share,blocked,byline;
    String author="",caption="",audio="";
    boolean viewerFound(){return viewer || (selected||byline)&&like&&comment&&share;}
    String key(){
        if(blocked||!viewerFound())return null;
        String detail=caption.isEmpty()?audio:caption;
        if(author.isEmpty()&&caption.isEmpty())return null;
        return author+"|"+detail.substring(0,Math.min(48,detail.length()));
    }
    String diagnosis(){
        if(blocked)return "Editing or comments open";
        if(!viewerFound())return "Reels viewer not recognized";
        return key()==null?"No usable Reel labels":"Reel identified";
    }
    static boolean block(String id,boolean editable,boolean focused){
        return id.contains("comments_recycler")||id.contains("comments_list")||
               (editable||id.contains("comment_composer"))&&focused;
    }
}

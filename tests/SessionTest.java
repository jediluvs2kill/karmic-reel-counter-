package com.reelscounter;
import java.util.*;
public class SessionTest {
    public static void main(String[] args){
        List<String> events=new ArrayList<>();
        Session s=new Session((at,ms,fresh)->events.add(at+"/"+ms+"/"+fresh));
        s.sample("a",0);s.sample("a",70);assert s.count()==0;
        s.sample("a",110);s.sample("a",200);assert s.count()==1;
        s.sample("noise",250);s.sample("a",275);assert events.isEmpty();
        s.sample("b",350);s.sample("b",465);assert s.count()==2;
        s.sample("a",650);s.sample("a",770);assert s.count()==2;
        s.sample("a",2000);s.sample("a",3500);s.end(3650);
        assert events.equals(Arrays.asList("0/350/true","350/300/true","650/3000/false")):events;
        assert !Session.watched(2999)&&Session.watched(3000);
        s.sample("a",4000);s.sample("a",4150);assert s.count()==1;
        assert !s.due(303999,5)&&s.due(304000,5)&&!s.due(304000,0);
        s.reminded=true;assert !s.due(305000,5);
        s.sample("a",9000);assert !s.running()&&!s.reminded;
        assert events.get(3).equals("4000/650/true");
        System.out.println("Session checks passed");
    }
}

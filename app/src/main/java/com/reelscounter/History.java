package com.reelscounter;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.time.*;

final class History extends SQLiteOpenHelper {
    History(Context c){super(c,"local.db",null,1);}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE visits(t INTEGER, ms INTEGER, fresh INTEGER)");
        db.execSQL("CREATE INDEX by_time ON visits(t)");
    }
    public void onUpgrade(SQLiteDatabase db,int from,int to){}
    void add(long at,long ms,boolean fresh){
        getWritableDatabase().execSQL("INSERT INTO visits VALUES(?,?,?)",new Object[]{at,ms,fresh?1:0});
    }
    static class Stats {
        int unique, visits, watched;
        long total, lifetime;
        int[] hours=new int[24], daily=new int[30];
    }
    Stats read(int days){
        Stats s=new Stats();
        ZoneId z=ZoneId.systemDefault();
        LocalDate today=LocalDate.now(z);
        long start=today.minusDays(29).atStartOfDay(z).toInstant().toEpochMilli();
        SQLiteDatabase db=getReadableDatabase();
        s.lifetime=DatabaseUtils.longForQuery(db,"SELECT coalesce(sum(ms),0) FROM visits",null);
        try(Cursor c=db.rawQuery("SELECT t,ms,fresh FROM visits WHERE t>=?",new String[]{""+start})){
            while(c.moveToNext()){
                ZonedDateTime time=Instant.ofEpochMilli(c.getLong(0)).atZone(z);
                int age=(int)(today.toEpochDay()-time.toLocalDate().toEpochDay());
                if(age<0||age>=30)continue;
                s.daily[29-age]+=c.getInt(2);
                if(age>=days)continue;
                s.hours[time.getHour()]++;
                s.unique+=c.getInt(2); s.visits++;
                s.total+=c.getLong(1);
                if(Session.watched(c.getLong(1)))s.watched++;
            }
        }
        return s;
    }
}

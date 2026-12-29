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
    Patterns read(int days){
        ZoneId z=ZoneId.systemDefault();
        Patterns p=new Patterns(days,LocalDate.now(z),z);
        long start=p.today.minusDays(Math.max(29,2*days-1)).atStartOfDay(z).toInstant().toEpochMilli();
        SQLiteDatabase db=getReadableDatabase();
        p.lifetime=DatabaseUtils.longForQuery(db,"SELECT coalesce(sum(ms),0) FROM visits",null);
        try(Cursor c=db.rawQuery("SELECT t,ms,fresh FROM visits WHERE t>=? ORDER BY t,rowid",new String[]{""+start})){
            while(c.moveToNext())p.add(c.getLong(0),c.getLong(1),c.getInt(2));
        }
        p.finish();return p;
    }
}

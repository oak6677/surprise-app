package com.surprise.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** ပူတူးလေးအတွက် အချိန်ကျရင် အလိုလို ပေါ်လာမယ့် notification များ */
public class Notifier {
    static final String CH = "surprise_channel";
    static final TimeZone TZ = TimeZone.getTimeZone("GMT+06:30");

    static class Ev {
        final long t;
        final String title;
        final String text;
        Ev(long t, String title, String text) {
            this.t = t;
            this.title = title;
            this.text = text;
        }
    }

    static long at(int y, int m, int d, int h, int mi) {
        Calendar c = Calendar.getInstance(TZ);
        c.clear();
        c.set(y, m - 1, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    /** အချိန်စဉ်အတိုင်း စီထားရမယ် */
    static List<Ev> events() {
        List<Ev> l = new ArrayList<Ev>();
        l.add(new Ev(at(2027, 1, 1, 0, 0),
                "💌 ပူတူးလေးအတွက် Surprise",
                "နှစ်သစ်မင်္ဂလာပါ ပူတူးလေး၊ ကိုကို့ရဲ့ Surprise ဖွင့်လို့ရပါပြီနော် 💗"));
        for (int d = 2; d <= 30; d++) {
            l.add(new Ev(at(2027, 1, d, 7, 0),
                    "💌 ဒီနေ့ ကိုကို့စာလေး ရောက်နေပြီ",
                    "ပူတူးလေးအတွက် စာလေးတစ်စောင် ပွင့်နေပါပြီ 💗"));
        }
        l.add(new Ev(at(2027, 6, 1, 0, 0),
                "💑 ချစ်သူဖြစ်တဲ့ ၆ နှစ်ပြည့်နေ့",
                "ပူတူးလေးရေ၊ ဒီနေ့ ကိုကိုတို့ရဲ့ အထူးနေ့လေးပါ 💗"));
        l.add(new Ev(at(2027, 6, 6, 0, 0),
                "🎂 မွေးနေ့မင်္ဂလာပါ ပူတူးလေး",
                "ပူတူးလေးအတွက် ကိုကို့ရဲ့ အထူးစာလေး ရှိတယ်နော် 🎁"));
        l.add(new Ev(at(2027, 7, 7, 0, 0),
                "🎁 ကိုကို့ မွေးနေ့မှာ ပူတူးလေးအတွက်",
                "ကိုကို့ဆီက စာလေး ဖတ်ကြည့်ပါဦး 💗"));
        return l;
    }

    static PendingIntent alarmIntent(Context ctx) {
        Intent i = new Intent(ctx, AlarmReceiver.class);
        return PendingIntent.getBroadcast(ctx, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** နောက်ထပ် အချိန်ကျမယ့် notification အတွက် alarm ချိန်ထားမယ် */
    static void scheduleNext(Context ctx) {
        long now = System.currentTimeMillis();
        Ev next = null;
        for (Ev e : events()) {
            if (e.t > now) {
                next = e;
                break;
            }
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(ctx);
        if (next == null) {
            am.cancel(pi);
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.t, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.t, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, next.t, pi);
            }
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, next.t, pi);
        }
    }

    /** အချိန်ရောက်ပြီးသား notification တွေကို ပြမယ် (ဖုန်းပိတ်ထားလို့ နောက်ကျရင်လည်း ၁၂ နာရီအတွင်းဆိုရင် ပြမယ်) */
    static void fireDue(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("surprise_notif", Context.MODE_PRIVATE);
        long last = sp.getLong("last", 0L);
        long now = System.currentTimeMillis();
        List<Ev> all = events();
        for (int i = 0; i < all.size(); i++) {
            Ev e = all.get(i);
            if (e.t <= now && e.t > last) {
                if (now - e.t < 12L * 60L * 60L * 1000L) {
                    show(ctx, e.title, e.text, 1000 + i);
                }
                last = e.t;
            }
        }
        sp.edit().putLong("last", last).apply();
    }

    static void show(Context ctx, String title, String text, int id) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "Surprise", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(ctx, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(ctx, CH);
        } else {
            b = new Notification.Builder(ctx);
            b.setPriority(Notification.PRIORITY_HIGH);
            b.setDefaults(Notification.DEFAULT_ALL);
        }
        b.setSmallIcon(R.drawable.ic_notif);
        b.setContentTitle(title);
        b.setContentText(text);
        b.setStyle(new Notification.BigTextStyle().bigText(text));
        b.setContentIntent(pi);
        b.setAutoCancel(true);
        nm.notify(id, b.build());
    }
}

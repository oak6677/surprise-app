package com.surprise.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** ဖုန်းပြန်ဖွင့်တဲ့အခါ / app update လုပ်တဲ့အခါ alarm ကို ပြန်ချိန်ပေးမယ် */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Notifier.fireDue(context);
        Notifier.scheduleNext(context);
    }
}

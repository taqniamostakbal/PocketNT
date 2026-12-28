package com.pocketnt.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Task Scheduler, stage 1: an alarm the user set in Start opens the chosen Windows program. */
public final class ScheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent i) {
        String program = i.getStringExtra("program");
        if (program == null) return;
        Intent go = ProgramActivity.starter(ctx, program)
                .putExtra(ProgramActivity.TARGET, i.getStringExtra("target"))
                .putExtra(ProgramActivity.NAME, i.getStringExtra("name"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(go);
    }
}

package com.pocketnt.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * Kept only so old shortcuts still land somewhere: there is no separate
 * download screen any more. Downloads live at the top of the one PocketNT
 * interface, above the store, in StoreActivity.
 */
public final class DownloadCenterActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent one = new Intent(this, StoreActivity.class);
        one.putExtra("section", "downloads");
        startActivity(one);
        finish();
    }
}

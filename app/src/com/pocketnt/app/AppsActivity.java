package com.pocketnt.app;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.net.Uri;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.widget.Toast;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Start, as an app of Android: the programs of Windows, with those pinned there first. A tap opens one in an Android
 * window, and starts Windows for it if need be, without the desktop; a long press puts it on the home screen.
 */
public final class AppsActivity extends Activity {
    private static final int CELL = 84, WIDEST = 640;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<WindowsApps.App> all = new ArrayList<>();
    /** What the list shows: the title of a part (Integer), a letter (String), some pinned ones (List), or a program. */
    private final List<Object> rows = new ArrayList<>();
    private EditText search;
    private ListView list;
    private LinearLayout nothing;
    private View power;
    private int back, card, line, ink, faint;  // colours
    private int columns = 4;
    private long read = -1;  // which list is shown: when its file was written
    private boolean reading;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Session.get(this).kernel.installed()) {  // the setup is there
            toDesktop();
            finish();
            return;
        }
        boolean dark = true;  // PocketNT's own dark violet identity, day and night
        back = dark ? 0xFF121E2E : 0xFFFFFFFF;
        card = dark ? 0xFF172334 : 0xF2FFFFFF;
        line = dark ? 0xFF1677FF : 0xFF2A3A4F;
        ink = dark ? 0xFFFFFFFF : 0xFF121E2E;
        faint = dark ? 0xFFB8B8B8 : 0xFF5B6068;
        getWindow().setDecorFitsSystemWindows(false);
Ui.bars(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFocusableInTouchMode(true);  // instead of the search: the keyboard would come

        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), 0, dp(14), 0);
        box.setBackground(round(card, 20, line));
        box.addView(symbol(R.drawable.ic_search, faint), new LinearLayout.LayoutParams(dp(18), dp(18)));
        search = new EditText(this);
        search.setHint(R.string.apps_search);
        search.setTextColor(ink);
        search.setHintTextColor(faint);
        search.setTextSize(14);
        search.setTypeface(getResources().getFont(R.font.cairo));
        search.setBackground(null);
        search.setSingleLine();
        search.setPadding(dp(10), 0, 0, 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                fill();
                list.setSelection(0);
            }
        });
        box.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(40));
        bp.setMargins(dp(20), dp(20), dp(20), dp(8));
        page.addView(box, bp);

        FrameLayout middle = new FrameLayout(this);
        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(new ColorDrawable(0));
        list.setPadding(dp(12), 0, dp(12), dp(12));
        list.setClipToPadding(false);
        list.setVerticalScrollBarEnabled(true);
        list.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        list.setScrollbarFadingEnabled(false);
        list.setAdapter(programs);
        list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int fit = Math.max(3, Math.min(7, (r - l - dp(24)) / dp(CELL)));
            if (fit == columns) return;
            columns = fit;
            main.post(this::fill);
        });
        middle.addView(list, new FrameLayout.LayoutParams(-1, -1));
        nothing = new LinearLayout(this);
        nothing.setOrientation(LinearLayout.VERTICAL);
        nothing.setGravity(Gravity.CENTER);
        nothing.setPadding(dp(24), dp(24), dp(24), dp(24));
        TextView why = text(15, ink);
        why.setText(R.string.apps_none);
        why.setGravity(Gravity.CENTER);
        nothing.addView(why);
        Button open = new Button(this);
        open.setText(R.string.ready_open);
        open.setOnClickListener(v -> toDesktop());
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-2, -2);
        op.topMargin = dp(16);
        nothing.addView(open, op);
        nothing.setVisibility(View.GONE);
        middle.addView(nothing, new FrameLayout.LayoutParams(-1, -1));
        page.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));

        View edge = new View(this);
        edge.setBackgroundColor(line);
        page.addView(edge, new LinearLayout.LayoutParams(-1, Math.max(1, dp(1) / 2)));
        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(dp(20), dp(6), dp(20), dp(6));
        LinearLayout desktop = new LinearLayout(this);
        desktop.setGravity(Gravity.CENTER_VERTICAL);
        desktop.setPadding(dp(12), 0, dp(12), 0);
        desktop.setBackground(touched());
        desktop.addView(symbol(R.drawable.ic_desktop, ink), new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView to = text(13, ink);
        to.setText(R.string.apps_desktop);
        to.setPadding(dp(10), 0, 0, 0);
        desktop.addView(to);
        desktop.setOnClickListener(v -> toDesktop());
        foot.addView(desktop, new LinearLayout.LayoutParams(-2, dp(44)));
        foot.addView(chip(R.string.store_title, v -> startActivity(new Intent(this, StoreActivity.class).putExtra("section", "store"))));
        foot.addView(chip(R.string.apps_print, v -> pickPrint()));
        foot.addView(chip(netOff() ? R.string.apps_net_off : R.string.apps_net_on, v -> toggleNet()));
        foot.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        ImageView off = symbol(R.drawable.ic_power, ink);
        off.setPadding(dp(12), dp(12), dp(12), dp(12));
        off.setBackground(touched());
        off.setContentDescription(getString(R.string.turn_off));
        off.setOnClickListener(v -> askToTurnOff());
        power = off;
        foot.addView(off, new LinearLayout.LayoutParams(dp(44), dp(44)));
        page.addView(foot, new LinearLayout.LayoutParams(-1, -2));

        // On a wide screen it stays as narrow as Start is.
        FrameLayout whole = new FrameLayout(this);
        GradientDrawable wholeBg = Ui.ground();
        whole.setBackground(wholeBg);
        int width = getResources().getConfiguration().screenWidthDp > WIDEST ? dp(WIDEST) : -1;
        whole.addView(page, new FrameLayout.LayoutParams(width, -1, Gravity.CENTER_HORIZONTAL));
        whole.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(whole);
        page.setAlpha(0f); page.setTranslationY(dp(22)); page.setScaleX(0.98f); page.setScaleY(0.98f);
        page.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        Older.colourBars(getWindow(), dark);
        page.requestFocus();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (search == null) return;
        Session.get(this).listPrograms();  // something may have been installed
        look.run();
    }

    @Override
    protected void onStop() {
        super.onStop();
        main.removeCallbacks(look);
    }

    /** Windows writes the list when it gets to it. */
    private final Runnable look = new Runnable() {
        @Override
        public void run() {
            main.postDelayed(this, 1000);
            power.setVisibility(Session.get(AppsActivity.this).running() ? View.VISIBLE : View.INVISIBLE);
            File f = WindowsApps.file(AppsActivity.this);
            long written = f.lastModified();  // 0 when there is none
            if (written == read || reading) return;
            reading = true;
            new Thread(() -> {
                List<WindowsApps.App> now = WindowsApps.read(f);
                main.post(() -> {
                    reading = false;
                    read = written;
                    all.clear();
                    all.addAll(now);
                    nothing.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
                    ((View) search.getParent()).setVisibility(all.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                    fill();
                });
            }, "pocketnt-apps").start();
        }
    };

    // ---- The list ----

    private void fill() {
        String want = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        rows.clear();
        if (!want.isEmpty()) {
            for (WindowsApps.App a : all) {
                String file = a.target.substring(a.target.lastIndexOf('\\') + 1);
                if ((a.name + " " + file).toLowerCase(Locale.ROOT).contains(want)) rows.add(a);
            }
            programs.notifyDataSetChanged();
            return;
        }
        List<WindowsApps.App> pinned = new ArrayList<>();
        for (WindowsApps.App a : all) if (a.pinned > 0) pinned.add(a);
        pinned.sort(Comparator.comparingInt(a -> a.pinned));
        if (!pinned.isEmpty()) rows.add(R.string.apps_pinned);
        for (int i = 0; i < pinned.size(); i += columns) rows.add(pinned.subList(i, Math.min(pinned.size(), i + columns)));
        if (!all.isEmpty()) rows.add(R.string.apps_all);
        String last = "";
        for (WindowsApps.App a : all) {
            String letter = letter(a.name);
            if (!letter.equals(last)) rows.add(last = letter);
            rows.add(a);
        }
        programs.notifyDataSetChanged();
    }

    /** What a program is listed under: a letter without its accent, or # for all that is not Latin. */
    private static String letter(String name) {
        String s = Normalizer.normalize(name.trim(), Normalizer.Form.NFD).toUpperCase(Locale.ROOT);
        return !s.isEmpty() && s.charAt(0) >= 'A' && s.charAt(0) <= 'Z' ? s.substring(0, 1) : "#";
    }

    private final BaseAdapter programs = new BaseAdapter() {
        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Object getItem(int at) {
            return rows.get(at);
        }

        @Override
        public long getItemId(int at) {
            return at;
        }

        @Override
        public boolean isEnabled(int at) {
            return false;  // the programs take the touches themselves: a row can have several
        }

        @Override
        public View getView(int at, View old, ViewGroup parent) {
            Object row = rows.get(at);
            if (row instanceof WindowsApps.App) return wide((WindowsApps.App) row);
            if (row instanceof List) {
                LinearLayout some = new LinearLayout(AppsActivity.this);
                for (Object a : (List<?>) row) some.addView(cell((WindowsApps.App) a), new LinearLayout.LayoutParams(0, -2, 1));
                for (int i = ((List<?>) row).size(); i < columns; i++) some.addView(new View(AppsActivity.this), new LinearLayout.LayoutParams(0, 1, 1));
                return some;
            }
            boolean part = row instanceof Integer;
            TextView t = text(part ? 15 : 13, ink);
            if (part) t.setText((Integer) row);
            else t.setText((String) row);
            t.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
            t.setPadding(dp(12), dp(part ? 16 : 10), dp(12), dp(6));
            return t;
        }
    };

    private View cell(WindowsApps.App a) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        v.setPadding(dp(2), dp(12), dp(2), dp(8));
        v.addView(icon(a), new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView t = text(12, ink);
        t.setText(a.name);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setLines(2);
        t.setPadding(0, dp(6), 0, 0);
        v.addView(t, new LinearLayout.LayoutParams(-1, -2));
        return program(v, a);
    }

    private View wide(WindowsApps.App a) {
        LinearLayout v = new LinearLayout(this);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(12), 0, dp(12), 0);
        v.setMinimumHeight(dp(48));
        v.addView(icon(a), new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView t = text(14, ink);
        t.setText(a.name);
        t.setSingleLine();
        t.setPadding(dp(14), 0, 0, 0);
        v.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return program(v, a);
    }

    private View program(View v, WindowsApps.App a) {
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xE622262E, 0xD914171C, 0xCC141A20});
        glass.setCornerRadius(dp(20)); glass.setStroke(dp(1), 0xFF2A3A4F);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x331677FF), glass, glass));
        v.setElevation(dp(3));
        v.setOnTouchListener((x, e) -> { if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) x.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).start(); else if (e.getAction() == android.view.MotionEvent.ACTION_UP || e.getAction() == android.view.MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(240).setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start(); return false; });
        v.setOnClickListener(x -> startActivity(ProgramActivity.starter(this, a)));
        v.setOnLongClickListener(x -> {
            new AlertDialog.Builder(this).setTitle(a.name)
                    .setItems(new CharSequence[] {getString(R.string.apps_open), getString(R.string.apps_pin),
                            getString(R.string.apps_schedule_15), getString(R.string.apps_schedule_60),
                            getString(R.string.apps_schedule_daily),
                            getString(netBlocked(a) ? R.string.apps_net_allow : R.string.apps_net_block)}, (d, w) -> {
                        if (w == 0) startActivity(ProgramActivity.starter(this, a));
                        else if (w == 1) ProgramActivity.pin(this, a.path, a.name, a.icon, ProgramActivity.starter(this, a));
                        else if (w == 2 || w == 3) schedule(a, w == 2 ? 15 : 60);
                        else if (w == 4) scheduleDaily(a);
                        else toggleNetBlock(a);
                    }).show();
            return true;
        });
        return v;
    }

    private ImageView icon(WindowsApps.App a) {
        ImageView i = new ImageView(this);
        if (a.icon != null) i.setImageBitmap(a.icon);
        else i.setImageResource(R.drawable.ic_launcher);
        return i;
    }

    // ---- What else is there ----

    private TextView chip(int label, View.OnClickListener go) {
        TextView t = text(13, ink);
        t.setText(label);
        t.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xE622262E, 0xD914171C, 0xCC141A20});
        g.setCornerRadius(dp(22)); g.setStroke(dp(1), 0xFF2A3A4F);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x331677FF), g, g));
        t.setOnClickListener(go);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMarginStart(dp(8));
        t.setLayoutParams(p);
        return t;
    }

    private boolean netOff() { return getSharedPreferences("app", 0).getBoolean("net_off", false); }

    /** Firewall stage 2: one program blocked by its exe name; the kernel reads POCKETNT_NET_BLOCK. */
    private String exeName(WindowsApps.App a) {
        String p = a.target != null && !a.target.isEmpty() ? a.target : a.path;
        int slash = Math.max(p.lastIndexOf('\\'), p.lastIndexOf('/'));
        return (slash >= 0 ? p.substring(slash + 1) : p).toLowerCase(java.util.Locale.ROOT);
    }

    private boolean netBlocked(WindowsApps.App a) {
        String all = getSharedPreferences("app", 0).getString("net_block", "");
        for (String one : all.split(",")) if (one.trim().equals(exeName(a))) return true;
        return false;
    }

    private void toggleNetBlock(WindowsApps.App a) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        for (String one : getSharedPreferences("app", 0).getString("net_block", "").split(","))
            if (!one.trim().isEmpty()) set.add(one.trim());
        boolean block = !set.remove(exeName(a));
        if (block) set.add(exeName(a));
        getSharedPreferences("app", 0).edit().putString("net_block", String.join(",", set)).commit();
        Toast.makeText(this, getString(block ? R.string.apps_net_blocked_note : R.string.apps_net_allowed_note, a.name),
                Toast.LENGTH_LONG).show();
    }

    /** Task Scheduler stage 2: the same program every day at this time, through Android's alarm. */
    private void scheduleDaily(WindowsApps.App a) {
        Intent i = new Intent(this, ScheduleReceiver.class)
                .putExtra("program", "pntshell.exe\tstart\t" + a.path)
                .putExtra("target", a.target).putExtra("name", a.name);
        PendingIntent pi = PendingIntent.getBroadcast(this, (a.path + "daily").hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = getSystemService(AlarmManager.class);
        if (am != null) am.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + AlarmManager.INTERVAL_DAY, AlarmManager.INTERVAL_DAY, pi);
        Toast.makeText(this, getString(R.string.apps_scheduled_daily, a.name), Toast.LENGTH_LONG).show();
    }

    /** Firewall stage 1: the kernel refuses outbound connections at the next Windows start. */
    private void toggleNet() {
        boolean off = !netOff();
        getSharedPreferences("app", 0).edit().putBoolean("net_off", off).commit();
        Toast.makeText(this, off ? R.string.apps_net_off_note : R.string.apps_net_on_note, Toast.LENGTH_LONG).show();
        recreate();
    }

    /** Printing stage 1: a PDF, picture or text file goes to Android's print service. */
    private void pickPrint() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[] {"application/pdf", "image/*", "text/plain"});
        startActivityForResult(i, 41);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 41 || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String type = getContentResolver().getType(uri);
        PrintManager pm = getSystemService(PrintManager.class);
        if (pm == null) return;
        pm.print(getString(R.string.apps_print), new PrintDocumentAdapter() {
            @Override public void onLayout(PrintAttributes old, PrintAttributes now, CancellationSignal c,
                    LayoutResultCallback cb, Bundle extras) {
                cb.onLayoutFinished(new PrintDocumentInfo.Builder("PocketNT")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(), true);
            }
            @Override public void onWrite(PageRange[] pages, ParcelFileDescriptor out, CancellationSignal c,
                    WriteResultCallback cb) {
                try (java.io.InputStream in = getContentResolver().openInputStream(uri);
                     java.io.OutputStream os = new java.io.FileOutputStream(out.getFileDescriptor())) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                    cb.onWriteFinished(new PageRange[] {PageRange.ALL_PAGES});
                } catch (Exception e) { cb.onWriteFailed(String.valueOf(e.getMessage())); }
            }
        }, new PrintAttributes.Builder().build());
        if (type != null && !type.equals("application/pdf"))
            Toast.makeText(this, R.string.apps_print_note, Toast.LENGTH_LONG).show();
    }

    /** Task Scheduler stage 1: Android's alarm opens the program later, even if Start is closed. */
    private void schedule(WindowsApps.App a, int minutes) {
        Intent i = new Intent(this, ScheduleReceiver.class)
                .putExtra("program", "pntshell.exe\tstart\t" + a.path)
                .putExtra("target", a.target).putExtra("name", a.name);
        PendingIntent pi = PendingIntent.getBroadcast(this, (a.path + minutes).hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = getSystemService(AlarmManager.class);
        if (am != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + minutes * 60000L, pi);
        Toast.makeText(this, getString(R.string.apps_scheduled, a.name, minutes), Toast.LENGTH_LONG).show();
    }

    private void toDesktop() {
        startActivity(new Intent(this, MainActivity.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void askToTurnOff() {
        new AlertDialog.Builder(this).setMessage(R.string.apps_off)
                .setPositiveButton(R.string.turn_off, (d, w) -> Session.get(this).stop())
                .setNegativeButton(R.string.cancel, null).show();
    }

    private TextView text(int sp, int color) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.cairo));
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private ImageView symbol(int what, int color) {
        ImageView i = new ImageView(this);
        i.setImageResource(what);
        i.setImageTintList(ColorStateList.valueOf(color));
        return i;
    }

    private GradientDrawable round(int color, int corner, int border) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(corner));
        if (border != 0) d.setStroke(Math.max(1, dp(1) / 2), border);
        return d;
    }

    private RippleDrawable touched() {
        return new RippleDrawable(ColorStateList.valueOf(ink & 0xFFFFFF | 0x22000000), null, round(0xFFFFFFFF, 6, 0));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

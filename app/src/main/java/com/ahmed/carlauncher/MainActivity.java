package com.ahmed.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements LocationListener {
    private SharedPreferences prefs;
    private FrameLayout root;
    private LinearLayout homeView, drawerView, brightView;
    private TextView clockTv, dateTv, speedTv, themeBtn;
    private final Handler handler = new Handler();
    private View dimOverlay;
    private WindowManager wm;
    private boolean dark;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateClock();
            boolean shouldDark = isDarkNow();
            if (shouldDark != dark) { dark = shouldDark; buildUi(); }
            handler.postDelayed(this, 10000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        dark = isDarkNow();
        buildUi();
        startGps();
        applyDim(prefs.getInt("dim", 0));
        handler.post(ticker);
    }

    @Override protected void onResume() {
        super.onResume();
        dark = isDarkNow();
        buildUi();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (drawerView.getVisibility() == View.VISIBLE || brightView.getVisibility() == View.VISIBLE) {
            drawerView.setVisibility(View.GONE);
            brightView.setVisibility(View.GONE);
            homeView.setVisibility(View.VISIBLE);
        }
    }

    private boolean isDarkNow() {
        int mode = prefs.getInt("themeMode", 0); // 0 auto, 1 light, 2 dark
        if (mode == 1) return false;
        if (mode == 2) return true;
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h < 6 || h >= 18;
    }

    private int bg() { return dark ? Color.rgb(10, 14, 24) : Color.rgb(240, 244, 248); }
    private int card() { return dark ? Color.argb(200, 26, 34, 52) : Color.argb(220, 255, 255, 255); }
    private int fg() { return dark ? Color.WHITE : Color.rgb(20, 28, 40); }
    private int sub() { return dark ? Color.rgb(170, 185, 205) : Color.rgb(90, 105, 125); }
    private int accent() { return Color.rgb(255, 140, 0); }

    private GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(r);
        return g;
    }

    private TextView text(String t, float size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(t); tv.setTextSize(size); tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private void buildUi() {
        root = new FrameLayout(this);
        GradientDrawable bgd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{Color.rgb(8, 12, 22), Color.rgb(20, 30, 52), Color.rgb(45, 30, 18)}
                     : new int[]{Color.rgb(235, 242, 250), Color.rgb(250, 244, 232), Color.rgb(255, 236, 210)});
        root.setBackground(bgd);
        homeView = buildHome();
        drawerView = buildDrawer();
        brightView = buildBrightness();
        drawerView.setVisibility(View.GONE);
        brightView.setVisibility(View.GONE);
        root.addView(homeView);
        root.addView(drawerView);
        root.addView(brightView);
        setContentView(root);
        updateClock();
    }

    private LinearLayout buildHome() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(30, 22, 30, 12);

        LinearLayout main = new LinearLayout(this);
        // لوحة البطل: ساعة وسرعة
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER);
        GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{Color.rgb(18, 28, 52), Color.rgb(52, 32, 16)}
                     : new int[]{Color.rgb(255, 255, 255), Color.rgb(255, 238, 214)});
        heroBg.setCornerRadius(36);
        hero.setBackground(heroBg);
        hero.setElevation(10);
        hero.setPadding(30, 20, 30, 20);
        clockTv = text("--:--", 76, fg(), true);
        clockTv.setGravity(Gravity.CENTER);
        dateTv = text("", 20, sub(), false);
        dateTv.setGravity(Gravity.CENTER);
        hero.addView(clockTv);
        hero.addView(dateTv);
        LinearLayout speedRow = new LinearLayout(this);
        speedRow.setGravity(Gravity.CENTER);
        speedRow.setPadding(0, 12, 0, 0);
        speedTv = text("0", 64, accent(), true);
        speedRow.addView(speedTv);
        TextView unit = text(" كم/س", 20, sub(), true);
        speedRow.addView(unit);
        hero.addView(speedRow);
        hero.addView(text("سرعة GPS", 14, sub(), false));
        main.addView(hero, new LinearLayout.LayoutParams(0, -1, 1.05f));

        // يمين: اختصارات + وسائط
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(22, 0, 0, 0);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String[][] shortcuts = {
                {"com.google.android.apps.maps", "الخرائط"},
                {"com.google.android.youtube", "يوتيوب"},
                {"com.whatsapp", "واتساب"},
                {"com.android.chrome", "كروم"},
                {"com.android.settings", "الإعدادات"},
                {"", "كل التطبيقات"}};
        for (String[] sc : shortcuts) grid.addView(shortcutCell(sc[0], sc[1]));
        right.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout media = new LinearLayout(this);
        media.setGravity(Gravity.CENTER_VERTICAL);
        media.setBackground(round(card(), 30));
        media.setElevation(8);
        media.setPadding(26, 12, 26, 12);
        TextView mt = text("الوسائط", 19, fg(), true);
        media.addView(mt, new LinearLayout.LayoutParams(0, -2, 1));
        media.addView(mediaBtn("⏮", KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        media.addView(mediaBtn("⏯", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        media.addView(mediaBtn("⏭", KeyEvent.KEYCODE_MEDIA_NEXT));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = 14;
        media.setLayoutParams(mp);
        right.addView(media);
        main.addView(right, new LinearLayout.LayoutParams(0, -1, 1.6f));
        col.addView(main, new LinearLayout.LayoutParams(-1, 0, 1));

        // شريط سفلي: إعدادات سريعة
        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(0, 16, 0, 0);
        themeBtn = dockBtn(themeLabel(), v -> {
            int m = (prefs.getInt("themeMode", 0) + 1) % 3;
            prefs.edit().putInt("themeMode", m).apply();
            dark = isDarkNow(); buildUi();
            Toast.makeText(this, themeLabel(), Toast.LENGTH_SHORT).show();
        });
        dock.addView(themeBtn);
        dock.addView(dockBtn("☀ السطوع والتعتيم", v -> show(brightView)));
        dock.addView(dockBtn("واي فاي", v -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS))));
        dock.addView(dockBtn("بلوتوث", v -> startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));
        dock.addView(dockBtn("الحقوق محفوظة أبوتركي", null));
        col.addView(dock);
        return col;
    }

    private TextView mediaBtn(String label, int key) {
        TextView b = text(label, 30, accent(), true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(26, 6, 26, 6);
        b.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) {
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
            }
        });
        return b;
    }

    private TextView dockBtn(String label, View.OnClickListener click) {
        TextView b = text(label, 17, fg(), true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(round(card(), 26));
        b.setElevation(6);
        b.setPadding(30, 16, 30, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(7, 0, 7, 0);
        b.setLayoutParams(lp);
        if (click != null) b.setOnClickListener(click);
        return b;
    }

    private String themeLabel() {
        int m = prefs.getInt("themeMode", 0);
        return m == 0 ? "◐ تلقائي" : (m == 1 ? "☀ نهاري" : "☾ ليلي");
    }

    private View shortcutCell(String pkg, String label) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(round(card(), 28));
        cell.setPadding(10, 22, 10, 18);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0; lp.height = -2;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(8, 8, 8, 8);
        cell.setLayoutParams(lp);
        ImageView iv = new ImageView(this);
        iv.setLayoutParams(new LinearLayout.LayoutParams(84, 84));
        if (!pkg.isEmpty()) {
            try { iv.setImageDrawable(getPackageManager().getApplicationIcon(pkg)); }
            catch (Exception e) { iv.setImageResource(android.R.drawable.sym_def_app_icon); }
        } else {
            iv.setImageResource(android.R.drawable.ic_dialog_dialer);
        }
        TextView tv = text(label, 18, fg(), true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 10, 0, 0);
        cell.addView(iv);
        cell.addView(tv);
        cell.setOnClickListener(v -> {
            if (pkg.isEmpty()) { show(drawerView); return; }
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) startActivity(i);
            else Toast.makeText(this, "التطبيق غير مثبت", Toast.LENGTH_SHORT).show();
        });
        return cell;
    }

    private LinearLayout buildDrawer() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(36, 24, 36, 16);
        col.setBackgroundColor(bg());
        LinearLayout head = new LinearLayout(this);
        TextView t = text("كل التطبيقات", 30, fg(), true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("✕ إغلاق", 18, accent(), true);
        close.setOnClickListener(v -> show(homeView));
        head.addView(close);
        col.addView(head);
        ScrollView sv = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(6);
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(main, 0);
        Collections.sort(apps, (a, b) -> a.loadLabel(getPackageManager()).toString()
                .compareToIgnoreCase(b.loadLabel(getPackageManager()).toString()));
        for (ResolveInfo ri : apps) {
            if (ri.activityInfo.packageName.equals(getPackageName())) continue;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(8, 18, 8, 14);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0; lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            cell.setLayoutParams(lp);
            ImageView iv = new ImageView(this);
            iv.setLayoutParams(new LinearLayout.LayoutParams(76, 76));
            iv.setImageDrawable(ri.loadIcon(getPackageManager()));
            TextView tv = text(ri.loadLabel(getPackageManager()).toString(), 15, fg(), false);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            tv.setPadding(0, 8, 0, 0);
            cell.addView(iv); cell.addView(tv);
            cell.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_MAIN);
                i.setClassName(ri.activityInfo.packageName, ri.activityInfo.name);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            });
            grid.addView(cell);
        }
        sv.addView(grid);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    private LinearLayout buildBrightness() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(48, 28, 48, 20);
        col.setBackgroundColor(bg());
        LinearLayout head = new LinearLayout(this);
        head.addView(text("السطوع والتعتيم الليلي", 30, fg(), true),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("✕ إغلاق", 18, accent(), true);
        close.setOnClickListener(v -> show(homeView));
        head.addView(close);
        col.addView(head);

        col.addView(text("سطوع الشاشة الأساسي", 20, fg(), true));
        SeekBar sys = new SeekBar(this);
        sys.setMax(255);
        int cur = 128;
        try { cur = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS); }
        catch (Exception ignored) { }
        sys.setProgress(cur);
        sys.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(MainActivity.this)) {
                    Toast.makeText(MainActivity.this, "اسمح بتعديل إعدادات النظام أولاً", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:" + getPackageName())));
                    return;
                }
                Settings.System.putInt(getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(1, p));
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        col.addView(sys);

        TextView dimLabel = text("تعتيم إضافي فوق اللانشر الحالي (لليل)", 20, fg(), true);
        dimLabel.setPadding(0, 30, 0, 0);
        col.addView(dimLabel);
        col.addView(text("يخفف الإضاءة أكثر من أقل سطوع في الشاشة، حتى 90٪", 15, sub(), false));
        SeekBar dim = new SeekBar(this);
        dim.setMax(90);
        dim.setProgress(prefs.getInt("dim", 0));
        dim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                prefs.edit().putInt("dim", p).apply();
                applyDim(p);
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        col.addView(dim);

        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, 26, 0, 0);
        Button night = new Button(this);
        night.setText("وضع ليلي معتم (تعتيم 70٪)");
        night.setOnClickListener(v -> {
            prefs.edit().putInt("dim", 70).putInt("themeMode", 2).apply();
            applyDim(70); dark = true; buildUi(); show(brightView);
        });
        Button off = new Button(this);
        off.setText("إلغاء التعتيم");
        off.setOnClickListener(v -> {
            prefs.edit().putInt("dim", 0).apply();
            applyDim(0); buildUi(); show(brightView);
        });
        row.addView(night); row.addView(off);
        col.addView(row);
        return col;
    }

    private void applyDim(int percent) {
        if (percent <= 0) {
            if (dimOverlay != null) { try { wm.removeView(dimOverlay); } catch (Exception ignored) { } dimOverlay = null; }
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "اسمح بالظهور فوق التطبيقات للتعتيم الإضافي", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        if (dimOverlay == null) {
            dimOverlay = new View(this);
            int type = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    type, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            try { wm.addView(dimOverlay, lp); } catch (Exception e) { dimOverlay = null; return; }
        }
        dimOverlay.setBackgroundColor(Color.argb((int) (percent * 2.55), 0, 0, 0));
    }

    private void show(View v) {
        homeView.setVisibility(v == homeView ? View.VISIBLE : View.GONE);
        drawerView.setVisibility(v == drawerView ? View.VISIBLE : View.GONE);
        brightView.setVisibility(v == brightView ? View.VISIBLE : View.GONE);
    }

    private void updateClock() {
        if (clockTv == null) return;
        Calendar c = Calendar.getInstance();
        clockTv.setText(new SimpleDateFormat("h:mm", Locale.US).format(c.getTime())
                + (c.get(Calendar.AM_PM) == Calendar.AM ? " ص" : " م"));
        dateTv.setText(new SimpleDateFormat("EEEE d MMMM yyyy", new Locale("ar")).format(c.getTime()));
    }

    private void startGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm != null) {
            try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this); }
            catch (Exception ignored) { }
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == 1) startGps();
    }

    @Override public void onLocationChanged(Location loc) {
        if (speedTv != null && loc.hasSpeed())
            speedTv.setText(String.valueOf(Math.round(loc.getSpeed() * 3.6f)));
    }
    @Override public void onStatusChanged(String p, int s, Bundle e) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }
}

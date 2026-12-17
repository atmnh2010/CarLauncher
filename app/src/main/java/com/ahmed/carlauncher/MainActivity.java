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
        col.setPadding(36, 24, 36, 16);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout clockCol = new LinearLayout(this);
        clockCol.setOrientation(LinearLayout.VERTICAL);
        clockTv = text("--:--", 64, fg(), true);
        dateTv = text("", 20, sub(), false);
        clockCol.addView(clockTv);
        clockCol.addView(dateTv);
        top.addView(clockCol, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout speedCard = new LinearLayout(this);
        speedCard.setOrientation(LinearLayout.VERTICAL);
        speedCard.setGravity(Gravity.CENTER);
        speedCard.setBackground(round(card(), 28));
        speedCard.setPadding(36, 14, 36, 14);
        speedTv = text("0", 56, accent(), true);
        speedTv.setGravity(Gravity.CENTER);
        TextView unit = text("كم/س", 16, sub(), false);
        unit.setGravity(Gravity.CENTER);
        speedCard.addView(speedTv);
        speedCard.addView(unit);
        top.addView(speedCard);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.VERTICAL);
        btns.setPadding(24, 0, 0, 0);
        themeBtn = text(themeLabel(), 17, fg(), true);
        themeBtn.setGravity(Gravity.CENTER);
        themeBtn.setBackground(round(card(), 24));
        themeBtn.setPadding(28, 16, 28, 16);
        themeBtn.setOnClickListener(v -> {
            int m = (prefs.getInt("themeMode", 0) + 1) % 3;
            prefs.edit().putInt("themeMode", m).apply();
            dark = isDarkNow();
            buildUi();
            Toast.makeText(this, themeLabel(), Toast.LENGTH_SHORT).show();
        });
        TextView brightBtn = text("☀ السطوع", 17, fg(), true);
        brightBtn.setGravity(Gravity.CENTER);
        brightBtn.setBackground(round(card(), 24));
        brightBtn.setPadding(28, 16, 28, 16);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.topMargin = 14;
        brightBtn.setLayoutParams(bp);
        brightBtn.setOnClickListener(v -> show(brightView));
        btns.addView(themeBtn);
        btns.addView(brightBtn);
        top.addView(btns);
        col.addView(top);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(6);
        grid.setPadding(0, 26, 0, 0);
        String[][] shortcuts = {
                {"com.google.android.apps.maps", "الخرائط"},
                {"com.google.android.youtube", "يوتيوب"},
                {"com.whatsapp", "واتساب"},
                {"com.android.chrome", "كروم"},
                {"com.android.settings", "الإعدادات"},
                {"", "كل التطبيقات"}};
        for (String[] sc : shortcuts) {
            grid.addView(shortcutCell(sc[0], sc[1]));
        }
        col.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView footer = text("الحقوق محفوظة أبوتركي", 14, sub(), false);
        footer.setGravity(Gravity.CENTER);
        col.addView(footer);
        return col;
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

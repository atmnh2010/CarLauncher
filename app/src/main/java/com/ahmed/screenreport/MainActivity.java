package com.ahmed.screenreport;

import android.app.Activity;
import android.app.ActivityManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Point;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private String report = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        report = buildReport();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        TextView title = new TextView(this);
        title.setText("تقرير شاشة السيارة");
        title.setTextSize(26);
        root.addView(title);
        TextView sub = new TextView(this);
        sub.setText("انسخ التقرير وارسله لزين عشان يبني اللانشر على مقاس شاشتك بالضبط.\nالحقوق محفوظة أبوتركي");
        sub.setTextSize(15);
        root.addView(sub);
        LinearLayout row = new LinearLayout(this);
        Button copy = new Button(this); copy.setText("نسخ التقرير");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("report", report));
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        });
        Button share = new Button(this); share.setText("مشاركة التقرير");
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, report);
            startActivity(Intent.createChooser(i, "مشاركة التقرير"));
        });
        row.addView(copy); row.addView(share);
        root.addView(row);
        ScrollView sv = new ScrollView(this);
        TextView tv = new TextView(this);
        tv.setText(report);
        tv.setTextSize(14);
        tv.setTextIsSelectable(true);
        sv.addView(tv);
        root.addView(sv);
        setContentView(root);
    }

    private String yn(boolean v) { return v ? "نعم" : "لا"; }

    private String buildReport() {
        StringBuilder s = new StringBuilder();
        s.append("=== تقرير شاشة السيارة ===\n");
        DisplayMetrics dm = getResources().getDisplayMetrics();
        Display display = getWindowManager().getDefaultDisplay();
        Point real = new Point();
        display.getRealSize(real);
        float diagIn = (float) Math.sqrt(Math.pow(real.x / dm.xdpi, 2) + Math.pow(real.y / dm.ydpi, 2));
        s.append("\n[الشاشة]\n");
        s.append("الدقة الحقيقية: ").append(real.x).append("x").append(real.y).append("\n");
        s.append("الدقة القابلة للاستخدام: ").append(dm.widthPixels).append("x").append(dm.heightPixels).append("\n");
        s.append(String.format(Locale.US, "الكثافة: %.2f (dpi %d) xdpi %.1f ydpi %.1f\n", dm.density, dm.densityDpi, dm.xdpi, dm.ydpi));
        s.append(String.format(Locale.US, "المقاس المحسوب: %.1f بوصة\n", diagIn));
        s.append(String.format(Locale.US, "معدل التحديث: %.0f هرتز\n", display.getRefreshRate()));
        s.append("الاتجاه الحالي: ").append(dm.widthPixels > dm.heightPixels ? "أفقي" : "عمودي").append("\n");
        s.append("حجم الخط: ").append(getResources().getConfiguration().fontScale).append("\n");
        s.append("أصغر عرض dp: ").append(getResources().getConfiguration().smallestScreenWidthDp).append("\n");

        s.append("\n[النظام والجهاز]\n");
        s.append("الشركة: ").append(Build.MANUFACTURER).append(" / ").append(Build.BRAND).append("\n");
        s.append("الموديل: ").append(Build.MODEL).append(" (").append(Build.DEVICE).append(")\n");
        s.append("المنتج: ").append(Build.PRODUCT).append("\n");
        s.append("أندرويد: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        s.append("رقم البناء: ").append(Build.DISPLAY).append("\n");
        s.append("المعالج: ").append(Build.HARDWARE).append(" / ").append(Build.BOARD).append("\n");
        s.append("المعماريات: ");
        for (String a : Build.SUPPORTED_ABIS) s.append(a).append(" ");
        s.append("\nعدد الأنوية: ").append(Runtime.getRuntime().availableProcessors()).append("\n");
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        s.append(String.format(Locale.US, "الرام: %.1f غيغا (متاح %.1f)\n", mi.totalMem / 1e9, mi.availMem / 1e9));
        try {
            StatFs st = new StatFs(Environment.getDataDirectory().getPath());
            s.append(String.format(Locale.US, "التخزين الداخلي: %.1f غيغا (متاح %.1f)\n",
                    st.getTotalBytes() / 1e9, st.getAvailableBytes() / 1e9));
        } catch (Exception ignored) { }
        File ext = getExternalFilesDir(null);
        s.append("تخزين خارجي/USB: ").append(ext != null ? ext.getAbsolutePath() : "لا").append("\n");

        PackageManager pm = getPackageManager();
        s.append("\n[القدرات]\n");
        s.append("لمس: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN))).append("\n");
        s.append("GPS: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS))).append("\n");
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm != null) s.append("مزودات الموقع: ").append(lm.getAllProviders()).append("\n");
        s.append("واي فاي: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_WIFI))).append("\n");
        s.append("بلوتوث: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)))
         .append(" / BLE: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE))).append("\n");
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        s.append("البلوتوث يعمل الآن: ").append(ba != null ? yn(ba.isEnabled()) : "لا يوجد").append("\n");
        s.append("كاميرا: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY))).append("\n");
        s.append("ميكروفون: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE))).append("\n");
        s.append("بيانات جوال: ").append(yn(pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY))).append("\n");
        ConnectivityManager cm2 = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm2 != null) {
            NetworkInfo ni = cm2.getActiveNetworkInfo();
            s.append("الاتصال الحالي: ").append(ni != null ? ni.getTypeName() + " متصل=" + ni.isConnected() : "لا يوجد").append("\n");
        }
        SensorManager sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sm != null) {
            List<Sensor> sensors = sm.getSensorList(Sensor.TYPE_ALL);
            s.append("الحساسات (").append(sensors.size()).append("): ");
            for (Sensor sen : sensors) s.append(sen.getName()).append("؛ ");
            s.append("\n");
        }
        s.append("وضع السيارة (UiMode): ").append(getResources().getConfiguration().uiMode & 0x0f).append("\n");
        s.append("اللغة: ").append(Locale.getDefault().toString()).append("\n");

        s.append("\n[اللانشر الحالي والتطبيقات]\n");
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo ri = pm.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri != null && ri.activityInfo != null)
            s.append("اللانشر الافتراضي: ").append(ri.activityInfo.packageName).append("\n");
        List<android.content.pm.ResolveInfo> homes = pm.queryIntentActivities(home, 0);
        s.append("لانشرات مثبتة: ");
        for (android.content.pm.ResolveInfo h : homes)
            if (h.activityInfo != null) s.append(h.activityInfo.packageName).append("؛ ");
        s.append("\n");
        String[] check = {"com.google.android.apps.maps", "com.waze", "com.spotify.music",
                "com.google.android.youtube", "com.whatsapp", "org.telegram.messenger",
                "com.android.chrome", "com.google.android.gm", "com.google.android.apps.photos"};
        for (String p : check) {
            boolean installed;
            try { pm.getPackageInfo(p, 0); installed = true; }
            catch (Exception e) { installed = false; }
            s.append(p).append(": ").append(yn(installed)).append("\n");
        }
        try {
            s.append("عدد التطبيقات المثبتة: ").append(pm.getInstalledApplications(0).size()).append("\n");
        } catch (Exception ignored) { }
        s.append("\n=== نهاية التقرير ===\n");
        return s.toString();
    }
}

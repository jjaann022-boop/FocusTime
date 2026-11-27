package com.example.focustime;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private boolean schoolTab = Store.isSchoolDay();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        root.removeAllViews();
        text("وقت التركيز", 26);
        text(Store.lockedNow(this) ? "🔒 هلأ وقت تركيز" : "🔓 هلأ التطبيقات مفتوحة", 18);

        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean on = enabled != null && enabled.contains(getPackageName() + "/");
        text(on ? "✅ خدمة القفل شغالة" : "⚠️ خدمة القفل مطفية، فعّلها من الزر", 16);
        if (!on) button("تفعيل خدمة القفل", () -> new AlertDialog.Builder(this)
                .setMessage(getString(R.string.service_info))
                .setPositiveButton("فتح الإعدادات", (d, w) ->
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("إلغاء", null).show());

        button("اختيار التطبيقات المقفولة (" + Store.blocked(this).size() + ")", this::pickApps);

        text("روتيني", 22);
        button(schoolTab ? "عرض: يوم مدرسة (اضغط للعطلة)" : "عرض: يوم عطلة (اضغط للمدرسة)", () -> {
            schoolTab = !schoolTab;
            draw();
        });

        List<Store.Item> items = Store.items(this);
        for (Store.Item item : items) {
            if (item.school != schoolTab) continue;
            button((item.lock ? "🔒 " : "🔓 ") + item.name + "\n"
                    + "من " + time(item.start) + " إلى " + time(item.end), () -> edit(items, item));
        }
        button("+ إضافة فقرة", () -> {
            Store.Item item = new Store.Item("فقرة جديدة", 1200, 1260, schoolTab, false);
            items.add(item);
            Store.save(this, items);
            edit(items, item);
        });
    }

    private void edit(List<Store.Item> items, Store.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        EditText name = new EditText(this);
        name.setText(item.name);
        box.addView(name);
        int[] times = {item.start, item.end};
        box.addView(timeButton("البداية: ", times, 0));
        box.addView(timeButton("النهاية: ", times, 1));
        CheckBox lock = new CheckBox(this);
        lock.setText("اقفل التطبيقات بهالفترة");
        lock.setChecked(item.lock);
        box.addView(lock);
        new AlertDialog.Builder(this).setTitle("تعديل الفقرة").setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    item.name = name.getText().toString();
                    item.start = times[0];
                    item.end = times[1];
                    item.lock = lock.isChecked();
                    Store.save(this, items);
                    draw();
                })
                .setNeutralButton("حذف", (d, w) -> {
                    items.remove(item);
                    Store.save(this, items);
                    draw();
                })
                .setNegativeButton("إلغاء", (d, w) -> draw()).show();
    }

    private Button timeButton(String label, int[] times, int index) {
        Button b = new Button(this);
        b.setText(label + time(times[index]));
        b.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
            times[index] = h * 60 + m;
            b.setText(label + time(times[index]));
        }, times[index] / 60, times[index] % 60, true).show());
        return b;
    }

    private void pickApps() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, String> apps = new HashMap<>();
        for (ResolveInfo r : getPackageManager().queryIntentActivities(query, 0)) {
            String pkg = r.activityInfo.packageName;
            // Never block this app or Settings, so the user can always get back.
            if (pkg.equals(getPackageName()) || pkg.equals("com.android.settings")) continue;
            apps.put(pkg, r.loadLabel(getPackageManager()).toString());
        }
        List<String> packages = new ArrayList<>(apps.keySet());
        Collections.sort(packages, (a, b) -> apps.get(a).compareToIgnoreCase(apps.get(b)));
        Set<String> chosen = Store.blocked(this);
        String[] names = new String[packages.size()];
        boolean[] checked = new boolean[packages.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = apps.get(packages.get(i));
            checked[i] = chosen.contains(packages.get(i));
        }
        new AlertDialog.Builder(this).setTitle("شو بدك تقفل وقت الدراسة؟")
                .setMultiChoiceItems(names, checked, (d, i, isChecked) -> {
                    if (isChecked) chosen.add(packages.get(i));
                    else chosen.remove(packages.get(i));
                })
                .setPositiveButton("حفظ", (d, w) -> {
                    Store.saveBlocked(this, chosen);
                    draw();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private static String time(int minute) {
        return String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60);
    }

    private void text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setPadding(0, 12, 0, 12);
        root.addView(t);
    }

    private void button(String s, Runnable action) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        root.addView(b);
    }
}

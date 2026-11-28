package com.example.focustime;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root;
    private static final String[] DAYS = {"Sunday", "Monday", "Tuesday", "Wednesday",
            "Thursday", "Friday", "Saturday"};
    private int selectedDay = Store.today();

    private static final int BG = 0xFF0F1220, CARD = 0xFF1A1F33, ACCENT = 0xFF7C5CFF,
            CYAN = 0xFF16C7D9, WHITE = 0xFFF4F5FF, GREY = 0xFFA6ACC8,
            GREEN = 0xFF4ADE9A, ORANGE = 0xFFFFB454;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        frame.setFitsSystemWindows(true);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(32));
        scroll.addView(root);
        frame.addView(scroll);
        setContentView(frame);
        if (state == null) showIntro(frame);
    }

    /** Blocks build the app name. Tap to skip. */
    private void showIntro(FrameLayout frame) {
        FrameLayout intro = new FrameLayout(this);
        intro.setBackgroundColor(BG);
        intro.setClickable(true);
        intro.addView(new BlockIntroView(this));
        TextView slogan = label("Study now. Enjoy later.", 17, GREY, false);
        slogan.setGravity(Gravity.CENTER);
        slogan.setAlpha(0f);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        p.bottomMargin = dp(80);
        intro.addView(slogan, p);
        frame.addView(intro);
        slogan.animate().alpha(1f).setStartDelay(2200).setDuration(500).start();
        Runnable close = () -> intro.animate().alpha(0f).setDuration(300)
                .withEndAction(() -> frame.removeView(intro)).start();
        intro.setOnClickListener(v -> close.run());
        intro.postDelayed(close, 3600);
    }

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    private void draw() {
        root.removeAllViews();
        root.addView(label("FocusTime", 30, WHITE, true));
        root.addView(label("Blocks distracting apps while you study", 15, GREY, false));

        boolean locked = Store.lockedNow(this);
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean on = enabled != null && enabled.contains(getPackageName() + "/");
        int count = Store.blocked(this).size();

        LinearLayout hero = card(new int[]{ACCENT, locked ? ACCENT : CYAN});
        hero.addView(label(locked ? "🔒 Focus time" : "🎮 Free time", 24, WHITE, true));
        String status = !on ? "The blocker is off. Finish step 1."
                : count == 0 ? "No apps chosen yet. Finish step 2."
                : locked ? "Your chosen apps are blocked now." : "All your apps are open now.";
        hero.addView(label(status, 15, WHITE, false));

        section("1. Turn on the blocker");
        LinearLayout first = card(new int[]{CARD, CARD});
        first.addView(label(on ? "✅ Blocker is on" : "⚠️ Blocker is off", 16, on ? GREEN : ORANGE, true));
        if (!on) button(first, "Turn it on", ACCENT, () -> new AlertDialog.Builder(this)
                .setTitle("Allow the blocker")
                .setMessage(getString(R.string.service_info))
                .setPositiveButton("Open settings", (d, w) ->
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Cancel", null).show());

        section("2. Choose apps to block");
        LinearLayout second = card(new int[]{CARD, CARD});
        second.addView(label(count + (count == 1 ? " app selected" : " apps selected"), 16, WHITE, true));
        button(second, "Choose apps", ACCENT, this::pickApps);

        section("3. Plan your day");
        root.addView(label("Pick a day and give it its own routine. Tap a block to edit it. "
                + "Apps are blocked only during 🔒 blocks.", 14, GREY, false));
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        strip.addView(chips);
        View selectedChip = null;
        for (int day = 1; day <= 7; day++) {
            View chip = dayChip(chips, day);
            if (day == selectedDay) selectedChip = chip;
        }
        root.addView(strip, spaced());
        final View target = selectedChip;
        strip.post(() -> strip.scrollTo(target.getLeft() - (strip.getWidth() - target.getWidth()) / 2, 0));

        root.addView(label(DAYS[selectedDay - 1] + (selectedDay == Store.today() ? " (today)" : ""),
                18, WHITE, true), spaced());

        List<Store.Item> items = Store.items(this);
        int shown = 0;
        for (Store.Item item : items) {
            if (item.day != selectedDay) continue;
            shown++;
            LinearLayout c = card(new int[]{CARD, CARD});
            c.addView(label(item.name, 17, WHITE, true));
            c.addView(label(time(item.start) + " – " + time(item.end), 15, GREY, false));
            c.addView(label(item.lock ? "🔒 Apps blocked" : "🔓 Apps open", 14,
                    item.lock ? ORANGE : GREEN, false));
            c.setOnClickListener(v -> edit(items, item));
        }
        if (shown == 0) root.addView(label("Nothing planned for this day yet.", 15, GREY, false), spaced());
        button(root, "+ Add block", ACCENT, () -> {
            // Saved only if the user presses Save.
            Store.Item item = new Store.Item("New block", selectedDay, 1200, 1260, true);
            edit(items, item);
        });
        if (shown > 0) button(root, "Copy this day to other days", CARD, () -> copyDay(items));
    }

    private View dayChip(LinearLayout chips, int day) {
        Button b = button(chips, DAYS[day - 1].substring(0, 3),
                day == selectedDay ? ACCENT : CARD, () -> {
            selectedDay = day;
            draw();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(68), dp(48));
        p.setMargins(0, 0, dp(8), 0);
        b.setLayoutParams(p);
        return b;
    }

    /** Replaces the routine of the chosen days with a copy of the selected day. */
    private void copyDay(List<Store.Item> items) {
        int from = selectedDay;
        List<Integer> others = new ArrayList<>();
        for (int day = 1; day <= 7; day++) if (day != from) others.add(day);
        String[] names = new String[others.size()];
        boolean[] checked = new boolean[others.size()];
        for (int i = 0; i < names.length; i++) names[i] = DAYS[others.get(i) - 1];
        new AlertDialog.Builder(this).setTitle("Replace these days with " + DAYS[from - 1])
                .setMultiChoiceItems(names, checked, (d, i, value) -> checked[i] = value)
                .setPositiveButton("Copy", (d, w) -> {
                    List<Store.Item> source = new ArrayList<>();
                    for (Store.Item item : items) if (item.day == from) source.add(item);
                    for (int i = 0; i < checked.length; i++) {
                        if (!checked[i]) continue;
                        int day = others.get(i);
                        items.removeIf(item -> item.day == day);
                        for (Store.Item s : source)
                            items.add(new Store.Item(s.name, day, s.start, s.end, s.lock));
                    }
                    Store.save(this, items);
                    draw();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int[] colors) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        g.setCornerRadius(dp(18));
        return g;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(12), 0, 0);
        return p;
    }

    private LinearLayout card(int[] colors) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(14), dp(18), dp(14));
        c.setBackground(shape(colors));
        root.addView(c, spaced());
        return c;
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(3), 0, dp(3));
        return t;
    }

    private void section(String s) {
        TextView t = label(s, 20, WHITE, true);
        t.setPadding(0, dp(24), 0, 0);
        root.addView(t);
    }

    private Button button(LinearLayout parent, String s, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(WHITE);
        b.setBackground(shape(new int[]{color, color}));
        b.setStateListAnimator(null);
        b.setOnClickListener(v -> action.run());
        parent.addView(b, spaced());
        return b;
    }

    private void edit(List<Store.Item> items, Store.Item item) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText name = new EditText(this);
        name.setText(item.name);
        box.addView(name);
        int[] times = {item.start, item.end};
        box.addView(timeButton("Start: ", times, 0));
        box.addView(timeButton("End: ", times, 1));
        CheckBox lock = new CheckBox(this);
        lock.setText("Block apps during this time");
        lock.setChecked(item.lock);
        box.addView(lock);
        new AlertDialog.Builder(this).setTitle("Edit block").setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    item.name = name.getText().toString();
                    item.start = times[0];
                    item.end = times[1];
                    item.lock = lock.isChecked();
                    if (!items.contains(item)) items.add(item);
                    Store.save(this, items);
                    draw();
                })
                .setNeutralButton("Delete", (d, w) -> {
                    items.remove(item);
                    Store.save(this, items);
                    draw();
                })
                .setNegativeButton("Cancel", (d, w) -> draw()).show();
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
        new AlertDialog.Builder(this).setTitle("Block these during focus time")
                .setMultiChoiceItems(names, checked, (d, i, isChecked) -> {
                    if (isChecked) chosen.add(packages.get(i));
                    else chosen.remove(packages.get(i));
                })
                .setPositiveButton("Save", (d, w) -> {
                    Store.saveBlocked(this, chosen);
                    draw();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private static String time(int minute) {
        return String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60);
    }
}

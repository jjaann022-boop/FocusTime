package com.example.focustime;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

/** Saves the routine and the blocked apps on the phone. */
final class Store {
    static final class Item {
        String name; int start, end; boolean school, lock;
        Item(String name, int start, int end, boolean school, boolean lock) {
            this.name = name; this.start = start; this.end = end;
            this.school = school; this.lock = lock;
        }
        boolean covers(int minute) {
            return start <= end ? minute >= start && minute < end : minute >= start || minute < end;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("focus", Context.MODE_PRIVATE);
    }

    static List<Item> items(Context c) {
        String text = prefs(c).getString("items", null);
        List<Item> list = new ArrayList<>();
        if (text == null) {
            list.add(new Item("Study & homework", 870, 990, true, true));
            list.add(new Item("Coding & English", 1020, 1080, true, true));
            list.add(new Item("Free time", 1140, 1290, true, false));
            list.add(new Item("Study & homework", 600, 690, false, true));
            list.add(new Item("Coding", 720, 780, false, true));
            list.add(new Item("Free time", 960, 1290, false, false));
            return list;
        }
        for (String line : text.split("\n")) {
            String[] p = line.split("\t");
            if (p.length == 5) list.add(new Item(p[4], Integer.parseInt(p[0]),
                    Integer.parseInt(p[1]), p[2].equals("1"), p[3].equals("1")));
        }
        return list;
    }

    static void save(Context c, List<Item> list) {
        Collections.sort(list, (a, b) -> a.start - b.start);
        StringBuilder s = new StringBuilder();
        for (Item i : list) {
            s.append(i.start).append('\t').append(i.end).append('\t')
             .append(i.school ? 1 : 0).append('\t').append(i.lock ? 1 : 0).append('\t')
             .append(i.name.replace('\t', ' ').replace('\n', ' ')).append('\n');
        }
        prefs(c).edit().putString("items", s.toString()).apply();
    }

    static Set<String> blocked(Context c) {
        return new HashSet<>(prefs(c).getStringSet("blocked", new HashSet<>()));
    }

    static void saveBlocked(Context c, Set<String> set) {
        prefs(c).edit().putStringSet("blocked", new HashSet<>(set)).apply();
    }

    /** Friday and Saturday are the weekend. */
    static boolean isSchoolDay() {
        int d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        return d != Calendar.FRIDAY && d != Calendar.SATURDAY;
    }

    static boolean lockedNow(Context c) {
        Calendar now = Calendar.getInstance();
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        boolean school = isSchoolDay();
        for (Item i : items(c)) if (i.school == school && i.lock && i.covers(minute)) return true;
        return false;
    }
}

package com.example.focustime;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

/** Saves the routine and the blocked apps on the phone. */
final class Store {
    static final class Item {
        String name; int day, start, end; boolean lock;
        /** day uses Calendar numbers: 1 = Sunday ... 7 = Saturday. */
        Item(String name, int day, int start, int end, boolean lock) {
            this.name = name; this.day = day; this.start = start; this.end = end; this.lock = lock;
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("focus", Context.MODE_PRIVATE);
    }

    /** All blocks of the whole week. */
    static List<Item> items(Context c) {
        String text = prefs(c).getString("week", null);
        List<Item> list = new ArrayList<>();
        if (text == null) {
            for (int day = Calendar.SUNDAY; day <= Calendar.SATURDAY; day++) {
                boolean weekend = day == Calendar.FRIDAY || day == Calendar.SATURDAY;
                list.add(new Item("Study & homework", day, weekend ? 600 : 870, weekend ? 690 : 990, true));
                list.add(new Item("Coding", day, weekend ? 720 : 1020, weekend ? 780 : 1080, true));
                list.add(new Item("Free time", day, weekend ? 960 : 1140, 1290, false));
            }
            return list;
        }
        for (String line : text.split("\n")) {
            String[] p = line.split("\t", 5);
            if (p.length == 5) list.add(new Item(p[4], Integer.parseInt(p[0]),
                    Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3].equals("1")));
        }
        return list;
    }

    static void save(Context c, List<Item> list) {
        Collections.sort(list, (a, b) -> a.start - b.start);
        StringBuilder s = new StringBuilder();
        for (Item i : list) {
            s.append(i.day).append('\t').append(i.start).append('\t').append(i.end).append('\t')
             .append(i.lock ? 1 : 0).append('\t')
             .append(i.name.replace('\t', ' ').replace('\n', ' ')).append('\n');
        }
        prefs(c).edit().putString("week", s.toString()).apply();
    }

    static Set<String> blocked(Context c) {
        return new HashSet<>(prefs(c).getStringSet("blocked", new HashSet<>()));
    }

    static void saveBlocked(Context c, Set<String> set) {
        prefs(c).edit().putStringSet("blocked", new HashSet<>(set)).apply();
    }

    static int today() {
        return Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
    }

    static boolean lockedNow(Context c) {
        Calendar now = Calendar.getInstance();
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int today = now.get(Calendar.DAY_OF_WEEK);
        int yesterday = today == Calendar.SUNDAY ? Calendar.SATURDAY : today - 1;
        for (Item i : items(c)) {
            if (!i.lock) continue;
            boolean overnight = i.end < i.start;
            if (i.day == today && minute >= i.start && (overnight || minute < i.end)) return true;
            // A block that passes midnight continues into the next day.
            if (overnight && i.day == yesterday && minute < i.end) return true;
        }
        return false;
    }
}

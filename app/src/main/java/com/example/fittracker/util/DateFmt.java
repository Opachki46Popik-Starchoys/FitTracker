package com.example.fittracker.util;

import java.util.Calendar;
import java.util.Locale;

/** Вспомогательные методы для дат. В БД даты хранятся строкой yyyy-MM-dd, на экране показываются как dd.MM.yyyy. */
public final class DateFmt {
    private DateFmt() {
    }

    public static String iso(int year, int month0, int day) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month0 + 1, day);
    }

    public static String today() {
        return daysAgo(0);
    }

    public static String daysAgo(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -days);
        return iso(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    public static String time(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    public static String now() {
        Calendar c = Calendar.getInstance();
        return time(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    /** yyyy-MM-dd -> dd.MM.yyyy */
    public static String toDisplay(String iso) {
        if (iso == null || iso.length() != 10) {
            return iso == null ? "" : iso;
        }
        return iso.substring(8, 10) + "." + iso.substring(5, 7) + "." + iso.substring(0, 4);
    }

    /** yyyy-MM-dd -> dd.MM */
    public static String toShort(String iso) {
        if (iso == null || iso.length() != 10) {
            return iso == null ? "" : iso;
        }
        return iso.substring(8, 10) + "." + iso.substring(5, 7);
    }

    public static int year(String iso) {
        return Integer.parseInt(iso.substring(0, 4));
    }

    public static int month0(String iso) {
        return Integer.parseInt(iso.substring(5, 7)) - 1;
    }

    public static int day(String iso) {
        return Integer.parseInt(iso.substring(8, 10));
    }

    public static int hour(String hhmm) {
        return Integer.parseInt(hhmm.substring(0, 2));
    }

    public static int minute(String hhmm) {
        return Integer.parseInt(hhmm.substring(3, 5));
    }
}

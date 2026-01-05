package com.bliss.dental;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class CalendarDay {
    private Calendar date;
    private boolean empty;

    public CalendarDay(Calendar date) {
        this.date = date;
        this.empty = false;
    }

    public CalendarDay(Calendar date, boolean empty) {
        this.date = date;
        this.empty = empty;
    }

    public int getDay() {
        return date.get(Calendar.DAY_OF_MONTH);
    }

    public Calendar getDate() {
        return date;
    }

    public boolean isEmpty() {
        return empty;
    }

    public boolean isToday() {
        Calendar today = Calendar.getInstance();
        return date.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                date.get(Calendar.MONTH) == today.get(Calendar.MONTH) &&
                date.get(Calendar.DAY_OF_MONTH) == today.get(Calendar.DAY_OF_MONTH);
    }

    public boolean isPast() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar compareDate = (Calendar) date.clone();
        compareDate.set(Calendar.HOUR_OF_DAY, 0);
        compareDate.set(Calendar.MINUTE, 0);
        compareDate.set(Calendar.SECOND, 0);
        compareDate.set(Calendar.MILLISECOND, 0);

        return compareDate.before(today);
    }

    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(date.getTime());
    }
}
import java.util.Objects;

/** A day + time, e.g. "Fri 19:00". Equality is case-insensitive. */
public class TimeSlot {
    private final String day;
    private final String time;

    public TimeSlot(String day, String time) {
        this.day = day.trim();
        this.time = time.trim();
    }

    /** Parses text like "Fri 19:00" (day, whitespace, time). */
    public static TimeSlot parse(String text) {
        String[] parts = text.trim().split("\\s+", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Bad time slot '" + text + "' (expected e.g. 'Fri 19:00')");
        }
        return new TimeSlot(parts[0], parts[1]);
    }

    public String getDay()  { return day; }
    public String getTime() { return time; }

    @Override public boolean equals(Object o) {
        if (!(o instanceof TimeSlot)) return false;
        TimeSlot t = (TimeSlot) o;
        return day.equalsIgnoreCase(t.day) && time.equalsIgnoreCase(t.time);
    }

    @Override public int hashCode() {
        return Objects.hash(day.toLowerCase(), time.toLowerCase());
    }

    @Override public String toString() { return day + " " + time; }
}

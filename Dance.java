import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A dance with a name, a style (e.g. "hip hop"), one or more rehearsal time slots
 * (a dancer must be available for ALL of them), a max cast size, and an even/odd
 * cast-size request.
 */
public class Dance {
    private final String name;
    private final String style;                // "" = no style (never used as filler)
    private final List<TimeSlot> timeSlots;
    private final int maxCast;                 // Integer.MAX_VALUE = no limit
    private final Parity parity;
    private final boolean castable;             // false = just a schedule entry, nobody is placed in it
    private final List<Dancer> cast = new ArrayList<>();

    /** e.g. new Dance("Like A Boy", "hip hop", 17, Parity.ODD, MON_415, WED_415) */
    public Dance(String name, String style, int maxCast, Parity parity, TimeSlot... timeSlots) {
        this(name, style, maxCast, parity, true, timeSlots);
    }

    /** A schedule entry that is only printed (meeting, guest rehearsal, senior piece): nobody is cast in it. */
    public static Dance notCast(String name, TimeSlot... timeSlots) {
        return new Dance(name, "", Integer.MAX_VALUE, Parity.ANY, false, timeSlots);
    }

    private Dance(String name, String style, int maxCast, Parity parity, boolean castable, TimeSlot... timeSlots) {
        if (timeSlots.length == 0) throw new IllegalArgumentException("Dance '" + name + "' needs at least one time slot");
        this.name = name;
        this.style = style == null ? "" : style.trim();
        this.maxCast = maxCast;
        this.parity = parity;
        this.castable = castable;
        this.timeSlots = Arrays.asList(timeSlots);
    }

    /** No cast limit, no parity request. */
    public Dance(String name, String style, TimeSlot... timeSlots) {
        this(name, style, Integer.MAX_VALUE, Parity.ANY, timeSlots);
    }

    public String getName()              { return name; }
    public String getStyle()             { return style; }
    public List<TimeSlot> getTimeSlots() { return timeSlots; }
    public int getMaxCast()              { return maxCast; }
    public Parity getParity()            { return parity; }
    public boolean isCastable()          { return castable; }
    public List<Dancer> getCast()        { return cast; }

    public boolean isFull()        { return cast.size() >= maxCast; }
    public boolean meetsParity()   { return parity.accepts(cast.size()); }

    /** True if the two dances share any time slot. */
    public boolean overlaps(Dance other) {
        for (TimeSlot t : timeSlots) if (other.timeSlots.contains(t)) return true;
        return false;
    }

    public String slotsToString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < timeSlots.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(timeSlots.get(i));
        }
        return sb.toString();
    }

    @Override public String toString() { return name + " [" + slotsToString() + "]"; }
}

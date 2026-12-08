import java.util.ArrayList;
import java.util.List;

public class Dancer {
    private final String name;
    private final String grade;               // e.g. Freshman, Sophomore, Junior, Senior
    private final List<TimeSlot> availability;
    private final List<String> preferences;   // dance names, most wanted first
    private final int maxDances;
    private final List<Dance> assigned = new ArrayList<>();

    public Dancer(String name, String grade, List<TimeSlot> availability, List<String> preferences, int maxDances) {
        this.name = name;
        this.grade = grade;
        this.availability = availability;
        this.preferences = preferences;
        this.maxDances = maxDances;
    }

    public String getName()                 { return name; }
    public String getGrade()                { return grade; }
    public List<TimeSlot> getAvailability() { return availability; }
    public List<String> getPreferences()    { return preferences; }
    public int getMaxDances()               { return maxDances; }
    public List<Dance> getAssigned()        { return assigned; }

    /** Seniors may only be cast in dances they preferred. Accepts: senior, sr, 4, 12. */
    public boolean isSenior() {
        String g = grade.trim().toLowerCase();
        return g.equals("senior") || g.equals("sr") || g.equals("sr.") || g.equals("4") || g.equals("12");
    }

    public boolean isAtMax() { return assigned.size() >= maxDances; }

    /** True only if the dancer is available at EVERY time slot of the dance. */
    public boolean isAvailableFor(Dance d) {
        return availability.containsAll(d.getTimeSlots());
    }

    /** True if an already-assigned dance shares any time slot with this one. */
    public boolean hasConflictWith(Dance d) {
        for (Dance a : assigned) if (a.overlaps(d)) return true;
        return false;
    }

    /** 0 = top choice; -1 = dancer did not list this dance. */
    public int rankOf(String danceName) {
        for (int i = 0; i < preferences.size(); i++) {
            if (preferences.get(i).equalsIgnoreCase(danceName)) return i;
        }
        return -1;
    }

    /** How many of the currently assigned dances were NOT on the dancer's preference list. */
    public int countNonPreferred() {
        int n = 0;
        for (Dance d : assigned) if (rankOf(d.getName()) < 0) n++;
        return n;
    }

    @Override public String toString() { return name; }
}

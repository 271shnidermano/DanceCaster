import java.util.*;

public class Main {

    // Dance styles. Dancers may be given a dance they didn't list if it matches the
    // style of a dance they DID list.
    static final String HIPHOP = "hiphop";
    static final String CONTEMP = "contemp";
    static final String JAZZ = "jazz";

    /**
     * Define your show here.
     *   new Dance(name, style, maxCast, Parity.ODD/EVEN/ANY, slot1, slot2, ...)
     *   new Dance(name, style, slot1, slot2, ...)            // no max, no parity
     * A dancer must be available for EVERY slot listed. Mon/Wed and Tue/Thu are paired.
     *
     *   Dance.notCast(name, slot1, ...)                      // printed only, nobody is cast in it
     *
     * Styles come from the 25-26 rehearsal slot schedule.
     */
    public static Dance[] buildShow() {
        return new Dance[] {
            // Mon 3:30 / Wed 3:30 (not paired with each other)
            Dance.notCast("New Member Meeting/Finale", TimeSlots.MON_330),
            Dance.notCast("Guest Artist Rehearsals",   TimeSlots.WED_330),

            // Tue/Thu 3:30
            new Dance("Wait For Me",         CONTEMP, 19, Parity.ODD,  TimeSlots.TUE_330, TimeSlots.THU_330),
            new Dance("Seven Nation Army",      JAZZ, 21, Parity.ODD,  TimeSlots.TUE_330, TimeSlots.THU_330),

            // Mon/Wed 4:15
            new Dance("What About Us",       CONTEMP,  15, Parity.ODD,  TimeSlots.MON_415, TimeSlots.WED_415),
            new Dance("My Love",              HIPHOP,  19, Parity.ODD, TimeSlots.MON_415, TimeSlots.WED_415),

            // Tue/Thu 4:15
            new Dance("Open Hearts",          HIPHOP,  13, Parity.ODD,  TimeSlots.TUE_415, TimeSlots.THU_415),
            new Dance("Hope",                CONTEMP,  23, Parity.ODD, TimeSlots.TUE_415, TimeSlots.THU_415),

            // Mon/Wed 5:00
            new Dance("Otherside",              JAZZ, 21, Parity.ODD,  TimeSlots.MON_500, TimeSlots.WED_500),
            new Dance("Smooth Criminal",      HIPHOP,  17, Parity.ODD,  TimeSlots.MON_500, TimeSlots.WED_500),

            // Mon/Wed 5:45
            new Dance("Nate Growing Up",     HIPHOP,   17, Parity.ODD,  TimeSlots.MON_545, TimeSlots.WED_545),
            new Dance("Home",               CONTEMP, 14, Parity.EVEN,  TimeSlots.MON_545, TimeSlots.WED_545),

            // Tue 5:00-6:30 and Thu 5:00-6:30 (different dances, each spans two slots)
            Dance.notCast("Boosh",                     TimeSlots.TUE_500, TimeSlots.TUE_545),
            Dance.notCast("Senior Piece",              TimeSlots.THU_500, TimeSlots.THU_545)
        };
    }

    public static void main(String[] args) throws Exception {
        String file = args.length > 0 ? args[0] : "dancers.txt";
        List<Dancer> dancers = DancerFileParser.parse(file);
        Dance[] show = buildShow();

        Caster caster = new Caster();
        // caster.setMaxNonPreferred(1);   // non-senior dancers may get this many dances they didn't list
        caster.cast(show, dancers);

        System.out.println("===== SHOW CAST LIST  (* = not on that dancer's preference list) =====");
        for (Dance d : show) {
            if (!d.isCastable()) {
                System.out.printf("%s [%s] (not cast)%n%n", d.getName(), d.slotsToString());
                continue;
            }
            String cap = d.getMaxCast() == Integer.MAX_VALUE ? "no max" : "max " + d.getMaxCast();
            String par = d.getParity() == Parity.ANY ? "" : ", " + d.getParity() + (d.meetsParity() ? " OK" : " NOT MET");
            List<String> names = new ArrayList<>();
            for (Dancer p : d.getCast()) names.add(p.getName() + (p.rankOf(d.getName()) < 0 ? "*" : ""));
            System.out.printf("%s [%s] (%s)%n  %d dancers (%s%s): %s%n%n",
                    d.getName(), d.slotsToString(), d.getStyle().isEmpty() ? "-" : d.getStyle(),
                    d.getCast().size(), cap, par, names);
        }

        System.out.println("===== BY DANCER =====");
        for (Dancer p : dancers) {
            List<String> names = new ArrayList<>();
            for (Dance d : p.getAssigned()) names.add(d.getName() + (p.rankOf(d.getName()) < 0 ? "*" : ""));
            System.out.printf("%-10s %-9s (%d/%d): %s%n", p.getName(), p.getGrade(), p.getAssigned().size(), p.getMaxDances(), names);
        }

        if (!caster.getWarnings().isEmpty()) {
            System.out.println("\n===== WARNINGS =====");
            caster.getWarnings().forEach(w -> System.out.println("- " + w));
        }
        if (!caster.getNotes().isEmpty()) {
            System.out.println("\n===== NOTES =====");
            caster.getNotes().forEach(w -> System.out.println("- " + w));
        }
    }
}

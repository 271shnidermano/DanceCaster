import java.util.*;

/**
 * Casts dancers into the dances of a show.
 *
 * RULES
 *  - A dancer must be available for ALL time slots of a dance and can't be in two dances
 *    that share a time slot.
 *  - Dances have a max cast size and an even/odd request.
 *  - Dancers should reach their max number of dances.
 *  - Seniors are ONLY cast in dances they preferred.
 *  - Everyone else may get up to 'maxNonPreferred' dances they did NOT list (default 1, so
 *    someone with max 3 gets at least 2 preferred dances), but only dances whose STYLE
 *    matches the style of a dance they did list.
 *
 * PHASES
 *  1. Preferences: rank by rank (everyone's 1st choice, then 2nd, ...). Within a rank, the
 *     dancer with the fewest dances so far goes first.
 *  2. Fill + parity (repeated): dancers below their max are added to dances (preferred first,
 *     then same-style fillers), favouring dances whose cast size is currently the wrong
 *     even/odd and the emptiest dances. Dances with the right parity take two dancers at a
 *     time so parity stays correct. If a dance still has the wrong parity and nobody can be
 *     added, one dancer is removed (non-preferred first, preferring someone who can be placed
 *     in another dance) and the fill step runs again.
 */
public class Caster {
    private final List<String> warnings = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private final Set<String> banned = new HashSet<>();           // dancer|dance pairs removed for parity
    private final Map<String, Dance> byName = new LinkedHashMap<>();
    private int maxNonPreferred = 1;

    /** How many non-preferred (same-style filler) dances a non-senior may be given. */
    public void setMaxNonPreferred(int n) { this.maxNonPreferred = n; }

    public List<String> getWarnings() { return warnings; }
    public List<String> getNotes()    { return notes; }

    public void cast(Dance[] show, List<Dancer> dancers) {
        warnings.clear();
        notes.clear();
        banned.clear();
        byName.clear();

        Set<String> notCast = new HashSet<>();      // schedule entries nobody is placed in
        for (Dance d : show) {
            if (d == null) continue;
            d.getCast().clear();
            if (!d.isCastable()) { notCast.add(d.getName().toLowerCase()); continue; }
            if (byName.putIfAbsent(d.getName().toLowerCase(), d) != null) {
                warnings.add("Duplicate dance name '" + d.getName() + "' in show; only the first is used.");
            }
        }
        for (Dancer p : dancers) p.getAssigned().clear();

        for (Dancer p : dancers) {
            for (String pref : p.getPreferences()) {
                if (!byName.containsKey(pref.toLowerCase()) && !notCast.contains(pref.toLowerCase())) {
                    warnings.add(p.getName() + " listed unknown dance '" + pref + "'.");
                }
            }
        }

        // ---- Phase 1: preferences ----
        int maxRank = 0;
        for (Dancer p : dancers) maxRank = Math.max(maxRank, p.getPreferences().size());

        for (int rank = 0; rank < maxRank; rank++) {
            final int r = rank;
            List<Dancer> order = new ArrayList<>();
            for (Dancer p : dancers) if (p.getPreferences().size() > r) order.add(p);
            order.sort(Comparator.comparingInt(p -> p.getAssigned().size()));

            for (Dancer p : order) {
                Dance d = byName.get(p.getPreferences().get(r).toLowerCase());
                if (d != null && canCast(p, d)) assign(p, d);
            }
        }

        // ---- Phase 2: fill to max + fix parity ----
        Collection<Dance> dances = byName.values();
        for (int round = 0; round < 30; round++) {
            fillPass(dances, dancers);
            if (!removePass(dances)) break;
        }
        fillPass(dances, dancers);

        // ---- Report anything unmet ----
        for (Dance d : dances) {
            if (!d.meetsParity()) {
                warnings.add(d.getName() + " has " + d.getCast().size() + " dancers but was requested " + d.getParity() + ".");
            }
        }
        for (Dancer p : dancers) {
            int n = p.getAssigned().size();
            if (n == 0) {
                warnings.add(p.getName() + " was not cast in any dance (max " + p.getMaxDances() + ").");
            } else if (n < p.getMaxDances()) {
                warnings.add(p.getName() + (p.isSenior() ? " (senior)" : "") + " has " + n + " of " + p.getMaxDances() + " dances.");
            }
        }
    }

    // ---------- eligibility ----------

    private String key(Dancer p, Dance d) { return (p.getName() + "|" + d.getName()).toLowerCase(); }

    private boolean canCast(Dancer p, Dance d) {
        return !d.isFull()
            && !p.isAtMax()
            && p.isAvailableFor(d)
            && !p.hasConflictWith(d)
            && !d.getCast().contains(p);
    }

    private boolean isPreferred(Dancer p, Dance d) { return p.rankOf(d.getName()) >= 0; }

    /** True if the dancer preferred some dance with the same (non-empty) style as d. */
    private boolean styleMatches(Dancer p, Dance d) {
        if (d.getStyle().isEmpty()) return false;
        for (String pref : p.getPreferences()) {
            Dance pd = byName.get(pref.toLowerCase());
            if (pd != null && pd.getStyle().equalsIgnoreCase(d.getStyle())) return true;
        }
        return false;
    }

    /** Can p be given d (as a preferred dance, or as an allowed same-style filler)? */
    private boolean eligible(Dancer p, Dance d) {
        if (banned.contains(key(p, d)) || !canCast(p, d)) return false;
        if (isPreferred(p, d)) return true;
        return !p.isSenior() && styleMatches(p, d) && p.countNonPreferred() < maxNonPreferred;
    }

    private void assign(Dancer p, Dance d) {
        d.getCast().add(p);
        p.getAssigned().add(d);
    }

    private double fillRatio(Dance d) {
        return d.getCast().size() / (double) Math.min(d.getMaxCast(), 25);
    }

    private boolean wrongParity(Dance d) { return d.getParity() != Parity.ANY && !d.meetsParity(); }

    // ---------- fill ----------

    private void fillPass(Collection<Dance> dances, List<Dancer> dancers) {
        boolean progress;
        do {
            progress = singlePass(dances, dancers);
            if (!progress) progress = pairPass(dances, dancers);
        } while (progress);
    }

    /** Adds one dancer at a time to dances where it fixes parity or parity doesn't matter. */
    private boolean singlePass(Collection<Dance> dances, List<Dancer> dancers) {
        boolean any = false;
        List<Dancer> order = new ArrayList<>(dancers);
        order.sort(Comparator.comparingInt(p -> p.getAssigned().size()));

        for (Dancer p : order) {
            if (p.isAtMax()) continue;
            Dance best = null;
            double[] bestKey = null;
            for (Dance d : dances) {
                if (d.getParity() != Parity.ANY && d.meetsParity()) continue; // would break parity
                if (!eligible(p, d)) continue;
                double[] k = {
                    wrongParity(d) ? 0 : 1,
                    isPreferred(p, d) ? 0 : 1,
                    isPreferred(p, d) ? p.rankOf(d.getName()) : 0,
                    fillRatio(d)
                };
                if (bestKey == null || lexLess(k, bestKey)) { best = d; bestKey = k; }
            }
            if (best != null) {
                note(p, best);
                assign(p, best);
                any = true;
            }
        }
        return any;
    }

    /** Adds two dancers at once to a dance whose parity is currently fine, keeping it fine. */
    private boolean pairPass(Collection<Dance> dances, List<Dancer> dancers) {
        Dance best = null;
        List<Dancer> bestPair = null;
        for (Dance d : dances) {
            if (d.getParity() == Parity.ANY || !d.meetsParity()) continue;
            if (d.getMaxCast() - d.getCast().size() < 2) continue;
            List<Dancer> cands = new ArrayList<>();
            for (Dancer p : dancers) if (eligible(p, d)) cands.add(p);
            if (cands.size() < 2) continue;
            cands.sort(Comparator
                .comparingInt((Dancer p) -> isPreferred(p, d) ? 0 : 1)
                .thenComparingInt(p -> p.rankOf(d.getName()))
                .thenComparingInt(p -> p.getAssigned().size()));
            if (best == null || fillRatio(d) < fillRatio(best)) {
                best = d;
                bestPair = new ArrayList<>(cands.subList(0, 2));
            }
        }
        if (best == null) return false;
        for (Dancer p : bestPair) {
            note(p, best);
            assign(p, best);
        }
        return true;
    }

    private void note(Dancer p, Dance d) {
        if (!isPreferred(p, d)) {
            notes.add("Filled " + p.getName() + " into " + d.getName() + " (not on their list; same style: " + d.getStyle() + ").");
        }
    }

    // ---------- parity removal ----------

    private boolean removePass(Collection<Dance> dances) {
        boolean removedAny = false;
        for (Dance d : dances) {
            if (!wrongParity(d) || d.getCast().isEmpty()) continue;

            Dancer victim = null;
            double[] victimKey = null;
            for (Dancer p : new ArrayList<>(d.getCast())) {
                // Could p be placed elsewhere (without breaking another dance's parity) if removed?
                int idx = p.getAssigned().indexOf(d);
                p.getAssigned().remove(d);
                boolean alternative = false;
                for (Dance e : dances) {
                    if (e == d) continue;
                    if ((e.getParity() == Parity.ANY || wrongParity(e)) && eligible(p, e)) { alternative = true; break; }
                }
                p.getAssigned().add(idx, d);

                double[] k = {
                    alternative ? 0 : 1,
                    isPreferred(p, d) ? 1 : 0,           // remove non-preferred first
                    -p.rankOf(d.getName())               // then whoever ranked it lowest
                };
                if (victimKey == null || lexLess(k, victimKey)) { victim = p; victimKey = k; }
            }
            d.getCast().remove(victim);
            victim.getAssigned().remove(d);
            banned.add(key(victim, d));
            notes.add("Removed " + victim.getName() + " from " + d.getName() + " to make the cast " + d.getParity() + ".");
            removedAny = true;
        }
        return removedAny;
    }

    private static boolean lexLess(double[] a, double[] b) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] < b[i]) return true;
            if (a[i] > b[i]) return false;
        }
        return false;
    }
}

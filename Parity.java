/** Whether a dance wants an even or odd number of dancers (or doesn't care). */
public enum Parity {
    ANY, EVEN, ODD;

    public boolean accepts(int count) {
        switch (this) {
            case EVEN: return count % 2 == 0;
            case ODD:  return count % 2 == 1;
            default:   return true;
        }
    }
}

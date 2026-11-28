package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

public enum Urgency {
    EMERGENCY("Darurat", 1),
    URGENT("Mendesak", 2),
    ROUTINE("Rutin", 3);

    private final String label;
    private final int rank;

    Urgency(String label, int rank) {
        this.label = label;
        this.rank = rank;
    }

    public String getLabel() { return label; }

    /** Makin kecil makin didahulukan. */
    public int getRank() { return rank; }

    public static Urgency fromName(String name) throws InvalidDataException {
        try {
            return valueOf(name.trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidDataException("Tingkat urgensi tidak dikenal: " + name);
        }
    }

    @Override
    public String toString() { return label; }
}

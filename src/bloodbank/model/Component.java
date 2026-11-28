package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

public enum Component {
    WHOLE_BLOOD("Darah lengkap"),
    RED_CELLS("Sel darah merah"),
    PLATELETS("Trombosit"),
    PLASMA("Plasma");

    private final String label;

    Component(String label) { this.label = label; }

    public String getLabel() { return label; }

    public static Component fromName(String name) throws InvalidDataException {
        try {
            return valueOf(name.trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidDataException("Komponen darah tidak dikenal: " + name);
        }
    }

    @Override
    public String toString() { return label; }
}

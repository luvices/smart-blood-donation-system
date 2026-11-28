package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

/** Delapan golongan darah ABO + rhesus beserta aturan kecocokannya. */
public enum BloodType {
    A_POS("A+"), A_NEG("A-"), B_POS("B+"), B_NEG("B-"),
    AB_POS("AB+"), AB_NEG("AB-"), O_POS("O+"), O_NEG("O-");

    private final String label;

    BloodType(String label) { this.label = label; }

    public String getLabel() { return label; }

    public String getAbo() { return label.substring(0, label.length() - 1); }

    public boolean isRhPositive() { return label.endsWith("+"); }

    public static BloodType fromLabel(String text) throws InvalidDataException {
        if (text != null) {
            for (BloodType t : values()) {
                if (t.label.equalsIgnoreCase(text.trim())) return t;
            }
        }
        throw new InvalidDataException("Golongan darah tidak dikenal: " + text);
    }

    /** Sel darah merah: penerima Rh negatif tidak boleh menerima donor Rh positif. */
    public boolean canReceiveRedCellsFrom(BloodType donor) {
        return aboAccepts(getAbo(), donor.getAbo()) && (isRhPositive() || !donor.isRhPositive());
    }

    /** Plasma bekerja kebalikan dari sel darah merah (yang dilihat adalah antibodinya). */
    public boolean canReceivePlasmaFrom(BloodType donor) {
        return aboAccepts(donor.getAbo(), getAbo());
    }

    public boolean sameAbo(BloodType other) { return getAbo().equals(other.getAbo()); }

    private static boolean aboAccepts(String recipient, String donor) {
        if (donor.equals("O")) return true;
        if (recipient.equals("AB")) return true;
        return recipient.equals(donor);
    }

    @Override
    public String toString() { return label; }
}

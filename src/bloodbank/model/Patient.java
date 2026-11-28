package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

public class Patient extends Person {
    private final String diagnosis;

    public Patient(String id, String name, BloodType bloodType, String diagnosis) throws InvalidDataException {
        super(id, name, bloodType);
        String d = (diagnosis == null || diagnosis.isBlank()) ? "-" : diagnosis.trim();
        if (d.contains("|")) throw new InvalidDataException("Diagnosis memuat karakter yang tidak diizinkan");
        this.diagnosis = d;
    }

    public String getDiagnosis() { return diagnosis; }

    @Override
    public String getRole() { return "Pasien"; }
}

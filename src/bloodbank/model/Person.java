package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

/** Kelas abstrak untuk semua orang yang tercatat di sistem. */
public abstract class Person {
    private final String id;
    private String name;
    private final BloodType bloodType;

    protected Person(String id, String name, BloodType bloodType) throws InvalidDataException {
        if (bloodType == null) throw new InvalidDataException("Golongan darah wajib diisi");
        this.id = id;
        this.bloodType = bloodType;
        setName(name);
    }

    public final void setName(String name) throws InvalidDataException {
        if (name == null || name.isBlank()) throw new InvalidDataException("Nama tidak boleh kosong");
        if (name.contains("|") || name.contains("\n")) throw new InvalidDataException("Nama memuat karakter yang tidak diizinkan");
        this.name = name.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public BloodType getBloodType() { return bloodType; }

    /** Peran orang ini di dalam sistem. */
    public abstract String getRole();

    @Override
    public String toString() { return getRole() + " " + id + " - " + name + " (" + bloodType + ")"; }
}

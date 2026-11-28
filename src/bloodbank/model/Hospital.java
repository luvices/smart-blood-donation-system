package bloodbank.model;

import bloodbank.exceptions.InvalidDataException;

public class Hospital {
    private final String id;
    private final String name;
    private final String city;

    public Hospital(String id, String name, String city) throws InvalidDataException {
        if (name == null || name.isBlank()) throw new InvalidDataException("Nama rumah sakit tidak boleh kosong");
        if (name.contains("|") || (city != null && city.contains("|")))
            throw new InvalidDataException("Data rumah sakit memuat karakter yang tidak diizinkan");
        this.id = id;
        this.name = name.trim();
        this.city = (city == null || city.isBlank()) ? "-" : city.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCity() { return city; }

    @Override
    public String toString() { return name + " (" + city + ")"; }
}

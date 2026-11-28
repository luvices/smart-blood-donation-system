package bloodbank.model;

import bloodbank.exceptions.DonorNotEligibleException;
import bloodbank.exceptions.InvalidDataException;

import java.time.LocalDate;
import java.time.Period;

public class Donor extends Person {
    public static final int MIN_AGE = 17;
    public static final int MAX_AGE = 60;
    public static final double MIN_WEIGHT_KG = 45;
    public static final int MIN_INTERVAL_DAYS = 60;

    private final LocalDate birthDate;
    private double weightKg;
    private LocalDate lastDonationDate;
    private int donationCount;

    public Donor(String id, String name, BloodType bloodType, LocalDate birthDate, double weightKg)
            throws InvalidDataException {
        super(id, name, bloodType);
        if (birthDate == null) throw new InvalidDataException("Tanggal lahir wajib diisi");
        this.birthDate = birthDate;
        setWeightKg(weightKg);
    }

    public void setWeightKg(double weightKg) throws InvalidDataException {
        if (weightKg <= 0 || weightKg > 300) throw new InvalidDataException("Berat badan tidak valid");
        this.weightKg = weightKg;
    }

    public LocalDate getBirthDate() { return birthDate; }
    public double getWeightKg() { return weightKg; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public int getDonationCount() { return donationCount; }

    public int getAge(LocalDate on) { return Period.between(birthDate, on).getYears(); }

    /** Jadwal donor berikutnya, null bila belum pernah donor. */
    public LocalDate getNextEligibleDate() {
        return lastDonationDate == null ? null : lastDonationDate.plusDays(MIN_INTERVAL_DAYS);
    }

    public void checkEligibility(LocalDate on) throws DonorNotEligibleException {
        int age = getAge(on);
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new DonorNotEligibleException(getName() + " berusia " + age + " tahun, batas usia donor "
                    + MIN_AGE + "-" + MAX_AGE + " tahun");
        }
        if (weightKg < MIN_WEIGHT_KG) {
            throw new DonorNotEligibleException(getName() + " berat " + weightKg + " kg, minimal "
                    + (int) MIN_WEIGHT_KG + " kg");
        }
        LocalDate next = getNextEligibleDate();
        if (next != null && on.isBefore(next)) {
            throw new DonorNotEligibleException(getName() + " baru donor pada " + lastDonationDate
                    + ", boleh donor lagi mulai " + next);
        }
    }

    public boolean isEligible(LocalDate on) {
        try {
            checkEligibility(on);
            return true;
        } catch (DonorNotEligibleException e) {
            return false;
        }
    }

    public void recordDonation(LocalDate on) {
        lastDonationDate = on;
        donationCount++;
    }

    /** Dipakai DataStore saat memulihkan data dari berkas. */
    public void restoreHistory(LocalDate lastDonationDate, int donationCount) {
        this.lastDonationDate = lastDonationDate;
        this.donationCount = donationCount;
    }

    @Override
    public String getRole() { return "Pendonor"; }
}

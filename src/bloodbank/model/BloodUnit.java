package bloodbank.model;

import bloodbank.exceptions.ExpiredBloodException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Satu kantong darah. Masa simpan dan aturan kecocokan berbeda untuk tiap komponen,
 * jadi dua hal itu diserahkan ke subclass.
 */
public abstract class BloodUnit {
    public enum Status { AVAILABLE, ISSUED, EXPIRED }

    private final String id;
    private final BloodType bloodType;
    private final String donorId;
    private final LocalDate collectionDate;
    private final int volumeMl;
    private Status status = Status.AVAILABLE;

    protected BloodUnit(String id, BloodType bloodType, String donorId, LocalDate collectionDate, int volumeMl) {
        this.id = id;
        this.bloodType = bloodType;
        this.donorId = donorId;
        this.collectionDate = collectionDate;
        this.volumeMl = volumeMl;
    }

    public static BloodUnit of(Component c, String id, BloodType t, String donorId, LocalDate date, int volumeMl) {
        return switch (c) {
            case WHOLE_BLOOD -> new WholeBlood(id, t, donorId, date, volumeMl);
            case RED_CELLS -> new RedCells(id, t, donorId, date, volumeMl);
            case PLATELETS -> new Platelets(id, t, donorId, date, volumeMl);
            case PLASMA -> new Plasma(id, t, donorId, date, volumeMl);
        };
    }

    public abstract Component getComponent();

    public abstract int getShelfLifeDays();

    /** Apakah kantong ini boleh diberikan kepada pasien bergolongan darah tertentu. */
    public abstract boolean isCompatibleWith(BloodType recipient);

    public LocalDate getExpiryDate() { return collectionDate.plusDays(getShelfLifeDays()); }

    /** Kantong masih dipakai sampai hari kedaluwarsa itu sendiri. */
    public boolean isExpired(LocalDate today) { return today.isAfter(getExpiryDate()); }

    public long daysLeft(LocalDate today) { return ChronoUnit.DAYS.between(today, getExpiryDate()); }

    public boolean isAvailable(LocalDate today) { return status == Status.AVAILABLE && !isExpired(today); }

    public void markIssued(LocalDate today) throws ExpiredBloodException {
        if (isExpired(today)) {
            throw new ExpiredBloodException("Kantong " + id + " kedaluwarsa pada " + getExpiryDate());
        }
        if (status != Status.AVAILABLE) {
            throw new IllegalStateException("Kantong " + id + " sudah berstatus " + status);
        }
        status = Status.ISSUED;
    }

    public void markExpired() { status = Status.EXPIRED; }

    public void restoreStatus(Status s) { this.status = s; }

    public String getId() { return id; }
    public BloodType getBloodType() { return bloodType; }
    public String getDonorId() { return donorId; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public int getVolumeMl() { return volumeMl; }
    public Status getStatus() { return status; }

    @Override
    public String toString() {
        return id + " " + getComponent() + " " + bloodType + " exp " + getExpiryDate();
    }
}

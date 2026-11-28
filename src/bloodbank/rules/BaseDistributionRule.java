package bloodbank.rules;

import bloodbank.exceptions.StockInsufficientException;
import bloodbank.model.BloodType;
import bloodbank.model.BloodUnit;
import bloodbank.model.HospitalRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Kerangka pemilihan kantong. Langkahnya sama untuk semua aturan (saring, urutkan, ambil),
 * subclass hanya menentukan seberapa longgar penyaringannya.
 */
public abstract class BaseDistributionRule implements DistributionRule {

    /** Boleh memakai golongan darah lain yang kompatibel, bukan hanya yang sama persis. */
    protected abstract boolean allowCompatible();

    /** Boleh mengirim sebagian bila stok kurang dari jumlah yang diminta. */
    protected abstract boolean allowPartial();

    /** Sisa masa simpan minimal (hari) agar kantong masih layak dikirim. */
    protected abstract int minDaysLeft();

    @Override
    public List<BloodUnit> selectUnits(List<BloodUnit> inventory, HospitalRequest request, LocalDate today)
            throws StockInsufficientException {
        BloodType need = request.getPatient().getBloodType();
        List<BloodUnit> candidates = new ArrayList<>();
        for (BloodUnit u : inventory) {
            boolean sameComponent = u.getComponent() == request.getComponent();
            boolean usable = u.isAvailable(today) && u.daysLeft(today) >= minDaysLeft();
            boolean typeOk = u.getBloodType() == need || (allowCompatible() && u.isCompatibleWith(need));
            if (sameComponent && usable && typeOk) candidates.add(u);
        }
        // golongan sama dulu, lalu yang paling cepat kedaluwarsa (FEFO)
        candidates.sort(Comparator
                .comparingInt((BloodUnit u) -> u.getBloodType() == need ? 0 : 1)
                .thenComparing(BloodUnit::getExpiryDate)
                .thenComparing(BloodUnit::getId));

        int wanted = request.getQuantity();
        if (candidates.size() >= wanted) return new ArrayList<>(candidates.subList(0, wanted));
        if (allowPartial() && !candidates.isEmpty()) return new ArrayList<>(candidates);
        throw new StockInsufficientException(wanted, candidates.size());
    }
}

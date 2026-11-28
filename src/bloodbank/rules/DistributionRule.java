package bloodbank.rules;

import bloodbank.exceptions.StockInsufficientException;
import bloodbank.model.BloodUnit;
import bloodbank.model.HospitalRequest;

import java.time.LocalDate;
import java.util.List;

/** Kontrak aturan distribusi: memilih kantong mana yang dikirim untuk sebuah permintaan. */
public interface DistributionRule {
    String getName();

    List<BloodUnit> selectUnits(List<BloodUnit> inventory, HospitalRequest request, LocalDate today)
            throws StockInsufficientException;
}

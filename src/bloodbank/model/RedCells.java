package bloodbank.model;

import java.time.LocalDate;

public class RedCells extends BloodUnit {
    public RedCells(String id, BloodType bloodType, String donorId, LocalDate collectionDate, int volumeMl) {
        super(id, bloodType, donorId, collectionDate, volumeMl);
    }

    @Override
    public Component getComponent() { return Component.RED_CELLS; }

    @Override
    public int getShelfLifeDays() { return 42; }

    @Override
    public boolean isCompatibleWith(BloodType recipient) { return recipient.canReceiveRedCellsFrom(getBloodType()); }
}

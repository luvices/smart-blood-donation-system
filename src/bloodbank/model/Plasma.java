package bloodbank.model;

import java.time.LocalDate;

public class Plasma extends BloodUnit {
    public Plasma(String id, BloodType bloodType, String donorId, LocalDate collectionDate, int volumeMl) {
        super(id, bloodType, donorId, collectionDate, volumeMl);
    }

    @Override
    public Component getComponent() { return Component.PLASMA; }

    @Override
    public int getShelfLifeDays() { return 365; }

    @Override
    public boolean isCompatibleWith(BloodType recipient) { return recipient.canReceivePlasmaFrom(getBloodType()); }
}

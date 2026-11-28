package bloodbank.model;

import java.time.LocalDate;

public class Platelets extends BloodUnit {
    public Platelets(String id, BloodType bloodType, String donorId, LocalDate collectionDate, int volumeMl) {
        super(id, bloodType, donorId, collectionDate, volumeMl);
    }

    @Override
    public Component getComponent() { return Component.PLATELETS; }

    @Override
    public int getShelfLifeDays() { return 5; }

    @Override
    public boolean isCompatibleWith(BloodType recipient) { return recipient.sameAbo(getBloodType()); }
}

package bloodbank.model;

import java.time.LocalDate;

public class WholeBlood extends BloodUnit {
    public WholeBlood(String id, BloodType bloodType, String donorId, LocalDate collectionDate, int volumeMl) {
        super(id, bloodType, donorId, collectionDate, volumeMl);
    }

    @Override
    public Component getComponent() { return Component.WHOLE_BLOOD; }

    @Override
    public int getShelfLifeDays() { return 35; }

    @Override
    public boolean isCompatibleWith(BloodType recipient) { return getBloodType() == recipient; }
}

package bloodbank.rules;

/** Darurat: golongan kompatibel boleh, kiriman sebagian boleh, sisa masa simpan tidak dipersoalkan. */
public class EmergencyRule extends BaseDistributionRule {
    @Override public String getName() { return "Darurat"; }
    @Override protected boolean allowCompatible() { return true; }
    @Override protected boolean allowPartial() { return true; }
    @Override protected int minDaysLeft() { return 0; }
}

package bloodbank.rules;

/** Mendesak: golongan kompatibel boleh, tetapi jumlah harus penuh dan sisa masa simpan minimal 1 hari. */
public class UrgentRule extends BaseDistributionRule {
    @Override public String getName() { return "Mendesak"; }
    @Override protected boolean allowCompatible() { return true; }
    @Override protected boolean allowPartial() { return false; }
    @Override protected int minDaysLeft() { return 1; }
}

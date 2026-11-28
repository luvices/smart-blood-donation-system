package bloodbank.rules;

/** Rutin: hanya golongan yang sama persis, jumlah harus penuh, sisa masa simpan minimal 3 hari. */
public class RoutineRule extends BaseDistributionRule {
    @Override public String getName() { return "Rutin"; }
    @Override protected boolean allowCompatible() { return false; }
    @Override protected boolean allowPartial() { return false; }
    @Override protected int minDaysLeft() { return 3; }
}

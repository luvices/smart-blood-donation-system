package bloodbank.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Catatan satu kali pengiriman darah ke rumah sakit. */
public class Distribution {
    private final String id;
    private final String requestId;
    private final String hospitalName;
    private final String ruleName;
    private final int requested;
    private final List<String> unitIds;
    private final LocalDate date;

    public Distribution(String id, String requestId, String hospitalName, String ruleName,
                        int requested, List<String> unitIds, LocalDate date) {
        this.id = id;
        this.requestId = requestId;
        this.hospitalName = hospitalName;
        this.ruleName = ruleName;
        this.requested = requested;
        this.unitIds = new ArrayList<>(unitIds);
        this.date = date;
    }

    public String getId() { return id; }
    public String getRequestId() { return requestId; }
    public String getHospitalName() { return hospitalName; }
    public String getRuleName() { return ruleName; }
    public int getRequested() { return requested; }
    public int getIssued() { return unitIds.size(); }
    public List<String> getUnitIds() { return Collections.unmodifiableList(unitIds); }
    public LocalDate getDate() { return date; }
}

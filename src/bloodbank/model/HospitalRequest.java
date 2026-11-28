package bloodbank.model;

import java.time.LocalDate;

/** Permintaan darah dari rumah sakit. Urutan alami: urgensi dulu, lalu urutan kedatangan. */
public class HospitalRequest implements Comparable<HospitalRequest> {
    public enum Status { PENDING, FULFILLED, PARTIAL, BACKORDER }

    private final String id;
    private final Hospital hospital;
    private final Patient patient;
    private final Component component;
    private final int quantity;
    private final Urgency urgency;
    private final long sequence;
    private final LocalDate requestDate;
    private Status status;

    public HospitalRequest(String id, Hospital hospital, Patient patient, Component component, int quantity,
                           Urgency urgency, long sequence, LocalDate requestDate, Status status) {
        this.id = id;
        this.hospital = hospital;
        this.patient = patient;
        this.component = component;
        this.quantity = quantity;
        this.urgency = urgency;
        this.sequence = sequence;
        this.requestDate = requestDate;
        this.status = status;
    }

    @Override
    public int compareTo(HospitalRequest other) {
        int byUrgency = Integer.compare(urgency.getRank(), other.urgency.getRank());
        return byUrgency != 0 ? byUrgency : Long.compare(sequence, other.sequence);
    }

    public String getId() { return id; }
    public Hospital getHospital() { return hospital; }
    public Patient getPatient() { return patient; }
    public Component getComponent() { return component; }
    public int getQuantity() { return quantity; }
    public Urgency getUrgency() { return urgency; }
    public long getSequence() { return sequence; }
    public LocalDate getRequestDate() { return requestDate; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}

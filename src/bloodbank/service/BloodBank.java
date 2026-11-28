package bloodbank.service;

import bloodbank.exceptions.BloodBankException;
import bloodbank.exceptions.InvalidDataException;
import bloodbank.exceptions.StockInsufficientException;
import bloodbank.model.*;
import bloodbank.rules.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

/** Pengelola utama: pendonor, stok, antrean permintaan, dan distribusi. */
public class BloodBank {
    private final Clock clock;
    private final Map<String, Donor> donors = new LinkedHashMap<>();
    private final Map<String, Hospital> hospitals = new LinkedHashMap<>();
    private final List<BloodUnit> inventory = new ArrayList<>();
    private final Map<String, HospitalRequest> requests = new LinkedHashMap<>();
    private final PriorityQueue<HospitalRequest> queue = new PriorityQueue<>();
    private final List<Distribution> distributions = new ArrayList<>();

    private int donorSeq, hospitalSeq, unitSeq, requestSeq, distSeq;

    public BloodBank(Clock clock) { this.clock = clock; }

    public LocalDate today() { return LocalDate.now(clock); }

    // ---------- pendonor dan donasi ----------

    public Donor registerDonor(String name, BloodType type, LocalDate birth, double weightKg)
            throws InvalidDataException {
        if (birth == null || birth.isAfter(today())) throw new InvalidDataException("Tanggal lahir tidak valid");
        Donor d = new Donor(String.format("D%03d", donorSeq + 1), name, type, birth, weightKg);
        donorSeq++;
        donors.put(d.getId(), d);
        return d;
    }

    public Donor findDonor(String id) throws InvalidDataException {
        Donor d = donors.get(id == null ? "" : id.trim().toUpperCase());
        if (d == null) throw new InvalidDataException("Pendonor dengan ID " + id + " tidak ditemukan");
        return d;
    }

    public BloodUnit recordDonation(String donorId, Component component, int volumeMl) throws BloodBankException {
        return recordDonation(donorId, component, volumeMl, today());
    }

    public BloodUnit recordDonation(String donorId, Component component, int volumeMl, LocalDate date)
            throws BloodBankException {
        Donor d = findDonor(donorId);
        if (component == null) throw new InvalidDataException("Komponen darah wajib dipilih");
        if (date == null) throw new InvalidDataException("Tanggal donor wajib diisi");
        if (date.isAfter(today())) throw new InvalidDataException("Tanggal donor tidak boleh di masa depan");
        if (volumeMl < 50 || volumeMl > 600) throw new InvalidDataException("Volume harus antara 50 dan 600 ml");
        d.checkEligibility(date);
        BloodUnit u = BloodUnit.of(component, String.format("U%04d", ++unitSeq), d.getBloodType(), d.getId(), date, volumeMl);
        inventory.add(u);
        d.recordDonation(date);
        return u;
    }

    // ---------- rumah sakit dan permintaan ----------

    public Hospital registerHospital(String name, String city) throws InvalidDataException {
        Hospital h = new Hospital(String.format("H%03d", hospitalSeq + 1), name, city);
        hospitalSeq++;
        hospitals.put(h.getId(), h);
        return h;
    }

    public Hospital findHospital(String id) throws InvalidDataException {
        Hospital h = hospitals.get(id == null ? "" : id.trim().toUpperCase());
        if (h == null) throw new InvalidDataException("Rumah sakit dengan ID " + id + " tidak ditemukan");
        return h;
    }

    public HospitalRequest submitRequest(String hospitalId, String patientName, String diagnosis, BloodType type,
                                         Component component, int quantity, Urgency urgency)
            throws InvalidDataException {
        Hospital h = findHospital(hospitalId);
        if (component == null || urgency == null) throw new InvalidDataException("Komponen dan urgensi wajib diisi");
        if (quantity < 1 || quantity > 20) throw new InvalidDataException("Jumlah kantong harus antara 1 dan 20");
        int n = requestSeq + 1;
        Patient p = new Patient(String.format("P%03d", n), patientName, type, diagnosis);
        HospitalRequest r = new HospitalRequest(String.format("R%03d", n), h, p, component, quantity, urgency,
                n, today(), HospitalRequest.Status.PENDING);
        requestSeq = n;
        requests.put(r.getId(), r);
        queue.add(r);
        return r;
    }

    private DistributionRule ruleFor(Urgency u) {
        return switch (u) {
            case EMERGENCY -> new EmergencyRule();
            case URGENT -> new UrgentRule();
            case ROUTINE -> new RoutineRule();
        };
    }

    /** Memproses permintaan di kepala antrean. Bila stok kurang, permintaan berstatus BACKORDER. */
    public Distribution processNextRequest() throws BloodBankException {
        HospitalRequest r = queue.poll();
        if (r == null) throw new InvalidDataException("Antrean permintaan kosong");
        DistributionRule rule = ruleFor(r.getUrgency());
        try {
            List<BloodUnit> chosen = rule.selectUnits(inventory, r, today());
            List<String> ids = new ArrayList<>();
            for (BloodUnit u : chosen) {
                u.markIssued(today());
                ids.add(u.getId());
            }
            r.setStatus(chosen.size() == r.getQuantity() ? HospitalRequest.Status.FULFILLED
                    : HospitalRequest.Status.PARTIAL);
            Distribution d = new Distribution(String.format("X%03d", ++distSeq), r.getId(),
                    r.getHospital().getName(), rule.getName(), r.getQuantity(), ids, today());
            distributions.add(d);
            return d;
        } catch (StockInsufficientException e) {
            r.setStatus(HospitalRequest.Status.BACKORDER);
            throw e;
        }
    }

    /** Memproses seluruh antrean, mengembalikan satu baris laporan per permintaan. */
    public List<String> processAll() {
        List<String> report = new ArrayList<>();
        while (!queue.isEmpty()) {
            HospitalRequest head = queue.peek();
            try {
                Distribution d = processNextRequest();
                report.add(head.getId() + ": terkirim " + d.getIssued() + " dari " + d.getRequested() + " kantong");
            } catch (StockInsufficientException e) {
                report.add(head.getId() + ": ditunda (" + e.getMessage() + ")");
            } catch (BloodBankException e) {
                report.add(head.getId() + ": gagal (" + e.getMessage() + ")");
            }
        }
        return report;
    }

    /** Mengembalikan permintaan BACKORDER ke antrean, misalnya setelah stok bertambah. */
    public int requeueBackorders() {
        int n = 0;
        for (HospitalRequest r : requests.values()) {
            if (r.getStatus() == HospitalRequest.Status.BACKORDER) {
                r.setStatus(HospitalRequest.Status.PENDING);
                queue.add(r);
                n++;
            }
        }
        return n;
    }

    // ---------- stok ----------

    public List<BloodUnit> discardExpired() {
        List<BloodUnit> discarded = new ArrayList<>();
        for (BloodUnit u : inventory) {
            if (u.getStatus() == BloodUnit.Status.AVAILABLE && u.isExpired(today())) {
                u.markExpired();
                discarded.add(u);
            }
        }
        return discarded;
    }

    public int countAvailable(Component c, BloodType t) {
        int n = 0;
        for (BloodUnit u : inventory) {
            if (u.getComponent() == c && u.getBloodType() == t && u.isAvailable(today())) n++;
        }
        return n;
    }

    public List<BloodUnit> expiringWithin(int days) {
        List<BloodUnit> list = new ArrayList<>();
        for (BloodUnit u : inventory) {
            if (u.isAvailable(today()) && u.daysLeft(today()) <= days) list.add(u);
        }
        list.sort(Comparator.comparing(BloodUnit::getExpiryDate).thenComparing(BloodUnit::getId));
        return list;
    }

    public List<Donor> eligibleDonors() {
        List<Donor> list = new ArrayList<>();
        for (Donor d : donors.values()) if (d.isEligible(today())) list.add(d);
        return list;
    }

    // ---------- akses data ----------

    public Collection<Donor> getDonors() { return Collections.unmodifiableCollection(donors.values()); }
    public Collection<Hospital> getHospitals() { return Collections.unmodifiableCollection(hospitals.values()); }
    public List<BloodUnit> getInventory() { return Collections.unmodifiableList(inventory); }
    public Collection<HospitalRequest> getRequests() { return Collections.unmodifiableCollection(requests.values()); }
    public List<Distribution> getDistributions() { return Collections.unmodifiableList(distributions); }

    public HospitalRequest findRequest(String id) { return requests.get(id); }

    /** Isi antrean dalam urutan pelayanan, tanpa mengubah antrean aslinya. */
    public List<HospitalRequest> getQueueSnapshot() {
        List<HospitalRequest> list = new ArrayList<>(queue);
        Collections.sort(list);
        return list;
    }

    // ---------- pemulihan data dari berkas (dipakai DataStore) ----------

    public void restoreDonor(Donor d) { donors.put(d.getId(), d); }
    public void restoreHospital(Hospital h) { hospitals.put(h.getId(), h); }
    public void restoreUnit(BloodUnit u) { inventory.add(u); }
    public void restoreDistribution(Distribution d) { distributions.add(d); }

    public void restoreRequest(HospitalRequest r) {
        requests.put(r.getId(), r);
        if (r.getStatus() == HospitalRequest.Status.PENDING) queue.add(r);
    }

    /** Menyetel ulang penghitung ID agar ID baru tidak bentrok dengan data yang dimuat. */
    public void rebuildCounters() {
        donorSeq = maxNumber(donors.keySet());
        hospitalSeq = maxNumber(hospitals.keySet());
        requestSeq = maxNumber(requests.keySet());
        unitSeq = inventory.stream().mapToInt(u -> number(u.getId())).max().orElse(0);
        distSeq = distributions.stream().mapToInt(d -> number(d.getId())).max().orElse(0);
    }

    private static int maxNumber(Collection<String> ids) {
        return ids.stream().mapToInt(BloodBank::number).max().orElse(0);
    }

    private static int number(String id) { return Integer.parseInt(id.substring(1)); }
}

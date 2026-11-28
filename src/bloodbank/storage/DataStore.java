package bloodbank.storage;

import bloodbank.exceptions.BloodBankException;
import bloodbank.exceptions.InvalidDataException;
import bloodbank.model.*;
import bloodbank.service.BloodBank;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Penyimpanan ke berkas teks berpembatas "|". Baris berawalan # adalah judul kolom. */
public class DataStore {
    private static final String SEP = "|";
    private final Path dir;

    public DataStore(Path dir) { this.dir = dir; }

    public void save(BloodBank bank) throws IOException {
        Files.createDirectories(dir);

        List<String> donors = header("id|nama|golongan|tgl_lahir|berat_kg|donor_terakhir|jumlah_donor");
        for (Donor d : bank.getDonors()) {
            donors.add(String.join(SEP, d.getId(), d.getName(), d.getBloodType().getLabel(),
                    d.getBirthDate().toString(), String.valueOf(d.getWeightKg()),
                    d.getLastDonationDate() == null ? "" : d.getLastDonationDate().toString(),
                    String.valueOf(d.getDonationCount())));
        }
        write("donors.txt", donors);

        List<String> hospitals = header("id|nama|kota");
        for (Hospital h : bank.getHospitals()) hospitals.add(String.join(SEP, h.getId(), h.getName(), h.getCity()));
        write("hospitals.txt", hospitals);

        List<String> units = header("id|komponen|golongan|id_donor|tgl_ambil|volume_ml|status");
        for (BloodUnit u : bank.getInventory()) {
            units.add(String.join(SEP, u.getId(), u.getComponent().name(), u.getBloodType().getLabel(),
                    u.getDonorId(), u.getCollectionDate().toString(), String.valueOf(u.getVolumeMl()),
                    u.getStatus().name()));
        }
        write("units.txt", units);

        List<String> requests = header("id|id_rs|pasien|diagnosis|golongan|komponen|jumlah|urgensi|urutan|tgl|status");
        for (HospitalRequest r : bank.getRequests()) {
            requests.add(String.join(SEP, r.getId(), r.getHospital().getId(), r.getPatient().getName(),
                    r.getPatient().getDiagnosis(), r.getPatient().getBloodType().getLabel(),
                    r.getComponent().name(), String.valueOf(r.getQuantity()), r.getUrgency().name(),
                    String.valueOf(r.getSequence()), r.getRequestDate().toString(), r.getStatus().name()));
        }
        write("requests.txt", requests);

        List<String> dist = header("id|id_permintaan|rumah_sakit|aturan|diminta|tgl|id_kantong");
        for (Distribution d : bank.getDistributions()) {
            dist.add(String.join(SEP, d.getId(), d.getRequestId(), d.getHospitalName(), d.getRuleName(),
                    String.valueOf(d.getRequested()), d.getDate().toString(), String.join(",", d.getUnitIds())));
        }
        write("distributions.txt", dist);
    }

    public void load(BloodBank bank) throws IOException, BloodBankException {
        try {
            for (String[] f : read("donors.txt")) {
                Donor d = new Donor(f[0], f[1], BloodType.fromLabel(f[2]), LocalDate.parse(f[3]), Double.parseDouble(f[4]));
                d.restoreHistory(f[5].isEmpty() ? null : LocalDate.parse(f[5]), Integer.parseInt(f[6]));
                bank.restoreDonor(d);
            }
            for (String[] f : read("hospitals.txt")) bank.restoreHospital(new Hospital(f[0], f[1], f[2]));
            for (String[] f : read("units.txt")) {
                BloodUnit u = BloodUnit.of(Component.fromName(f[1]), f[0], BloodType.fromLabel(f[2]), f[3],
                        LocalDate.parse(f[4]), Integer.parseInt(f[5]));
                u.restoreStatus(BloodUnit.Status.valueOf(f[6]));
                bank.restoreUnit(u);
            }
            for (String[] f : read("requests.txt")) {
                Patient p = new Patient("P" + f[0].substring(1), f[2], BloodType.fromLabel(f[4]), f[3]);
                bank.restoreRequest(new HospitalRequest(f[0], bank.findHospital(f[1]), p, Component.fromName(f[5]),
                        Integer.parseInt(f[6]), Urgency.fromName(f[7]), Long.parseLong(f[8]),
                        LocalDate.parse(f[9]), HospitalRequest.Status.valueOf(f[10])));
            }
            for (String[] f : read("distributions.txt")) {
                List<String> ids = f[6].isEmpty() ? new ArrayList<>() : Arrays.asList(f[6].split(","));
                bank.restoreDistribution(new Distribution(f[0], f[1], f[2], f[3], Integer.parseInt(f[4]),
                        ids, LocalDate.parse(f[5])));
            }
        } catch (RuntimeException e) {
            throw new InvalidDataException("Berkas data rusak atau formatnya tidak sesuai: " + e.getMessage());
        }
        bank.rebuildCounters();
    }

    private List<String> header(String columns) {
        List<String> lines = new ArrayList<>();
        lines.add("#" + columns);
        return lines;
    }

    private void write(String name, List<String> lines) throws IOException {
        Files.write(dir.resolve(name), lines, StandardCharsets.UTF_8);
    }

    private List<String[]> read(String name) throws IOException {
        List<String[]> rows = new ArrayList<>();
        Path file = dir.resolve(name);
        if (!Files.exists(file)) return rows;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            rows.add(line.split("\\|", -1));
        }
        return rows;
    }
}

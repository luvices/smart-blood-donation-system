package bloodbank.ui;

import bloodbank.exceptions.BloodBankException;
import bloodbank.model.*;
import bloodbank.service.BloodBank;
import bloodbank.storage.DataStore;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Antarmuka teks untuk petugas bank darah. */
public class ConsoleApp {
    private final BloodBank bank;
    private final DataStore store;
    private final Scanner in = new Scanner(System.in);

    public ConsoleApp(BloodBank bank, DataStore store) {
        this.bank = bank;
        this.store = store;
    }

    public static void main(String[] args) {
        Path dir = Paths.get(args.length > 0 ? args[0] : "data");
        BloodBank bank = new BloodBank(Clock.systemDefaultZone());
        DataStore store = new DataStore(dir);
        try {
            store.load(bank);
        } catch (IOException | BloodBankException e) {
            System.out.println("Data lama tidak dapat dimuat: " + e.getMessage());
        }
        new ConsoleApp(bank, store).run();
    }

    private void run() {
        System.out.println("SISTEM DONOR DAN DISTRIBUSI DARAH");
        while (true) {
            printMenu();
            try {
                String choice = ask("Pilih menu");
                switch (choice) {
                    case "1" -> registerDonor();
                    case "2" -> recordDonation();
                    case "3" -> listDonors();
                    case "4" -> registerHospital();
                    case "5" -> submitRequest();
                    case "6" -> showQueue();
                    case "7" -> processNext();
                    case "8" -> processAll();
                    case "9" -> requeue();
                    case "10" -> showStock();
                    case "11" -> showExpiring();
                    case "12" -> discardExpired();
                    case "13" -> showDistributions();
                    case "14" -> { SampleData.load(bank); System.out.println("Data contoh dimuat."); }
                    case "0" -> { save(); System.out.println("Data tersimpan. Sampai jumpa."); return; }
                    default -> System.out.println("Menu tidak dikenal.");
                }
                save();
            } catch (BloodBankException e) {
                System.out.println("Gagal: " + e.getMessage());
            } catch (DateTimeParseException | NumberFormatException e) {
                System.out.println("Format input tidak valid. Gunakan tanggal yyyy-MM-dd dan angka yang benar.");
            } catch (NoSuchElementException e) {
                save();
                return;
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("Tanggal sistem: " + bank.today());
        System.out.println(" 1. Daftarkan pendonor          8. Proses semua permintaan");
        System.out.println(" 2. Catat donasi darah          9. Ajukan ulang permintaan tertunda");
        System.out.println(" 3. Daftar pendonor dan jadwal 10. Lihat stok darah");
        System.out.println(" 4. Daftarkan rumah sakit      11. Kantong mendekati kedaluwarsa");
        System.out.println(" 5. Ajukan permintaan darah    12. Buang kantong kedaluwarsa");
        System.out.println(" 6. Lihat antrean permintaan   13. Riwayat distribusi");
        System.out.println(" 7. Proses permintaan berikut  14. Muat data contoh");
        System.out.println(" 0. Simpan dan keluar");
    }

    // ---------- aksi menu ----------

    private void registerDonor() throws BloodBankException {
        String name = ask("Nama");
        BloodType type = BloodType.fromLabel(ask("Golongan darah (A+ A- B+ B- AB+ AB- O+ O-)"));
        LocalDate birth = LocalDate.parse(ask("Tanggal lahir (yyyy-MM-dd)"));
        double weight = Double.parseDouble(ask("Berat badan (kg)"));
        Donor d = bank.registerDonor(name, type, birth, weight);
        System.out.println("Pendonor terdaftar dengan ID " + d.getId());
    }

    private void recordDonation() throws BloodBankException {
        String id = ask("ID pendonor");
        Component c = askComponent();
        int volume = Integer.parseInt(ask("Volume (ml)"));
        BloodUnit u = bank.recordDonation(id, c, volume);
        System.out.println("Kantong " + u.getId() + " tercatat, kedaluwarsa " + u.getExpiryDate());
    }

    private void listDonors() {
        System.out.printf("%-5s %-18s %-4s %-4s %-12s %-12s %s%n",
                "ID", "Nama", "Gol", "Usia", "Donor akhir", "Boleh donor", "Status");
        for (Donor d : bank.getDonors()) {
            LocalDate next = d.getNextEligibleDate();
            System.out.printf("%-5s %-18s %-4s %-4d %-12s %-12s %s%n", d.getId(), d.getName(), d.getBloodType(),
                    d.getAge(bank.today()), orDash(d.getLastDonationDate()), orDash(next),
                    d.isEligible(bank.today()) ? "bisa donor" : "belum bisa");
        }
        System.out.println("Pendonor yang bisa donor hari ini: " + bank.eligibleDonors().size());
    }

    private void registerHospital() throws BloodBankException {
        Hospital h = bank.registerHospital(ask("Nama rumah sakit"), ask("Kota"));
        System.out.println("Rumah sakit terdaftar dengan ID " + h.getId());
    }

    private void submitRequest() throws BloodBankException {
        for (Hospital h : bank.getHospitals()) System.out.println("  " + h.getId() + "  " + h);
        String hospitalId = ask("ID rumah sakit");
        String patient = ask("Nama pasien");
        String diagnosis = ask("Diagnosis (boleh kosong)");
        BloodType type = BloodType.fromLabel(ask("Golongan darah pasien"));
        Component c = askComponent();
        int qty = Integer.parseInt(ask("Jumlah kantong"));
        Urgency u = askUrgency();
        HospitalRequest r = bank.submitRequest(hospitalId, patient, diagnosis, type, c, qty, u);
        System.out.println("Permintaan " + r.getId() + " masuk antrean (" + u + ")");
    }

    private void showQueue() {
        List<HospitalRequest> list = bank.getQueueSnapshot();
        if (list.isEmpty()) { System.out.println("Antrean kosong."); return; }
        System.out.printf("%-3s %-5s %-10s %-22s %-14s %-4s %-17s %s%n",
                "No", "ID", "Urgensi", "Rumah sakit", "Pasien", "Gol", "Komponen", "Jml");
        int i = 1;
        for (HospitalRequest r : list) {
            System.out.printf("%-3d %-5s %-10s %-22s %-14s %-4s %-17s %d%n", i++, r.getId(), r.getUrgency(),
                    r.getHospital().getName(), r.getPatient().getName(), r.getPatient().getBloodType(),
                    r.getComponent(), r.getQuantity());
        }
    }

    private void processNext() throws BloodBankException {
        HospitalRequest head = bank.getQueueSnapshot().stream().findFirst().orElse(null);
        try {
            Distribution d = bank.processNextRequest();
            printDistribution(d, head);
        } catch (bloodbank.exceptions.StockInsufficientException e) {
            System.out.println("Permintaan " + head.getId() + " ditunda. " + e.getMessage());
        }
    }

    private void processAll() {
        List<String> report = bank.processAll();
        if (report.isEmpty()) System.out.println("Antrean kosong.");
        report.forEach(line -> System.out.println("  " + line));
    }

    private void requeue() {
        System.out.println(bank.requeueBackorders() + " permintaan tertunda dikembalikan ke antrean.");
    }

    private void showStock() {
        System.out.printf("%-6s", "Gol");
        for (Component c : Component.values()) System.out.printf("%-18s", c);
        System.out.println("Total");
        for (BloodType t : BloodType.values()) {
            System.out.printf("%-6s", t);
            int total = 0;
            for (Component c : Component.values()) {
                int n = bank.countAvailable(c, t);
                total += n;
                System.out.printf("%-18d", n);
            }
            System.out.println(total);
        }
    }

    private void showExpiring() {
        int days = 7;
        List<BloodUnit> list = bank.expiringWithin(days);
        if (list.isEmpty()) { System.out.println("Tidak ada kantong yang kedaluwarsa dalam " + days + " hari."); return; }
        System.out.printf("%-6s %-17s %-4s %-12s %s%n", "ID", "Komponen", "Gol", "Kedaluwarsa", "Sisa hari");
        for (BloodUnit u : list) {
            System.out.printf("%-6s %-17s %-4s %-12s %d%n", u.getId(), u.getComponent(), u.getBloodType(),
                    u.getExpiryDate(), u.daysLeft(bank.today()));
        }
    }

    private void discardExpired() {
        List<BloodUnit> list = bank.discardExpired();
        if (list.isEmpty()) { System.out.println("Tidak ada kantong kedaluwarsa."); return; }
        int ml = 0;
        for (BloodUnit u : list) {
            ml += u.getVolumeMl();
            System.out.println("  Dibuang: " + u);
        }
        System.out.println(list.size() + " kantong dibuang, total " + ml + " ml.");
    }

    private void showDistributions() {
        if (bank.getDistributions().isEmpty()) { System.out.println("Belum ada distribusi."); return; }
        System.out.printf("%-5s %-6s %-12s %-24s %-9s %-7s %s%n", "ID", "Minta", "Tanggal", "Rumah sakit", "Aturan", "Kirim", "Kantong");
        for (Distribution d : bank.getDistributions()) {
            System.out.printf("%-5s %-6s %-12s %-24s %-9s %-7s %s%n", d.getId(), d.getRequestId(), d.getDate(),
                    d.getHospitalName(), d.getRuleName(), d.getIssued() + "/" + d.getRequested(),
                    String.join(",", d.getUnitIds()));
        }
    }

    private void printDistribution(Distribution d, HospitalRequest r) {
        String status = d.getIssued() == d.getRequested() ? "dipenuhi penuh" : "dipenuhi sebagian";
        System.out.println("Permintaan " + d.getRequestId() + " untuk " + r.getPatient().getName() + " ("
                + r.getPatient().getBloodType() + ") " + status + ": " + d.getIssued() + " dari "
                + d.getRequested() + " kantong, aturan " + d.getRuleName());
        System.out.println("Kantong dikirim: " + String.join(", ", d.getUnitIds()));
    }

    // ---------- bantuan input ----------

    private String ask(String prompt) {
        System.out.print(prompt + ": ");
        return in.nextLine().trim();
    }

    private Component askComponent() throws BloodBankException {
        Component[] all = Component.values();
        for (int i = 0; i < all.length; i++) System.out.println("  " + (i + 1) + ". " + all[i]);
        int n = Integer.parseInt(ask("Komponen (1-" + all.length + ")"));
        if (n < 1 || n > all.length) throw new bloodbank.exceptions.InvalidDataException("Pilihan komponen tidak ada");
        return all[n - 1];
    }

    private Urgency askUrgency() throws BloodBankException {
        Urgency[] all = Urgency.values();
        for (int i = 0; i < all.length; i++) System.out.println("  " + (i + 1) + ". " + all[i]);
        int n = Integer.parseInt(ask("Urgensi (1-" + all.length + ")"));
        if (n < 1 || n > all.length) throw new bloodbank.exceptions.InvalidDataException("Pilihan urgensi tidak ada");
        return all[n - 1];
    }

    private static String orDash(LocalDate d) { return d == null ? "-" : d.toString(); }

    private void save() {
        try {
            store.save(bank);
        } catch (IOException e) {
            System.out.println("Peringatan: data gagal disimpan (" + e.getMessage() + ")");
        }
    }
}

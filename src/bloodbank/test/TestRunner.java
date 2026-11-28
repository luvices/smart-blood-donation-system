package bloodbank.test;

import bloodbank.exceptions.*;
import bloodbank.model.*;
import bloodbank.service.BloodBank;
import bloodbank.storage.DataStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/** Pengujian skenario tanpa library eksternal. Tanggal sistem dikunci di 2026-12-01. */
public class TestRunner {
    private interface Body { void run() throws Exception; }

    private static int passed = 0, failed = 0;

    private static BloodBank newBank() {
        return new BloodBank(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
    }

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    private static void test(String id, String title, Body body) {
        try {
            body.run();
            passed++;
            System.out.printf("%-4s PASS  %s%n", id, title);
        } catch (Throwable t) {
            failed++;
            System.out.printf("%-4s FAIL  %s -> %s%n", id, title, t);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void expect(Class<T> type, Body body) throws Exception {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError("exception salah: " + t);
        }
        throw new AssertionError("exception " + type.getSimpleName() + " tidak muncul");
    }

    private static Donor donor(BloodBank b, String name, BloodType t) throws Exception {
        return b.registerDonor(name, t, LocalDate.of(1996, 5, 5), 60);
    }

    public static void main(String[] args) {
        test("T01", "Registrasi pendonor valid", () -> {
            BloodBank b = newBank();
            Donor d = donor(b, "Ani", BloodType.A_POS);
            check(d.getId().equals("D001"), "ID pertama harus D001");
            check(b.getDonors().size() == 1, "jumlah pendonor 1");
        });

        test("T02", "Registrasi dengan nama kosong ditolak", () ->
            expect(InvalidDataException.class, () -> newBank().registerDonor(" ", BloodType.O_POS, LocalDate.of(1996, 5, 5), 60)));

        test("T03", "Donasi tercatat dan masa simpan sesuai komponen", () -> {
            BloodBank b = newBank();
            Donor d1 = donor(b, "Ani", BloodType.A_POS);
            Donor d2 = donor(b, "Budi", BloodType.B_POS);
            BloodUnit red = b.recordDonation(d1.getId(), Component.RED_CELLS, 350);
            BloodUnit plt = b.recordDonation(d2.getId(), Component.PLATELETS, 250);
            check(red.getExpiryDate().equals(TODAY.plusDays(42)), "sel darah merah 42 hari");
            check(plt.getExpiryDate().equals(TODAY.plusDays(5)), "trombosit 5 hari");
            check(d1.getLastDonationDate().equals(TODAY) && d1.getDonationCount() == 1, "riwayat donor diperbarui");
        });

        test("T04", "Donor ulang sebelum 60 hari ditolak", () -> {
            BloodBank b = newBank();
            Donor d = donor(b, "Ani", BloodType.A_POS);
            b.recordDonation(d.getId(), Component.RED_CELLS, 350, TODAY.minusDays(59));
            expect(DonorNotEligibleException.class, () -> b.recordDonation(d.getId(), Component.RED_CELLS, 350));
            Donor e = donor(b, "Budi", BloodType.B_POS);
            b.recordDonation(e.getId(), Component.RED_CELLS, 350, TODAY.minusDays(60));
            b.recordDonation(e.getId(), Component.RED_CELLS, 350);
            check(e.getDonationCount() == 2, "tepat 60 hari boleh donor");
        });

        test("T05", "Donor di bawah berat 45 kg atau di luar usia 17-60 ditolak", () -> {
            BloodBank b = newBank();
            Donor ringan = b.registerDonor("Cici", BloodType.O_POS, LocalDate.of(1998, 1, 1), 44.5);
            Donor muda = b.registerDonor("Dodi", BloodType.O_POS, LocalDate.of(2010, 1, 1), 55);
            Donor tua = b.registerDonor("Eko", BloodType.O_POS, LocalDate.of(1960, 1, 1), 70);
            expect(DonorNotEligibleException.class, () -> b.recordDonation(ringan.getId(), Component.RED_CELLS, 350));
            expect(DonorNotEligibleException.class, () -> b.recordDonation(muda.getId(), Component.RED_CELLS, 350));
            expect(DonorNotEligibleException.class, () -> b.recordDonation(tua.getId(), Component.RED_CELLS, 350));
            check(b.getInventory().isEmpty(), "tidak ada kantong yang tercatat");
        });

        test("T06", "Kecocokan sel darah merah mengikuti ABO dan rhesus", () -> {
            BloodUnit oNeg = BloodUnit.of(Component.RED_CELLS, "U1", BloodType.O_NEG, "D1", TODAY, 350);
            BloodUnit aPos = BloodUnit.of(Component.RED_CELLS, "U2", BloodType.A_POS, "D2", TODAY, 350);
            check(oNeg.isCompatibleWith(BloodType.AB_POS), "O- ke AB+ boleh");
            check(oNeg.isCompatibleWith(BloodType.B_NEG), "O- ke B- boleh");
            check(!aPos.isCompatibleWith(BloodType.O_POS), "A+ ke O+ tidak boleh");
            check(!aPos.isCompatibleWith(BloodType.A_NEG), "A+ ke A- tidak boleh (rhesus)");
            BloodUnit whole = BloodUnit.of(Component.WHOLE_BLOOD, "U3", BloodType.O_NEG, "D1", TODAY, 450);
            check(!whole.isCompatibleWith(BloodType.AB_POS), "darah lengkap harus golongan sama");
        });

        test("T07", "Kecocokan plasma kebalikan dari sel darah merah", () -> {
            BloodUnit abPlasma = BloodUnit.of(Component.PLASMA, "U1", BloodType.AB_POS, "D1", TODAY, 300);
            BloodUnit oPlasma = BloodUnit.of(Component.PLASMA, "U2", BloodType.O_POS, "D2", TODAY, 300);
            check(abPlasma.isCompatibleWith(BloodType.O_NEG), "plasma AB untuk semua golongan");
            check(!oPlasma.isCompatibleWith(BloodType.A_POS), "plasma O tidak untuk A");
            check(oPlasma.isCompatibleWith(BloodType.O_NEG), "plasma O untuk O");
        });

        test("T08", "Permintaan rutin tanpa golongan sama jadi backorder", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor d = donor(b, "Ani", BloodType.O_POS);
            b.recordDonation(d.getId(), Component.RED_CELLS, 350);
            HospitalRequest r = b.submitRequest("H001", "Pasien A", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.ROUTINE);
            expect(StockInsufficientException.class, b::processNextRequest);
            check(r.getStatus() == HospitalRequest.Status.BACKORDER, "status BACKORDER");
            check(b.getQueueSnapshot().isEmpty(), "antrean kosong");
            check(b.requeueBackorders() == 1 && b.getQueueSnapshot().size() == 1, "dapat diajukan ulang");
        });

        test("T09", "Permintaan darurat dipenuhi sebagian, golongan sama didahulukan", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor a = donor(b, "Ani", BloodType.A_POS);
            Donor o = donor(b, "Oka", BloodType.O_NEG);
            BloodUnit unitO = b.recordDonation(o.getId(), Component.RED_CELLS, 350);
            BloodUnit unitA = b.recordDonation(a.getId(), Component.RED_CELLS, 350);
            HospitalRequest r = b.submitRequest("H001", "Pasien A", "Perdarahan", BloodType.A_POS, Component.RED_CELLS, 3, Urgency.EMERGENCY);
            Distribution d = b.processNextRequest();
            check(d.getIssued() == 2 && d.getRequested() == 3, "terkirim 2 dari 3");
            check(d.getUnitIds().get(0).equals(unitA.getId()), "golongan sama dikirim lebih dulu");
            check(r.getStatus() == HospitalRequest.Status.PARTIAL, "status PARTIAL");
            check(unitO.getStatus() == BloodUnit.Status.ISSUED, "O- ikut terkirim");
        });

        test("T10", "Antrean memprioritaskan darurat di atas rutin", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor d1 = donor(b, "Ani", BloodType.A_POS);
            Donor d2 = donor(b, "Budi", BloodType.A_POS);
            b.recordDonation(d1.getId(), Component.RED_CELLS, 350);
            b.recordDonation(d2.getId(), Component.RED_CELLS, 350);
            b.submitRequest("H001", "Rutin 1", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.ROUTINE);
            b.submitRequest("H001", "Mendesak 1", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.URGENT);
            b.submitRequest("H001", "Darurat 1", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.EMERGENCY);
            check(b.getQueueSnapshot().get(0).getPatient().getName().equals("Darurat 1"), "darurat di urutan pertama");
            check(b.getQueueSnapshot().get(1).getPatient().getName().equals("Mendesak 1"), "mendesak kedua");
            check(b.processNextRequest().getRequestId().equals("R003"), "R003 (darurat) diproses pertama");
        });

        test("T11", "Kantong yang paling cepat kedaluwarsa dikirim lebih dulu (FEFO)", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor d1 = donor(b, "Ani", BloodType.A_POS);
            Donor d2 = donor(b, "Budi", BloodType.A_POS);
            BloodUnit baru = b.recordDonation(d1.getId(), Component.RED_CELLS, 350, TODAY.minusDays(1));
            BloodUnit lama = b.recordDonation(d2.getId(), Component.RED_CELLS, 350, TODAY.minusDays(20));
            b.submitRequest("H001", "Pasien", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.ROUTINE);
            Distribution d = b.processNextRequest();
            check(d.getUnitIds().get(0).equals(lama.getId()), "kantong lama dikirim");
            check(baru.getStatus() == BloodUnit.Status.AVAILABLE, "kantong baru tetap tersedia");
        });

        test("T12", "Kantong kedaluwarsa tidak dikirim, dibuang, dan ditolak saat dikeluarkan", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor d = donor(b, "Ani", BloodType.A_POS);
            BloodUnit u = b.recordDonation(d.getId(), Component.PLATELETS, 250, TODAY.minusDays(6));
            check(u.isExpired(TODAY), "trombosit 6 hari sudah kedaluwarsa");
            b.submitRequest("H001", "Pasien", "", BloodType.A_POS, Component.PLATELETS, 1, Urgency.EMERGENCY);
            expect(StockInsufficientException.class, b::processNextRequest);
            check(b.discardExpired().size() == 1 && u.getStatus() == BloodUnit.Status.EXPIRED, "kantong dibuang");
            expect(ExpiredBloodException.class, () -> u.markIssued(TODAY));
        });

        test("T13", "Data tersimpan ke berkas dan dapat dimuat kembali", () -> {
            Path dir = Files.createTempDirectory("bankdarah-uji");
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            Donor d = donor(b, "Ani", BloodType.A_POS);
            b.recordDonation(d.getId(), Component.RED_CELLS, 350);
            b.submitRequest("H001", "Pasien", "Anemia", BloodType.B_POS, Component.RED_CELLS, 2, Urgency.URGENT);
            new DataStore(dir).save(b);

            BloodBank copy = newBank();
            new DataStore(dir).load(copy);
            check(copy.getDonors().size() == 1 && copy.getInventory().size() == 1, "pendonor dan kantong terbaca");
            check(copy.getQueueSnapshot().size() == 1, "antrean terbaca");
            check(copy.findDonor("D001").getLastDonationDate().equals(TODAY), "riwayat donor terbaca");
            Donor baru = copy.registerDonor("Baru", BloodType.O_POS, LocalDate.of(1990, 1, 1), 60);
            check(baru.getId().equals("D002"), "ID lanjut dari data yang dimuat");
        });

        test("T14", "Jumlah permintaan atau ID rumah sakit tidak valid ditolak", () -> {
            BloodBank b = newBank();
            b.registerHospital("RS Uji", "Kota");
            expect(InvalidDataException.class, () -> b.submitRequest("H001", "P", "", BloodType.A_POS, Component.RED_CELLS, 0, Urgency.ROUTINE));
            expect(InvalidDataException.class, () -> b.submitRequest("H001", "P", "", BloodType.A_POS, Component.RED_CELLS, 21, Urgency.ROUTINE));
            expect(InvalidDataException.class, () -> b.submitRequest("H999", "P", "", BloodType.A_POS, Component.RED_CELLS, 1, Urgency.ROUTINE));
        });

        System.out.println();
        System.out.println("Hasil: " + passed + " lulus, " + failed + " gagal, total " + (passed + failed));
        if (failed > 0) System.exit(1);
    }
}

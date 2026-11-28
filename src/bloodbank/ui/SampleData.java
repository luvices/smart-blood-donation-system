package bloodbank.ui;

import bloodbank.exceptions.BloodBankException;
import bloodbank.model.BloodType;
import bloodbank.model.Component;
import bloodbank.service.BloodBank;

import java.time.LocalDate;

/** Data contoh untuk demonstrasi. Tanggal donor dibuat relatif terhadap hari ini. */
public final class SampleData {
    private SampleData() { }

    public static void load(BloodBank bank) throws BloodBankException {
        bank.registerHospital("RS Harapan Sehat", "Tasikmalaya");
        bank.registerHospital("RSUD Tamansari", "Tasikmalaya");
        bank.registerHospital("Klinik Utama Mugarsari", "Tasikmalaya");

        Object[][] rows = {
            // nama, golongan, lahir, berat, komponen, volume, hari yang lalu
            {"Ahmad Fauzi", BloodType.O_NEG, "1995-03-12", 62.0, Component.RED_CELLS, 350, 10},
            {"Siti Rahma", BloodType.A_POS, "1998-07-21", 55.0, Component.RED_CELLS, 350, 41},
            {"Budi Santoso", BloodType.B_POS, "1990-11-02", 70.0, Component.WHOLE_BLOOD, 450, 36},
            {"Dewi Lestari", BloodType.AB_POS, "2000-01-30", 52.0, Component.PLASMA, 300, 20},
            {"Rizky Pratama", BloodType.O_POS, "1997-05-18", 68.0, Component.RED_CELLS, 350, 5},
            {"Nurul Aini", BloodType.A_NEG, "1999-09-09", 50.0, Component.PLATELETS, 250, 4},
            {"Hendra Wijaya", BloodType.B_NEG, "1988-12-25", 75.0, Component.RED_CELLS, 350, 15},
            {"Maya Putri", BloodType.O_POS, "2001-04-14", 58.0, Component.RED_CELLS, 350, 12},
            {"Andi Saputra", BloodType.A_POS, "1993-08-08", 64.0, Component.RED_CELLS, 350, 8},
            {"Lina Marlina", BloodType.A_POS, "1996-02-27", 57.0, Component.PLATELETS, 250, 2},
        };
        for (Object[] r : rows) {
            var donor = bank.registerDonor((String) r[0], (BloodType) r[1], LocalDate.parse((String) r[2]), (Double) r[3]);
            LocalDate date = bank.today().minusDays((Integer) r[6]);
            bank.recordDonation(donor.getId(), (Component) r[4], (Integer) r[5], date);
        }
    }
}

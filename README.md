# Smart Blood Donation and Distribution System

Tugas UAS Pemrograman Berorientasi Objek 2026/2027, Program Studi Informatika, Universitas Siliwangi.
Tema D17. Kelas E.

| Nama | NPM |
|---|---|
| Deanka Rizq Gumilar | 257006111137 |
| Fahmi Miftahudin | 257006111146 |
| Dafa Zahran | 257006111188 |

Aplikasi Java (konsol dan grafis) untuk mengelola pendonor, stok kantong darah, permintaan rumah sakit, dan distribusi darah. Antarmuka grafis memakai Swing bawaan JDK.

## Kebutuhan

JDK 21 atau lebih baru. Tidak ada pustaka tambahan.

## Kompilasi dan menjalankan

Linux atau macOS:

```
./build.sh
java -cp out bloodbank.ui.ConsoleApp   # versi konsol
java -cp out bloodbank.ui.GuiApp       # versi grafis
```

Windows:

```
build.bat
java -cp out bloodbank.ui.ConsoleApp   # versi konsol
java -cp out bloodbank.ui.GuiApp       # versi grafis
```

Data disimpan di folder `data/` (dibuat otomatis). Untuk mencoba cepat, pilih menu 14 (Muat data contoh).
Folder data lain dapat dipakai dengan `java -cp out bloodbank.ui.ConsoleApp folder_lain`.

## Pengujian

```
java -cp out bloodbank.test.TestRunner
```

Menjalankan 14 skenario dengan tanggal sistem dikunci di 2026-12-01. Contoh keluaran ada di `test_output.txt`.

## Struktur

```
src/bloodbank/
  model/       Person, Donor, Patient, Hospital, BloodUnit (WholeBlood, RedCells, Platelets, Plasma),
               HospitalRequest, Distribution, BloodType, Component, Urgency
  rules/       DistributionRule, BaseDistributionRule, EmergencyRule, UrgentRule, RoutineRule
  service/     BloodBank
  storage/     DataStore
  exceptions/  BloodBankException dan empat turunannya
  ui/          ConsoleApp (konsol), GuiApp (Swing), SampleData
  test/        TestRunner
docs/diagram/  Diagram UML (use case, class, sequence, activity, penyimpanan)
```

## Aturan utama

- Donor: usia 17 sampai 60 tahun, berat minimal 45 kg, jeda minimal 60 hari.
- Masa simpan: darah lengkap 35 hari, sel darah merah 42, trombosit 5, plasma 365.
- Antrean permintaan: urgensi (darurat, mendesak, rutin), lalu urutan kedatangan.
- Pemilihan kantong: golongan sama dulu, lalu yang paling cepat kedaluwarsa.

Aturan medis disederhanakan untuk simulasi dan bukan untuk penggunaan klinis.

package bloodbank.ui;

import bloodbank.exceptions.BloodBankException;
import bloodbank.exceptions.InvalidDataException;
import bloodbank.exceptions.StockInsufficientException;
import bloodbank.model.BloodType;
import bloodbank.model.BloodUnit;
import bloodbank.model.Component;
import bloodbank.model.Distribution;
import bloodbank.model.Donor;
import bloodbank.model.Hospital;
import bloodbank.model.HospitalRequest;
import bloodbank.model.Urgency;
import bloodbank.service.BloodBank;
import bloodbank.storage.DataStore;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Antarmuka grafis (Swing) untuk petugas bank darah. Memakai service yang sama dengan ConsoleApp. */
public class GuiApp extends JFrame {
    private final BloodBank bank;
    private final DataStore store;

    private final JLabel statusLabel = new JLabel();
    private final JTextArea logArea = new JTextArea(5, 40);

    private final DefaultTableModel donorModel = tableModel(
            "ID", "Nama", "Golongan", "Usia", "Donor Terakhir", "Boleh Donor");
    private final DefaultTableModel hospitalModel = tableModel("ID", "Nama", "Kota");
    private final DefaultTableModel queueModel = tableModel(
            "No", "ID", "Urgensi", "Rumah Sakit", "Pasien", "Golongan", "Komponen", "Jumlah");
    private final DefaultTableModel stockModel = tableModel(
            "Golongan", "Darah Lengkap", "Sel Darah Merah", "Trombosit", "Plasma", "Total");
    private final DefaultTableModel expiringModel = tableModel(
            "Kantong", "Komponen", "Golongan", "Kedaluwarsa", "Sisa Hari");
    private final DefaultTableModel distributionModel = tableModel(
            "ID", "Permintaan", "Tanggal", "Rumah Sakit", "Aturan", "Terkirim", "Kantong");

    private final JComboBox<IdItem> donorBox = new JComboBox<>();
    private final JComboBox<IdItem> hospitalBox = new JComboBox<>();
    private boolean refreshing;

    public GuiApp(BloodBank bank, DataStore store) {
        super("Sistem Donor dan Distribusi Darah - Tema D17");
        this.bank = bank;
        this.store = store;

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        setJMenuBar(buildMenu());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { saveAndExit(); }
        });

        setSize(1120, 760);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);
        refreshAll();
    }

    public static void main(String[] args) {
        Path dir = Paths.get(args.length > 0 ? args[0] : "data");
        BloodBank bank = new BloodBank(Clock.systemDefaultZone());
        DataStore store = new DataStore(dir);
        SwingUtilities.invokeLater(() -> {
            try {
                store.load(bank);
            } catch (IOException | BloodBankException e) {
                JOptionPane.showMessageDialog(null, "Data lama tidak dapat dimuat: " + e.getMessage(),
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            new GuiApp(bank, store).setVisible(true);
        });
    }

    // ---------- kerangka jendela ----------

    private JPanel buildHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JLabel title = new JLabel("Sistem Donor dan Distribusi Darah");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton sample = new JButton("Muat Data Contoh");
        sample.addActionListener(e -> loadSample());
        JButton save = new JButton("Simpan");
        save.addActionListener(e -> { save(); refreshStatus(); });
        actions.add(sample);
        actions.add(save);

        panel.add(title, BorderLayout.WEST);
        panel.add(actions, BorderLayout.EAST);
        return panel;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Pendonor", buildDonorTab());
        tabs.addTab("Rumah Sakit & Permintaan", buildHospitalTab());
        tabs.addTab("Antrean & Distribusi", buildQueueTab());
        tabs.addTab("Stok Darah", buildStockTab());
        tabs.addTab("Riwayat Distribusi", buildHistoryTab());
        return tabs;
    }

    private JPanel buildFooter() {
        JPanel panel = new JPanel(new BorderLayout(6, 4));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 12));

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 12f));
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setPreferredSize(new Dimension(100, 110));
        logScroll.setBorder(BorderFactory.createTitledBorder("Catatan aktivitas"));

        panel.add(statusLabel, BorderLayout.NORTH);
        panel.add(logScroll, BorderLayout.CENTER);
        return panel;
    }

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu data = new JMenu("Data");
        JMenuItem sample = new JMenuItem("Muat Data Contoh");
        sample.addActionListener(e -> loadSample());
        JMenuItem save = new JMenuItem("Simpan Sekarang");
        save.addActionListener(e -> { save(); refreshStatus(); });
        JMenuItem exit = new JMenuItem("Simpan dan Keluar");
        exit.addActionListener(e -> saveAndExit());
        data.add(sample);
        data.add(save);
        data.addSeparator();
        data.add(exit);
        bar.add(data);
        return bar;
    }

    // ---------- tab pendonor ----------

    private JPanel buildDonorTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JTextField nameField = new JTextField(14);
        JComboBox<BloodType> typeBox = new JComboBox<>(BloodType.values());
        JTextField birthField = new JTextField("1998-01-01", 10);
        JTextField weightField = new JTextField("60", 5);
        JButton register = new JButton("Daftarkan Pendonor");
        register.addActionListener(e -> {
            try {
                Donor d = bank.registerDonor(nameField.getText(), selected(typeBox),
                        LocalDate.parse(birthField.getText().trim()), parseDouble(weightField.getText()));
                log("Pendonor terdaftar: " + d.getId() + " - " + d.getName() + " (" + d.getBloodType() + ")");
                nameField.setText("");
                refreshAll();
            } catch (BloodBankException ex) {
                error(ex.getMessage());
            } catch (DateTimeParseException | NumberFormatException ex) {
                error("Format tanggal (yyyy-MM-dd) atau berat badan tidak valid.");
            }
        });

        JPanel registerForm = formPanel(new String[]{"Nama", "Golongan", "Tgl Lahir", "Berat (kg)"},
                new JComponent[]{nameField, typeBox, birthField, weightField}, register);

        JComboBox<Component> componentBox = new JComboBox<>(Component.values());
        JTextField volumeField = new JTextField("350", 5);
        JButton donate = new JButton("Catat Donasi");
        donate.addActionListener(e -> {
            try {
                IdItem donor = selected(donorBox);
                if (donor == null) throw new InvalidDataException("Belum ada pendonor terdaftar");
                BloodUnit u = bank.recordDonation(donor.id, selected(componentBox),
                        Integer.parseInt(volumeField.getText().trim()));
                log("Kantong " + u.getId() + " tercatat, kedaluwarsa " + u.getExpiryDate()
                        + " (pendonor " + donor.id + ")");
                refreshAll();
            } catch (BloodBankException ex) {
                error(ex.getMessage());
            } catch (NumberFormatException ex) {
                error("Volume harus berupa angka.");
            }
        });

        JPanel donationForm = formPanel(new String[]{"Pendonor", "Komponen", "Volume (ml)"},
                new JComponent[]{donorBox, componentBox, volumeField}, donate);

        JPanel west = new JPanel();
        west.setLayout(new BoxLayout(west, BoxLayout.Y_AXIS));
        west.add(titled("Pendaftaran Pendonor", registerForm));
        west.add(titled("Catat Donasi", donationForm));
        west.setPreferredSize(new Dimension(360, 400));
        root.add(west, BorderLayout.WEST);
        root.add(new JScrollPane(new JTable(donorModel)), BorderLayout.CENTER);
        return root;
    }

    // ---------- tab rumah sakit dan permintaan ----------

    private JPanel buildHospitalTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JTextField hospitalName = new JTextField(14);
        JTextField cityField = new JTextField("Tasikmalaya", 12);
        JButton addHospital = new JButton("Daftarkan Rumah Sakit");
        addHospital.addActionListener(e -> {
            try {
                Hospital h = bank.registerHospital(hospitalName.getText(), cityField.getText());
                log("Rumah sakit terdaftar: " + h.getId() + " - " + h);
                hospitalName.setText("");
                refreshAll();
            } catch (BloodBankException ex) {
                error(ex.getMessage());
            }
        });
        JPanel hospitalForm = formPanel(new String[]{"Nama", "Kota"},
                new JComponent[]{hospitalName, cityField}, addHospital);

        JTextField patientField = new JTextField(14);
        JTextField diagnosisField = new JTextField(14);
        JComboBox<BloodType> typeBox = new JComboBox<>(BloodType.values());
        JComboBox<Component> componentBox = new JComboBox<>(Component.values());
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
        JComboBox<Urgency> urgencyBox = new JComboBox<>(Urgency.values());
        JButton submit = new JButton("Ajukan Permintaan");
        submit.addActionListener(e -> {
            try {
                IdItem hospital = selected(hospitalBox);
                if (hospital == null) throw new InvalidDataException("Belum ada rumah sakit terdaftar");
                HospitalRequest r = bank.submitRequest(hospital.id, patientField.getText(),
                        diagnosisField.getText(), selected(typeBox), selected(componentBox),
                        (Integer) quantity.getValue(), selected(urgencyBox));
                log("Permintaan " + r.getId() + " masuk antrean (" + r.getUrgency() + ", "
                        + r.getQuantity() + " kantong " + r.getComponent() + " " + r.getPatient().getBloodType() + ")");
                patientField.setText("");
                refreshAll();
            } catch (BloodBankException ex) {
                error(ex.getMessage());
            }
        });
        JPanel requestForm = formPanel(
                new String[]{"Rumah Sakit", "Pasien", "Diagnosis", "Golongan", "Komponen", "Jumlah", "Urgensi"},
                new JComponent[]{hospitalBox, patientField, diagnosisField, typeBox, componentBox, quantity, urgencyBox},
                submit);

        JPanel west = new JPanel();
        west.setLayout(new BoxLayout(west, BoxLayout.Y_AXIS));
        west.add(titled("Rumah Sakit", hospitalForm));
        west.add(titled("Permintaan Darah", requestForm));
        west.setPreferredSize(new Dimension(360, 400));

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(new JScrollPane(new JTable(hospitalModel)), BorderLayout.NORTH);
        center.add(new JScrollPane(new JTable(queueModel)), BorderLayout.CENTER);

        root.add(west, BorderLayout.WEST);
        root.add(center, BorderLayout.CENTER);
        return root;
    }

    // ---------- tab antrean dan distribusi ----------

    private JPanel buildQueueTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JButton processNext = new JButton("Proses Permintaan Berikut");
        processNext.addActionListener(e -> processNextRequest());
        JButton processAll = new JButton("Proses Semua");
        processAll.addActionListener(e -> {
            List<String> report = bank.processAll();
            if (report.isEmpty()) log("Antrean kosong.");
            report.forEach(line -> log("  " + line));
            refreshAll();
        });
        JButton requeue = new JButton("Ajukan Ulang yang Tertunda");
        requeue.addActionListener(e -> {
            log(bank.requeueBackorders() + " permintaan tertunda dikembalikan ke antrean.");
            refreshAll();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.add(processNext);
        actions.add(processAll);
        actions.add(requeue);

        root.add(actions, BorderLayout.NORTH);
        root.add(new JScrollPane(new JTable(queueModel)), BorderLayout.CENTER);
        return root;
    }

    private void processNextRequest() {
        List<HospitalRequest> queue = bank.getQueueSnapshot();
        if (queue.isEmpty()) {
            log("Antrean kosong.");
            return;
        }
        HospitalRequest head = queue.get(0);
        try {
            Distribution d = bank.processNextRequest();
            String status = d.getIssued() == d.getRequested() ? "dipenuhi penuh" : "dipenuhi sebagian";
            log("Permintaan " + d.getRequestId() + " untuk " + head.getPatient().getName() + " "
                    + status + ": " + d.getIssued() + " dari " + d.getRequested()
                    + " kantong, aturan " + d.getRuleName());
            log("  Kantong dikirim: " + String.join(", ", d.getUnitIds()));
        } catch (StockInsufficientException ex) {
            log("Permintaan " + head.getId() + " ditunda. " + ex.getMessage());
        } catch (BloodBankException ex) {
            error(ex.getMessage());
        }
        refreshAll();
    }

    // ---------- tab stok ----------

    private JPanel buildStockTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));

        JPanel top = new JPanel(new BorderLayout(0, 6));
        JButton refresh = new JButton("Perbarui");
        refresh.addActionListener(e -> refreshAll());
        JButton discard = new JButton("Buang Kantong Kedaluwarsa");
        discard.addActionListener(e -> {
            List<BloodUnit> removed = bank.discardExpired();
            if (removed.isEmpty()) {
                log("Tidak ada kantong kedaluwarsa.");
            } else {
                int ml = 0;
                for (BloodUnit u : removed) {
                    ml += u.getVolumeMl();
                    log("  Dibuang: " + u);
                }
                log(removed.size() + " kantong dibuang, total " + ml + " ml.");
            }
            refreshAll();
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        actions.add(refresh);
        actions.add(discard);

        JTable stockTable = new JTable(stockModel);
        stockTable.setRowHeight(24);
        top.add(actions, BorderLayout.NORTH);
        top.add(new JScrollPane(stockTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setBorder(BorderFactory.createTitledBorder("Kantong mendekati kedaluwarsa (7 hari ke depan)"));
        bottom.add(new JScrollPane(new JTable(expiringModel)), BorderLayout.CENTER);

        root.add(top, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        bottom.setPreferredSize(new Dimension(100, 220));
        return root;
    }

    // ---------- tab riwayat distribusi ----------

    private JPanel buildHistoryTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));
        root.add(new JScrollPane(new JTable(distributionModel)), BorderLayout.CENTER);
        return root;
    }

    // ---------- penyegaran tampilan ----------

    private void refreshAll() {
        if (refreshing) return;
        refreshing = true;
        try {
            refreshDonors();
            refreshHospitals();
            refreshQueue();
            refreshStock();
            refreshExpiring();
            refreshDistributions();
            refreshStatus();
        } finally {
            refreshing = false;
        }
    }

    private void refreshDonors() {
        donorModel.setRowCount(0);
        String selectedId = selectedId(donorBox);
        donorBox.removeAllItems();
        for (Donor d : bank.getDonors()) {
            LocalDate next = d.getNextEligibleDate();
            donorModel.addRow(new Object[]{d.getId(), d.getName(), d.getBloodType(),
                    d.getAge(bank.today()), next == null ? "-" : next.toString(),
                    d.isEligible(bank.today()) ? "Bisa donor" : "Belum bisa"});
            donorBox.addItem(new IdItem(d.getId(), d.getId() + " - " + d.getName()));
        }
        selectById(donorBox, selectedId);
    }

    private void refreshHospitals() {
        hospitalModel.setRowCount(0);
        String selectedId = selectedId(hospitalBox);
        hospitalBox.removeAllItems();
        for (Hospital h : bank.getHospitals()) {
            hospitalModel.addRow(new Object[]{h.getId(), h.getName(), h.getCity()});
            hospitalBox.addItem(new IdItem(h.getId(), h.getId() + " - " + h.getName()));
        }
        selectById(hospitalBox, selectedId);
    }

    private void refreshQueue() {
        queueModel.setRowCount(0);
        int no = 1;
        for (HospitalRequest r : bank.getQueueSnapshot()) {
            queueModel.addRow(new Object[]{no++, r.getId(), r.getUrgency(), r.getHospital().getName(),
                    r.getPatient().getName(), r.getPatient().getBloodType(), r.getComponent(), r.getQuantity()});
        }
    }

    private void refreshStock() {
        stockModel.setRowCount(0);
        for (BloodType t : BloodType.values()) {
            Object[] row = new Object[6];
            row[0] = t;
            int total = 0;
            int i = 1;
            for (Component c : Component.values()) {
                int n = bank.countAvailable(c, t);
                row[i++] = n;
                total += n;
            }
            row[5] = total;
            stockModel.addRow(row);
        }
    }

    private void refreshExpiring() {
        expiringModel.setRowCount(0);
        for (BloodUnit u : bank.expiringWithin(7)) {
            expiringModel.addRow(new Object[]{u.getId(), u.getComponent(), u.getBloodType(),
                    u.getExpiryDate(), u.daysLeft(bank.today())});
        }
    }

    private void refreshDistributions() {
        distributionModel.setRowCount(0);
        for (Distribution d : bank.getDistributions()) {
            distributionModel.addRow(new Object[]{d.getId(), d.getRequestId(), d.getDate(),
                    d.getHospitalName(), d.getRuleName(), d.getIssued() + "/" + d.getRequested(),
                    String.join(", ", d.getUnitIds())});
        }
    }

    private void refreshStatus() {
        int available = 0;
        for (BloodUnit u : bank.getInventory()) if (u.isAvailable(bank.today())) available++;
        statusLabel.setText("Tanggal sistem: " + bank.today()
                + "   |   Pendonor: " + bank.getDonors().size()
                + "   |   Kantong tersedia: " + available
                + "   |   Antrean: " + bank.getQueueSnapshot().size()
                + "   |   Distribusi: " + bank.getDistributions().size());
    }

    // ---------- aksi data ----------

    private void loadSample() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Muat data contoh ke data yang sekarang?", "Muat Data Contoh", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        try {
            SampleData.load(bank);
            log("Data contoh dimuat.");
            refreshAll();
        } catch (BloodBankException ex) {
            error(ex.getMessage());
        }
    }

    private void save() {
        try {
            store.save(bank);
            log("Data tersimpan ke folder data.");
        } catch (IOException ex) {
            error("Data gagal disimpan: " + ex.getMessage());
        }
    }

    private void saveAndExit() {
        save();
        dispose();
        System.exit(0);
    }

    // ---------- bantuan komponen ----------

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private static JPanel titled(String title, JPanel form) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    /** Menyusun label dan isian dalam dua kolom, lalu tombol aksi di bawahnya. */
    private static JPanel formPanel(String[] labels, JComponent[] fields, JButton action) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(4, 6, 6, 6));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 3, 3, 3);
        gbc.anchor = GridBagConstraints.WEST;

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0;
            gbc.gridy = i;
            gbc.weightx = 0;
            gbc.fill = GridBagConstraints.NONE;
            panel.add(new JLabel(labels[i]), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(fields[i], gbc);
        }

        gbc.gridx = 0;
        gbc.gridy = labels.length;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(action, gbc);
        return panel;
    }

    @SuppressWarnings("unchecked")
    private static <T> T selected(JComboBox<T> box) { return (T) box.getSelectedItem(); }

    private static String selectedId(JComboBox<IdItem> box) {
        IdItem item = selected(box);
        return item == null ? null : item.id;
    }

    private static void selectById(JComboBox<IdItem> box, String id) {
        if (id == null) return;
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).id.equals(id)) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private static double parseDouble(String text) {
        return Double.parseDouble(text.trim().replace(',', '.'));
    }

    private void error(String message) {
        log("Gagal: " + message);
        JOptionPane.showMessageDialog(this, message, "Gagal", JOptionPane.ERROR_MESSAGE);
    }

    private void log(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    /** Pasangan ID dan teks untuk isi combo box. */
    private static final class IdItem {
        final String id;
        final String label;

        IdItem(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override public String toString() { return label; }
    }
}

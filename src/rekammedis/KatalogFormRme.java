package rekammedis;

import fungsi.KoneksiPresentasiRme;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.nio.file.Files;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Searchable clinical-form catalog, independent of patient registration. */
public final class KatalogFormRme extends JDialog {
    private final JTextField pencarian = new JTextField();
    private final JComboBox<String> kategori = new JComboBox<>(new String[]{"Semua Pelayanan", "Rawat Jalan", "Rawat Inap", "IGD", "Pelayanan Lainnya"});
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"Nama Form RME", "Pelayanan"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tabel = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JLabel jumlah = new JLabel();
    private final java.util.Map<String, Process> pratinjau = new java.util.HashMap<>();

    public KatalogFormRme(Frame owner) {
        super(owner, "Katalog & Presentasi Form RME", false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        root.setBackground(new Color(245, 249, 250));
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        JLabel title = new JLabel("Katalog Form Rekam Medis Elektronik");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 23F));
        title.setForeground(new Color(19, 92, 83));
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 6));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(new JLabel("Cari nama form, lalu klik dua kali untuk membuka tampilan aslinya tanpa memilih pasien."));
        JPanel search = new JPanel(new BorderLayout(12, 0));
        search.setOpaque(false);
        search.add(new JLabel("Cari form:"), BorderLayout.WEST);
        pencarian.setPreferredSize(new Dimension(420, 34));
        pencarian.setToolTipText("Contoh: kebidanan, resume, SOAP, EWS, asesmen anak");
        search.add(pencarian, BorderLayout.CENTER);
        search.add(kategori, BorderLayout.EAST);
        top.add(heading, BorderLayout.NORTH);
        top.add(search, BorderLayout.SOUTH);
        root.add(top, BorderLayout.NORTH);
        for (String[] entry : DaftarFormRme.DATA) model.addRow(new Object[]{entry[0], entry[1]});
        tabel.setRowSorter(sorter);
        tabel.setRowHeight(34);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setShowGrid(false);
        tabel.setIntercellSpacing(new Dimension(0, 0));
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.getColumnModel().getColumn(0).setPreferredWidth(740);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(150);
        tabel.setSelectionBackground(new Color(213, 237, 231));
        root.add(new JScrollPane(tabel), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(jumlah, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton open = new JButton("Buka Pratinjau");
        open.addActionListener(e -> bukaPratinjau());
        JButton close = new JButton("Tutup");
        close.addActionListener(e -> dispose());
        actions.add(open);
        actions.add(close);
        bottom.add(actions, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);
        setContentPane(root);
        pencarian.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
        kategori.addActionListener(e -> filter());
        tabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2 && tabel.rowAtPoint(e.getPoint()) >= 0) bukaPratinjau();
            }
        });
        tabel.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "preview");
        tabel.getActionMap().put("preview", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { bukaPratinjau(); }
        });
        pencarian.addActionListener(e -> {
            if (tabel.getRowCount() > 0) { tabel.setRowSelectionInterval(0, 0); bukaPratinjau(); }
        });
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) { pencarian.requestFocusInWindow(); }
        });
        filter();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1100, screen.width - 60), Math.min(760, screen.height - 80));
        setLocationRelativeTo(owner);
    }

    static boolean cocok(String[] entry, String keyword, String category) {
        if (!"Semua Pelayanan".equals(category) && !entry[1].equals(category)) return false;
        String text = (entry[0] + " " + entry[1] + " " + entry[2]).toLowerCase(Locale.ROOT);
        for (String word : keyword.trim().toLowerCase(Locale.ROOT).split("\\s+")) if (!text.contains(word)) return false;
        return true;
    }

    private void filter() {
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                return cocok(DaftarFormRme.DATA[entry.getIdentifier()], pencarian.getText(), (String) kategori.getSelectedItem());
            }
        });
        jumlah.setText(tabel.getRowCount() == 0 ? "Tidak ada form yang cocok. Ubah kata kunci atau pelayanan." : tabel.getRowCount() + " dari " + model.getRowCount() + " form  |  Klik dua kali nama form untuk pratinjau");
    }

    private void bukaPratinjau() {
        if (tabel.getSelectedRow() < 0) return;
        String[] entry = DaftarFormRme.DATA[tabel.convertRowIndexToModel(tabel.getSelectedRow())];
        Process aktif = pratinjau.get(entry[2]);
        if (aktif != null && aktif.isAlive()) {
            jumlah.setText("Pratinjau masih terbuka: " + entry[0] + ". Pilih jendelanya di taskbar.");
            return;
        }
        try {
            File java = new File(System.getProperty("java.home"), "bin/" + (System.getProperty("os.name").startsWith("Windows") ? "javaw.exe" : "java"));
            File log = Files.createTempFile("khanza-pratinjau-rme-", ".log").toFile();
            Process process = new ProcessBuilder(java.getAbsolutePath(), "-D" + KoneksiPresentasiRme.PROPERTY + "=true",
                    "-Dkhanza.presentasi.laf=" + UIManager.getLookAndFeel().getClass().getName(),
                    "-cp", System.getProperty("java.class.path"), PratinjauFormRme.class.getName(), entry[2])
                    .redirectErrorStream(true).redirectOutput(log).start();
            pratinjau.put(entry[2], process);
            jumlah.setText("Membuka pratinjau: " + entry[0]);
            new SwingWorker<Integer, Void>() {
                @Override protected Integer doInBackground() throws Exception { return process.waitFor(); }
                @Override protected void done() {
                    if (pratinjau.get(entry[2]) != process) return;
                    pratinjau.remove(entry[2]);
                    try {
                        int status = get();
                        if (status == 0) log.delete();
                        if (status != 0 && isDisplayable()) JOptionPane.showMessageDialog(KatalogFormRme.this,
                                "Pratinjau \"" + entry[0] + "\" belum dapat dibuka.\nDetail teknis: " + log.getAbsolutePath(), "Pratinjau Form", JOptionPane.WARNING_MESSAGE);
                    } catch (Exception ex) { System.out.println("Notifikasi pratinjau RME: " + ex); }
                    if (isDisplayable()) filter();
                }
            }.execute();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Pratinjau tidak dapat dibuka: " + ex.getMessage(), "Pratinjau Form", JOptionPane.WARNING_MESSAGE);
        }
    }
}

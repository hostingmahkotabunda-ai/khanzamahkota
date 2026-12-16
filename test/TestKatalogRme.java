package rekammedis;

import fungsi.KoneksiPresentasiRme;
import fungsi.koneksiDB;
import java.awt.Frame;
import javax.swing.*;

public class TestKatalogRme {
    static void check(boolean result, String text) { if (!result) throw new AssertionError(text); }
    public static void main(String[] args) throws Exception {
        System.setProperty(KoneksiPresentasiRme.PROPERTY, "true");
        java.util.Set<String> classes = new java.util.HashSet<>();
        int missing = 0;
        for (String[] entry : DaftarFormRme.DATA) {
            check(classes.add(entry[2]), "Duplicate class: " + entry[2]);
            check(KatalogFormRme.cocok(entry, entry[0].toUpperCase(java.util.Locale.ROOT), "Semua Pelayanan"), "Full title search: " + entry[0]);
            check(!KatalogFormRme.cocok(entry, "zzzz-not-a-form", "Semua Pelayanan"), "Search false positive");
            try {
                Class<?> type = Class.forName(entry[2], false, TestKatalogRme.class.getClassLoader());
                try { type.getConstructor(Frame.class, boolean.class); }
                catch (NoSuchMethodException ex) {
                    try { type.getConstructor(); }
                    catch (NoSuchMethodException e) { type.getConstructor(Frame.class, boolean.class, String.class); }
                }
                check(JDialog.class.isAssignableFrom(type) || JPanel.class.isAssignableFrom(type), "Unsupported component: " + entry[2]);
            } catch (Throwable ex) { missing++; System.out.println("CLASS CHECK FAILED " + entry[2] + ": " + ex); }
        }
        check(KatalogFormRme.cocok(new String[]{"Penilaian Awal Kebidanan", "Rawat Inap", "rekammedis.Test"}, "kebidanan penilaian", "Rawat Inap"), "Unordered words");
        check(!KatalogFormRme.cocok(new String[]{"Penilaian Awal Kebidanan", "Rawat Inap", "rekammedis.Test"}, "kebidanan", "Rawat Jalan"), "Category filter");
        check(!KatalogFormRme.cocok(new String[]{"Test", "IGD", "rekammedis.Test"}, "[", "Semua Pelayanan"), "Literal regex character");
        for (java.sql.Connection connection : new java.sql.Connection[]{koneksiDB.condb(), koneksiDB.bukaKoneksiBaca(), koneksiDB.bukaKoneksiTransaksi()}) {
            check(java.lang.reflect.Proxy.isProxyClass(connection.getClass()), "Must never connect to a real database");
            check(!connection.createStatement().executeQuery("SELECT * FROM pasien").next(), "No patients");
            check(connection.prepareStatement("INSERT INTO test VALUES (?)").executeUpdate() == 0, "No writes");
            check(connection.getMetaData().getTables(null, null, null, null).next() == false, "Empty metadata");
            connection.close();
        }
        SwingUtilities.invokeAndWait(() -> {
            JPanel panel = new JPanel();
            JButton save = new JButton("Simpan");
            save.addActionListener(e -> { throw new AssertionError("Action should be disconnected"); });
            JTextField text = new JTextField();
            JComboBox<String> combo = new JComboBox<>(new String[]{"A", "B"});
            JScrollBar scroll = new JScrollBar();
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Pertama", new JPanel());
            tabs.addTab("Kedua", new JPanel());
            panel.add(save); panel.add(text); panel.add(combo); panel.add(scroll); panel.add(tabs);
            text.getInputMap().put(KeyStroke.getKeyStroke("F8"), "clinical-action");
            text.getActionMap().put("clinical-action", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { throw new AssertionError("Clinical shortcut"); }
            });
            java.awt.event.MouseListener[] tabHandlers = tabs.getMouseListeners();
            PratinjauFormRme.siapkanKomponen(panel);
            check(!save.isEnabled() && save.getActionListeners().length == 0, "Save disabled");
            check(!text.isEditable(), "Read-only field");
            check(text.getInputMap().get(KeyStroke.getKeyStroke("F8")) == null, "Clinical shortcut removed");
            for (java.awt.Component child : scroll.getComponents()) {
                if (child instanceof AbstractButton) check(child.isEnabled(), "Scrollbar arrows must remain enabled");
            }
            for (java.awt.Component child : combo.getComponents()) {
                if (child instanceof AbstractButton) check(child.isEnabled(), "Dropdown arrow must remain enabled");
            }
            check(java.util.Arrays.equals(tabHandlers, tabs.getMouseListeners()), "Preserve tab UI mouse handlers");
            tabs.setSelectedIndex(1);
            check(tabs.getSelectedComponent().isVisible(), "Second tab stays usable");
        });
        check(missing == 0, "Missing/unsupported classes: " + missing);
        System.out.println("PASS: " + classes.size() + " catalog classes; search; category; offline connections; preview controls");
    }
}

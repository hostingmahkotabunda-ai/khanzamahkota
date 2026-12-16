package rekammedis;

import fungsi.KoneksiPresentasiRme;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.text.JTextComponent;

/** Runs one original clinical form in its own offline JVM. */
public final class PratinjauFormRme {
    private PratinjauFormRme() {}

    public static void main(String[] args) {
        if (!KoneksiPresentasiRme.aktif() || args.length != 1) {
            System.err.println("Pratinjau harus dibuka melalui Katalog Form RME.");
            System.exit(2);
        }
        String[] entry = null;
        for (String[] item : DaftarFormRme.DATA) if (item[2].equals(args[0])) entry = item;
        if (entry == null) System.exit(2);
        final String[] form = entry;
        SwingUtilities.invokeLater(() -> {
            try {
                String theme = System.getProperty("khanza.presentasi.laf");
                if (theme != null && !theme.isEmpty()) {
                    try { UIManager.setLookAndFeel(theme); }
                    catch (Exception ex) { System.err.println("Tema pratinjau memakai default: " + ex); }
                }
                tampilkan(form);
            } catch (Throwable ex) {
                ex.printStackTrace();
                System.exit(1);
            }
        });
    }

    static Object buatForm(Class<?> type) throws Exception {
        try {
            return type.getConstructor(Frame.class, boolean.class).newInstance(null, false);
        } catch (NoSuchMethodException ex) {
            try {
                return type.getConstructor().newInstance();
            } catch (NoSuchMethodException withoutDefault) {
                return type.getConstructor(Frame.class, boolean.class, String.class).newInstance(null, false, "Ranap");
            }
        }
    }

    private static void tampilkan(String[] entry) throws Exception {
        buatJendela(entry).setVisible(true);
    }

    static JFrame buatJendela(String[] entry) throws Exception {
        System.out.println("Membuka pratinjau: " + entry[2]);
        Object original = buatForm(Class.forName(entry[2]));
        // A dedicated decorated window gives all legacy undecorated forms a stable host.
        final JFrame window = new JFrame();
        Container content;
        if (original instanceof JDialog) {
            JDialog dialog = (JDialog) original;
            content = dialog.getContentPane();
            for (WindowListener listener : dialog.getWindowListeners()) dialog.removeWindowListener(listener);
            dialog.setContentPane(new JPanel());
            dialog.dispose();
        } else {
            content = (Container) original;
        }
        siapkanPasienContoh(original);
        isiIdentitasContoh(content);
        siapkanKomponen(content);
        pilihTabForm(content);
        JPanel shell = new JPanel(new BorderLayout());
        JPanel header = new JPanel(new BorderLayout(15, 0));
        header.setBackground(new Color(228, 244, 241));
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel notice = new JLabel("MODE PRESENTASI  |  " + entry[0] + "  |  Identitas contoh / tanpa penyimpanan");
        notice.setForeground(new Color(15, 91, 78));
        JButton close = new JButton("Tutup Pratinjau");
        close.addActionListener(e -> System.exit(0));
        header.add(notice, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);
        shell.add(header, BorderLayout.NORTH);
        shell.add(content, BorderLayout.CENTER);
        window.setContentPane(shell);
        window.getRootPane().setDefaultButton(null);
        window.setJMenuBar(null);
        window.setTitle("Pratinjau RME - " + entry[0]);
        window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { System.exit(0); }
        });
        // Escape belongs to dropdowns and other controls; it must not terminate the preview.
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        window.setBounds(bounds.x + 10, bounds.y + 10, Math.max(600, bounds.width - 20), Math.max(450, bounds.height - 20));
        return window;
    }

    static void siapkanKomponen(Component component) {
        for (KeyListener listener : component.getKeyListeners()) {
            if (listenerAplikasi(listener)) component.removeKeyListener(listener);
        }
        for (MouseListener listener : component.getMouseListeners()) {
            if (listenerAplikasi(listener)) component.removeMouseListener(listener);
        }
        if (component instanceof JComponent) {
            JComponent c = (JComponent) component;
            c.setComponentPopupMenu(null);
            hapusShortcutAplikasi(c);
        }
        if (component instanceof AbstractButton && !kontrolNavigasi(component)) {
            AbstractButton button = (AbstractButton) component;
            for (ActionListener listener : button.getActionListeners()) button.removeActionListener(listener);
            button.setEnabled(false);
        }
        if (component instanceof JTextComponent) ((JTextComponent) component).setEditable(false);
        if (component instanceof JComboBox) {
            JComboBox<?> combo = (JComboBox<?>) component;
            for (ActionListener listener : combo.getActionListeners()) if (listenerAplikasi(listener)) combo.removeActionListener(listener);
            for (ItemListener listener : combo.getItemListeners()) if (listenerAplikasi(listener)) combo.removeItemListener(listener);
        }
        if (component instanceof JTable) ((JTable) component).setEnabled(false);
        if (component instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) component;
            for (javax.swing.event.ChangeListener listener : tabs.getChangeListeners()) {
                if (listenerAplikasi(listener)) tabs.removeChangeListener(listener);
            }
        }
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) siapkanKomponen(child);
        }
    }

    private static void siapkanPasienContoh(Object form) {
        // The preview JDBC connection is inert. These values only unlock patient-dependent layouts.
        for (java.lang.reflect.Method method : form.getClass().getMethods()) {
            if (!method.getName().equals("setNoRm") && !method.getName().equals("setNoRawat")) continue;
            Class<?>[] types = method.getParameterTypes();
            if (types.length == 0 || types[0] != String.class) continue;
            Object[] values = new Object[types.length];
            boolean supported = true;
            for (int i = 0; i < types.length; i++) {
                if (types[i] == String.class) values[i] = i == 0 ? "CONTOH/0001" : i == types.length - 1 ? "RM-CONTOH" : "Contoh";
                else if (types[i] == java.util.Date.class) values[i] = new java.util.Date();
                else if (types[i] == boolean.class) values[i] = false;
                else { supported = false; break; }
            }
            if (!supported) continue;
            try { method.invoke(form, values); }
            catch (Exception ex) { System.err.println("Data contoh tidak dapat dimuat pada " + form.getClass().getSimpleName() + ": " + ex); }
            break;
        }
    }

    private static void isiIdentitasContoh(Component component) {
        if (component instanceof javax.swing.text.JTextComponent) {
            javax.swing.text.JTextComponent text = (javax.swing.text.JTextComponent) component;
            String name = text.getName();
            if (name != null && text.getText().trim().isEmpty()) {
                if (name.equalsIgnoreCase("TNoRw") || name.equalsIgnoreCase("TNoRawat")) text.setText("CONTOH/0001");
                else if (name.equalsIgnoreCase("TNoRM")) text.setText("RM-CONTOH");
                else if (name.equalsIgnoreCase("TPasien") || name.equalsIgnoreCase("TNmPasien")) text.setText("PASIEN CONTOH");
            }
        }
        if (component instanceof Container) for (Component child : ((Container) component).getComponents()) isiIdentitasContoh(child);
    }

    static void pilihTabForm(Component component) {
        if (component instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) component;
            for (int i = 0; i < tabs.getTabCount(); i++) {
                String title = tabs.getTitleAt(i).toLowerCase(java.util.Locale.ROOT);
                if (tabs.isEnabledAt(i) && (title.startsWith("input ") || title.startsWith("form ") || title.contains("formulir"))) {
                    tabs.setSelectedIndex(i);
                    break;
                }
            }
        }
        if (component instanceof Container) for (Component child : ((Container) component).getComponents()) pilihTabForm(child);
    }

    private static boolean listenerAplikasi(Object listener) {
        String name = listener.getClass().getName();
        return name.startsWith("rekammedis.") || name.startsWith("simrskhanza.") || name.startsWith("fungsi.");
    }

    private static boolean kontrolNavigasi(Component component) {
        // UI delegates can live in sun.*, Windows LAF, Nimbus or a third-party theme.
        Container parent = component.getParent();
        return parent instanceof JScrollBar || parent instanceof JComboBox
                || parent instanceof JSplitPane || parent instanceof JTabbedPane;
    }

    private static void hapusShortcutAplikasi(JComponent component) {
        // Preserve the UI delegate's parent maps and built-in scrolling/edit-navigation keys.
        ActionMap actions = component.getActionMap();
        for (int condition : new int[]{JComponent.WHEN_FOCUSED, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, JComponent.WHEN_IN_FOCUSED_WINDOW}) {
            InputMap keys = component.getInputMap(condition);
            KeyStroke[] localKeys = keys.keys();
            if (localKeys == null) continue;
            for (KeyStroke key : localKeys) {
                Action action = actions.get(keys.get(key));
                if (action != null && listenerAplikasi(action)) keys.remove(key);
            }
        }
    }
}

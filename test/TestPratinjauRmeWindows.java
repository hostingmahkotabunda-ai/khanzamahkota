package rekammedis;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import javax.swing.*;

/** Regression coverage for real preview windows and repeated catalog clicks. Uses no database. */
public class TestPratinjauRmeWindows {
    private static final java.util.List<JFrame> windows = new ArrayList<>();
    private static KatalogFormRme catalog;
    private static final class FakeProcess extends Process {
        boolean alive = true;
        int destroyed;
        public OutputStream getOutputStream() { return new ByteArrayOutputStream(); }
        public InputStream getInputStream() { return new ByteArrayInputStream(new byte[0]); }
        public InputStream getErrorStream() { return getInputStream(); }
        public int waitFor() { return 0; }
        public int exitValue() { if (alive) throw new IllegalThreadStateException(); return 0; }
        public void destroy() { destroyed++; alive = false; }
        public boolean isAlive() { return alive; }
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
    private static void navigate(Component component) {
        if (component instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) component;
            for (int i = 0; i < tabs.getTabCount(); i++) {
                if (tabs.isEnabledAt(i)) {
                    tabs.setSelectedIndex(i);
                    check(tabs.getSelectedComponent().isVisible(), "Tab content disappeared");
                }
            }
            if (tabs.getTabCount() > 0) tabs.setSelectedIndex(0);
        }
        if (component instanceof JComboBox && ((JComboBox<?>) component).getItemCount() > 1) {
            JComboBox<?> combo = (JComboBox<?>) component;
            combo.setSelectedIndex(1);
            combo.setSelectedIndex(0);
        }
        if (component instanceof JScrollPane) {
            JScrollPane scroll = (JScrollPane) component;
            scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
            scroll.getVerticalScrollBar().setValue(0);
        }
        if (component instanceof Container) for (Component child : ((Container) component).getComponents()) navigate(child);
    }
    public static void main(String[] args) throws Exception {
        System.setProperty(fungsi.KoneksiPresentasiRme.PROPERTY, "true");
        if (args.length > 0) UIManager.setLookAndFeel(args[0]);
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    for (String name : new String[]{"rekammedis.RMPenilaianAwalKeperawatanKebidananRanap", "rekammedis.RMAsesmenKebidanan", "rekammedis.RMAsesmenRalan"}) {
                        String[] entry = null;
                        for (String[] row : DaftarFormRme.DATA) if (row[2].equals(name)) entry = row;
                        JFrame frame = PratinjauFormRme.buatJendela(entry);
                        check(!frame.isUndecorated(), "Preview needs a normal taskbar window");
                        check(frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)) == null, "Escape must not terminate preview");
                        frame.setLocation(-12000, -12000);
                        frame.setVisible(true);
                        windows.add(frame);
                        navigate(frame.getContentPane());
                        check(frame.isShowing(), "Navigation closed the preview");
                    }
                    catalog = new KatalogFormRme(null);
                    catalog.addNotify();
                    @SuppressWarnings("unchecked") Map<String, Process> sessions = (Map<String, Process>) field(catalog, "pratinjau");
                    JTable table = (JTable) field(catalog, "tabel");
                    Method open = KatalogFormRme.class.getDeclaredMethod("bukaPratinjau");
                    open.setAccessible(true);
                    FakeProcess first = new FakeProcess();
                    FakeProcess second = new FakeProcess();
                    sessions.put(DaftarFormRme.DATA[0][2], first);
                    sessions.put(DaftarFormRme.DATA[1][2], second);
                    table.setRowSelectionInterval(0, 0);
                    open.invoke(catalog);
                    open.invoke(catalog);
                    check(first.destroyed == 0 && sessions.get(DaftarFormRme.DATA[0][2]) == first, "Repeated click restarted the process");
                    table.setRowSelectionInterval(1, 1);
                    open.invoke(catalog);
                    check(first.isAlive() && second.isAlive(), "Selecting another form closed a preview");
                    catalog.dispose();
                    check(first.destroyed == 0 && second.destroyed == 0, "Closing catalog terminated previews");
                } catch (Exception ex) { throw new RuntimeException(ex); }
            });
            // Drain queued window/focus/repaint events after navigation and catalog disposal.
            SwingUtilities.invokeAndWait(() -> {});
            SwingUtilities.invokeAndWait(() -> {
                for (JFrame frame : windows) {
                    check(frame.isShowing(), "Preview closed after pending window events");
                    check(frame.getContentPane().getWidth() > 0 && frame.getContentPane().getHeight() > 0, "Empty preview layout");
                }
                JFrame legacy = windows.get(0);
                java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(legacy.getWidth(), legacy.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = image.createGraphics();
                legacy.printAll(graphics);
                graphics.dispose();
                try { javax.imageio.ImageIO.write(image, "png", new File("tmp/pratinjau-rme-window-regression.png")); }
                catch (IOException ex) { throw new RuntimeException(ex); }
            });
            System.out.println("PASS: legacy dialog, modern dialog, panel form, tabs/dropdowns/scrollbars, repeat clicks, catalog close, window survival");
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (Window window : Window.getWindows()) window.dispose(); });
        }
        System.exit(0);
    }
}

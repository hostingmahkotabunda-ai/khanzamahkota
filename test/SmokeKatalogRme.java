package rekammedis;

import java.awt.*;
import javax.swing.*;

public class SmokeKatalogRme {
    private static volatile String current = "";
    private static volatile int failures;
    private static void layout(Component c) {
        if (c instanceof Container) {
            ((Container)c).doLayout();
            for (Component child : ((Container)c).getComponents()) layout(child);
        }
    }
    public static void main(String[] args) throws Exception {
        System.setProperty(fungsi.KoneksiPresentasiRme.PROPERTY, "true");
        javax.swing.Timer dismiss = new javax.swing.Timer(300, e -> {
            for (Window w : Window.getWindows()) if (w.isVisible()) {
                System.out.println("UNEXPECTED DIALOG " + current);
                failures++;
                w.dispose();
            }
        });
        dismiss.start();
        int checked = 0;
        for (String[] entry : DaftarFormRme.DATA) {
            if (args.length > 0 && !entry[2].equals(args[0])) continue;
            checked++;
            current = entry[2];
            System.out.println("CHECK " + current);
            SwingUtilities.invokeAndWait(() -> {
                try {
                    JFrame form = PratinjauFormRme.buatJendela(entry);
                    java.util.List<String> tabs = new java.util.ArrayList<>();
                    collectTabs(form.getContentPane(), tabs);
                    if (!tabs.isEmpty()) System.out.println("TABS " + entry[2] + " " + tabs);
                    if (form.isUndecorated() || form.getContentPane().getComponentCount() == 0) {
                        throw new AssertionError("Preview host is missing its controls");
                    }
                } catch (Throwable ex) {
                    failures++;
                    System.out.println("FAIL " + entry[2]);
                    ex.printStackTrace(System.out);
                } finally {
                    for (Window w : Window.getWindows()) w.dispose();
                }
            });
        }
        SwingUtilities.invokeAndWait(() -> {
            KatalogFormRme catalog = new KatalogFormRme(null);
            catalog.getContentPane().setSize(1050, 650);
            layout(catalog.getContentPane());
            java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(1050, 650, java.awt.image.BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            catalog.getContentPane().printAll(graphics);
            graphics.dispose();
            try { javax.imageio.ImageIO.write(image, "png", new java.io.File("tmp/katalog-rme-preview.png")); }
            catch (Exception ex) { throw new RuntimeException(ex); }
            catalog.dispose();
        });
        System.out.println("SMOKE RESULT: " + checked + " forms, failures=" + failures);
        System.exit(failures == 0 ? 0 : 1);
    }
    private static void collectTabs(Component c, java.util.List<String> out) {
        if (c instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane)c;
            StringBuilder labels = new StringBuilder();
            for (int n=0;n<tabs.getTabCount();n++) labels.append(n).append(':').append(tabs.getTitleAt(n)).append(tabs.isEnabledAt(n)?"":"(disabled)").append(' ');
            out.add(labels.toString());
        }
        if (c instanceof Container) for(Component child:((Container)c).getComponents()) collectTabs(child,out);
    }
}

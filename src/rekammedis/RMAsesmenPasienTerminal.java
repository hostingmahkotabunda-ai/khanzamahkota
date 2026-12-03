package rekammedis;

import fungsi.akses;
import fungsi.koneksiDB;
import fungsi.sekuel;
import fungsi.validasi;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import kepegawaian.DlgCariDokter;
import kepegawaian.DlgCariPetugas;

/**
 * Asesmen Pasien Terminal (RM 63). Snapshot SATU baris per no_rawat (bukan log berulang)
 * -- kertas aslinya hanya punya satu kolom Tanggal/Pukul di atas, beda dari RM 7.1 yang
 * memang riwayat berulang. Disimpan/ditarik via replace-into pada tabel asesmen_pasien_terminal.
 *
 * Field "Bgn/Rinti" di kop kertas asli tidak terbaca jelas -- diinterpretasikan sbg
 * "Bangsal/Kamar" (ditarik otomatis dari kamar_inap kalau ada, tetap bisa diedit manual
 * kalau pasien belum/bukan di kamar inap).
 *
 * "Lingkari angka" pada kertas (Motorik/Verbal/Eye, derajat Nyeri) diterjemahkan jadi
 * grup JRadioButton (pilih salah satu); GCS (M+V+E) dihitung & ditampilkan otomatis.
 * Semua item checklist disimpan di satu Map<String,JCheckBox> supaya baca/tulis ke
 * puluhan kolom tinyint(1) bisa digeneralisasi (lihat checkboxes, simpan(), muatData()).
 *
 * Form ini BELUM disambungkan ke menu/tombol manapun -- menunggu instruksi peletakan.
 */
public final class RMAsesmenPasienTerminal extends JDialog {

    private static final Color BACK = new Color(243, 247, 250);
    private static final Color INK = new Color(24, 44, 62);
    private static final Color TEAL = new Color(12, 132, 124);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color GARIS = new Color(222, 232, 238);
    private static final Color HIJAU = new Color(8, 121, 102);
    private static final Color MERAH = new Color(187, 43, 65);
    private static final Color ABU = new Color(71, 85, 105);

    private final sekuel Sequel = new sekuel();
    private final validasi Valid = new validasi();
    private final Connection koneksi = koneksiDB.condb();

    // Identitas (readonly, ditarik otomatis)
    private final widget.TextBox TNoRw = ro();
    private final widget.TextBox TNoRM = ro();
    private final widget.TextBox TPasien = ro();
    private final widget.TextBox TTglLahir = ro();
    private final widget.TextBox TUmur = ro();
    private final widget.TextBox TBangsalKamar = tf();

    // Tanggal/Pukul & TTV
    private final widget.Tanggal dtpTanggalJam = dtJam();
    private final widget.TextBox tTd = tf();
    private final widget.TextBox tNadi = tf();
    private final widget.TextBox tSuhu = tf();
    private final widget.TextBox tRespirasi = tf();

    // Tingkat Kesadaran
    private final Skala motorik = new Skala();
    private final Skala verbal = new Skala();
    private final Skala eye = new Skala();
    private final JLabel lblM = nilaiGcs();
    private final JLabel lblV = nilaiGcs();
    private final JLabel lblE = nilaiGcs();
    private final JLabel lblGcs = nilaiGcs();

    // Semua checklist tinyint(1) digeneralisasi lewat satu map (key = nama kolom DB)
    private final Map<String, JCheckBox> checkboxes = new LinkedHashMap<>();

    private final SkalaTeks nyeriDerajat = new SkalaTeks();

    // Psikososial-Spiritual
    private final JTextArea taKebutuhanUnik = ta(3);
    private final widget.TextBox tPerawatNama = ro();
    private final widget.TextBox kdPerawat = ro();
    private final widget.Button btnPerawat = new widget.Button();
    private final DlgCariPetugas pilihPerawat = new DlgCariPetugas(null, true);

    private final widget.TextBox tJamMenjelang = tf();

    private final widget.TextBox tJamMeninggal = tf();
    private final widget.TextBox tDokterNama = ro();
    private final widget.TextBox kdDokter = ro();
    private final widget.Button btnDokter = new widget.Button();
    private final DlgCariDokter pilihDokter = new DlgCariDokter(null, true);

    // Tindak Lanjut
    private final JTextArea taEdukasi = ta(2);
    private final JTextArea taIntervensi = ta(2);
    private final JTextArea taKonsul = ta(2);

    private final widget.Button BtnSimpan = new widget.Button();
    private final widget.Button BtnKeluar = new widget.Button();

    public RMAsesmenPasienTerminal(Frame parent, boolean modal) {
        super(parent, modal);
        setTitle("::[ Asesmen Pasien Terminal (RM 63) ]::");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        initComponents();
        pilihPerawat.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) {
                javax.swing.JTable t = pilihPerawat.getTable();
                if (t.getSelectedRow() != -1) {
                    int r = t.getSelectedRow();
                    kdPerawat.setText(t.getValueAt(r, 0).toString());
                    tPerawatNama.setText(t.getValueAt(r, 1).toString());
                }
            }
        });
        pilihDokter.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) {
                javax.swing.JTable t = pilihDokter.getTable();
                if (t.getSelectedRow() != -1) {
                    int r = t.getSelectedRow();
                    kdDokter.setText(t.getValueAt(r, 0).toString());
                    tDokterNama.setText(t.getValueAt(r, 1).toString());
                }
            }
        });
        setSize(1320, 880);
        setMinimumSize(new Dimension(1150, 760));
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        JPanel raiz = new JPanel(new BorderLayout(0, 10));
        raiz.setBackground(BACK);
        raiz.setBorder(new EmptyBorder(10, 14, 12, 14));
        setContentPane(raiz);

        // ===== Header + identitas =====
        JPanel header = new Surface(new BorderLayout(14, 0), INK);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));
        JPanel blokJudul = new JPanel();
        blokJudul.setOpaque(false);
        blokJudul.setLayout(new BoxLayout(blokJudul, BoxLayout.Y_AXIS));
        JLabel judulUtama = new JLabel("Asesmen Pasien Terminal");
        judulUtama.setFont(new Font("Segoe UI", Font.BOLD, 23));
        judulUtama.setForeground(Color.WHITE);
        JLabel subJudul = new JLabel("RM 63 — Tingkat kesadaran, asesmen klinis, dan tanda-tanda menjelang kematian");
        subJudul.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subJudul.setForeground(new Color(205, 221, 238));
        blokJudul.add(Box.createVerticalGlue());
        blokJudul.add(judulUtama);
        blokJudul.add(Box.createVerticalStrut(2));
        blokJudul.add(subJudul);
        blokJudul.add(Box.createVerticalGlue());
        header.add(blokJudul, BorderLayout.CENTER);

        JPanel kartuGcsHeader = buatKartuRingkasanMini("GCS", lblGcs, TEAL);
        kartuGcsHeader.setPreferredSize(new Dimension(130, 52));
        header.add(kartuGcsHeader, BorderLayout.EAST);

        JPanel identitas = new Surface(new GridLayout(1, 6, 0, 0), Color.WHITE);
        identitas.setBorder(new EmptyBorder(10, 14, 10, 14));
        identitas.add(fieldRingkasan("No. RM", TNoRM));
        identitas.add(fieldRingkasan("Nama Pasien", TPasien));
        identitas.add(fieldRingkasan("Bangsal/Kamar", TBangsalKamar));
        identitas.add(fieldRingkasan("Tgl. Lahir", TTglLahir));
        identitas.add(fieldRingkasan("Umur", TUmur));
        identitas.add(fieldRingkasan("Tanggal/Pukul", dtpTanggalJam));

        JPanel bagianAtas = new JPanel(new BorderLayout(0, 10));
        bagianAtas.setOpaque(false);
        bagianAtas.add(header, BorderLayout.NORTH);
        bagianAtas.add(identitas, BorderLayout.CENTER);
        raiz.add(bagianAtas, BorderLayout.NORTH);

        // ===== Tengah (scroll) =====
        JPanel tengah = new JPanel();
        tengah.setOpaque(false);
        tengah.setLayout(new BoxLayout(tengah, BoxLayout.Y_AXIS));

        tengah.add(kartuTtv());
        tengah.add(Box.createVerticalStrut(12));
        tengah.add(kartuKesadaran());
        tengah.add(Box.createVerticalStrut(12));

        JPanel barisKlinisPsikososial = new JPanel(new GridLayout(1, 2, 12, 0));
        barisKlinisPsikososial.setOpaque(false);
        barisKlinisPsikososial.setAlignmentX(Component.LEFT_ALIGNMENT);
        barisKlinisPsikososial.add(kartuAsesmenKlinis());
        barisKlinisPsikososial.add(kartuPsikososial());
        tengah.add(barisKlinisPsikososial);
        tengah.add(Box.createVerticalStrut(12));

        JPanel barisMenjelangMeninggal = new JPanel(new GridLayout(1, 2, 12, 0));
        barisMenjelangMeninggal.setOpaque(false);
        barisMenjelangMeninggal.setAlignmentX(Component.LEFT_ALIGNMENT);
        barisMenjelangMeninggal.add(kartuMenjelangKematian());
        barisMenjelangMeninggal.add(kartuMeninggalKlinis());
        tengah.add(barisMenjelangMeninggal);
        tengah.add(Box.createVerticalStrut(12));

        tengah.add(kartuTindakLanjut());

        JScrollPane scrollTengah = new JScrollPane(tengah);
        scrollTengah.setBorder(null);
        scrollTengah.getViewport().setOpaque(false);
        scrollTengah.setOpaque(false);
        scrollTengah.getVerticalScrollBar().setUnitIncrement(20);
        raiz.add(scrollTengah, BorderLayout.CENTER);

        // ===== Bawah =====
        BtnSimpan.setText("Simpan Asesmen");
        colorButton(BtnSimpan, HIJAU);
        BtnSimpan.addActionListener(e -> simpan());
        BtnKeluar.setText("Keluar");
        colorButton(BtnKeluar, INK);
        BtnKeluar.addActionListener(e -> dispose());
        JPanel bawah = new Surface(new FlowLayout(FlowLayout.RIGHT, 8, 8), Color.WHITE);
        bawah.setBorder(new EmptyBorder(6, 14, 6, 14));
        bawah.add(BtnKeluar);
        bawah.add(BtnSimpan);
        raiz.add(bawah, BorderLayout.SOUTH);

        btnPerawat.setText("...");
        btnPerawat.setPreferredSize(new Dimension(28, 23));
        btnPerawat.addActionListener(e -> {
            pilihPerawat.emptTeks();
            pilihPerawat.isCek();
            pilihPerawat.setSize(900, 540);
            pilihPerawat.setLocationRelativeTo(this);
            pilihPerawat.setVisible(true);
        });
        btnDokter.setText("...");
        btnDokter.setPreferredSize(new Dimension(28, 23));
        btnDokter.addActionListener(e -> {
            pilihDokter.emptTeks();
            pilihDokter.isCek();
            pilihDokter.setSize(900, 540);
            pilihDokter.setLocationRelativeTo(this);
            pilihDokter.setVisible(true);
        });

        for (Skala skala : new Skala[]{motorik, verbal, eye}) {
            for (JRadioButton r : skala.tombol) {
                r.addItemListener(e -> perbaruiGcs());
            }
        }

        dtpTanggalJam.setDate(new Date());
        perbaruiGcs();
    }

    // ====================== Kartu-kartu seksi ======================

    private JPanel kartuTtv() {
        JPanel kartu = kartu("Tanda-Tanda Vital");
        int row = 0;
        row = pasanganVertikal(kartu, row, "Tekanan Darah (mmHg)", tTd, "Nadi (x/menit)", tNadi);
        row = pasanganVertikal(kartu, row, "Suhu (°C)", tSuhu, "Respirasi (x/menit)", tRespirasi);
        kartu.setAlignmentX(Component.LEFT_ALIGNMENT);
        return kartu;
    }

    private JPanel kartuKesadaran() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Tingkat Kesadaran");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel kolomMve = new JPanel(new GridLayout(1, 3, 10, 0));
        kolomMve.setOpaque(false);
        kolomMve.add(kolomSkala("Motorik (Respon Motorik)", motorik,
                "Tak ada reaksi", "Reaksi ekstensi", "Reaksi fleksi",
                "Menghindari nyeri", "Melokalisir nyeri", "Mengikuti Perintah"));
        kolomMve.add(kolomSkala("Verbal (Respon Verbal)", verbal,
                "Tak ada suara", "Suara yang tidak jelas artinya", "Kata-kata tidak jelas",
                "Gelisah (Bingung)", "Sadar penuh (orientasi baik)"));
        kolomMve.add(kolomSkala("Eye (Respon Membuka Mata)", eye,
                "Tak dapat membuka mata", "Membuka mata dengan rangsang",
                "Membuka mata dengan perintah", "Membuka mata spontan"));

        JPanel kananGcs = new JPanel();
        kananGcs.setBackground(Color.WHITE);
        kananGcs.setLayout(new BoxLayout(kananGcs, BoxLayout.Y_AXIS));
        kananGcs.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GARIS), new EmptyBorder(10, 12, 10, 12)));
        kananGcs.setPreferredSize(new Dimension(220, 10));
        JPanel grid = new JPanel(new GridLayout(4, 2, 4, 4));
        grid.setOpaque(false);
        grid.add(labelKecil("M")); grid.add(lblM);
        grid.add(labelKecil("V")); grid.add(lblV);
        grid.add(labelKecil("E")); grid.add(lblE);
        grid.add(labelKecil("GCS")); grid.add(lblGcs);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        kananGcs.add(grid);
        kananGcs.add(Box.createVerticalStrut(10));
        for (String[] it : new String[][]{
            {"kesadaran_kejang", "Kejang"}, {"kesadaran_tidak_respon", "Tidak ada respon"},
            {"kesadaran_apatis", "Apatis"}, {"kesadaran_somnolen", "Somnolen"},
            {"kesadaran_gelisah", "Gelisah"}, {"kesadaran_hemiparesis", "Hemiparesis"},
            {"kesadaran_nyeri_dada", "Nyeri dada"}}) {
            JCheckBox c = cb(it[0], it[1]);
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            kananGcs.add(c);
        }

        JPanel isi = new JPanel(new BorderLayout(14, 0));
        isi.setOpaque(false);
        isi.add(kolomMve, BorderLayout.CENTER);
        isi.add(kananGcs, BorderLayout.EAST);
        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel kolomSkala(String judul, Skala skala, String... label) {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(GARIS), new EmptyBorder(10, 12, 10, 12)));
        JLabel j = new JLabel("<html>" + judul + "</html>");
        j.setFont(new Font("Segoe UI", Font.BOLD, 13));
        j.setForeground(INK);
        j.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(j);
        p.add(Box.createVerticalStrut(6));
        for (int i = 0; i < label.length; i++) {
            JRadioButton r = skala.tambah((i + 1) + ". " + label[i]);
            r.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(r);
        }
        return p;
    }

    private JPanel kartuAsesmenKlinis() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Asesmen Klinis");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.add(judulSub("a. Tonus Otot"));
        for (String[] it : new String[][]{
            {"otot_relaksasi_muka", "Relaksasi otot muka sehingga dagu menjadi turun"},
            {"otot_kesulitan_bicara_menelan", "Kesulitan dalam berbicara, proses menelan dan hilangnya refleks menelan"},
            {"otot_penurunan_gi", "Penurunan kegiatan traktus gastrointestinal, ditandai nausea, muntah, perut kembung, obstipasi"},
            {"otot_penurunan_sfingter", "Penurunan kontrol spinkter urinari dan rektal"},
            {"otot_gerakan_terbatas", "Gerakan tubuh yang terbatas"}}) {
            isi.add(itemChecklist(it[0], it[1]));
        }
        isi.add(Box.createVerticalStrut(8));
        isi.add(judulSub("b. Sirkulasi"));
        for (String[] it : new String[][]{
            {"sirkulasi_kemunduran_sensasi", "Kemunduran dalam sensasi"},
            {"sirkulasi_penurunan_saturasi", "Penurunan saturasi oksigen"},
            {"sirkulasi_sianosis", "Sianosis pada daerah ekstremitas"},
            {"sirkulasi_kulit_dingin", "Kulit dingin, pertama kali pada daerah kaki, kemudian tangan, telinga dan hidung"}}) {
            isi.add(itemChecklist(it[0], it[1]));
        }
        isi.add(Box.createVerticalStrut(8));
        isi.add(judulSub("c. Gangguan Sensori"));
        isi.add(itemChecklist("sensori_penglihatan_kabur", "Penglihatan kabur"));
        isi.add(itemChecklist("sensori_gangguan_penciuman_perabaan", "Gangguan penciuman dan perabaan"));
        JPanel barisNyeri = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barisNyeri.setOpaque(false);
        barisNyeri.setAlignmentX(Component.LEFT_ALIGNMENT);
        barisNyeri.setBorder(new EmptyBorder(2, 14, 0, 0));
        JLabel lblNyeri = new JLabel("Nyeri :");
        lblNyeri.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblNyeri.setForeground(INK);
        barisNyeri.add(lblNyeri);
        barisNyeri.add(nyeriDerajat.tambah("ringan", "ringan"));
        barisNyeri.add(nyeriDerajat.tambah("sedang", "sedang"));
        barisNyeri.add(nyeriDerajat.tambah("berat", "berat"));
        isi.add(barisNyeri);

        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel kartuPsikososial() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Asesmen Kebutuhan Psikososial-Spiritual");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.add(itemChecklist("psikososial_dukungan_keluarga",
                "<html>Kebutuhan dukungan keluarga (<i>support system</i>)</html>"));
        isi.add(itemChecklist("psikososial_dukungan_spiritual", "Kebutuhan dukungan tokoh spiritual"));
        isi.add(itemChecklist("psikososial_faktor_resiko_berduka",
                "<html>Faktor resiko dari keluarga selama proses berduka akibat kehilangan</html>"));
        isi.add(Box.createVerticalStrut(8));
        JLabel lblUnik = labelAtas("Asesmen Kebutuhan Unik");
        lblUnik.setAlignmentX(Component.LEFT_ALIGNMENT);
        isi.add(lblUnik);
        isi.add(Box.createVerticalStrut(3));
        JScrollPane scrollUnik = new JScrollPane(taKebutuhanUnik);
        scrollUnik.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollUnik.setPreferredSize(new Dimension(10, 70));
        scrollUnik.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        isi.add(scrollUnik);
        isi.add(Box.createVerticalStrut(10));
        JPanel barisPerawat = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barisPerawat.setOpaque(false);
        barisPerawat.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblPerawat = new JLabel("Tanda tangan perawat :");
        lblPerawat.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblPerawat.setForeground(INK);
        barisPerawat.add(lblPerawat);
        tPerawatNama.setPreferredSize(new Dimension(170, 28));
        style(tPerawatNama);
        barisPerawat.add(tPerawatNama);
        barisPerawat.add(btnPerawat);
        isi.add(barisPerawat);

        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel kartuMenjelangKematian() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Tanda-Tanda Klinis Menjelang Kematian");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.add(barisJam("Jam", tJamMenjelang));
        isi.add(Box.createVerticalStrut(4));
        for (String[] it : new String[][]{
            {"menjelang_pupil_melebar", "Pupil mata melebar"},
            {"menjelang_tidak_bergerak", "Tidak mampu bergerak"},
            {"menjelang_kehilangan_refleks", "Kehilangan refleks"},
            {"menjelang_nadi_cepat_kecil", "Nadi cepat dan kecil"},
            {"menjelang_pernafasan_cheyne_stokes", "Pernafasan chyene-stoke dan ngorok"},
            {"menjelang_td_rendah", "Tekanan darah sangat rendah"},
            {"menjelang_mata_tertutup_terbuka", "Mata dapat tertutup atau agak terbuka"}}) {
            isi.add(itemChecklist(it[0], it[1]));
        }
        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel kartuMeninggalKlinis() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Tanda-Tanda Meninggal Secara Klinis");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel isi = new JPanel();
        isi.setOpaque(false);
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.add(barisJam("Jam", tJamMeninggal));
        isi.add(Box.createVerticalStrut(4));
        isi.add(itemChecklist("meninggal_tidak_respon_rangsang",
                "<html>Tidak ada respon terhadap rangsangan dari luar secara total</html>"));
        isi.add(itemChecklist("meninggal_tidak_ada_gerak_otot",
                "<html>Tidak adanya gerak dari otot, khususnya pernafasan</html>"));
        isi.add(itemChecklist("meninggal_tidak_ada_refleks", "Tidak ada refleks"));
        isi.add(Box.createVerticalStrut(16));
        JPanel barisDokter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        barisDokter.setOpaque(false);
        barisDokter.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lblDokter = new JLabel("Tanda tangan dokter :");
        lblDokter.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblDokter.setForeground(INK);
        barisDokter.add(lblDokter);
        tDokterNama.setPreferredSize(new Dimension(170, 28));
        style(tDokterNama);
        barisDokter.add(tDokterNama);
        barisDokter.add(btnDokter);
        isi.add(barisDokter);

        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel kartuTindakLanjut() {
        JPanel luar = new Surface(new BorderLayout(0, 10), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        luar.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel judul = new JLabel("Tindak Lanjut");
        judul.setFont(new Font("Segoe UI", Font.BOLD, 16));
        judul.setForeground(INK);
        luar.add(judul, BorderLayout.NORTH);

        JPanel isi = new JPanel(new GridLayout(1, 3, 12, 0));
        isi.setOpaque(false);
        isi.add(blokTindakLanjut("lanjut_edukasi", "Edukasi", taEdukasi));
        isi.add(blokTindakLanjut("lanjut_intervensi", "Intervensi", taIntervensi));
        isi.add(blokTindakLanjut("lanjut_konsul", "Konsul ke", taKonsul));
        luar.add(isi, BorderLayout.CENTER);
        return luar;
    }

    private JPanel blokTindakLanjut(String key, String judul, JTextArea area) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JCheckBox c = cb(key, judul);
        c.setFont(new Font("Segoe UI", Font.BOLD, 13));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(c);
        p.add(Box.createVerticalStrut(4));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setPreferredSize(new Dimension(10, 70));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        p.add(scroll);
        return p;
    }

    private JPanel itemChecklist(String key, String label) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(cb(key, label), BorderLayout.CENTER);
        return p;
    }

    private JPanel barisJam(String label, widget.TextBox input) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(label + " :");
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(INK);
        p.add(l);
        input.setPreferredSize(new Dimension(80, 28));
        style(input);
        p.add(input);
        return p;
    }

    // ====================== Data: identitas, muat, simpan ======================

    /** Dipanggil dari menu dropdown tab "Penilaian Awal" (DlgRawatJalan) -- sama pola dgn RM 2a/RM 38. */
    public void isCek() {
        boolean bisa = akses.getpenilaian_awal_keperawatan_ranap() || akses.getbooking_operasi();
        BtnSimpan.setEnabled(bisa);
    }

    /** Dipanggil dari form pemanggil (sekarang: dropdown tab "Penilaian Awal" di DlgRawatJalan). */
    public void setNoRawat(String norawat) {
        resetForm();
        if (norawat == null || norawat.trim().isEmpty()) {
            TNoRw.setText("");
            return;
        }
        TNoRw.setText(norawat.trim());
        tarikIdentitas(norawat.trim());
        muatData(norawat.trim());
    }

    private void tarikIdentitas(String norawat) {
        try (PreparedStatement ps = koneksi.prepareStatement(
                "select p.no_rkm_medis,p.nm_pasien,ifnull(date_format(p.tgl_lahir,'%d-%m-%Y'),'') as tgl_lahir,"
                + "p.tgl_lahir as tgl_lahir_asli "
                + "from reg_periksa rp inner join pasien p on rp.no_rkm_medis=p.no_rkm_medis where rp.no_rawat=?")) {
            ps.setString(1, norawat);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TNoRM.setText(rs.getString("no_rkm_medis"));
                    TPasien.setText(rs.getString("nm_pasien"));
                    TTglLahir.setText(rs.getString("tgl_lahir"));
                    TUmur.setText(hitungUmur(rs.getDate("tgl_lahir_asli")));
                }
            }
        } catch (Exception e) {
            System.out.println("Notif tarik identitas asesmen pasien terminal : " + e);
        }
        try (PreparedStatement ps = koneksi.prepareStatement(
                "select bangsal.nm_bangsal,kamar_inap.kd_kamar from kamar_inap "
                + "inner join kamar on kamar_inap.kd_kamar=kamar.kd_kamar "
                + "inner join bangsal on kamar.kd_bangsal=bangsal.kd_bangsal "
                + "where kamar_inap.no_rawat=? and kamar_inap.stts_pulang='-' order by kamar_inap.tgl_masuk desc limit 1")) {
            ps.setString(1, norawat);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TBangsalKamar.setText(rs.getString("nm_bangsal") + " / " + rs.getString("kd_kamar"));
                }
            }
        } catch (Exception e) {
            System.out.println("Notif tarik bangsal/kamar asesmen pasien terminal : " + e);
        }
        String namaPetugas = Sequel.cariIsi("select nama from petugas where nip=?", akses.getkode());
        kdPerawat.setText(akses.getkode());
        tPerawatNama.setText(namaPetugas);
    }

    private static String hitungUmur(java.sql.Date tglLahir) {
        if (tglLahir == null) { return ""; }
        try {
            java.time.LocalDate lahir = tglLahir.toLocalDate();
            java.time.Period umur = java.time.Period.between(lahir, java.time.LocalDate.now());
            return umur.getYears() + " Tahun " + umur.getMonths() + " Bulan";
        } catch (Exception e) {
            return "";
        }
    }

    private void muatData(String norawat) {
        try (PreparedStatement ps = koneksi.prepareStatement(
                "select * from asesmen_pasien_terminal where no_rawat=?")) {
            ps.setString(1, norawat);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { return; }
                setTglJam(dtpTanggalJam, rs.getString("tanggal_jam"));
                tTd.setText(nvl(rs.getString("td")));
                tNadi.setText(nvl(rs.getString("nadi")));
                tSuhu.setText(nvl(rs.getString("suhu")));
                tRespirasi.setText(nvl(rs.getString("respirasi")));
                motorik.atur(bacaInteger(rs, "motorik"));
                verbal.atur(bacaInteger(rs, "verbal"));
                eye.atur(bacaInteger(rs, "eye"));
                nyeriDerajat.atur(rs.getString("sensori_nyeri"));
                taKebutuhanUnik.setText(nvl(rs.getString("kebutuhan_unik")));
                kdPerawat.setText(nvl(rs.getString("perawat_nip")));
                tPerawatNama.setText(nvl(rs.getString("perawat_nama")));
                tJamMenjelang.setText(nvl(rs.getString("jam_menjelang_kematian")));
                tJamMeninggal.setText(nvl(rs.getString("jam_meninggal")));
                kdDokter.setText(nvl(rs.getString("dokter_kode")));
                tDokterNama.setText(nvl(rs.getString("dokter_nama")));
                taEdukasi.setText(nvl(rs.getString("lanjut_edukasi_isi")));
                taIntervensi.setText(nvl(rs.getString("lanjut_intervensi_isi")));
                taKonsul.setText(nvl(rs.getString("lanjut_konsul_isi")));
                for (Map.Entry<String, JCheckBox> e : checkboxes.entrySet()) {
                    e.getValue().setSelected(rs.getInt(e.getKey()) == 1);
                }
                perbaruiGcs();
            }
        } catch (Exception e) {
            System.out.println("Notif muat asesmen pasien terminal : " + e);
        }
    }

    private static Integer bacaInteger(ResultSet rs, String kolom) throws java.sql.SQLException {
        int v = rs.getInt(kolom);
        return rs.wasNull() ? null : v;
    }

    private void resetForm() {
        for (widget.TextBox t : new widget.TextBox[]{TNoRw, TNoRM, TPasien, TTglLahir, TUmur, TBangsalKamar,
            tTd, tNadi, tSuhu, tRespirasi, tJamMenjelang, tJamMeninggal, kdDokter, tDokterNama}) {
            t.setText("");
        }
        taKebutuhanUnik.setText("");
        taEdukasi.setText("");
        taIntervensi.setText("");
        taKonsul.setText("");
        motorik.atur(null);
        verbal.atur(null);
        eye.atur(null);
        nyeriDerajat.atur(null);
        for (JCheckBox c : checkboxes.values()) { c.setSelected(false); }
        dtpTanggalJam.setDate(new Date());
        perbaruiGcs();
    }

    private void perbaruiGcs() {
        Integer m = motorik.nilai();
        Integer v = verbal.nilai();
        Integer e = eye.nilai();
        lblM.setText(m == null ? "-" : String.valueOf(m));
        lblV.setText(v == null ? "-" : String.valueOf(v));
        lblE.setText(e == null ? "-" : String.valueOf(e));
        lblGcs.setText(m == null || v == null || e == null ? "-" : String.valueOf(m + v + e));
    }

    private void simpan() {
        if (ambil(TNoRw).isEmpty()) {
            JOptionPane.showMessageDialog(this, "Pilih pasien terlebih dahulu.");
            return;
        }
        List<String> kolom = new ArrayList<>();
        List<Object> nilai = new ArrayList<>();
        kolom.add("no_rawat"); nilai.add(ambil(TNoRw));
        kolom.add("tanggal_jam"); nilai.add(ambilTglJam(dtpTanggalJam));
        kolom.add("bangsal_kamar"); nilai.add(ambil(TBangsalKamar));
        kolom.add("td"); nilai.add(ambil(tTd));
        kolom.add("nadi"); nilai.add(ambil(tNadi));
        kolom.add("suhu"); nilai.add(ambil(tSuhu));
        kolom.add("respirasi"); nilai.add(ambil(tRespirasi));
        kolom.add("motorik"); nilai.add(motorik.nilai());
        kolom.add("verbal"); nilai.add(verbal.nilai());
        kolom.add("eye"); nilai.add(eye.nilai());
        kolom.add("sensori_nyeri"); nilai.add(nyeriDerajat.nilai());
        kolom.add("kebutuhan_unik"); nilai.add(taKebutuhanUnik.getText());
        kolom.add("perawat_nip"); nilai.add(ambil(kdPerawat));
        kolom.add("perawat_nama"); nilai.add(ambil(tPerawatNama));
        kolom.add("jam_menjelang_kematian"); nilai.add(ambil(tJamMenjelang));
        kolom.add("jam_meninggal"); nilai.add(ambil(tJamMeninggal));
        kolom.add("dokter_kode"); nilai.add(ambil(kdDokter));
        kolom.add("dokter_nama"); nilai.add(ambil(tDokterNama));
        kolom.add("lanjut_edukasi_isi"); nilai.add(taEdukasi.getText());
        kolom.add("lanjut_intervensi_isi"); nilai.add(taIntervensi.getText());
        kolom.add("lanjut_konsul_isi"); nilai.add(taKonsul.getText());
        for (Map.Entry<String, JCheckBox> e : checkboxes.entrySet()) {
            kolom.add(e.getKey());
            nilai.add(e.getValue().isSelected() ? 1 : 0);
        }
        kolom.add("created_by"); nilai.add(akses.getkode());

        StringBuilder sql = new StringBuilder("replace into asesmen_pasien_terminal (");
        sql.append(String.join(",", kolom)).append(",created_at) values (");
        for (int i = 0; i < kolom.size(); i++) { sql.append("?,"); }
        sql.append("now())");
        try (PreparedStatement ps = koneksi.prepareStatement(sql.toString())) {
            for (int i = 0; i < nilai.size(); i++) { ps.setObject(i + 1, nilai.get(i)); }
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Asesmen Pasien Terminal berhasil disimpan.");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan asesmen.\n" + e.getMessage());
        }
    }

    // ====================== Helper kelompok pilihan (radio) ======================

    /** Grup pilihan angka (Motorik/Verbal/Eye) -- "lingkari angka" di kertas jadi radio-button. */
    private static final class Skala {
        final ButtonGroup grup = new ButtonGroup();
        final List<JRadioButton> tombol = new ArrayList<>();

        JRadioButton tambah(String label) {
            JRadioButton r = new JRadioButton(label);
            r.setOpaque(false);
            r.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            r.setForeground(INK);
            r.setFocusPainted(false);
            grup.add(r);
            tombol.add(r);
            return r;
        }

        Integer nilai() {
            for (int i = 0; i < tombol.size(); i++) {
                if (tombol.get(i).isSelected()) { return i + 1; }
            }
            return null;
        }

        void atur(Integer v) {
            grup.clearSelection();
            if (v != null && v >= 1 && v <= tombol.size()) {
                tombol.get(v - 1).setSelected(true);
            }
        }
    }

    /** Grup pilihan teks (derajat Nyeri: ringan/sedang/berat). */
    private static final class SkalaTeks {
        final ButtonGroup grup = new ButtonGroup();
        final Map<String, JRadioButton> tombol = new LinkedHashMap<>();

        JRadioButton tambah(String kode, String label) {
            JRadioButton r = new JRadioButton(label);
            r.setOpaque(false);
            r.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            r.setForeground(INK);
            r.setFocusPainted(false);
            grup.add(r);
            tombol.put(kode, r);
            return r;
        }

        String nilai() {
            for (Map.Entry<String, JRadioButton> e : tombol.entrySet()) {
                if (e.getValue().isSelected()) { return e.getKey(); }
            }
            return null;
        }

        void atur(String kode) {
            grup.clearSelection();
            JRadioButton r = kode == null ? null : tombol.get(kode);
            if (r != null) { r.setSelected(true); }
        }
    }

    private JCheckBox cb(String key, String label) {
        JCheckBox c = new JCheckBox(label);
        c.setOpaque(false);
        c.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        c.setForeground(INK);
        c.setFocusPainted(false);
        checkboxes.put(key, c);
        return c;
    }

    private JLabel judulSub(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        l.setForeground(TEAL);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 0, 4, 0));
        return l;
    }

    private JLabel labelKecil(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(MUTED);
        return l;
    }

    private JLabel nilaiGcs() {
        JLabel l = new JLabel("-");
        l.setFont(new Font("Segoe UI", Font.BOLD, 16));
        l.setForeground(INK);
        return l;
    }

    // ====================== Helpers umum (disalin dari RMPPRAAntibiotik) ======================

    private static widget.TextBox tf() { return new widget.TextBox(); }

    private static widget.TextBox ro() {
        widget.TextBox t = new widget.TextBox();
        t.setEditable(false);
        return t;
    }

    private static widget.Tanggal dtJam() {
        widget.Tanggal d = new widget.Tanggal();
        d.setDisplayFormat("dd-MM-yyyy HH:mm");
        return d;
    }

    private static JTextArea ta(int baris) {
        JTextArea a = new JTextArea(baris, 10);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        a.setForeground(INK);
        return a;
    }

    private static String ambil(widget.TextBox t) {
        return t.getText() == null ? "" : t.getText().trim();
    }

    private static String nvl(String v) {
        return v == null ? "" : v;
    }

    private static void setTglJam(widget.Tanggal d, String v) {
        if (v == null || v.trim().isEmpty() || v.equals("null")) { d.setDate(new Date()); return; }
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");
            d.setDate(sdf.parse(v.length() >= 16 ? v.substring(0, 16) : v));
        } catch (Exception e) {
            d.setDate(new Date());
        }
    }

    private String ambilTglJam(widget.Tanggal d) {
        Object v = d.getSelectedItem();
        if (v == null) { return null; }
        String s = v.toString();
        return s.length() >= 19 ? Valid.SetTglJam(s.substring(0, 19)) : null;
    }

    /** Ratakan tampilan "glass" bawaan widget.TextBox jadi flat modern, skala font PLAIN 13 Segoe UI. */
    private static void style(JComponent component) {
        component.setForeground(INK);
        if (component instanceof JTextField) {
            component.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            component.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(GARIS), BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            component.setBackground(Color.WHITE);
        } else if (component instanceof javax.swing.JComboBox) {
            component.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            component.setBackground(Color.WHITE);
        }
    }

    private static void colorButton(javax.swing.AbstractButton button, final Color color) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setFocusPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setUI(new BasicButtonUI() {
            @Override
            public void update(Graphics graphics, JComponent component) {
                javax.swing.AbstractButton b = (javax.swing.AbstractButton) component;
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, b.getWidth(), b.getHeight());
                g.setColor(!b.isEnabled() ? new Color(218, 226, 232)
                        : b.getModel().isPressed() ? color.darker()
                        : b.getModel().isRollover() ? color.brighter() : color);
                g.fillRoundRect(0, 0, b.getWidth(), b.getHeight(), 10, 10);
                if (b.hasFocus()) {
                    g.setColor(new Color(166, 215, 232));
                    g.drawRoundRect(2, 2, b.getWidth() - 5, b.getHeight() - 5, 8, 8);
                }
                g.dispose();
                paint(graphics, component);
            }
        });
    }

    private JPanel buatKartuRingkasanMini(String judul, JLabel nilai, Color aksen) {
        JPanel panel = new Surface(new BorderLayout(6, 0), Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, aksen), new EmptyBorder(6, 10, 6, 10)));
        JLabel label = new JLabel(judul);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(MUTED);
        nilai.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        panel.add(label, BorderLayout.CENTER);
        panel.add(nilai, BorderLayout.EAST);
        return panel;
    }

    private JPanel fieldRingkasan(String teksLabel, Component komponen) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 8, 0, 8));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = labelAtas(teksLabel);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (komponen instanceof JComponent) {
            style((JComponent) komponen);
            komponen.setFont(new Font("Segoe UI", Font.BOLD, 14));
        }
        komponen.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        komponen.setPreferredSize(new Dimension(130, 28));
        p.add(l);
        p.add(Box.createVerticalStrut(3));
        p.add(komponen);
        return p;
    }

    private JPanel kartu(String judul) {
        JPanel luar = new Surface(new GridBagLayout(), Color.WHITE);
        luar.setBorder(new EmptyBorder(12, 14, 14, 14));
        JLabel l = new JLabel(judul);
        l.setFont(new Font("Segoe UI", Font.BOLD, 16));
        l.setForeground(INK);
        GridBagConstraints g = gc(0, 0, 4, 1.0);
        g.insets = new Insets(2, 4, 12, 4);
        luar.add(l, g);
        return luar;
    }

    private int pasanganVertikal(JPanel p, int row, String label1, Component komponen1,
            String label2, Component komponen2) {
        int barisLabel = (row * 2) + 1;
        int barisInput = barisLabel + 1;
        p.add(labelAtas(label1), gc(0, barisLabel, 2, 0.5));
        p.add(labelAtas(label2), gc(2, barisLabel, 2, 0.5));
        siapkanInput(komponen1);
        siapkanInput(komponen2);
        GridBagConstraints kiri = gc(0, barisInput, 2, 0.5);
        kiri.insets = new Insets(1, 4, 8, 10);
        GridBagConstraints kanan = gc(2, barisInput, 2, 0.5);
        kanan.insets = new Insets(1, 10, 8, 4);
        p.add(komponen1, kiri);
        p.add(komponen2, kanan);
        return row + 1;
    }

    private JLabel labelAtas(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(MUTED);
        return l;
    }

    private void siapkanInput(Component komponen) {
        komponen.setPreferredSize(new Dimension(220, 30));
        if (komponen instanceof JComponent) { style((JComponent) komponen); }
    }

    private GridBagConstraints gc(int x, int y, int w, double wx) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x; g.gridy = y; g.gridwidth = w; g.weightx = wx;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(2, 4, 2, 4);
        return g;
    }

    /** Panel putih/navy dgn sudut melengkung -- gaya persis kelas Surface di AdimeGiziView/RMPPRAAntibiotik. */
    private static final class Surface extends JPanel {
        private final Color fill;
        Surface(java.awt.LayoutManager layout, Color fill) {
            super(layout);
            this.fill = fill;
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D p = (Graphics2D) g.create();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            p.setColor(fill);
            p.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            p.dispose();
        }
    }
}

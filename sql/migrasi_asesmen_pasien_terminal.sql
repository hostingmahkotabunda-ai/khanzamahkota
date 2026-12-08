-- Migrasi untuk RMAsesmenPasienTerminal.java (RM 63 - Asesmen Pasien Terminal)
-- Snapshot SATU baris per no_rawat (replace into), bukan log berulang.
-- JALANKAN MANUAL ke database sikmahkota -- JANGAN dijalankan otomatis oleh aplikasi/Claude.

CREATE TABLE IF NOT EXISTS asesmen_pasien_terminal (
    no_rawat VARCHAR(17) NOT NULL,
    tanggal_jam DATETIME NULL,
    bangsal_kamar VARCHAR(100) DEFAULT '',

    -- Tanda-tanda vital
    td VARCHAR(20) DEFAULT '',
    nadi VARCHAR(20) DEFAULT '',
    suhu VARCHAR(10) DEFAULT '',
    respirasi VARCHAR(20) DEFAULT '',

    -- Tingkat Kesadaran (GCS) -- "lingkari angka" di kertas = 1 pilihan per kelompok
    motorik TINYINT NULL,   -- 1-6
    verbal TINYINT NULL,    -- 1-5
    eye TINYINT NULL,       -- 1-4

    kesadaran_kejang TINYINT(1) DEFAULT 0,
    kesadaran_tidak_respon TINYINT(1) DEFAULT 0,
    kesadaran_apatis TINYINT(1) DEFAULT 0,
    kesadaran_somnolen TINYINT(1) DEFAULT 0,
    kesadaran_gelisah TINYINT(1) DEFAULT 0,
    kesadaran_hemiparesis TINYINT(1) DEFAULT 0,
    kesadaran_nyeri_dada TINYINT(1) DEFAULT 0,

    -- Asesmen Klinis a. Tonus Otot
    otot_relaksasi_muka TINYINT(1) DEFAULT 0,
    otot_kesulitan_bicara_menelan TINYINT(1) DEFAULT 0,
    otot_penurunan_gi TINYINT(1) DEFAULT 0,
    otot_penurunan_sfingter TINYINT(1) DEFAULT 0,
    otot_gerakan_terbatas TINYINT(1) DEFAULT 0,

    -- Asesmen Klinis b. Sirkulasi
    sirkulasi_kemunduran_sensasi TINYINT(1) DEFAULT 0,
    sirkulasi_penurunan_saturasi TINYINT(1) DEFAULT 0,
    sirkulasi_sianosis TINYINT(1) DEFAULT 0,
    sirkulasi_kulit_dingin TINYINT(1) DEFAULT 0,

    -- Asesmen Klinis c. Gangguan Sensori
    sensori_penglihatan_kabur TINYINT(1) DEFAULT 0,
    sensori_gangguan_penciuman_perabaan TINYINT(1) DEFAULT 0,
    sensori_nyeri VARCHAR(10) NULL,  -- 'ringan' / 'sedang' / 'berat'

    -- Asesmen Kebutuhan Psikososial-Spiritual
    psikososial_dukungan_keluarga TINYINT(1) DEFAULT 0,
    psikososial_dukungan_spiritual TINYINT(1) DEFAULT 0, 
    psikososial_faktor_resiko_berduka TINYINT(1) DEFAULT 0,
    kebutuhan_unik TEXT NULL,
    perawat_nip VARCHAR(20) DEFAULT '',
    perawat_nama VARCHAR(60) DEFAULT '',

    -- Tanda-Tanda Klinis Menjelang Kematian
    jam_menjelang_kematian VARCHAR(10) DEFAULT '',
    menjelang_pupil_melebar TINYINT(1) DEFAULT 0,
    menjelang_tidak_bergerak TINYINT(1) DEFAULT 0,
    menjelang_kehilangan_refleks TINYINT(1) DEFAULT 0,
    menjelang_nadi_cepat_kecil TINYINT(1) DEFAULT 0,
    menjelang_pernafasan_cheyne_stokes TINYINT(1) DEFAULT 0,
    menjelang_td_rendah TINYINT(1) DEFAULT 0,
    menjelang_mata_tertutup_terbuka TINYINT(1) DEFAULT 0,

    -- Tanda-Tanda Meninggal Secara Klinis
    jam_meninggal VARCHAR(10) DEFAULT '',
    meninggal_tidak_respon_rangsang TINYINT(1) DEFAULT 0,
    meninggal_tidak_ada_gerak_otot TINYINT(1) DEFAULT 0,
    meninggal_tidak_ada_refleks TINYINT(1) DEFAULT 0,
    dokter_kode VARCHAR(20) DEFAULT '',
    dokter_nama VARCHAR(60) DEFAULT '',

    -- Tindak Lanjut
    lanjut_edukasi TINYINT(1) DEFAULT 0,
    lanjut_edukasi_isi TEXT NULL,
    lanjut_intervensi TINYINT(1) DEFAULT 0,
    lanjut_intervensi_isi TEXT NULL,
    lanjut_konsul TINYINT(1) DEFAULT 0,
    lanjut_konsul_isi TEXT NULL,

    created_by VARCHAR(50) DEFAULT '',
    created_at DATETIME NULL,

    PRIMARY KEY (no_rawat)
) ENGINE=InnoDB;

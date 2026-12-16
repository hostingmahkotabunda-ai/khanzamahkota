# Katalog dan presentasi form RME

Menu: **Informasi → Katalog & Presentasi Form RME**.

Ketik nama form (misalnya `kebidanan`, `resume`, `EWS`, atau `asesmen anak`), pilih pelayanan bila diperlukan, lalu klik dua kali baris hasil pencarian. Klik sekali hanya memilih baris. Tombol **Buka Pratinjau** dan Enter juga dapat dipakai. Pencarian tidak membedakan huruf besar/kecil; beberapa kata dapat diketik dengan urutan bebas. Tutup pratinjau dengan tombol di bagian atas atau tombol X jendela. Escape hanya dipakai kontrol aktif, bukan untuk mengakhiri pratinjau.

Katalog berisi 163 tampilan mandiri dalam paket `rekammedis`, termasuk dialog dan panel klinis. Master referensi, dialog pencarian pendukung, template, komponen penyusun form, serta kelas kosong bukan entri terpisah. Judul berasal dari form utama; varian V2 dibedakan. Daftar tidak bergantung pada keberadaan source Java di komputer pengguna.

Pratinjau memakai kelas form asli dan mengisi identitas contoh pada form yang memerlukannya. Tab input/formulir dipilih otomatis setelah form dibuat. Setiap pratinjau berjalan dalam JVM terpisah dengan properti `khanza.presentasi.rme=true`. Dalam proses ini `koneksiDB` mengembalikan antarmuka JDBC kosong: tidak menghubungi server, tidak mengembalikan rekam medis, dan tidak menjalankan SQL. Ini juga menangani form yang membuat tabel pada konstruktornya. Proses aplikasi utama tetap memakai koneksi normal.

Tombol aksi, penyuntingan teks/tabel, shortcut form, dan menu konteks dinonaktifkan. Listener dan shortcut bawaan tema Swing dipertahankan agar tab, dropdown, dan gulir tetap bekerja. Grafik/riwayat yang membutuhkan pasien tampil kosong. Pratinjau mengikuti tema aplikasi utama dan memakai jendela standar terpisah yang bisa dipindah, diminimalkan, atau diubah ukurannya.

Klik ulang form yang masih terbuka tidak memulai ulang prosesnya. Membuka form lain atau menutup katalog tidak mematikan pratinjau yang sudah terbuka; tutup masing-masing jendela setelah presentasi. Bila sebuah form gagal dibuat, katalog menampilkan lokasi log sementara. Log kegagalan dipertahankan untuk diagnosis; log proses yang selesai normal dihapus.

## Pemeliharaan

Sesudah menambah/mengganti form, jalankan `python tools/generate_rme_catalog.py`, tinjau `src/rekammedis/DaftarFormRme.java`, lalu build ulang aplikasi. Generator melaporkan komponen yang memerlukan konteks khusus agar dapat ditinjau. Tidak ada migrasi database atau perubahan data pasien untuk fitur ini.

`test/TestKatalogRme.java` memeriksa entri dan konstruktor, pencarian beberapa kata, filter pelayanan, karakter pencarian literal, isolasi koneksi, serta kontrol pratinjau. `test/SmokeKatalogRme.java` membuat tampilan asli tanpa menampilkannya, dalam mode database kosong. Smoke test memerlukan lingkungan desktop Java dan bisa menerima satu nama kelas untuk pemeriksaan terarah; hasil render katalog disimpan ke `tmp/katalog-rme-preview.png`.

`test/TestPratinjauRmeWindows.java` menguji jendela nyata untuk dialog lama, dialog baru, dan panel: navigasi tab/dropdown/gulir, klik ulang katalog, menutup katalog, serta keberlangsungan jendela setelah event antrean diproses. Jendela uji ditempatkan di luar layar dan selalu ditutup setelah pengujian. Nama kelas look-and-feel dapat diberikan sebagai argumen untuk menguji tema berbeda.

Pemeriksaan awal 163 form menemukan satu referensi gambar yang hilang pada penilaian keperawatan mata. Referensi Java dan NetBeans form telah disamakan ke aset `picture/mata.png` yang tersedia, dan pemeriksaan ulang form tersebut berhasil.

Perubahan baru tersedia di aplikasi pengguna setelah build dan distribusi JAR terbaru beserta resource normalnya.

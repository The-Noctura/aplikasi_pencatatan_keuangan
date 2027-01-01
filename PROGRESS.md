# Progress Pembangunan Aplikasi Keuangan

## Rencana & Tahapan (sesuai Spesifikasi Bagian 6)

- [x] **Tahap 1: Database + aturan saldo, dengan unit test untuk bagian 3–5**
  - [x] Konfigurasi Gradle (minSdk 26, Room, KSP, Navigation Compose, Lifecycle ViewModel Compose, kotlinx.serialization)
  - [x] Entity, Converter, DAO, AppDatabase (Room) + seed kategori awal
  - [x] Domain `FinanceRules` (saldo utama, saldo tabungan, laporan, aturan tabungan, aturan revisi)
  - [x] `FinanceRepository` dengan transaksi atomik (`withTransaction`)
  - [x] Unit test komprehensif untuk bagian 3, 4, dan 5 spesifikasi
  - [x] Verifikasi `.\gradlew.bat test` & `.\gradlew.bat assembleDebug` + `git commit`

- [x] **Tahap 2: Pemasukan, pengeluaran, kategori (Flow 1–2)**
  - [x] Tema & komponen desain sesuai `docs/design.md` (warna pastel, pill navigasi gelap, popup konfirmasi OK, form satu kolom, keyboard angka & format rupiah otomatis)
  - [x] Navigasi utama & `KeuanganApp` (manual DI tanpa Hilt)
  - [x] Layar Beranda (ringkasan Saldo Utama, tombol Tambah Saldo & Tambah Pengeluaran di area jempol, daftar transaksi terbaru)
  - [x] Form Tambah Saldo (Flow 1) & Tambah Pengeluaran (Flow 2, termasuk dropdown tabungan aktif)
  - [x] Pemilih kategori teks berwarna tanpa ikon + tambah kategori custom
  - [x] Verifikasi `.\gradlew.bat test` & `.\gradlew.bat assembleDebug` + `git commit`

- [x] **Tahap 3: Tabungan (Flow 3–5)**
  - [x] Layar Daftar Tabungan (card pastel + progress ring lingkaran + estimasi sisa periode + status terkunci 100% jika selesai)
  - [x] Form Tambah / Edit Tabungan dengan hitung estimasi otomatis
  - [x] Layar Detail Tabungan (riwayat transaksi tabungan, tombol Setor/Tarik saat aktif, edit, hapus)
  - [x] Dialog Setor (tolak jika melebihi sisa target + tampilkan nominal pas; selesaikan target jika pas)
  - [x] Dialog Tarik (tidak membuat status selesai)
  - [x] Hapus tabungan (peringatan dana kembali ke Saldo Utama untuk aktif; tanpa pengembalian untuk selesai)
  - [x] Verifikasi `.\gradlew.bat test` & `.\gradlew.bat assembleDebug` + `git commit`

- [x] **Tahap 4: Catatan harian, mingguan, revisi (Flow 6–7)**
  - [x] Layar Catatan Harian (navigasi prev/next hari + date picker, ringkasan Pemasukan/Pengeluaran/Net, daftar transaksi terbaru termasuk Transfer yang tidak masuk total)
  - [x] Layar Catatan Mingguan (navigasi prev/next minggu Senin–Minggu, ringkasan mingguan, daftar 7 hari, tap hari → Catatan Harian)
  - [x] Layar Detail Transaksi (histori semua versi revisi; tanpa tombol Hapus)
  - [x] Dialog Edit / Revisi Transaksi (entri baru berlabel `(revisi)`, validasi penuh sesuai bagian 5, `GOAL_COMPLETED` terkunci, nominal terkunci untuk tabungan selesai/terhapus)
  - [x] Verifikasi `.\gradlew.bat test` & `.\gradlew.bat assembleDebug` + `git commit`

- [x] **Tahap 5: Export JSON (Flow 8)**
  - [x] Schema JSON deskriptif (`kotlinx.serialization`)
  - [x] Layar Pengaturan / Export (pilih periode Harian/Mingguan/Bulanan + picker)
  - [x] Simpan file `export_[periode]_[tanggal].json` (MediaStore Downloads / cache + FileProvider) & share intent Android
  - [x] Popup konfirmasi dengan tombol OK
  - [x] Unit test pembuatan JSON & nama file export
  - [x] Verifikasi `.\gradlew.bat test` & `.\gradlew.bat assembleDebug` + `git commit`

- [x] **Verifikasi Akhir**
  - [x] Semua checklist tercentang
  - [x] Unit test & `assembleDebug` lulus
  - [ ] `installDebug` jika HP tersambung (tidak ada HP tersambung saat `adb devices`)
  - [x] Laporan akhir lengkap

# Flow Aplikasi Manajemen Keuangan (Mobile - Kotlin)

## Konsep Dasar
- Saldo = catatan, bukan uang asli
- Saldo bisa dialokasikan ke: tabungan / dipakai / disimpan
- Pengeluaran dicatat lewat tombol "beli sesuatu" → input nama barang, jam, nominal

## Aturan Lintas-Flow
- **Saldo persisten**: saldo tidak pernah reset/hangus di akhir hari, minggu, atau periode apapun. Saldo adalah running balance yang hanya berubah lewat aksi eksplisit (pemasukan/pengeluaran). "Catatan harian" dan "catatan mingguan" adalah laporan/rekap transaksi per periode, bukan tempat saldo direset.
- **Edit entri**: tidak overwrite. Entri baru ditambahkan dengan label "(revisi)" di detail, data asli tetap ada sebagai histori.
- **Konfirmasi aksi**: popup kecil (keterangan + tombol OK), bukan toast — supaya ada waktu sampai user menekan tombol.
- **Kategori** (pemasukan/pengeluaran): bisa custom buatan user, ditampilkan sebagai teks berwarna saja (tanpa logo/ikon).

---

## Daftar Flow
1. [x] Flow masuk uang
2. [x] Flow keluar uang
3. [x] Flow bikin tabungan
4. [x] Flow masukin uang ke tabungan
5. [x] Flow keluarin uang dari tabungan
6. [x] Flow catatan harian
7. [x] Flow catatan mingguan
8. [x] Flow export data JSON

---

## 1. Flow Masuk Uang (FINAL)

```
1. Aktor buka aplikasi
2. Tekan tombol "Tambah Saldo"
3. Muncul popup form:
   - Jumlah (wajib, validasi: angka > 0)
   - Kategori (wajib, pilih dari list existing atau buat custom baru — teks berwarna)
   - Tanggal/jam (default: sekarang, bisa diubah manual)
4. Validasi input
5. Aktor tekan "Simpan"
6. Saldo bertambah
7. Catatan pemasukan baru ditambahkan (harian & mingguan)
8. Popup konfirmasi (keterangan + tombol OK) muncul, tertutup setelah ditekan
```

---

## 2. Flow Keluar Uang (FINAL)

```
1. Aktor tekan tombol "Tambah Pengeluaran"
2. Muncul popup form:
   - Nama barang/keperluan (wajib)
   - Nominal (wajib, validasi: angka > 0)
   - Kategori pengeluaran (wajib, pilih existing atau custom baru — teks berwarna)
   - Sumber saldo (wajib, pilih: "Saldo Utama" / "Tabungan")
   - Tanggal/jam (default: sekarang, bisa diubah manual)
3. Validasi input:
   - Nominal harus angka > 0
   - Cek saldo sumber yang dipilih cukup atau tidak
4. Jika saldo tidak cukup → tolak, tampilkan pesan error (tidak disimpan, saldo tidak boleh minus)
5. Jika cukup, aktor tekan "Simpan"
6. Saldo (sesuai sumber yang dipilih) dikurangi
7. Catatan pengeluaran baru ditambahkan (harian & mingguan)
8. Popup konfirmasi (keterangan + tombol OK) muncul, tertutup setelah ditekan
```

> Catatan: karena pengeluaran bisa ambil dari "Tabungan", desain multi-tabungan (apakah bisa lebih dari satu tabungan dengan nama/tujuan masing-masing) perlu diputuskan di Flow 3.

## 3. Flow Bikin Tabungan (FINAL)

```
1. Aktor tekan tombol "Tabungan" di bottom bar
2. Berpindah ke halaman Tabungan
3. Aktor tekan "Tambah Tabungan"
4. Muncul form:
   - Nama tabungan (wajib)
   - Target tabungan / nominal (wajib)
   - Jangka waktu setor (pilih: Harian / Mingguan / Bulanan)
   - Jumlah setor per jangka waktu (wajib)
5. Di dalam form, estimasi lama waktu sampai target tercapai dihitung otomatis
   (berdasarkan target ÷ jumlah setor per jangka waktu, dikonversi ke jangka waktu yang dipilih)
6. Aktor tekan "Simpan"
7. Tabungan tampil sebagai card: nama, target, jumlah setor/jangka waktu, grafis lingkaran progres
   (progres = saldo terkumpul ÷ target × 100%)
```

**Catatan penting:**
- Jumlah setor per jangka waktu hanya **rencana/target**, tidak otomatis motong saldo — setor tetap manual lewat Flow 4.
- **Edit & hapus**: tabungan bisa diedit (semua field) dan dihapus. Tidak ada versi "(revisi)" seperti transaksi — tabungan tetap satu entitas yang sama walau diubah.
- **Target tercapai (progres 100%)**: tabungan dianggap selesai (locked) dan otomatis dicatat sebagai 1 entri pengeluaran senilai target tabungan. (Perilaku sederhana untuk versi awal.)

## 4. Flow Masukin Uang ke Tabungan (FINAL)

```
1. Aktor di halaman Tabungan, tekan salah satu card tabungan
2. Masuk ke halaman detail tabungan tersebut
3. Tekan tombol "Setor"
4. Muncul popup form:
   - Nominal setor (wajib, validasi: angka > 0)
   - Tanggal/jam (default: sekarang, bisa diubah manual)
5. Validasi:
   - Nominal harus angka > 0
   - Cek saldo utama cukup atau tidak (setor = pindah dana dari saldo utama ke tabungan)
6. Jika saldo utama tidak cukup → tolak, tampilkan pesan error
7. Jika cukup, aktor tekan "Simpan"
8. Saldo utama berkurang sejumlah nominal setor
9. Saldo terkumpul di tabungan tersebut bertambah (progres lingkaran ter-update)
10. Tercatat sebagai transaksi (kategori otomatis: "Setor Tabungan [Nama Tabungan]") di catatan harian & mingguan
11. Jika progres mencapai 100% → tabungan locked, tercatat 1 entri pengeluaran sesuai Flow 3
12. Popup konfirmasi (keterangan + tombol OK) muncul, tertutup setelah ditekan
```

**Asumsi:**
- Setor hanya bisa dari Saldo Utama (bukan dari tabungan lain)
- Nominal setor bebas, tidak harus sama dengan "jumlah setor per jangka waktu" di Flow 3 (itu cuma rencana/acuan)

## 5. Flow Keluarin Uang dari Tabungan (FINAL)

```
1. Aktor di halaman detail tabungan, tekan tombol "Tarik"
2. Muncul popup form:
   - Nominal tarik (wajib, validasi: angka > 0)
   - Tanggal/jam (default: sekarang, bisa diubah manual)
3. Validasi:
   - Nominal harus angka > 0
   - Cek saldo terkumpul di tabungan tersebut cukup atau tidak
4. Jika saldo tabungan tidak cukup → tolak, tampilkan pesan error
5. Jika cukup, aktor tekan "Simpan"
6. Saldo terkumpul tabungan berkurang (progres lingkaran ter-update turun)
7. Saldo utama bertambah sejumlah nominal tarik
8. Tercatat sebagai transaksi (kategori otomatis: "Tarik Tabungan [Nama Tabungan]") — dicatat sebagai pemasukan
9. Popup konfirmasi (keterangan + tombol OK) muncul, tertutup setelah ditekan
```

> **Penting — Tarik ≠ Tabungan Selesai:** Tarik TIDAK membuat tabungan "selesai"/locked. Tabungan tetap aktif dan bisa disetor lagi kapan saja, bahkan jika progres ditarik sampai 0%. "Selesai"/locked hanya terjadi via Flow 3, saat progres mencapai 100% dari target.

**Asumsi:**
- Tarik hanya mengembalikan dana ke Saldo Utama (bukan transfer antar tabungan)
- Tarik tidak mengubah target tabungan — tabungan tetap ada, progresnya saja yang turun
- Tidak ada batasan jumlah/minimum penarikan

## 6. Flow Catatan Harian (FINAL)

```
1. Aktor tekan tombol "Catatan Harian" di bottom bar/menu
2. Tampil halaman Catatan Harian:
   - Default menampilkan transaksi hari ini (24 jam berjalan)
   - Bisa navigasi ke tanggal lain (prev/next hari, atau date picker)
3. Untuk tanggal yang dipilih, ditampilkan:
   - Ringkasan di atas: Total Pemasukan, Total Pengeluaran, Selisih (net) hari itu
   - Daftar transaksi (list), diurutkan dari terbaru, masing-masing menampilkan:
     - Jam, nama/keperluan, kategori (teks berwarna), nominal (+/-)
   - Termasuk transaksi setor/tarik tabungan (ikut tampil, tidak dipisah)
4. Tekan salah satu transaksi → buka detail (termasuk histori "(revisi)" jika pernah diedit)
5. Dari detail transaksi, hanya bisa Edit (TIDAK ada opsi Hapus)
   - Edit → entri baru muncul dengan label "(revisi)", data asli tetap ada
```

> **Penting:** Transaksi tidak bisa dihapus sama sekali. Prinsipnya: catat hanya setelah sesuatu benar-benar terjadi. Kalau salah catat, dikoreksi lewat entri saldo baru dengan keterangan yang jelas (bukan hapus), supaya tetap terlacak.

## 7. Flow Catatan Mingguan (FINAL)

```
1. Aktor tekan tombol "Catatan Mingguan" di bottom bar/menu
2. Tampil halaman Catatan Mingguan:
   - Default menampilkan minggu berjalan (Senin-Minggu)
   - Bisa navigasi ke minggu lain (prev/next minggu)
3. Untuk minggu yang dipilih, ditampilkan:
   - Ringkasan di atas: Total Pemasukan, Total Pengeluaran, Selisih (net) seminggu
   - Daftar rekap per hari (7 baris/card: Senin s.d. Minggu), masing-masing menampilkan:
     - Tanggal/nama hari
     - Total pemasukan hari itu
     - Total pengeluaran hari itu
     - Net hari itu
4. Tekan salah satu hari → masuk ke halaman Catatan Harian (Flow 6) untuk tanggal tersebut
```

Tampilan simpel: list rekap per hari saja, tanpa grafik/chart.

## 8. Flow Export Data JSON (FINAL)

```
1. Aktor masuk ke halaman Pengaturan/Export
2. Tekan tombol "Export Data"
3. Muncul popup/halaman pilihan:
   - Pilih periode: Harian / Mingguan / Bulanan
   - Jika Harian → pilih tanggal (date picker)
   - Jika Mingguan → pilih minggu (Senin-Minggu)
   - Jika Bulanan → pilih bulan & tahun
4. Tekan "Export"
5. Aplikasi generate file JSON berisi:
   - Periode yang diexport (tanggal mulai-selesai)
   - Ringkasan (total pemasukan, pengeluaran, net)
   - Daftar transaksi lengkap di periode itu (jam, nama/keperluan, kategori, nominal, tipe, sumber saldo, status revisi jika ada)
   - Daftar tabungan aktif (nama, target, progres saat ini)
6. File JSON disimpan ke device dan/atau muncul opsi "Share" (standar Android share intent)
7. Popup konfirmasi (keterangan + tombol OK) muncul setelah file berhasil dibuat
```

**Tujuan**: backup data & analisis keuangan dengan AI — maka struktur JSON dibuat deskriptif (field dengan nama jelas, bukan singkatan teknis), supaya mudah dipahami baik oleh manusia maupun saat di-parse ulang oleh AI/aplikasi lain.

**Nama file otomatis**: `export_[periode]_[tanggal].json` — contoh: `export_harian_2026-12-31.json`, `export_mingguan_2026-12-29.json`, `export_bulanan_2026-12.json`

---

## Status: Semua 8 flow sudah dibahas dan final ✅


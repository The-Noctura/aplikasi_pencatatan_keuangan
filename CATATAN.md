# Catatan Keputusan Teknis & Asumsi

1. **File instruksi**: File di root bernama `AGENT.md` (bukan `AGENTS.md`). Aturan berhenti antar tahap diganti oleh instruksi pengguna untuk mengerjakan semua tahap berurutan sampai selesai.
2. **Prioritas dokumen**: Jika `flow-aplikasi-keuangan.md` berbeda dengan `spesifikasi-teknis-keuangan.md`, spesifikasi yang berlaku:
   - `TRANSFER_TO_SAVINGS` dan `TRANSFER_FROM_SAVINGS` ditampilkan sebagai "Transfer" di daftar transaksi dan **tidak** masuk total Pemasukan/Pengeluaran laporan (berbeda dari Flow 5 yang menyebut tarik sebagai pemasukan).
   - `GOAL_COMPLETED` masuk total Pengeluaran laporan, tidak memotong Saldo Utama lagi, dan tidak dapat direvisi.
   - `minSdk` dinaikkan dari `24` (template awal) menjadi `26` sesuai spesifikasi.
3. **Nama/catatan pada Flow 1 (Tambah Saldo)**: Flow 1 tidak mewajibkan kolom nama, sedangkan spesifikasi memiliki field `name`. Di form Tambah Saldo disediakan kolom "Keterangan (opsional)"; jika kosong, otomatis diisi nama kategori yang dipilih.
4. **Kategori pada transaksi sistem (`TRANSFER_TO_SAVINGS`, `TRANSFER_FROM_SAVINGS`, `GOAL_COMPLETED`)**: `categoryId` di entity dibuat nullable (`Long?`). Label kategori otomatis dibentuk dari nama tabungan (`Setor Tabungan [Nama]`, `Tarik Tabungan [Nama]`, `Target Tercapai [Nama]`) agar tidak mencemari pilihan kategori pemasukan/pengeluaran pengguna.
5. **Tampilan progres tabungan selesai (`COMPLETED`)**: Secara rumus buku besar, setelah `GOAL_COMPLETED` sebesar `target` dicatat, `isi = TRANSFER_TO_SAVINGS - TRANSFER_FROM_SAVINGS - EXPENSE - GOAL_COMPLETED` bernilai `0`. Sesuai spesifikasi bagian 4 ("Card tampil 100% dan terkunci"), pada UI dan JSON export, tabungan berstatus `COMPLETED` ditampilkan terisi penuh (`target`, 100%).
6. **Hapus tabungan dengan saldo 0**: Karena spesifikasi mewajibkan `Transaction.amount > 0`, menghapus tabungan aktif yang isinya `0` hanya mengisi `deletedAt` tanpa membuat transaksi `TRANSFER_FROM_SAVINGS` bernilai `0`.
7. **Revisi transaksi**:
   - Field `type`, `source`, dan `savingsId` tetap mengikuti entri asli agar histori perpindahan dana tetap konsisten; pengguna dapat merevisi nominal (kecuali milik tabungan selesai/terhapus), nama/keterangan, kategori (untuk `INCOME`/`EXPENSE`), dan waktu transaksi.
   - Jika revisi membuat saldo utama minus, isi tabungan minus, atau isi tabungan melebihi target, revisi ditolak dengan pesan error yang jelas.
   - Jika revisi pada transaksi milik tabungan aktif membuat isi tabungan tepat sama dengan target, tabungan otomatis diubah menjadi `COMPLETED` dan `GOAL_COMPLETED` dibuat dalam satu database transaction.
   - Status `(revisi)` ditampilkan pada entri dengan `revision > 0`.
8. **Navigasi & penempatan Export**: Bottom bar pil gelap menampilkan 4 menu utama yang paling sering dipakai (`Beranda`, `Harian`, `Mingguan`, `Tabungan`) sesuai `design.md` (3–5 menu, nyaman di layar 360dp). Menu `Export` ditempatkan sebagai tombol jelas di area atas Beranda (dan menuju layar Pengaturan/Export), mengikuti prinsip area atas untuk aksi yang lebih jarang dipakai di `design.md`.
9. **Format tanggal/waktu gabungan**: Form transaksi memakai satu field "Tanggal & jam" yang membuka DatePickerDialog lalu TimePickerDialog berurutan sehingga tetap satu titik fokus sesuai `design.md`.
10. **Ikon**: Menggunakan vector drawable kecil lokal di `res/drawable/` tanpa menambah library `material-icons-extended` agar APK ringan dan build hemat memori pada laptop RAM 8 GB. Kategori tetap tampil sebagai teks berwarna tanpa ikon sesuai `design.md`.
11. **Export JSON (Flow 8)**:
    - Disimpan ke folder `Downloads` perangkat via `MediaStore` (Android 10+) atau direktori file aplikasi + `FileProvider` (Android 8–9 dan untuk kebutuhan share intent), lalu tombol "Bagikan" membuka Android share intent dengan MIME `application/json`.
    - Pada popup sukses ditampilkan lokasi file dan opsi tutup (OK) serta tombol Bagikan langsung dari layar Export.
    - Untuk periode export: daftar tabungan aktif hanya berisi tabungan `status == ACTIVE && deletedAt == null`.
12. **Kategori awal**: Database mengisi kategori awal default yang umum (Gaji, Bonus, Lainnya untuk Pemasukan; Makan & Minum, Transportasi, Belanja, Tagihan, Lainnya untuk Pengeluaran) dengan warna gelap berkontras tinggi (>= 4,5:1 terhadap latar putih/pastel). Pengguna tetap dapat membuat kategori custom sendiri kapan saja dari form transaksi.
13. **Kompatibilitas AGP 9.5 + KSP**: Menggunakan KSP `2.3.6` (bukan `2.2.10-2.0.2`) karena AGP 9.5 memblokir penggunaan `kotlin.sourceSets` lama pada KSP di bawah `2.3.1`.
14. **Strategi pengujian tanpa emulator**: Tidak menjalankan emulator/`connectedAndroidTest`. Aturan logika bagian 3–5 diuji via JVM unit test (`.\gradlew.bat testDebugUnitTest`), sedangkan UI & alur Flow 1–8 diverifikasi lewat penelusuran kode dari tombol sampai database dan kompilasi `assembleDebug`.

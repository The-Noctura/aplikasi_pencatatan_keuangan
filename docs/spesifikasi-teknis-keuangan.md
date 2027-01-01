# Spesifikasi Teknis: Aplikasi Manajemen Keuangan

Baca bersama dua file lain di folder proyek:
- `flow-aplikasi-keuangan.md`: alur aplikasi. **Jika berbeda dengan dokumen ini, dokumen ini yang berlaku.**
- `design.md`: prinsip yang harus diikuti saat membangun aplikasi. Jika bertentangan dengan alur atau aturan data, tanyakan dulu sebelum mengerjakan.

## 1. Stack
- Kotlin native, Android, minSdk 26
- UI: Jetpack Compose (Material 3) + Navigation Compose
- Data: Room (SQLite lokal, tanpa server)
- Arsitektur: MVVM (ViewModel + StateFlow + Repository), tanpa Hilt
- Export: kotlinx.serialization + share intent Android

## 2. Data

**Transaction**
| Field | Keterangan |
|---|---|
| id | unik |
| rootId | id entri asli (sama untuk semua revisinya) |
| revision | 0 = asli, 1+ = revisi |
| type | INCOME, EXPENSE, TRANSFER_TO_SAVINGS, TRANSFER_FROM_SAVINGS, GOAL_COMPLETED |
| amount | Long (rupiah), > 0 |
| name | nama/keperluan |
| categoryId | kategori |
| source | MAIN / SAVINGS (untuk EXPENSE) |
| savingsId | tabungan terkait, boleh kosong |
| occurredAt | waktu transaksi |
| createdAt | waktu dicatat |

**Savings**: id, name, target, period (DAILY/WEEKLY/MONTHLY), amountPerPeriod, status (ACTIVE/COMPLETED), deletedAt

**Category**: id, name, color, kind (INCOME/EXPENSE)

## 3. Aturan Saldo
Saldo dihitung dari transaksi, tidak disimpan sebagai angka terpisah.

- Saldo Utama = INCOME − EXPENSE(MAIN) − TRANSFER_TO_SAVINGS + TRANSFER_FROM_SAVINGS
- Isi tabungan = TRANSFER_TO_SAVINGS − TRANSFER_FROM_SAVINGS − EXPENSE(tabungan itu) − GOAL_COMPLETED
- Hanya revisi terbaru per `rootId` yang dihitung
- Tidak ada saldo yang boleh minus
- Operasi yang menulis lebih dari satu data dijalankan dalam satu database transaction

**Total laporan**
- Pemasukan = INCOME
- Pengeluaran = EXPENSE + GOAL_COMPLETED
- Setor/tarik tampil di daftar sebagai "Transfer", tidak masuk total

## 4. Aturan Tabungan
- **Setor melebihi sisa target:** tolak, popup berisi nominal pas untuk menyelesaikan.
- **Setor beda dari rencana:** diterima. Estimasi dihitung ulang: `ceil((target − isi) / amountPerPeriod)`. Nilai rencana per periode tidak berubah.
- **Pengeluaran dari tabungan:** pilih lewat dropdown (hanya tabungan aktif).
- **Target tercapai:** status COMPLETED, buat 1 GOAL_COMPLETED senilai target. Saldo Utama tidak dipotong lagi. Card tampil 100% dan terkunci (tanpa setor/tarik).
- **Edit target:** tidak boleh di bawah isi saat ini. Jika sama dengan isi, tabungan selesai.
- **Hapus:** popup peringatan bahwa isi tabungan otomatis kembali ke Saldo Utama. Buat TRANSFER_FROM_SAVINGS sebesar isinya, lalu isi `deletedAt` (riwayat tetap ada).
- **Hapus tabungan selesai:** tidak ada uang yang dikembalikan.

## 5. Revisi Transaksi
- Transaksi tidak bisa dihapus.
- Edit membuat baris baru berlabel "(revisi)"; data lama tetap tersimpan.
- Revisi ditolak jika membuat saldo minus atau isi tabungan melebihi target.
- Jika revisi membuat isi sama dengan target, tabungan selesai.
- GOAL_COMPLETED tidak bisa direvisi.
- Transaksi milik tabungan selesai/terhapus: nominal terkunci.

## 6. Urutan Pengerjaan
- [ ] Database + aturan saldo, dengan unit test untuk bagian 3–5
- [ ] Pemasukan, pengeluaran, kategori (Flow 1–2)
- [ ] Tabungan (Flow 3–5)
- [ ] Catatan harian, mingguan, revisi (Flow 6–7)
- [ ] Export JSON (Flow 8)

Selesaikan dan uji satu tahap sebelum lanjut ke tahap berikutnya.

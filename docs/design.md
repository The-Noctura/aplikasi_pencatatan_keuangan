# Prinsip Desain: Aplikasi Manajemen Keuangan

Dokumen ini pedoman, bukan cetak biru. Bentuk akhir layar bebas selama prinsipnya terpenuhi. Jika bertentangan dengan alur atau aturan data, tanyakan dulu sebelum mengerjakan.

## 1. Prinsip dasar

- **Jelas dulu, cantik kemudian.** Saldo dan aksi utama harus terbaca sekilas.
- **Satu layar, satu tujuan.** Aksi utama paling menonjol, aksi lain lebih tenang.
- **Konsisten.** Aksi yang sama punya nama, warna, posisi, dan perilaku yang sama.
- **Beri respons.** Setiap sentuhan terlihat hasilnya; hasil aksi simpan dikonfirmasi lewat popup dengan tombol OK.
- **Cegah kesalahan.** Pakai keyboard angka untuk nominal, format rupiah otomatis, nilai default yang masuk akal.
- **Pesan error membantu.** Sebut apa yang salah dan cara memperbaikinya, dekat dengan sumber masalah. Isian tidak hilang.
- **Layar kosong mengarahkan.** Jelaskan apa yang bisa dilakukan pertama kali.
- **Nyaman disentuh.** Target sentuh minimal 48dp dengan jarak antar tombol yang cukup.
- **Terbaca.** Kontras teks minimal 4,5:1, ukuran teks mengikuti pengaturan perangkat (sp), makna tidak hanya disampaikan lewat warna (sertakan +/− atau label).
- **Ikuti kebiasaan Android.** Tombol/gestur kembali bekerja wajar, aman dari status bar dan navigation bar.
- **Jarak teratur.** Gunakan kelipatan 4/8dp; hal yang berkaitan diletakkan berdekatan.

## 2. Form

- Satu kolom, dibaca lurus dari atas ke bawah.
- Sesedikit mungkin kolom dan titik fokus. Gabungkan isian yang secara alami satu informasi (misalnya tanggal, bukan hari/bulan/tahun terpisah).
- Label selalu terlihat; placeholder hanya contoh format.
- Penyederhanaan tidak boleh menghapus data yang diwajibkan alur.

## 3. Sudut membulat

- Untuk elemen bersarang: **radius luar = radius dalam + padding**.
- Contoh: card radius 24dp dengan padding 8dp, isi di dalamnya radius 16dp.
- Jika padding sama atau lebih besar dari radius luar, radius dalam tidak perlu mengikuti rumus; pilih yang kecil dan konsisten.

## 4. Jangkauan jempol

- Rancang untuk pemakaian satu tangan.
- Aksi yang sering dipakai (tambah saldo, tambah pengeluaran, simpan, navigasi) berada di area bawah.
- Area atas untuk informasi yang cukup dilihat (saldo, ringkasan, judul).
- Aksi jarang atau berisiko boleh berada di luar area mudah.

## 5. Navigasi bawah

- Acuan gaya: bar mengambang berbentuk pil, gelap, dengan penanda jelas pada menu aktif.
- Menu aktif sebaiknya menampilkan ikon dan label, karena ikon saja mudah disalahartikan.
- Aksi utama boleh dibuat terpisah dan berwarna aksen, dibedakan dari menu perpindahan halaman.
- Jumlah menu 3–5.

## 6. Warna

Acuan: dashboard terang bernuansa pastel dengan kontras gelap. Yang diambil hanya skema warnanya, bukan tata letaknya. Nilai di bawah adalah titik awal.

| Peran | Warna |
|---|---|
| Latar halaman | `#FFFFFF` |
| Latar luar / lembut | `#E5F1FD` |
| Gelap (navigasi, panel penekanan) | `#202020` |
| Teks utama | `#161616` |
| Card biru (saldo) | `#E3EFFB` |
| Card ungu | `#E9E1F8` |
| Card hijau | `#D4EBD7` |
| Card krem | `#F6F0D8` |
| Aksen tombol | `#C0DEFF` |

- Putih dan netral mendominasi; pastel untuk mengelompokkan; gelap dipakai hemat untuk penekanan.
- Teks di atas pastel dan aksen tetap gelap.
- Warna pemasukan, pengeluaran, dan kategori yang dipakai sebagai teks harus versi lebih tua agar kontrasnya cukup (pastel tidak untuk teks di latar terang).
- Aksen oranye pada contoh navigasi diganti warna dari skema ini.
- Kategori tampil sebagai teks berwarna, tanpa ikon.

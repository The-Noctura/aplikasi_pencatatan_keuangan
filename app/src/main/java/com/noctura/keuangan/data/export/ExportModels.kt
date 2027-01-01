package com.noctura.keuangan.data.export

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ExportPeriod(val fileSlug: String, val label: String) {
    HARIAN("harian", "Harian"),
    MINGGUAN("mingguan", "Mingguan"),
    BULANAN("bulanan", "Bulanan")
}

@Serializable
data class ExportPayload(
    val periode: ExportPeriodInfo,
    @SerialName("dieksport_pada")
    val dieksportPada: String,
    val ringkasan: ExportSummaryInfo,
    val transaksi: List<ExportTransactionItem>,
    @SerialName("tabungan_aktif")
    val tabunganAktif: List<ExportSavingsItem>
)

@Serializable
data class ExportPeriodInfo(
    val jenis: String,
    @SerialName("tanggal_mulai")
    val tanggalMulai: String,
    @SerialName("tanggal_selesai")
    val tanggalSelesai: String
)

@Serializable
data class ExportSummaryInfo(
    @SerialName("total_pemasukan")
    val totalPemasukan: Long,
    @SerialName("total_pengeluaran")
    val totalPengeluaran: Long,
    @SerialName("selisih_net")
    val selisihNet: Long
)

@Serializable
data class ExportTransactionItem(
    @SerialName("waktu_transaksi")
    val waktuTransaksi: String,
    val jam: String,
    @SerialName("nama_keperluan")
    val namaKeperluan: String,
    val keterangan: String = "",
    val kategori: String,
    val nominal: Long,
    val tipe: String,
    @SerialName("sumber_saldo")
    val sumberSaldo: String,
    @SerialName("nama_tabungan")
    val namaTabungan: String?,
    @SerialName("status_revisi")
    val statusRevisi: String,
    @SerialName("nomor_revisi")
    val nomorRevisi: Int
)

@Serializable
data class ExportSavingsItem(
    val nama: String,
    val target: Long,
    @SerialName("terkumpul_saat_ini")
    val terkumpulSaatIni: Long,
    @SerialName("persentase_progres")
    val persentaseProgres: Int,
    @SerialName("rencana_jangka_waktu")
    val rencanaJangkaWaktu: String,
    @SerialName("rencana_nominal_per_periode")
    val rencanaNominalPerPeriode: Long
)

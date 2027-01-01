package com.noctura.keuangan

import android.app.Application
import com.noctura.keuangan.data.local.AppDatabase
import com.noctura.keuangan.data.repository.FinanceRepository

class KeuanganApp : Application() {
    lateinit var database: AppDatabase
        private set

    lateinit var repository: FinanceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = FinanceRepository(database)
    }
}

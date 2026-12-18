package com.binus.marketplace

import android.app.Application
import com.binus.marketplace.data.SessionManager
import com.binus.marketplace.data.local.AppDatabase
import com.binus.marketplace.data.repository.MarketplaceRepository

class BmartApp : Application() {
    lateinit var session: SessionManager
        private set

    lateinit var database: AppDatabase
        private set

    lateinit var repository: MarketplaceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        session = SessionManager(this)
        database = AppDatabase.getInstance(this)
        repository = MarketplaceRepository(database, session)
    }
}

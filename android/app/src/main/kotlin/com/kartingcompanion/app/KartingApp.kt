package com.kartingcompanion.app

import android.app.Application
import com.kartingcompanion.app.data.KartingDatabase
import com.kartingcompanion.app.data.KartingRepository
import com.kartingcompanion.app.pdf.PdfImporter

class KartingApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val repository = KartingRepository(KartingDatabase.create(app))
    val pdfImporter = PdfImporter(app)
}

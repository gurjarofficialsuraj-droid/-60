package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.HabitRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.StudyRepository
import com.example.data.repository.WellnessRepository
import com.example.system.NotificationHelper
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(private val app: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }
    val profileRepository: ProfileRepository by lazy { ProfileRepository(database.userProfileDao()) }
    val studyRepository: StudyRepository by lazy { StudyRepository(database.syllabusDao()) }
    val habitRepository: HabitRepository by lazy { HabitRepository(database.habitDao()) }
    val wellnessRepository: WellnessRepository by lazy { WellnessRepository(database.wellnessDao()) }
}

class Life60App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        runCatching { PDFBoxResourceLoader.init(applicationContext) }
    }
}

package com.kyrylo.calendarwidget.m3

import android.app.Application
import android.content.Context
import com.kyrylo.calendarwidget.m3.data.calendar.CalendarProviderReader
import com.kyrylo.calendarwidget.m3.data.calendar.ContactsBirthdayReader
import com.kyrylo.calendarwidget.m3.data.repository.CalendarRepository
import com.kyrylo.calendarwidget.m3.data.store.CalendarPreferencesStore
import com.kyrylo.calendarwidget.m3.widget.CalendarSyncWorker

class AppContainer(context: Context) {
    val preferencesStore = CalendarPreferencesStore(context)
    val calendarReader = CalendarProviderReader(context)
    val contactsBirthdayReader = ContactsBirthdayReader(context)
    val repository = CalendarRepository(
        context = context,
        preferencesStore = preferencesStore,
        calendarReader = calendarReader,
        contactsBirthdayReader = contactsBirthdayReader,
    )
}

class CalendarWidgetApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
        CalendarSyncWorker.scheduleAll(applicationContext)
    }
}

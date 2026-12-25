# Fix AGP 9 / R8 full-mode stripping of Room/WorkManager WorkDatabase_Impl.<init>()
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
-keep class * implements androidx.startup.Initializer {
    public <init>();
}

# Keep Glance ActionCallback subclasses instantiated via reflection by actionRunCallback<T>()
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Keep GlanceAppWidget and Receiver
-keep class com.kyrylo.calendarwidget.m3.widget.CalendarGlanceWidget {
    public <init>();
}
-keep class com.kyrylo.calendarwidget.m3.widget.CalendarWidgetReceiver {
    public <init>();
}

# Keep WorkManager CoroutineWorker constructor
-keep class com.kyrylo.calendarwidget.m3.widget.CalendarSyncWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep AndroidViewModel constructor
-keep class com.kyrylo.calendarwidget.m3.ui.MainViewModel {
    public <init>(android.app.Application);
}

# Keep enum names serialized in DataStore Preferences
-keepclassmembers enum com.kyrylo.calendarwidget.m3.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

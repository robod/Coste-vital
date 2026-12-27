# Reglas de ProGuard/R8 para CosteVital (release con minify y shrinkResources).
# Room, WorkManager, Glance y Billing Library ya traen reglas de consumo;
# estas reglas refuerzan lo necesario para que nada esencial se elimine.

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
-dontwarn androidx.room.paging.**

# --- WorkManager ---
-keep class * extends androidx.work.ListenableWorker {
    public <init>(...);
}
-keep class com.costevital.app.notifications.PausedItemReminderWorker {
    public <init>(...);
}

# --- Glance (widget) ---
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * extends androidx.glance.appwidget.GlanceAppWidget
-keep class com.costevital.app.widget.**

# --- Google Play Billing ---
-keep class com.android.vending.billing.** { *; }
-dontwarn com.android.billingclient.**

# --- Kotlin coroutines / serialización de datos de entrada de WorkManager ---
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

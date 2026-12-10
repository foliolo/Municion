package al.ahgitdevelopment.municion.di

import al.ahgitdevelopment.municion.ads.AdMobNativeAdManager
import al.ahgitdevelopment.municion.ads.NativeAdManager
import al.ahgitdevelopment.municion.auth.AndroidSocialAuthProvider
import al.ahgitdevelopment.municion.auth.SocialAuthProvider
import al.ahgitdevelopment.municion.data.local.room.MUNICION_DATABASE_NAME
import al.ahgitdevelopment.municion.data.local.room.MunicionDatabase
import al.ahgitdevelopment.municion.data.sync.AndroidSyncScheduler
import al.ahgitdevelopment.municion.data.sync.SyncScheduler
import al.ahgitdevelopment.municion.platform.AndroidCalendarManager
import al.ahgitdevelopment.municion.platform.AndroidPlatformInfo
import al.ahgitdevelopment.municion.platform.CalendarManager
import al.ahgitdevelopment.municion.platform.PlatformInfo
import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module =
    module {
        // Room database builder over the app's databases dir (reuses the existing municion.db).
        single<RoomDatabase.Builder<MunicionDatabase>> {
            val context: Context = androidContext()
            val dbFile = context.getDatabasePath(MUNICION_DATABASE_NAME)
            Room.databaseBuilder<MunicionDatabase>(context, dbFile.absolutePath)
        }

        // Sync scheduling via WorkManager.
        single<SyncScheduler> { AndroidSyncScheduler(androidContext()) }

        // Calendar reminders via CalendarContract.
        single<CalendarManager> { AndroidCalendarManager(androidContext()) }

        // App version and device details (feedback form, store links).
        single<PlatformInfo> { AndroidPlatformInfo(androidContext()) }

        // Native advanced ads pool (shared across the four list screens).
        single<NativeAdManager> { AdMobNativeAdManager(androidContext(), get(), get()) }

        // Firebase Auth social providers.
        single<SocialAuthProvider> { AndroidSocialAuthProvider(androidContext(), get(), get()) }
    }

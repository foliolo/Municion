package al.ahgitdevelopment.municion.di

import al.ahgitdevelopment.municion.ads.RemoveAdsManager
import al.ahgitdevelopment.municion.analytics.AnalyticsTracker
import al.ahgitdevelopment.municion.analytics.FirebaseAnalyticsTracker
import al.ahgitdevelopment.municion.auth.AuthViewModel
import al.ahgitdevelopment.municion.auth.FirebaseAccountGateway
import al.ahgitdevelopment.municion.auth.FirebaseAuthRepository
import al.ahgitdevelopment.municion.data.local.room.MunicionDatabase
import al.ahgitdevelopment.municion.data.local.room.buildMunicionDatabase
import al.ahgitdevelopment.municion.data.repository.CompraRepository
import al.ahgitdevelopment.municion.data.repository.FirebaseImageStorageRepository
import al.ahgitdevelopment.municion.data.repository.GuiaRepository
import al.ahgitdevelopment.municion.data.repository.ImageStorageRepository
import al.ahgitdevelopment.municion.data.repository.LicenciaRepository
import al.ahgitdevelopment.municion.data.repository.RtdbFeedbackRepository
import al.ahgitdevelopment.municion.data.repository.TiradaRepository
import al.ahgitdevelopment.municion.data.sync.DeletedFlagNormalizer
import al.ahgitdevelopment.municion.data.sync.LocalSyncRecords
import al.ahgitdevelopment.municion.data.sync.MunicionRtdbDatasource
import al.ahgitdevelopment.municion.data.sync.OutboxUpserts
import al.ahgitdevelopment.municion.data.sync.RoomLocalSyncRecords
import al.ahgitdevelopment.municion.data.sync.SyncOutboxDrainer
import al.ahgitdevelopment.municion.data.sync.SyncOutboxEnqueuer
import al.ahgitdevelopment.municion.data.sync.platformWroteNumericDeleted
import al.ahgitdevelopment.municion.domain.usecase.AccountGateway
import al.ahgitdevelopment.municion.domain.usecase.ClearLocalDataUseCase
import al.ahgitdevelopment.municion.domain.usecase.CompraStore
import al.ahgitdevelopment.municion.domain.usecase.CreateCompraUseCase
import al.ahgitdevelopment.municion.domain.usecase.DeleteAccountUseCase
import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraUseCase
import al.ahgitdevelopment.municion.domain.usecase.FeedbackRepository
import al.ahgitdevelopment.municion.domain.usecase.GuiaQuota
import al.ahgitdevelopment.municion.domain.usecase.LicenseReminders
import al.ahgitdevelopment.municion.domain.usecase.ReminderTitles
import al.ahgitdevelopment.municion.domain.usecase.SyncDataUseCase
import al.ahgitdevelopment.municion.domain.usecase.UpdateCompraUseCase
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.firebase.FirebaseCurrentUserIdProvider
import al.ahgitdevelopment.municion.purchases.RevenueCatRemoveAdsManager
import al.ahgitdevelopment.municion.purchases.revenueCatApiKey
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.calendar_event_expires_one_month
import al.ahgitdevelopment.municion.resources.calendar_event_expires_today
import al.ahgitdevelopment.municion.ui.forms.compra.CompraFormViewModel
import al.ahgitdevelopment.municion.ui.forms.feedback.FeedbackFormViewModel
import al.ahgitdevelopment.municion.ui.forms.guia.GuiaFormViewModel
import al.ahgitdevelopment.municion.ui.forms.licencia.LicenciaFormViewModel
import al.ahgitdevelopment.municion.ui.forms.tirada.TiradaFormViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.AccountSettingsViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.CompraViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.GuiaViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.LicenciaViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.LoginViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.MainViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.MigrationViewModel
import al.ahgitdevelopment.municion.ui.viewmodel.TiradaViewModel
import com.russhwolf.settings.Settings
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.database.FirebaseDatabase
import dev.gitlive.firebase.database.database
import org.jetbrains.compose.resources.getString
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Shared data graph: Firebase (GitLive), Room database + DAOs, repositories and the sync
 * subsystem. Populated incrementally across the migration phases.
 */
val dataModule =
    module {
        // Room database + DAOs (the RoomDatabase.Builder is provided by platformModule).
        single { buildMunicionDatabase(get()) }
        single { get<MunicionDatabase>().licenciaDao() }
        single { get<MunicionDatabase>().guiaDao() }
        single { get<MunicionDatabase>().compraDao() }
        single { get<MunicionDatabase>().tiradaDao() }
        single { get<MunicionDatabase>().appPurchaseDao() }
        single { get<MunicionDatabase>().syncOperationDao() }

        // Firebase common layer (GitLive)
        single<FirebaseDatabase> { Firebase.database }
        single<FirebaseAuth> { Firebase.auth }
        singleOf(::FirebaseAuthRepository)
        singleOf(::FirebaseAccountGateway) bind AccountGateway::class
        singleOf(::CrashReporter)
        singleOf(::FirebaseAnalyticsTracker) bind AnalyticsTracker::class
        // Remove-ads entitlement via RevenueCat (purchases-kmp). Degrades to no-op until SDK keys
        // are configured in local.properties / CI secrets (see MIGRATION_REPORT §4.C).
        single { Settings() }
        single<RemoveAdsManager> { RevenueCatRemoveAdsManager(revenueCatApiKey(), get(), get()) }
        singleOf(::FirebaseCurrentUserIdProvider) bind CurrentUserIdProvider::class

        // Sync subsystem (SyncScheduler is provided by platformModule)
        singleOf(::MunicionRtdbDatasource)
        singleOf(::SyncOutboxEnqueuer) bind OutboxUpserts::class
        singleOf(::SyncOutboxDrainer)
        singleOf(::RoomLocalSyncRecords) bind LocalSyncRecords::class
        single { DeletedFlagNormalizer(get(), get(), get(), platformWroteNumericDeleted) }

        // Repositories
        singleOf(::FirebaseImageStorageRepository) bind ImageStorageRepository::class
        singleOf(::LicenciaRepository)
        singleOf(::GuiaRepository) bind GuiaQuota::class
        singleOf(::CompraRepository) bind CompraStore::class
        singleOf(::TiradaRepository)
        singleOf(::RtdbFeedbackRepository) bind FeedbackRepository::class

        // Use cases
        singleOf(::CreateCompraUseCase)
        singleOf(::UpdateCompraUseCase)
        singleOf(::DeleteCompraUseCase)
        singleOf(::ClearLocalDataUseCase)
        singleOf(::SyncDataUseCase)
        singleOf(::DeleteAccountUseCase)
        single { LicenseReminders(get(), get(), titles = ::reminderTitles) }
    }

private suspend fun reminderTitles() =
    ReminderTitles(
        expiryDay = getString(Res.string.calendar_event_expires_today),
        oneMonthBefore = getString(Res.string.calendar_event_expires_one_month),
    )

/**
 * Presentation graph: ViewModels. Added per feature in phases 4–8.
 */
val presentationModule =
    module {
        viewModelOf(::AuthViewModel)
        viewModelOf(::MainViewModel)
        viewModelOf(::LicenciaViewModel)
        viewModelOf(::GuiaViewModel)
        viewModelOf(::CompraViewModel)
        viewModelOf(::TiradaViewModel)
        viewModelOf(::LoginViewModel)
        viewModelOf(::MigrationViewModel)
        viewModelOf(::LicenciaFormViewModel)
        viewModelOf(::GuiaFormViewModel)
        viewModelOf(::CompraFormViewModel)
        viewModelOf(::TiradaFormViewModel)
        viewModelOf(::FeedbackFormViewModel)
        viewModelOf(::AccountSettingsViewModel)
    }

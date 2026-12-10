package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.ui.navigation.CompraForm
import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.FeedbackForm
import al.ahgitdevelopment.municion.ui.navigation.GuiaForm
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.LicenciaForm
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import al.ahgitdevelopment.municion.ui.navigation.RouteClass
import al.ahgitdevelopment.municion.ui.navigation.Settings
import al.ahgitdevelopment.municion.ui.navigation.TiradaForm
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScreenChromeTest {
    private val none = ScreenChrome()

    private val forms = listOf<RouteClass>(LicenciaForm::class, GuiaForm::class, CompraForm::class, TiradaForm::class)

    @Test
    fun `AC10 a destination that is not known yet shows no chrome`() {
        assertEquals(none, chromeFor(screen = null, hasSaveCallback = true, showAds = true))
    }

    @Test
    fun `AC10 login and migration show no bars, button or banner`() {
        listOf(Login::class, Migration::class).forEach { screen ->
            assertEquals(none, chromeFor(screen, hasSaveCallback = true, showAds = true), "$screen")
        }
    }

    @Test
    fun `AC10 the list screens show every bar and the add button`() {
        listOf(Licencias::class, Guias::class, Compras::class, Tiradas::class).forEach { screen ->
            assertEquals(
                ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = true),
                chromeFor(screen, hasSaveCallback = false, showAds = true),
                "$screen",
            )
        }
    }

    @Test
    fun `AC10 the banner follows the remove-ads purchase`() {
        assertEquals(
            ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = false),
            chromeFor(Licencias::class, hasSaveCallback = false, showAds = false),
        )
    }

    @Test
    fun `AC10 settings and forms show the top bar and the save button only when a form registered it`() {
        assertEquals(
            ScreenChrome(topBar = true, banner = true),
            chromeFor(Settings::class, hasSaveCallback = false, showAds = true),
        )
        assertEquals(
            ScreenChrome(topBar = true, fab = true, banner = true),
            chromeFor(LicenciaForm::class, hasSaveCallback = true, showAds = true),
        )
    }

    @Test
    fun `AC10 before the first back-stack entry the screen is the start destination`() {
        assertEquals(Login::class, currentScreen(destination = null, startDestination = Login))
    }

    @Test
    fun `barra-sync-y-navegacion AC16 before the first back-stack entry every start destination is its own screen`() {
        AuthGate.entries.mapNotNull(::startDestinationFor).forEach { start ->
            assertEquals(start::class, currentScreen(destination = null, startDestination = start), "$start")
        }
    }

    @Test
    fun `barra-sync-y-navegacion AC9 AC15 every route class is recognised by its type`() {
        val everyScreen =
            listOf<RouteClass>(
                Login::class,
                Migration::class,
                Licencias::class,
                Guias::class,
                Compras::class,
                Tiradas::class,
                Settings::class,
            ) +
                forms
        assertEquals(11, everyScreen.size)
        everyScreen.forEach { screen -> assertEquals(screen, screenOf { it == screen }, "$screen") }
    }

    @Test
    fun `barra-sync-y-navegacion AC9 a destination that matches no route class is no screen`() {
        assertNull(screenOf { false })
    }

    @Test
    fun `barra-sync-y-navegacion AC9 AC15 every form shows the top bar and the save button`() {
        forms.forEach { form ->
            assertEquals(
                ScreenChrome(topBar = true, fab = true, banner = true),
                chromeFor(form, hasSaveCallback = true, showAds = true),
                "$form",
            )
        }
    }

    @Test
    fun `sugerencias-y-valoracion AC1 the feedback form is a known form with the top bar and the save button`() {
        assertEquals(FeedbackForm::class, screenOf { it == FeedbackForm::class })
        assertTrue(FeedbackForm::class in formScreens)
        assertEquals(
            ScreenChrome(topBar = true, fab = true, banner = true),
            chromeFor(FeedbackForm::class, hasSaveCallback = true, showAds = true),
        )
    }
}

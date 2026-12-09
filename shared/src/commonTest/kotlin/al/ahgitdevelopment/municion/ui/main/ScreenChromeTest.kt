package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.ui.navigation.Compras
import al.ahgitdevelopment.municion.ui.navigation.Guias
import al.ahgitdevelopment.municion.ui.navigation.Licencias
import al.ahgitdevelopment.municion.ui.navigation.Login
import al.ahgitdevelopment.municion.ui.navigation.Migration
import al.ahgitdevelopment.municion.ui.navigation.Settings
import al.ahgitdevelopment.municion.ui.navigation.Tiradas
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenChromeTest {
    private val none = ScreenChrome()

    @Test
    fun `AC10 a destination that is not known yet shows no chrome`() {
        assertEquals(none, chromeFor(route = null, hasSaveCallback = true, showAds = true))
    }

    @Test
    fun `AC10 login and migration show no bars, button or banner`() {
        listOf(Login, Migration).forEach { route ->
            assertEquals(none, chromeFor(route.routeName, hasSaveCallback = true, showAds = true), "$route")
        }
    }

    @Test
    fun `AC10 the list screens show every bar and the add button`() {
        listOf(Licencias, Guias, Compras, Tiradas).forEach { route ->
            assertEquals(
                ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = true),
                chromeFor(route.routeName, hasSaveCallback = false, showAds = true),
                "$route",
            )
        }
    }

    @Test
    fun `AC10 the banner follows the remove-ads purchase`() {
        assertEquals(
            ScreenChrome(topBar = true, bottomBar = true, fab = true, banner = false),
            chromeFor(Licencias.routeName, hasSaveCallback = false, showAds = false),
        )
    }

    @Test
    fun `AC10 settings and forms show the top bar and the save button only when a form registered it`() {
        val formRoute = "al.ahgitdevelopment.municion.ui.navigation.LicenciaForm?licenciaId={licenciaId}"
        assertEquals(
            ScreenChrome(topBar = true, banner = true),
            chromeFor(Settings.routeName, hasSaveCallback = false, showAds = true),
        )
        assertEquals(
            ScreenChrome(topBar = true, fab = true, banner = true),
            chromeFor(formRoute, hasSaveCallback = true, showAds = true),
        )
    }

    @Test
    fun `AC10 a parameterless route is named like the navigation library names it`() {
        assertEquals("al.ahgitdevelopment.municion.ui.navigation.Login", Login.routeName)
    }
}

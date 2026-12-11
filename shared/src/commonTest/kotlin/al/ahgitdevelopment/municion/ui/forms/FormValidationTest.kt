package al.ahgitdevelopment.municion.ui.forms

import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.domain.usecase.AnnualQuota
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_enter_age
import al.ahgitdevelopment.municion.resources.error_enter_ammo_type
import al.ahgitdevelopment.municion.resources.error_enter_brand
import al.ahgitdevelopment.municion.resources.error_enter_caliber
import al.ahgitdevelopment.municion.resources.error_enter_date
import al.ahgitdevelopment.municion.resources.error_enter_description
import al.ahgitdevelopment.municion.resources.error_enter_email
import al.ahgitdevelopment.municion.resources.error_enter_guide_number
import al.ahgitdevelopment.municion.resources.error_enter_issue_date
import al.ahgitdevelopment.municion.resources.error_enter_license_number
import al.ahgitdevelopment.municion.resources.error_enter_model
import al.ahgitdevelopment.municion.resources.error_enter_nickname
import al.ahgitdevelopment.municion.resources.error_enter_password
import al.ahgitdevelopment.municion.resources.error_enter_policy_number
import al.ahgitdevelopment.municion.resources.error_enter_weapon_number
import al.ahgitdevelopment.municion.resources.error_exceeds_quota
import al.ahgitdevelopment.municion.resources.error_invalid_email
import al.ahgitdevelopment.municion.resources.error_password_min_length
import al.ahgitdevelopment.municion.resources.error_passwords_not_match
import al.ahgitdevelopment.municion.resources.error_select_purchase_place
import al.ahgitdevelopment.municion.resources.error_valid_price
import al.ahgitdevelopment.municion.resources.error_valid_quota
import al.ahgitdevelopment.municion.resources.error_valid_units
import al.ahgitdevelopment.municion.resources.error_valid_weight
import al.ahgitdevelopment.municion.ui.UiText
import al.ahgitdevelopment.municion.ui.forms.compra.CompraFormState
import al.ahgitdevelopment.municion.ui.forms.guia.GuiaFormState
import al.ahgitdevelopment.municion.ui.forms.licencia.LicenciaFormState
import al.ahgitdevelopment.municion.ui.forms.tirada.TiradaFormState
import al.ahgitdevelopment.municion.ui.viewmodel.credentialsError
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormValidationTest {
    @Test
    fun `R5 AC3 an empty licence form names each missing field with its text`() {
        val checked = LicenciaFormState(tipoLicencia = 9).validated()

        assertTrue(checked.hasErrors)
        assertEquals(UiText(Res.string.error_enter_license_number), checked.numLicenciaError)
        assertEquals(UiText(Res.string.error_enter_issue_date), checked.fechaExpedicionError)
        assertEquals(UiText(Res.string.error_enter_policy_number), checked.numSeguroError)
        assertEquals(UiText(Res.string.error_enter_age), LicenciaFormState(tipoLicencia = 12).validated().edadError)
    }

    @Test
    fun `R5 a complete licence form has no errors`() {
        val checked = LicenciaFormState(tipoLicencia = 1, numLicencia = "L-1", fechaExpedicion = "01/01/2020").validated()

        assertFalse(checked.hasErrors)
        assertNull(checked.numSeguroError)
        assertNull(checked.edadError)
    }

    @Test
    fun `R5 AC3 an empty guia form names each missing field with its text`() {
        val checked = GuiaFormState().validated()

        assertTrue(checked.hasErrors)
        assertEquals(UiText(Res.string.error_enter_brand), checked.marcaError)
        assertEquals(UiText(Res.string.error_enter_model), checked.modeloError)
        assertEquals(UiText(Res.string.error_enter_nickname), checked.apodoError)
        assertEquals(UiText(Res.string.error_enter_caliber), checked.calibre1Error)
        assertEquals(UiText(Res.string.error_enter_guide_number), checked.numGuiaError)
        assertEquals(UiText(Res.string.error_enter_weapon_number), checked.numArmaError)
        assertEquals(UiText(Res.string.error_valid_quota), checked.cupoError)
    }

    @Test
    fun `R5 a guia whose spent ammunition hides this year's purchases cannot be saved`() {
        val checked = completeGuia.copy(gastado = "10", comprasGastado = 50).validated()

        assertTrue(checked.hasErrors)
        assertEquals(50, checked.gastadoError)
        assertFalse(completeGuia.validated().hasErrors)
    }

    @Test
    fun `R5 AC3 an empty purchase form names each missing field with its text`() {
        val checked = CompraFormState().validated()

        assertTrue(checked.hasErrors)
        assertEquals(UiText(Res.string.error_enter_caliber), checked.calibre1Error)
        assertEquals(UiText(Res.string.error_enter_brand), checked.marcaError)
        assertEquals(UiText(Res.string.error_enter_ammo_type), checked.tipoError)
        assertEquals(UiText(Res.string.error_valid_weight), checked.pesoError)
        assertEquals(UiText(Res.string.error_valid_units), checked.unidadesError)
        assertEquals(UiText(Res.string.error_valid_price), checked.precioError)
        assertEquals(UiText(Res.string.error_enter_date), checked.fechaError)
        assertEquals(UiText(Res.string.error_select_purchase_place), checked.tiendaError)
    }

    @Test
    fun `R5 AC3 a purchase above the quota says how much quota is left`() {
        val checked = completeCompra.copy(unidades = "500").validated()

        assertTrue(checked.hasErrors)
        assertEquals(UiText(Res.string.error_exceeds_quota, listOf(400)), checked.unidadesError)
        assertFalse(completeCompra.validated().hasErrors)
    }

    @Test
    fun `R5 AC3 an empty competition form names each missing field with its text`() {
        val checked = TiradaFormState().validated()

        assertTrue(checked.hasErrors)
        assertEquals(UiText(Res.string.error_enter_description), checked.descripcionError)
        assertEquals(UiText(Res.string.error_enter_date), checked.fechaError)
        assertFalse(TiradaFormState(descripcion = "Liga", fecha = "07/12/2026").validated().hasErrors)
    }

    @Test
    fun `R5 AC3 sign-in credentials name their first problem`() {
        assertEquals(UiText(Res.string.error_enter_email), credentialsError("", "secret1"))
        assertEquals(UiText(Res.string.error_invalid_email), credentialsError("not-an-email", "secret1"))
        assertEquals(UiText(Res.string.error_enter_password), credentialsError(EMAIL, ""))
        assertNull(credentialsError(EMAIL, "secret1"))
    }

    @Test
    fun `R5 AC3 a short password says the minimum length`() {
        assertEquals(UiText(Res.string.error_password_min_length, listOf(6)), credentialsError(EMAIL, "12345"))
    }

    @Test
    fun `R5 AC3 creating an account checks that both passwords match`() {
        assertEquals(UiText(Res.string.error_passwords_not_match), credentialsError(EMAIL, "secret1", confirmPassword = "secret2"))
        assertNull(credentialsError(EMAIL, "secret1", confirmPassword = "secret1"))
    }

    private companion object {
        const val EMAIL = "tirador@example.com"

        val completeGuia =
            GuiaFormState(
                marca = "Beretta",
                modelo = "686",
                apodo = "Escopeta",
                calibre1 = "12",
                numGuia = "G-1",
                numArma = "A-1",
                cupo = "1000",
                gastado = "600",
                isEditing = true,
            )

        val completeCompra =
            CompraFormState
                .fromGuia(
                    Guia(
                        id = 7,
                        tipoLicencia = 1,
                        marca = "Beretta",
                        modelo = "686",
                        apodo = "Escopeta",
                        tipoArma = 0,
                        calibre1 = "12",
                        numGuia = "G-1",
                        numArma = "A-1",
                        cupo = 1000,
                        gastado = 600,
                    ),
                    fecha = "07/12/2026",
                    quotaPeriod = AnnualQuota.quotaPeriodOf(LocalDate(2026, 12, 10)),
                ).copy(marca = "Fiocchi", tipo = "Plomo", peso = "32", unidades = "100", precio = "12,50", tienda = "Tienda")
    }
}

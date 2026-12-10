package al.ahgitdevelopment.municion.ui.forms

import al.ahgitdevelopment.municion.domain.usecase.GuiaNotFoundException
import al.ahgitdevelopment.municion.domain.usecase.InsufficientQuotaException
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_guide_not_found_detail
import al.ahgitdevelopment.municion.resources.error_insufficient_quota_detail
import al.ahgitdevelopment.municion.resources.error_save
import al.ahgitdevelopment.municion.ui.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class SaveErrorMessageTest {
    @Test
    fun `AC7 a purchase over the quota says the units asked for and the quota left`() {
        assertEquals(
            UiText(Res.string.error_insufficient_quota_detail, listOf(500, 400)),
            saveErrorMessage(InsufficientQuotaException(requested = 500, available = 400)),
        )
    }

    @Test
    fun `AC6 a purchase whose guia is gone says so in the user's language`() {
        assertEquals(UiText(Res.string.error_guide_not_found_detail), saveErrorMessage(GuiaNotFoundException(idPosGuia = 3)))
    }

    @Test
    fun `AC6 any other failure shows a generic message, never its own text`() {
        assertEquals(UiText(Res.string.error_save), saveErrorMessage(IllegalStateException("UNIQUE constraint failed: compras.syncId")))
    }
}

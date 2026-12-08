package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.domain.usecase.DeleteCompraOutcome
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.purchase_deleted_quota_unchanged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompraDeleteNoticeTest {
    @Test
    fun `compra-guia-link AC5 deleting without adjusting the quota warns that the quota is unchanged`() {
        assertEquals(Res.string.purchase_deleted_quota_unchanged, DeleteCompraOutcome.DeletedWithoutQuota.notice())
    }

    @Test
    fun `compra-guia-link AC5 a normal deletion has no extra notice`() {
        assertNull(DeleteCompraOutcome.Deleted.notice())
    }
}

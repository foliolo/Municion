package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.sync.SyncIdGenerator
import al.ahgitdevelopment.municion.fakes.FakeCompraStore
import al.ahgitdevelopment.municion.fakes.FakeCrashReporter
import al.ahgitdevelopment.municion.fakes.FakeGuiaQuota
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Test names start with the spec slug: `AC#` ids of other specs also appear in this module's tests. */
class CompraUseCasesTest {
    private val crashReporter = FakeCrashReporter()

    // R1 characterization: the purchase's local guía id and its link agree, as on the device that created it.

    @Test
    fun `compra-guia-link R1 AC9 a store purchase consumes its units from the guia quota`() =
        runTest {
            val store = FakeCompraStore()
            val quota = FakeGuiaQuota(store, guia)

            val result = CreateCompraUseCase(store, quota, crashReporter)(compra.copy(id = 0), USER)

            assertTrue(result.isSuccess)
            assertEquals(1, store.compras.size)
            assertEquals(700, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC9 a store purchase above the available quota is rejected`() =
        runTest {
            val store = FakeCompraStore()
            val quota = FakeGuiaQuota(store, guia)

            val result = CreateCompraUseCase(store, quota, crashReporter)(compra.copy(id = 0, unidades = 401), USER)

            assertIs<IllegalStateException>(result.exceptionOrNull())
            assertTrue(store.compras.isEmpty())
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC10 a shooting-range purchase leaves the quota untouched`() =
        runTest {
            val store = FakeCompraStore()
            val quota = FakeGuiaQuota(store, guia)

            val result = CreateCompraUseCase(store, quota, crashReporter)(rangeCompra.copy(id = 0, unidades = 500), USER)

            assertTrue(result.isSuccess)
            assertEquals(1, store.compras.size)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC11 store to store adds the difference in units`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia)

            val result = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(unidades = 150), USER)

            assertTrue(result.isSuccess)
            assertEquals(150, store.compras.getValue(compra.id).unidades)
            assertEquals(650, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC11 store to store above the available quota is rejected`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia)

            val result = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(unidades = 501), USER)

            assertIs<IllegalStateException>(result.exceptionOrNull())
            assertEquals(100, store.compras.getValue(compra.id).unidades)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC11 store to range gives the units back`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia)

            val result = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(tienda = CAMPO_DE_TIRO), USER)

            assertTrue(result.isSuccess)
            assertEquals(500, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC11 range to store consumes the new units`() =
        runTest {
            val store = FakeCompraStore(rangeCompra)
            val quota = FakeGuiaQuota(store, guia)

            val result =
                UpdateCompraUseCase(store, quota, crashReporter)(rangeCompra, rangeCompra.copy(tienda = TIENDA, unidades = 80), USER)

            assertTrue(result.isSuccess)
            assertEquals(680, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC10 AC11 range to range leaves the quota untouched`() =
        runTest {
            val store = FakeCompraStore(rangeCompra)
            val quota = FakeGuiaQuota(store, guia)

            val result = UpdateCompraUseCase(store, quota, crashReporter)(rangeCompra, rangeCompra.copy(unidades = 900), USER)

            assertTrue(result.isSuccess)
            assertEquals(900, store.compras.getValue(rangeCompra.id).unidades)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC12 deleting a store purchase gives its units back`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia)

            val result = DeleteCompraUseCase(store, quota, crashReporter)(compra, USER)

            assertTrue(result.isSuccess)
            assertTrue(store.compras.isEmpty())
            assertEquals(500, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC10 deleting a shooting-range purchase leaves the quota untouched`() =
        runTest {
            val store = FakeCompraStore(rangeCompra)
            val quota = FakeGuiaQuota(store, guia)

            val result = DeleteCompraUseCase(store, quota, crashReporter)(rangeCompra, USER)

            assertTrue(result.isSuccess)
            assertTrue(store.compras.isEmpty())
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link R1 AC13 a purchase of a deleted guia is edited and deleted as before`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia.copy(deleted = true))

            val updated = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(unidades = 120), USER)
            assertTrue(updated.isSuccess)
            assertEquals(620, quota.guia(GUIA_SYNC_ID).gastado)

            val deleted = DeleteCompraUseCase(store, quota, crashReporter)(compra.copy(unidades = 120), USER)
            assertTrue(deleted.isSuccess)
            assertTrue(store.compras.isEmpty())
            assertEquals(500, quota.guia(GUIA_SYNC_ID).gastado)
        }

    // The guías were downloaded again (clean install, another device, new session): new local ids.

    @Test
    fun `compra-guia-link AC1 a purchase finds its guia by its link after the guias are downloaded again`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, guia.copy(id = 1))

            val updated = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(unidades = 150), USER)
            assertTrue(updated.isSuccess)
            assertEquals(650, quota.guia(GUIA_SYNC_ID).gastado)

            val deleted = DeleteCompraUseCase(store, quota, crashReporter)(compra.copy(unidades = 150), USER)
            assertEquals(DeleteCompraOutcome.Deleted, deleted.getOrNull())
            assertTrue(store.compras.isEmpty())
            assertEquals(500, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link AC4 only the linked guia quota changes when another guia has its local id`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, otherGuia, guia.copy(id = 2))

            val updated = UpdateCompraUseCase(store, quota, crashReporter)(compra, compra.copy(unidades = 150), USER)
            assertTrue(updated.isSuccess)
            assertEquals(650, quota.guia(GUIA_SYNC_ID).gastado)
            assertEquals(300, quota.guia(OTHER_GUIA_SYNC_ID).gastado)

            val deleted = DeleteCompraUseCase(store, quota, crashReporter)(compra.copy(unidades = 150), USER)
            assertTrue(deleted.isSuccess)
            assertEquals(500, quota.guia(GUIA_SYNC_ID).gastado)
            assertEquals(300, quota.guia(OTHER_GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `compra-guia-link AC5 a store purchase whose guia is missing is deleted without touching any quota`() =
        runTest {
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, otherGuia)

            val result = DeleteCompraUseCase(store, quota, crashReporter)(compra, USER)

            assertEquals(DeleteCompraOutcome.DeletedWithoutQuota, result.getOrNull())
            assertTrue(store.compras.isEmpty())
            assertEquals(300, quota.guia(OTHER_GUIA_SYNC_ID).gastado)
        }

    // cupo-anual-y-orden: a purchase counts in the quota year it is dated in.

    @Test
    fun `cupo-anual-y-orden AC6 after fixing the spent ammunition a store purchase of this year adds its units`() =
        runTest {
            val fixed = guia.copy(gastado = 300, ajusteGastado = 200, ajusteAnio = 2026)
            val store = FakeCompraStore(compra)
            val quota = FakeGuiaQuota(store, fixed)

            val result = CreateCompraUseCase(store, quota, crashReporter)(compra.copy(id = 0, unidades = 50, fecha = "09/12/2026"), USER)

            assertTrue(result.isSuccess)
            assertEquals(350, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `cupo-anual-y-orden AC8 a store purchase dated in another year is saved above the available quota without spending it`() =
        runTest {
            val store = FakeCompraStore()
            val quota = FakeGuiaQuota(store, guia)

            val result = CreateCompraUseCase(store, quota, crashReporter)(lastYearCompra.copy(id = 0, unidades = 401), USER)

            assertTrue(result.isSuccess)
            assertEquals(1, store.compras.size)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `cupo-anual-y-orden AC8 editing a store purchase of another year ignores the available quota`() =
        runTest {
            val store = FakeCompraStore(compra, lastYearCompra)
            val quota = FakeGuiaQuota(store, guia)

            val result =
                UpdateCompraUseCase(store, quota, crashReporter)(lastYearCompra, lastYearCompra.copy(unidades = 900), USER)

            assertTrue(result.isSuccess)
            assertEquals(900, store.compras.getValue(lastYearCompra.id).unidades)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `cupo-anual-y-orden AC14 moving a purchase of another year into this one above the available quota is rejected`() =
        runTest {
            val big = lastYearCompra.copy(unidades = 450)
            val store = FakeCompraStore(compra, big)
            val quota = FakeGuiaQuota(store, guia)

            val result = UpdateCompraUseCase(store, quota, crashReporter)(big, big.copy(fecha = "05/12/2026"), USER)

            assertIs<IllegalStateException>(result.exceptionOrNull())
            assertEquals("20/11/2025", store.compras.getValue(big.id).fecha)
            assertEquals(600, quota.guia(GUIA_SYNC_ID).gastado)
        }

    @Test
    fun `cupo-anual-y-orden AC16 a store purchase whose guia is missing is still deleted with the notice`() =
        runTest {
            val store = FakeCompraStore(lastYearCompra)
            val quota = FakeGuiaQuota(store, otherGuia)

            val result = DeleteCompraUseCase(store, quota, crashReporter)(lastYearCompra, USER)

            assertEquals(DeleteCompraOutcome.DeletedWithoutQuota, result.getOrNull())
            assertTrue(store.compras.isEmpty())
        }

    private companion object {
        const val USER = "user-1"
        const val TIENDA = "Tienda"
        const val CAMPO_DE_TIRO = "Campo de tiro"
        val GUIA_SYNC_ID = SyncIdGenerator.deterministicSyncId("Guia", 6)
        const val OTHER_GUIA_SYNC_ID = "c4f1e2d3-a5b6-4c7d-8e9f-0a1b2c3d4e5f"

        val guia =
            Guia(
                id = 6,
                tipoLicencia = 1,
                marca = "Beretta",
                modelo = "686",
                apodo = "Escopeta",
                tipoArma = 0,
                calibre1 = "12",
                numGuia = "G-6",
                numArma = "A-6",
                cupo = 1000,
                gastado = 600,
                syncId = GUIA_SYNC_ID,
            )

        val compra =
            Compra(
                id = 3,
                idPosGuia = guia.id,
                guiaSyncId = GUIA_SYNC_ID,
                calibre1 = "12",
                unidades = 100,
                precio = 30.0,
                fecha = "01/12/2026",
                tipo = "Plomo",
                peso = 32,
                marca = "Fiocchi",
                tienda = TIENDA,
                syncId = "6f1c2e0a-8f4b-4c1d-9a7e-2b3c4d5e6f70",
            )

        /** A different guía that happens to have the purchase's local guía id. */
        val otherGuia = guia.copy(numGuia = "G-9", gastado = 300, syncId = OTHER_GUIA_SYNC_ID)

        val rangeCompra = compra.copy(id = 4, tienda = CAMPO_DE_TIRO, syncId = "0a9b8c7d-6e5f-4a3b-8c1d-0e9f8a7b6c5d")

        /** A store purchase of the previous quota year (today is 10/12/2026). */
        val lastYearCompra = compra.copy(id = 5, fecha = "20/11/2025", syncId = "9d8c7b6a-5f4e-4d3c-8b2a-1f0e9d8c7b6a")
    }
}

package al.ahgitdevelopment.municion.data.sync

import dev.gitlive.firebase.internal.decode
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A client on version 4.1.0 still reads the guías this version writes: GitLive decodes RTDB values by the
 * DTO's descriptor and skips keys it does not know (D11). The map is what RTDB hands GitLive on Android.
 */
class GuiaDtoCompatTest {
    @Test
    fun `cupo-anual-y-orden AC9 version 4_1_0 decodes a guia with the new keys and keeps its gastado`() {
        val written =
            mapOf(
                "syncId" to "3b9d0c55-2a1e-4f7b-9c3d-5e6f7a8b9c0d",
                "marca" to "Beretta",
                "numGuia" to "G-6",
                "cupo" to 1000L,
                "gastado" to 650L,
                "ajusteGastado" to 500L,
                "ajusteAnio" to 2026L,
                "updatedAt" to 1_765_000_000_000L,
                "deleted" to false,
            )

        val dto = decode(GuiaDto410.serializer(), written)

        assertEquals(650, dto.gastado)
        assertEquals(1000, dto.cupo)
        assertEquals("G-6", dto.numGuia)
    }

    /** Copy of `GuiaDto` as released in 4.1.0 (before `ajusteGastado`/`ajusteAnio`). */
    @Serializable
    data class GuiaDto410(
        val id: Int? = null,
        val syncId: String? = null,
        val idCompra: Int? = null,
        val tipoLicencia: Int? = null,
        val marca: String? = null,
        val modelo: String? = null,
        val apodo: String? = null,
        val tipoArma: Int? = null,
        val calibre1: String? = null,
        val calibre2: String? = null,
        val numGuia: String? = null,
        val numArma: String? = null,
        val cupo: Int? = null,
        val gastado: Int? = null,
        val imagePath: String? = null,
        val fotoUrl: String? = null,
        val storagePath: String? = null,
        val updatedAt: Long? = null,
        val deleted: Boolean? = null,
        val deletedAt: Long? = null,
        val dataQuality: String? = null,
        val stability: Int? = null,
    )
}

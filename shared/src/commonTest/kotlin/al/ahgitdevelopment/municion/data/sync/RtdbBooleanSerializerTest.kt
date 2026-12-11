package al.ahgitdevelopment.municion.data.sync

import al.ahgitdevelopment.municion.data.local.room.entities.Compra
import al.ahgitdevelopment.municion.data.local.room.entities.Guia
import al.ahgitdevelopment.municion.data.local.room.entities.Licencia
import al.ahgitdevelopment.municion.data.local.room.entities.Tirada
import al.ahgitdevelopment.municion.data.sync.dto.GuiaDto
import dev.gitlive.firebase.internal.decode
import dev.gitlive.firebase.internal.encode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RtdbBooleanSerializerTest {
    @Test
    fun `deleted-booleano AC2 GitLive encoding stores the native value the serializer maps the flag to`() {
        val encoded = gitLiveMap(Probe.serializer(), Probe(flag = true, other = false))

        assertEquals(Marker(true), encoded["flag"])
        assertEquals(Marker(false), encoded["other"])
    }

    @Test
    fun `deleted-booleano AC2 AC9 GitLive encoding of the four types stores deleted as the platform boolean`() {
        for (deleted in listOf(true, false)) {
            val encoded =
                listOf(
                    gitLiveMap(Licencia.serializer(), SyncFixtures.licencia(deleted = deleted)),
                    gitLiveMap(Guia.serializer(), SyncFixtures.guia(deleted = deleted)),
                    gitLiveMap(Compra.serializer(), SyncFixtures.compra(deleted = deleted)),
                    gitLiveMap(Tirada.serializer(), SyncFixtures.tirada(deleted = deleted)),
                )
            encoded.forEach { map ->
                assertEquals(rtdbBoolean(deleted), map["deleted"], "deleted = $deleted in $map")
                // Android hands Firebase the same Kotlin Boolean as before the fix.
                if (!platformWroteNumericDeleted) assertEquals(deleted, map["deleted"])
            }
        }
    }

    @Test
    fun `deleted-booleano AC2 every boolean field of the four types goes through RtdbBooleanSerializer`() {
        val serializers: List<KSerializer<*>> =
            listOf(Licencia.serializer(), Guia.serializer(), Compra.serializer(), Tirada.serializer())
        for (serializer in serializers) {
            val descriptor = serializer.descriptor
            val booleanElements =
                (0 until descriptor.elementsCount)
                    .filter { descriptor.getElementDescriptor(it).kind == PrimitiveKind.BOOLEAN }
            assertTrue(booleanElements.isNotEmpty(), "${descriptor.serialName} has no boolean field")
            booleanElements.forEach { index ->
                assertEquals(
                    RtdbBooleanSerializer.descriptor.serialName,
                    descriptor.getElementDescriptor(index).serialName,
                    "${descriptor.serialName}.${descriptor.getElementName(index)}",
                )
            }
        }
    }

    @Test
    fun `deleted-booleano AC10 the outbox reads payloads written by 4_1_0 for the four types`() {
        for (deleted in listOf(true, false)) {
            assertEquals(
                SyncFixtures.licencia(deleted = deleted),
                outboxJson.decodeFromString<Licencia>(LICENCIA_4_1_0.withDeleted(deleted)),
            )
            assertEquals(
                SyncFixtures.guia(deleted = deleted),
                outboxJson.decodeFromString<Guia>(GUIA_4_1_0.withDeleted(deleted)),
            )
            assertEquals(
                SyncFixtures.compra(deleted = deleted),
                outboxJson.decodeFromString<Compra>(COMPRA_4_1_0.withDeleted(deleted)),
            )
            assertEquals(
                SyncFixtures.tirada(deleted = deleted),
                outboxJson.decodeFromString<Tirada>(TIRADA_4_1_0.withDeleted(deleted)),
            )
        }
    }

    @Test
    fun `deleted-booleano AC10 the outbox json writes and reads the flag as a plain boolean`() {
        val json = outboxJson.encodeToString(Probe.serializer(), Probe(flag = true, other = false))

        assertEquals("""{"flag":true,"other":false}""", json)
        assertEquals(Probe(flag = true, other = false), outboxJson.decodeFromString(Probe.serializer(), json))
    }

    @Test
    fun `deleted-booleano AC2 AC10 a deleted guia with its yearly adjustment survives the outbox, RTDB and the download`() {
        val guias =
            listOf(
                SyncFixtures.guia(UUID_SYNC_ID, deleted = true).copy(ajusteGastado = 120, ajusteAnio = 2026),
                // Saved by a client <= 4.1: no adjustment year.
                SyncFixtures.guia(UUID_SYNC_ID, deleted = true).copy(ajusteGastado = 0, ajusteAnio = null),
            )
        for (guia in guias) {
            val payload = outboxJson.encodeToString(Guia.serializer(), guia)
            val drained = outboxJson.decodeFromString(Guia.serializer(), payload)
            assertEquals(guia, drained, payload)

            val written = gitLiveMap(Guia.serializer(), drained)
            assertEquals(rtdbBoolean(true), written["deleted"])
            assertEquals(guia.ajusteGastado, (written["ajusteGastado"] as Number).toInt())
            assertEquals(guia.ajusteAnio, (written["ajusteAnio"] as Number?)?.toInt())

            val downloaded = TolerantParsers.parseGuia(UUID_SYNC_ID, decode(GuiaDto.serializer(), written))
            assertEquals(guia, downloaded)
        }
    }

    private fun <T> gitLiveMap(
        serializer: SerializationStrategy<T>,
        value: T,
    ): Map<*, *> = encode(serializer, value) { encodeDefaults = true } as Map<*, *>

    private fun String.withDeleted(deleted: Boolean): String =
        replace(
            DELETED_PLACEHOLDER,
            if (deleted) """"deleted":true,"deletedAt":1765000000000""" else """"deleted":false,"deletedAt":null""",
        )

    private data class Marker(
        val value: Boolean,
    )

    private object MarkerBooleanSerializer : NativeBooleanSerializer("test.MarkerBoolean", { Marker(it) })

    @Serializable
    private data class Probe(
        @Serializable(with = MarkerBooleanSerializer::class)
        val flag: Boolean,
        @Serializable(with = MarkerBooleanSerializer::class)
        val other: Boolean = false,
    )

    private companion object {
        /** Same configuration as SyncOutboxEnqueuer and SyncOutboxDrainer. */
        val outboxJson =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            }

        const val DELETED_PLACEHOLDER = "<deleted>"
        const val UUID_SYNC_ID = "0d02e861-2e34-351b-b27f-311b6d60c54a"

        // Payloads exactly as 4.1.0 serialized them into sync_outbox.payload_json.
        const val LICENCIA_4_1_0 =
            """{"id":0,"tipo":1,"nombre":null,"tipoPermisoConduccion":-1,"edad":40,""" +
                """"fechaExpedicion":"01/01/2020","fechaCaducidad":"01/01/2030","numLicencia":"B-123",""" +
                """"numAbonado":-1,"numSeguro":null,"autonomia":-1,"escala":-1,"categoria":-1,"fotoUrl":null,""" +
                """"storagePath":null,"updatedAt":1765000000000,"syncId":"lic-1",<deleted>,"dataQuality":"ok"}"""
        const val GUIA_4_1_0 =
            """{"id":0,"idCompra":0,"tipoLicencia":1,"marca":"Beretta","modelo":"686","apodo":"Escopeta",""" +
                """"tipoArma":1,"calibre1":"12","calibre2":null,"numGuia":"G-1","numArma":"A-1","cupo":1000,""" +
                """"gastado":150,"imagePath":null,"fotoUrl":null,"storagePath":null,"updatedAt":1765000000000,""" +
                """"syncId":"guia-1",<deleted>,"dataQuality":"ok"}"""
        const val COMPRA_4_1_0 =
            """{"id":0,"idPosGuia":1,"calibre1":"12","calibre2":null,"unidades":250,"precio":62.5,""" +
                """"fecha":"15/03/2026","tipo":"Cartucho","peso":32,"marca":"Fiocchi","tienda":null,""" +
                """"valoracion":0.0,"imagePath":null,"fotoUrl":null,"storagePath":null,""" +
                """"updatedAt":1765000000000,"syncId":"compra-1","guiaSyncId":"guia-1",<deleted>,"dataQuality":"ok"}"""
        const val TIRADA_4_1_0 =
            """{"id":0,"descripcion":"Tirada social","rango":"Galería Municipal","categoria":null,""" +
                """"modalidad":"Precisión","fecha":"20/04/2026","puntuacion":540,"updatedAt":1765000000000,""" +
                """"syncId":"tirada-1",<deleted>,"dataQuality":"ok"}"""
    }
}

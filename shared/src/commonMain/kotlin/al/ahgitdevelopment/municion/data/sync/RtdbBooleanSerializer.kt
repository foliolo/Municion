package al.ahgitdevelopment.municion.data.sync

import dev.gitlive.firebase.FirebaseEncoder
import dev.gitlive.firebase.internal.SpecialValueSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Boolean field serializer that hands GitLive's encoder the value [toNative] maps it to (passed
 * untouched to the native Firebase SDK); every other format, such as the outbox JSON, gets a plain
 * boolean. Reading is always [Decoder.decodeBoolean].
 */
open class NativeBooleanSerializer(
    serialName: String,
    toNative: (Boolean) -> Any,
) : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(serialName, PrimitiveKind.BOOLEAN)

    // Internal GitLive API (firebase-common-internal): the only way to put a native value in its map.
    private val native =
        SpecialValueSerializer<Boolean>(
            serialName = serialName,
            toNativeValue = toNative,
            fromNativeValue = { throw UnsupportedOperationException("Read with decodeBoolean") },
        )

    override fun serialize(
        encoder: Encoder,
        value: Boolean,
    ) {
        if (encoder is FirebaseEncoder) native.serialize(encoder, value) else encoder.encodeBoolean(value)
    }

    override fun deserialize(decoder: Decoder): Boolean = decoder.decodeBoolean()
}

/** Serializer for every Boolean field written to RTDB: true/false on both platforms (see [rtdbBoolean]). */
object RtdbBooleanSerializer : NativeBooleanSerializer("al.ahgitdevelopment.municion.RtdbBoolean", ::rtdbBoolean)

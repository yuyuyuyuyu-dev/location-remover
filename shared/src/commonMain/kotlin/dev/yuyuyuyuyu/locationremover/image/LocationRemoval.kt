package dev.yuyuyuyuyu.locationremover.image

fun ByteArray.withoutLocation(): ByteArray {
    require(size >= SOI_SIZE && u8(0) == MARKER_PREFIX && u8(1) == SOI_MARKER) { "The picture is not a JPEG." }

    val keptParts = mutableListOf(copyOfRange(0, SOI_SIZE))
    var position = SOI_SIZE
    while (position < size) {
        val segment = JpegSegment.at(jpeg = this, position = position)
        segment.withoutLocationOrNull()?.let { keptParts += it }
        if (segment.marker == EOI_MARKER) break
        position = segment.end
    }
    return keptParts.joined()
}

private fun JpegSegment.withoutLocationOrNull(): ByteArray? =
    when {
        marker == APP13_MARKER -> null
        carries(marker = APP1_MARKER, identifier = XMP_IDENTIFIER) -> null
        carries(marker = APP1_MARKER, identifier = EXTENDED_XMP_IDENTIFIER) -> null
        carries(marker = APP2_MARKER, identifier = MULTI_PICTURE_IDENTIFIER) -> null
        carries(marker = APP1_MARKER, identifier = EXIF_IDENTIFIER) -> bytes().exifSegmentWithoutGpsOrNull()
        else -> bytes()
    }

private class JpegSegment private constructor(
    private val jpeg: ByteArray,
    private val start: Int,
) {
    val marker: Int = jpeg.u8(start + 1)

    private val headerEnd: Int =
        if (marker in STANDALONE_MARKERS) {
            start + MARKER_SIZE
        } else {
            require(start + SEGMENT_HEADER_SIZE <= jpeg.size) { "The picture ends in the middle of a segment." }
            minOf(start + MARKER_SIZE + jpeg.u16(start + MARKER_SIZE), jpeg.size)
        }

    val end: Int = if (marker == SOS_MARKER) jpeg.entropyCodedDataEnd(from = headerEnd) else headerEnd

    fun carries(
        marker: Int,
        identifier: ByteArray,
    ): Boolean {
        if (this.marker != marker) return false

        val payloadStart = start + SEGMENT_HEADER_SIZE
        val payloadEnd = payloadStart + identifier.size
        return payloadEnd <= end && jpeg.copyOfRange(payloadStart, payloadEnd).contentEquals(identifier)
    }

    fun bytes(): ByteArray = jpeg.copyOfRange(start, end)

    companion object {
        fun at(
            jpeg: ByteArray,
            position: Int,
        ): JpegSegment {
            var markerStart = position
            while (markerStart + 1 < jpeg.size && jpeg.u8(markerStart + 1) == MARKER_PREFIX) markerStart++

            require(markerStart + 1 < jpeg.size && jpeg.u8(markerStart) == MARKER_PREFIX) {
                "The picture has something other than a segment where a segment should start."
            }
            return JpegSegment(jpeg = jpeg, start = markerStart)
        }
    }
}

private fun ByteArray.entropyCodedDataEnd(from: Int): Int {
    var position = from
    while (position + 1 < size) {
        if (u8(position) == MARKER_PREFIX && u8(position + 1) !in ENTROPY_CODED_DATA_ESCAPES) return position
        position++
    }
    return size
}

private fun List<ByteArray>.joined(): ByteArray {
    val joined = ByteArray(sumOf { it.size })
    var position = 0
    forEach { part ->
        part.copyInto(joined, destinationOffset = position)
        position += part.size
    }
    return joined
}

private fun ByteArray.u8(position: Int): Int = this[position].toInt() and BYTE_MASK

private fun ByteArray.u16(position: Int): Int = (u8(position) shl BITS_PER_BYTE) or u8(position + 1)

private val XMP_IDENTIFIER = "http://ns.adobe.com/xap/1.0/\u0000".encodeToByteArray()
private val EXTENDED_XMP_IDENTIFIER = "http://ns.adobe.com/xmp/extension/\u0000".encodeToByteArray()
private val MULTI_PICTURE_IDENTIFIER = "MPF\u0000".encodeToByteArray()
private val EXIF_IDENTIFIER = "Exif\u0000".encodeToByteArray()

private const val BYTE_MASK = 0xFF
private const val BITS_PER_BYTE = 8

private const val MARKER_PREFIX = 0xFF
private const val SOI_MARKER = 0xD8
private const val EOI_MARKER = 0xD9
private const val SOS_MARKER = 0xDA
private const val APP1_MARKER = 0xE1
private const val APP2_MARKER = 0xE2
private const val APP13_MARKER = 0xED
private const val TEM_MARKER = 0x01
private val RESTART_MARKERS = 0xD0..0xD7
private val STANDALONE_MARKERS = RESTART_MARKERS + listOf(TEM_MARKER, SOI_MARKER, EOI_MARKER)
private const val STUFFED_ZERO = 0x00
private val ENTROPY_CODED_DATA_ESCAPES = RESTART_MARKERS + listOf(STUFFED_ZERO, MARKER_PREFIX)

private const val SOI_SIZE = 2
private const val MARKER_SIZE = 2
private const val SEGMENT_LENGTH_SIZE = 2
private const val SEGMENT_HEADER_SIZE = MARKER_SIZE + SEGMENT_LENGTH_SIZE

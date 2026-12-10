package dev.yuyuyuyuyu.locationremover.testing

import js.closeable.use
import web.blob.Blob
import web.blob.byteArray
import web.canvas.CanvasRenderingContext2D
import web.canvas.ID
import web.dom.document
import web.html.HtmlTagName
import web.html.toBlob
import web.images.createImageBitmap

val PICTURE_SIZE = PictureSize(width = 16, height = 8)
const val CAMERA_MODEL = "Camera"
const val PLACE_NAME = "Shibuya"
const val XMP_LOCATION = "GPSLatitude"
const val VIDEO_LOCATION = "+35.6586+139.7454/"

suspend fun pictureWithLocation(): ByteArray = jpeg(PICTURE_SIZE).withExif(orientation = null)

suspend fun pictureWithLocationInXmp(): ByteArray =
    jpeg(PICTURE_SIZE).withSegment(marker = APP1_MARKER, payload = XMP_HEADER + XMP_WITH_LOCATION.encodeToByteArray())

suspend fun pictureWithPlaceNameInIptc(): ByteArray =
    jpeg(PICTURE_SIZE).withSegment(marker = APP13_MARKER, payload = photoshopResourcesWithPlaceName())

suspend fun pictureFollowedByVideoWithLocation(): ByteArray =
    jpeg(PICTURE_SIZE) + "\u0000\u0000\u0000\u0018ftypmp42\u00a9xyz$VIDEO_LOCATION".encodeToByteArray()

suspend fun anotherPicture(): ByteArray = jpeg(PictureSize(width = 8, height = 8))

suspend fun pictureRotatedClockwiseByExif(): ByteArray {
    val jpeg = jpeg(PICTURE_SIZE)
    return jpeg.withExif(orientation = ORIENTATION_ROTATED_CLOCKWISE)
}

suspend fun Blob.pictureSize(): PictureSize = createImageBitmap(this).use { PictureSize(it.width, it.height) }

suspend fun Blob.pixels(): ByteArray {
    val canvas = document.createElement(HtmlTagName.canvas)
    createImageBitmap(this).use { bitmap ->
        canvas.width = bitmap.width
        canvas.height = bitmap.height
        checkNotNull(canvas.getContext(CanvasRenderingContext2D.ID)).drawImage(bitmap, 0.0, 0.0)
    }

    return canvas.toBlob("image/png").byteArray()
}

fun ByteArray.hasLocation(): Boolean = exifTiffs().any { tiff -> GPS_INFO_TAG in tiff.ifd0Tags() }

fun ByteArray.cameraModelOrNull(): String? = exifTiffs().firstNotNullOfOrNull { it.ifd0AsciiOrNull(MODEL_TAG) }

fun ByteArray.containsText(text: String): Boolean = decodeToString().contains(text)

private suspend fun jpeg(size: PictureSize): ByteArray {
    val canvas = document.createElement(HtmlTagName.canvas)
    canvas.width = size.width
    canvas.height = size.height

    val context = checkNotNull(canvas.getContext(CanvasRenderingContext2D.ID))
    for (x in 0 until size.width) {
        for (y in 0 until size.height) {
            context.fillStyle = "rgb(${x * 16} ${y * 32} ${(x + y) * 8})".toJsString()
            context.fillRect(x.toDouble(), y.toDouble(), 1.0, 1.0)
        }
    }

    return canvas.toBlob("image/jpeg").byteArray()
}

private fun ByteArray.withExif(orientation: Int?): ByteArray {
    val exif = EXIF_HEADER + tiff(orientation)
    return withSegment(marker = APP1_MARKER, payload = exif)
}

private fun ByteArray.withSegment(
    marker: Int,
    payload: ByteArray,
): ByteArray {
    val segment =
        BigEndian()
            .u16(marker)
            .u16(payload.size + SEGMENT_LENGTH_SIZE)
            .bytes(payload)
            .toByteArray()

    return copyOfRange(0, SOI_SIZE) + segment + copyOfRange(SOI_SIZE, size)
}

private fun photoshopResourcesWithPlaceName(): ByteArray {
    val placeName = PLACE_NAME.encodeToByteArray()
    val iptc =
        BigEndian()
            .u8(IPTC_TAG_MARKER)
            .u8(IPTC_APPLICATION_RECORD)
            .u8(IPTC_CITY_DATASET)
            .u16(placeName.size)
            .bytes(placeName)
            .toByteArray()
    val padding = if (iptc.size % 2 == 0) ByteArray(0) else ByteArray(1)

    return BigEndian()
        .bytes(PHOTOSHOP_HEADER)
        .bytes("8BIM".encodeToByteArray())
        .u16(IPTC_RESOURCE_ID)
        .u16(0)
        .u32(iptc.size)
        .bytes(iptc + padding)
        .toByteArray()
}

private fun tiff(orientation: Int?): ByteArray {
    val ifd0EntryCount = if (orientation == null) 2 else 3
    val gpsIfdOffset = IFD0_OFFSET + ifdSize(ifd0EntryCount)
    val latitudeOffset = gpsIfdOffset + ifdSize(GPS_ENTRY_COUNT)
    val longitudeOffset = latitudeOffset + DEGREES_MINUTES_SECONDS_SIZE
    val cameraModelOffset = longitudeOffset + DEGREES_MINUTES_SECONDS_SIZE
    val cameraModel = "$CAMERA_MODEL\u0000".encodeToByteArray()

    val writer =
        BigEndian()
            .bytes("MM".encodeToByteArray())
            .u16(TIFF_MAGIC_NUMBER)
            .u32(IFD0_OFFSET)
            .u16(ifd0EntryCount)
            .entry(MODEL_TAG, ASCII, cameraModel.size) { it.u32(cameraModelOffset) }
    orientation?.let { writer.entry(ORIENTATION_TAG, SHORT, 1) { it.u16(orientation).u16(0) } }
    writer
        .entry(GPS_INFO_TAG, LONG, 1) { it.u32(gpsIfdOffset) }
        .u32(0)
        .u16(GPS_ENTRY_COUNT)
        .entry(GPS_LATITUDE_REF_TAG, ASCII, 2) { it.bytes("N".encodeToByteArray()).u16(0).u8(0) }
        .entry(GPS_LATITUDE_TAG, RATIONAL, 3) { it.u32(latitudeOffset) }
        .entry(GPS_LONGITUDE_REF_TAG, ASCII, 2) { it.bytes("E".encodeToByteArray()).u16(0).u8(0) }
        .entry(GPS_LONGITUDE_TAG, RATIONAL, 3) { it.u32(longitudeOffset) }
        .u32(0)
        .rational(35, 1)
        .rational(39, 1)
        .rational(31, 1)
        .rational(139, 1)
        .rational(44, 1)
        .rational(28, 1)
        .bytes(cameraModel)

    return writer.toByteArray()
}

private fun ifdSize(entryCount: Int) = ENTRY_COUNT_SIZE + entryCount * ENTRY_SIZE + NEXT_IFD_OFFSET_SIZE

private fun ByteArray.exifTiffs(): List<ByteArray> =
    when {
        startsWith(JPEG_SIGNATURE) -> jpegExifSegments()
        startsWith(PNG_SIGNATURE) -> pngExifChunks()
        else -> error("The picture is neither a JPEG nor a PNG.")
    }

private fun ByteArray.jpegExifSegments(): List<ByteArray> {
    val segments = mutableListOf<ByteArray>()
    var position = SOI_SIZE
    while (position + SEGMENT_HEADER_SIZE <= size && u8(position) == MARKER_PREFIX) {
        val marker = u16(position, littleEndian = false)
        if (marker == SOS_MARKER) break

        val length = u16(position + MARKER_SIZE, littleEndian = false)
        val data = copyOfRange(position + SEGMENT_HEADER_SIZE, position + MARKER_SIZE + length)
        if (marker == APP1_MARKER && data.startsWith(EXIF_HEADER)) {
            segments += data.copyOfRange(EXIF_HEADER.size, data.size)
        }
        position += MARKER_SIZE + length
    }
    return segments
}

private fun ByteArray.pngExifChunks(): List<ByteArray> {
    val chunks = mutableListOf<ByteArray>()
    var position = PNG_SIGNATURE.size
    while (position + CHUNK_HEADER_SIZE <= size) {
        val length = u32(position, littleEndian = false)
        val type = copyOfRange(position + CHUNK_LENGTH_SIZE, position + CHUNK_HEADER_SIZE).decodeToString()
        if (type == IEND_CHUNK) break

        val dataStart = position + CHUNK_HEADER_SIZE
        if (type == EXIF_CHUNK) chunks += copyOfRange(dataStart, dataStart + length)
        position = dataStart + length + CHUNK_CRC_SIZE
    }
    return chunks
}

private fun ByteArray.ifd0Tags(): List<Int> = ifd0EntryPositions().map { entry -> u16(entry, isLittleEndian()) }

private fun ByteArray.ifd0AsciiOrNull(tag: Int): String? {
    val littleEndian = isLittleEndian()
    val entry = ifd0EntryPositions().firstOrNull { u16(it, littleEndian) == tag } ?: return null
    val count = u32(entry + ENTRY_COUNT_POSITION, littleEndian)
    val valueOffset =
        if (count > INLINE_VALUE_SIZE) u32(entry + ENTRY_VALUE_POSITION, littleEndian) else entry + ENTRY_VALUE_POSITION
    return copyOfRange(valueOffset, valueOffset + count).decodeToString().trimEnd('\u0000')
}

private fun ByteArray.ifd0EntryPositions(): List<Int> {
    val littleEndian = isLittleEndian()
    val ifd0Offset = u32(IFD0_OFFSET_POSITION, littleEndian)
    val entryCount = u16(ifd0Offset, littleEndian)
    return (0 until entryCount).map { index -> ifd0Offset + ENTRY_COUNT_SIZE + index * ENTRY_SIZE }
}

private fun ByteArray.isLittleEndian() = copyOfRange(0, 2).decodeToString() == "II"

private fun ByteArray.startsWith(prefix: ByteArray): Boolean {
    if (size < prefix.size) return false
    return copyOfRange(0, prefix.size).contentEquals(prefix)
}

private fun ByteArray.u8(position: Int) = this[position].toInt() and BYTE_MASK

private fun ByteArray.u16(
    position: Int,
    littleEndian: Boolean,
): Int {
    val (high, low) = if (littleEndian) position + 1 to position else position to position + 1
    return (u8(high) shl BITS_PER_BYTE) or u8(low)
}

private fun ByteArray.u32(
    position: Int,
    littleEndian: Boolean,
): Int {
    val (high, low) = if (littleEndian) position + 2 to position else position to position + 2
    return (u16(high, littleEndian) shl (BITS_PER_BYTE * 2)) or u16(low, littleEndian)
}

private class BigEndian {
    private val bytes = mutableListOf<Byte>()

    fun u8(value: Int) = apply { bytes += value.toByte() }

    fun u16(value: Int) = u8(value shr BITS_PER_BYTE).u8(value)

    fun u32(value: Int) = u16(value shr (BITS_PER_BYTE * 2)).u16(value)

    fun bytes(value: ByteArray) = apply { bytes += value.toList() }

    fun rational(
        numerator: Int,
        denominator: Int,
    ) = u32(numerator).u32(denominator)

    fun entry(
        tag: Int,
        type: Int,
        count: Int,
        value: (BigEndian) -> BigEndian,
    ) = u16(tag).u16(type).u32(count).let(value)

    fun toByteArray() = bytes.toByteArray()
}

private val JPEG_SIGNATURE = byteArrayOf(0xFF.toByte(), 0xD8.toByte())
private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
private val EXIF_HEADER = byteArrayOf(0x45, 0x78, 0x69, 0x66, 0x00, 0x00)
private val XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000".encodeToByteArray()
private val PHOTOSHOP_HEADER = "Photoshop 3.0\u0000".encodeToByteArray()
private const val XMP_WITH_LOCATION =
    """<x:xmpmeta xmlns:x="adobe:ns:meta/">""" +
        """<rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">""" +
        """<rdf:Description xmlns:exif="http://ns.adobe.com/exif/1.0/" """ +
        """exif:$XMP_LOCATION="35,39.5N" exif:GPSLongitude="139,44.5E"/>""" +
        "</rdf:RDF></x:xmpmeta>"

private const val BYTE_MASK = 0xFF
private const val BITS_PER_BYTE = 8

private const val MARKER_PREFIX = 0xFF
private const val APP1_MARKER = 0xFFE1
private const val APP13_MARKER = 0xFFED
private const val SOS_MARKER = 0xFFDA
private const val SOI_SIZE = 2
private const val MARKER_SIZE = 2
private const val SEGMENT_LENGTH_SIZE = 2
private const val SEGMENT_HEADER_SIZE = MARKER_SIZE + SEGMENT_LENGTH_SIZE

private const val CHUNK_LENGTH_SIZE = 4
private const val CHUNK_TYPE_SIZE = 4
private const val CHUNK_HEADER_SIZE = CHUNK_LENGTH_SIZE + CHUNK_TYPE_SIZE
private const val CHUNK_CRC_SIZE = 4
private const val EXIF_CHUNK = "eXIf"
private const val IEND_CHUNK = "IEND"

private const val TIFF_MAGIC_NUMBER = 42
private const val IFD0_OFFSET_POSITION = 4
private const val IFD0_OFFSET = 8
private const val ENTRY_COUNT_SIZE = 2
private const val ENTRY_SIZE = 12
private const val NEXT_IFD_OFFSET_SIZE = 4
private const val DEGREES_MINUTES_SECONDS_SIZE = 3 * 8
private const val ENTRY_COUNT_POSITION = 4
private const val ENTRY_VALUE_POSITION = 8
private const val INLINE_VALUE_SIZE = 4

private const val IPTC_TAG_MARKER = 0x1C
private const val IPTC_APPLICATION_RECORD = 2
private const val IPTC_CITY_DATASET = 90
private const val IPTC_RESOURCE_ID = 0x0404

private const val ASCII = 2
private const val SHORT = 3
private const val LONG = 4
private const val RATIONAL = 5

private const val MODEL_TAG = 0x0110
private const val ORIENTATION_TAG = 0x0112
private const val ORIENTATION_ROTATED_CLOCKWISE = 6
private const val GPS_INFO_TAG = 0x8825
private const val GPS_ENTRY_COUNT = 4
private const val GPS_LATITUDE_REF_TAG = 1
private const val GPS_LATITUDE_TAG = 2
private const val GPS_LONGITUDE_REF_TAG = 3
private const val GPS_LONGITUDE_TAG = 4

package dev.yuyuyuyuyu.locationremover.image

internal fun ByteArray.exifSegmentWithoutGpsOrNull(): ByteArray? =
    try {
        copyOf().also { segment -> Tiff(segment = segment, start = EXIF_SEGMENT_TIFF_START).removeGps() }
    } catch (_: IllegalStateException) {
        null
    }

private class Tiff(
    private val segment: ByteArray,
    private val start: Int,
) {
    private val littleEndian: Boolean =
        when (byteOrder()) {
            "II" -> true
            "MM" -> false
            else -> error("The Exif has an unknown byte order.")
        }

    private fun byteOrder(): String {
        val index = at(offset = 0, length = BYTE_ORDER_SIZE.toLong())
        return segment.copyOfRange(index, index + BYTE_ORDER_SIZE).decodeToString()
    }

    fun removeGps() {
        val ifd0 = u32(IFD0_OFFSET_POSITION)
        val entryCount = u16(ifd0)
        at(offset = ifd0, length = ifdSize(entryCount))

        val gpsEntryIndex =
            (0 until entryCount).firstOrNull { index -> u16(entryOffset(ifd = ifd0, index = index)) == GPS_INFO_TAG }
                ?: return

        wipeIfd(ifd = u32(entryOffset(ifd = ifd0, index = gpsEntryIndex) + VALUE_POSITION))
        removeEntry(ifd = ifd0, entryCount = entryCount, index = gpsEntryIndex)
    }

    private fun wipeIfd(ifd: Long) {
        val entryCount = u16(ifd)
        repeat(entryCount) { index ->
            val entry = entryOffset(ifd = ifd, index = index)
            val valueSize = typeSize(u16(entry + TYPE_POSITION)) * u32(entry + COUNT_POSITION)
            if (valueSize > INLINE_VALUE_SIZE) wipe(offset = u32(entry + VALUE_POSITION), length = valueSize)
        }
        wipe(offset = ifd, length = ifdSize(entryCount))
    }

    private fun removeEntry(
        ifd: Long,
        entryCount: Int,
        index: Int,
    ) {
        val ifdEnd = ifd + ifdSize(entryCount)
        val followingEntries = entryOffset(ifd = ifd, index = index + 1)
        segment.copyInto(
            segment,
            destinationOffset = at(offset = entryOffset(ifd = ifd, index = index), length = ENTRY_SIZE),
            startIndex = at(offset = followingEntries, length = ifdEnd - followingEntries),
            endIndex = at(offset = ifdEnd, length = 0),
        )
        writeU16(offset = ifd, value = entryCount - 1)
        wipe(offset = ifdEnd - ENTRY_SIZE, length = ENTRY_SIZE)
    }

    private fun at(
        offset: Long,
        length: Long,
    ): Int {
        check(offset >= 0 && length >= 0 && start + offset + length <= segment.size) {
            "The Exif points outside itself."
        }
        return (start + offset).toInt()
    }

    private fun u16(offset: Long): Int {
        val index = at(offset = offset, length = U16_SIZE)
        val first = segment[index].toInt() and BYTE_MASK
        val second = segment[index + 1].toInt() and BYTE_MASK
        return if (littleEndian) (second shl BITS_PER_BYTE) or first else (first shl BITS_PER_BYTE) or second
    }

    private fun u32(offset: Long): Long {
        val first = u16(offset).toLong()
        val second = u16(offset + U16_SIZE).toLong()
        return if (littleEndian) (second shl BITS_PER_U16) or first else (first shl BITS_PER_U16) or second
    }

    private fun writeU16(
        offset: Long,
        value: Int,
    ) {
        val index = at(offset = offset, length = U16_SIZE)
        val high = (value shr BITS_PER_BYTE).toByte()
        val low = value.toByte()
        segment[index] = if (littleEndian) low else high
        segment[index + 1] = if (littleEndian) high else low
    }

    private fun wipe(
        offset: Long,
        length: Long,
    ) {
        val index = at(offset = offset, length = length)
        segment.fill(0, fromIndex = index, toIndex = index + length.toInt())
    }
}

private fun entryOffset(
    ifd: Long,
    index: Int,
): Long = ifd + ENTRY_COUNT_SIZE + index.toLong() * ENTRY_SIZE

private fun ifdSize(entryCount: Int): Long = ENTRY_COUNT_SIZE + entryCount.toLong() * ENTRY_SIZE + NEXT_IFD_OFFSET_SIZE

private fun typeSize(type: Int): Long = checkNotNull(TYPE_SIZES[type]) { "The Exif has a value of an unknown type." }

private val TYPE_SIZES: Map<Int, Long> =
    mapOf(
        1 to 1L,
        2 to 1L,
        3 to 2L,
        4 to 4L,
        5 to 8L,
        6 to 1L,
        7 to 1L,
        8 to 2L,
        9 to 4L,
        10 to 8L,
        11 to 4L,
        12 to 8L,
        13 to 4L,
    )

private const val EXIF_SEGMENT_TIFF_START = 10
private const val BYTE_ORDER_SIZE = 2
private const val IFD0_OFFSET_POSITION = 4L
private const val GPS_INFO_TAG = 0x8825

private const val ENTRY_COUNT_SIZE = 2L
private const val ENTRY_SIZE = 12L
private const val NEXT_IFD_OFFSET_SIZE = 4L
private const val TYPE_POSITION = 2L
private const val COUNT_POSITION = 4L
private const val VALUE_POSITION = 8L
private const val INLINE_VALUE_SIZE = 4L

private const val U16_SIZE = 2L
private const val BYTE_MASK = 0xFF
private const val BITS_PER_BYTE = 8
private const val BITS_PER_U16 = 16

package com.stream.carlife.types

/** Was AaMeta.blobInfo in headswap; body unchanged. */
object BlobInfo {
    /** "<N Б PNG>" для лога. */
    fun describe(b: ByteArray?): String {
        if (b == null) return "нет"
        val kind = when {
            b.size >= 4 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() -> "PNG"
            b.size >= 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() -> "JPEG"
            b.isEmpty() -> "пусто"
            else -> "bin"
        }
        return "<${b.size} Б $kind>"
    }
}

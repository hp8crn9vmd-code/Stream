package com.stream.carlife.types

/** Одно сообщение CarLife MEDIA_INFO; art - как пришло из AA (PNG), перекодирует CarLife-сторона. */
class CarlifeMediaInfo(
    val source: String,
    val song: String,
    val artist: String,
    val album: String,
    val art: ByteArray?,
    val durationSeconds: Int,
    val playlistNum: Int = 0,
    val songId: String = "-1",
    val mode: Int = 0,
) {
    override fun toString() = "song=\"$song\" artist=\"$artist\" album=\"$album\" duration=${durationSeconds}s source=$source art=${BlobInfo.describe(art)}"
}

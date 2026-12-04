package com.stream.carlife.types

/**
 * Скорость слива видео-очереди в USB: байты видеокадров за время записи (write+flush) в окнах ~1 с, сглаживание EWMA.
 * Время берём по записи ВСЕХ пакетов (звук и команды делят канал с видео), байты - только видео: получается
 * реальная пропускная способность канала для видео при текущем миксе. Пишет одна нить (writer), читают любые.
 */
class DrainMeter(private val windowMs: Long = WINDOW_MS) {
    /** Байт/с, 0 = пока не измерено. */
    @Volatile var bytesPerSec = 0.0
        private set

    private var winStartMs = NEVER
    private var winVideoBytes = 0L
    private var winBusyNs = 0L

    fun onWrite(nowMs: Long, video: Boolean, bytes: Int, durNs: Long) {
        if (winStartMs == NEVER) winStartMs = nowMs
        if (video) winVideoBytes += bytes
        winBusyNs += durNs
        if (nowMs - winStartMs < windowMs) return
        if (winVideoBytes > 0 && winBusyNs >= MIN_BUSY_NS) {
            val sample = winVideoBytes * 1e9 / winBusyNs
            val old = bytesPerSec
            bytesPerSec = if (old <= 0) sample else ALPHA * sample + (1 - ALPHA) * old
        }
        winStartMs = nowMs
        winVideoBytes = 0
        winBusyNs = 0
    }

    private companion object {
        const val WINDOW_MS = 1000L
        const val ALPHA = 0.5
        const val MIN_BUSY_NS = 50_000_000L     // в окне почти не писали: оценка шумная, прежнюю не трогаем
        const val NEVER = Long.MIN_VALUE
    }
}

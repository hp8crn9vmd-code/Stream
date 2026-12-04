package com.stream.carlife.types

/**
 * Что класть в поле 6 NAVI_NEXT_TURN_INFO: в 8.6.7 это bytes turnIconData (PNG), в apollo-DuerOS/CarProjection - int32 time.
 * BOTH - оба под номером 6: парсер, ждущий другой wire-type, уносит чужое в unknown fields. Выбор - в «Для разработчиков».
 */
enum class NaviField6(val icon: Boolean, val time: Boolean) {
    BOTH(true, true), ICON(true, false), TIME(false, true), NONE(false, false);

    companion object {
        fun of(icon: Boolean, time: Boolean) = values().first { it.icon == icon && it.time == time }
    }
}

package com.stream.carlife.types

/** Одно сообщение CarLife NAVI_NEXT_TURN_INFO (поле 6 и иконку выбирает CarLife-сторона по настройке). */
class NaviTurnInfo(
    val action: Int,
    val nextTurn: Int,
    val roadName: String,
    val totalDistance: Int,
    val remainDistance: Int,
    val timeSeconds: Int,
) {
    override fun toString() = "action=$action nextTurn=$nextTurn road=\"$roadName\" total=${totalDistance}m remain=${remainDistance}m time=${timeSeconds}s"
}

package com.example.mytpu

import kotlin.math.sqrt

data class CampusBuilding3D(
    val id: String, val title: String, val kind: String, val address: String,
    val x: Float, val y: Float, val z: Float,
    val w: Float, val h: Float, val d: Float,
    /** Широта и долгота центра корпуса — по ним строятся переходы в Яндекс Картах и 2ГИС. */
    val lat: Double? = null, val lon: Double? = null
)

/** Габариты корпусов из campus.glb (197 КБ, Draco): центр и размеры в метрах модели. */
internal val CAMPUS_BUILDINGS_3D = listOf(
    CampusBuilding3D("bldg_1", "Корпус 1", "study", "ул. Советская, 73", -107.0f, 10.0f, -567.1f, 57.8f, 20.0f, 105.2f, 56.465678, 84.952907),
    CampusBuilding3D("bldg_2", "Корпус 2", "study", "пр. Ленина, 43а", -176.3f, 11.0f, -550.2f, 81.2f, 22.0f, 138.7f, 56.465374, 84.951949),
    CampusBuilding3D("bldg_3", "Корпус 3", "study", "пр. Ленина, 43", -172.8f, 8.5f, -425.4f, 82.5f, 17.0f, 71.9f, 56.464551, 84.952027),
    CampusBuilding3D("bldg_4", "Корпус 4", "study", "пр. Ленина, 30а", -288.2f, 6.9f, -418.0f, 62.4f, 13.8f, 73.0f, 56.464476, 84.949932),
    CampusBuilding3D("bldg_5", "Корпус 5", "study", "пр. Ленина, 30, стр. 1", -339.5f, 8.1f, -428.8f, 19.0f, 16.2f, 32.8f, 56.464753, 84.94871),
    CampusBuilding3D("bldg_6", "Корпус 6", "study", "ул. Усова, 9в", 108.6f, 3.7f, -345.5f, 33.5f, 7.4f, 23.8f, 56.464053, 84.956324),
    CampusBuilding3D("bldg_7", "Корпус 7", "study", "ул. Усова, 7, стр. 6", 105.9f, 3.8f, -283.5f, 33.3f, 7.6f, 45.2f, 56.463398, 84.956285),
    CampusBuilding3D("bldg_8", "Корпус 8", "study", "ул. Усова, 7", -0.5f, 9.8f, -304.9f, 93.3f, 19.5f, 114.5f, 56.463277, 84.95501),
    CampusBuilding3D("bldg_9", "Корпус 9", "study", "ул. Аркадия Иванова, 4", -443.5f, 5.8f, -132.7f, 94.1f, 11.5f, 28.4f, 56.462104, 84.947629),
    CampusBuilding3D("bldg_10", "Корпус 10", "study", "пр. Ленина, 2", -276.8f, 7.0f, 490.1f, 59.2f, 14.1f, 133.3f, 56.456023, 84.950191),
    CampusBuilding3D("bldg_11", "Корпус 11", "study", "пр. Ленина, 2, стр. 4", -462.3f, 5.4f, 517.9f, 103.1f, 10.9f, 96.1f, 56.455936, 84.94746),
    CampusBuilding3D("bldg_15", "Корпус 15", "study", "пр. Ленина, 2, стр. 1", -334.0f, 5.1f, 503.1f, 25.8f, 10.3f, 61.3f, 56.456228, 84.948954),
    CampusBuilding3D("bldg_16a", "Корпус 16а", "study", "", -611.2f, 5.1f, -70.5f, 86.6f, 10.3f, 69.5f, 56.461354, 84.944774),
    CampusBuilding3D("bldg_16b", "Корпус 16б", "study", "", -662.1f, 3.7f, -67.5f, 21.2f, 7.5f, 67.7f, 56.461333, 84.943377),
    CampusBuilding3D("bldg_16v", "Корпус 16в", "study", "", -615.1f, 2.3f, -53.2f, 36.8f, 4.7f, 38.3f, 56.461338, 84.944293),
    CampusBuilding3D("bldg_18", "Корпус 18", "study", "ул. Савиных, 7", -446.4f, 9.3f, 429.9f, 66.5f, 18.5f, 60.3f, 56.45689, 84.947409),
    CampusBuilding3D("bldg_19", "Корпус 19", "study", "ул. Советская, 73, стр. 1", -97.6f, 11.0f, -451.3f, 39.3f, 22.0f, 98.2f, 56.464667, 84.952921),
    CampusBuilding3D("bldg_20", "Корпус 20", "study", "пр. Ленина, 2, стр. 5", -360.9f, 8.3f, 430.8f, 70.7f, 16.6f, 61.4f, 56.456879, 84.948872),
    CampusBuilding3D("bldg_21", "Корпус 21", "study", "ул. Пирогова, 10б", 100.3f, 6.7f, -119.6f, 19.5f, 13.3f, 17.5f, 56.462046, 84.956091),
    CampusBuilding3D("bldg_cyber", "Кибернетический центр", "study", "ул. Советская, 84/3", 20.3f, 7.0f, -178.9f, 61.0f, 14.0f, 19.9f, 56.462568, 84.955096),
    CampusBuilding3D("bldg_main", "Главный корпус", "study", "пр. Ленина, 30", -304.6f, 4.9f, -522.0f, 89.4f, 9.8f, 119.7f, 56.465203, 84.949876),
    CampusBuilding3D("bldg_mkc", "МКЦ", "infra", "", 342.3f, 8.5f, -282.5f, 35.1f, 17.0f, 52.6f, 56.463361, 84.96025),
    CampusBuilding3D("bldg_ntb", "НТБ", "study", "ул. Белинского, 53а", 106.6f, 9.0f, -201.2f, 81.1f, 18.0f, 68.4f, 56.462552, 84.956705),
    CampusBuilding3D("bldg_pool", "Бассейн", "infra", "", -503.7f, 6.9f, 436.7f, 34.0f, 13.7f, 46.4f, 56.45689, 84.94618),
    CampusBuilding3D("bldg_sanatorium", "Санаторий", "infra", "ул. Усова, 13", 283.0f, 6.3f, -313.2f, 34.7f, 12.6f, 40.8f, 56.463689, 84.959252),
    CampusBuilding3D("bldg_sbi", "СБИ", "infra", "ул. Белинского, 51", 153.7f, 5.5f, -318.3f, 22.5f, 10.9f, 38.1f, 56.463744, 84.956989),
    CampusBuilding3D("bldg_science_park", "Научный парк", "infra", "", -450.7f, 5.3f, 588.1f, 65.4f, 10.7f, 21.5f, 56.45564, 84.947342),
    CampusBuilding3D("bldg_sport", "Спорткорпус", "infra", "ул. Карпова, 4", -500.1f, 8.8f, -71.3f, 21.7f, 17.6f, 53.1f, 56.461437, 84.946086),
    CampusBuilding3D("bldg_water_inst", "Водный институт", "infra", "", -9.9f, 8.2f, -302.1f, 13.9f, 16.4f, 30.0f, 56.463631, 84.954186),
    CampusBuilding3D("dorm_1", "Общежитие 1", "dorm", "пр. Ленина, 45", -187.9f, 9.5f, -705.5f, 60.5f, 19.1f, 40.5f, 56.467215, 84.951561),
    CampusBuilding3D("dorm_2", "Общежитие 2", "dorm", "пр. Кирова, 4", -112.4f, 8.4f, -703.1f, 61.7f, 16.7f, 39.3f, 56.467201, 84.952833),
    CampusBuilding3D("dorm_5", "Общежитие 5", "dorm", "ул. Пирогова, 18", 420.6f, 9.2f, -104.3f, 79.2f, 18.5f, 17.6f, 56.461915, 84.961942),
    CampusBuilding3D("dorm_6", "Общежитие 6", "dorm", "ул. Пирогова, 18а", 396.8f, 10.7f, -158.3f, 17.9f, 21.3f, 55.5f, 56.46223, 84.961029),
    CampusBuilding3D("dorm_7", "Общежитие 7", "dorm", "ул. Усова, 13а", 282.4f, 6.9f, -255.8f, 35.0f, 13.8f, 40.8f, 56.463172, 84.95925),
    CampusBuilding3D("dorm_10", "Общежитие 10", "dorm", "ул. Вершинина, 31", 459.7f, 9.2f, -241.6f, 14.6f, 18.5f, 74.0f, 56.462898, 84.962045),
    CampusBuilding3D("dorm_11", "Общежитие 11", "dorm", "ул. Вершинина, 33", 456.5f, 9.2f, -157.9f, 14.6f, 18.5f, 73.0f, 56.462148, 84.962),
    CampusBuilding3D("dorm_12", "Общежитие 12", "dorm", "ул. Вершинина, 37", 470.9f, 9.2f, -15.2f, 17.5f, 18.5f, 79.3f, 56.460835, 84.962279),
    CampusBuilding3D("dorm_13", "Общежитие 13", "dorm", "ул. Вершинина, 39", 468.6f, 9.2f, 75.4f, 18.7f, 18.5f, 78.6f, 56.460021, 84.96226),
    CampusBuilding3D("dorm_14", "Общежитие 14", "dorm", "ул. Вершинина, 39а", 427.0f, 9.2f, 41.9f, 16.9f, 18.5f, 78.7f, 56.460322, 84.961547),
    CampusBuilding3D("dorm_15", "Общежитие 15", "dorm", "ул. Аркадия Иванова, 8", -566.4f, 15.0f, -113.5f, 65.7f, 29.9f, 65.4f, 56.461761, 84.945343),
    CampusBuilding3D("dorm_16", "Общежитие 16", "dorm", "ул. Вершинина, 46", 533.5f, 13.5f, 12.2f, 18.1f, 27.0f, 79.2f, 56.46059, 84.963333),
    CampusBuilding3D("dorm_17", "Общежитие 17", "dorm", "ул. Вершинина, 48", 532.1f, 13.5f, 104.8f, 17.6f, 27.0f, 79.6f, 56.459753, 84.963315),
    CampusBuilding3D("dorm_18a", "Общежитие 18а", "dorm", "", 395.5f, 25.5f, -200.8f, 29.2f, 51.0f, 30.5f, 56.462725, 84.961096),
    CampusBuilding3D("dorm_18b", "Общежитие 18б", "dorm", "", 427.0f, 10.5f, -185.7f, 35.6f, 21.0f, 30.5f, 56.46259, 84.961677),
)

/**
 * Дуга маршрута между корпусами, как routeLine на сайте: квадратичная кривая Безье
 * из центра корпуса A в центр корпуса B, поднятая над крышами. 48 отрезков → 49 точек.
 */
internal fun routePoints(fromId: String?, toId: String?): FloatArray? {
    val from = buildingById(fromId) ?: return null
    val to = buildingById(toId) ?: return null
    val startX = from.x
    val startZ = from.z
    val endX = to.x
    val endZ = to.z
    val dx = endX - startX
    val dz = endZ - startZ
    val middleY = maxOf(sqrt(dx * dx + dz * dz) * 0.28f, 90f)
    val points = FloatArray((ROUTE_SEGMENTS + 1) * 3)
    for (index in 0..ROUTE_SEGMENTS) {
        val t = index.toFloat() / ROUTE_SEGMENTS
        val u = 1f - t
        // P0 = (startX, 6, startZ), P1 = (середина, middleY, середина), P2 = (endX, 6, endZ).
        points[index * 3] = u * u * startX + 2f * u * t * ((startX + endX) / 2f) + t * t * endX
        points[index * 3 + 1] = u * u * 6f + 2f * u * t * middleY + t * t * 6f
        points[index * 3 + 2] = u * u * startZ + 2f * u * t * ((startZ + endZ) / 2f) + t * t * endZ
    }
    return points
}

private const val ROUTE_SEGMENTS = 48

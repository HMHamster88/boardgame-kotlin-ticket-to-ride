package boardgame.ticket_to_ride

import boardgame.api.codegen.GenerateTs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@GenerateTs
@Serializable
enum class RailColor {
    BLACK,
    BLUE,
    GREEN,
    GRAY,
    ORANGE,
    PURPLE,
    RED,
    WHITE,
    YELLOW
}

@Serializable
data class Size(val width: Double = 0.0, val height: Double = 0.0)

@Serializable
data class RailData(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val transform: String = ""
)

@Serializable
data class RailPathData(
    val id: String = "",
    val color: RailColor = RailColor.GRAY,
    val isTunnel: Boolean = false,
    val locomotiveCount: Int = 0,
    val rects: List<RailData> = emptyList(),
    val from: String = "",
    val to: String = ""
)

@Serializable
data class CityData(
    val id: String = "",
    val cx: Double = 0.0,
    val cy: Double = 0.0
)

@Serializable
data class Route(
    val id: String = "",
    val from: String = "",
    val to: String = "",
    val points: Int = 0,
    val isLong: Boolean = false
)

@Serializable
data class FieldData(
    val size: Size = Size(),
    val railPaths: List<RailPathData> = emptyList(),
    val rectSize: Size = Size(),
    val cities: List<CityData> = emptyList(),
    val cityRadius: Double = 0.0,
    val routes: List<Route> = emptyList()
)

/** Field data is bundled as resources (EUROPE.json / USSR.json). */
object Fields {
    private val json = Json { ignoreUnknownKeys = true }

    val datas: Map<TicketToRideFieldType, FieldData> by lazy {
        TicketToRideFieldType.entries.associateWith { type ->
            val stream = Fields::class.java.getResourceAsStream("/fields/${type.name}.json")
                ?: error("Missing field data for $type")
            json.decodeFromString<FieldData>(stream.bufferedReader().readText())
        }
    }
}

val pointsByRailLength: Map<Int, Int> = mapOf(
    1 to 1,
    2 to 2,
    3 to 4,
    4 to 7,
    5 to 10,
    6 to 15,
    7 to 18,
    8 to 21
)

const val stationPoints = 4
const val longestPathPoints = 10

fun trainTypeFromRailColor(railColor: RailColor): TrainType? =
    if (railColor == RailColor.GRAY) null else TrainType.valueOf(railColor.name)

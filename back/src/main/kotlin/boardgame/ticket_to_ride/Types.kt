package boardgame.ticket_to_ride

import boardgame.api.codegen.GenerateTs
import kotlinx.serialization.Serializable

const val TICKET_TO_RIDE_TYPE = "TICKET_TO_RIDE"

@GenerateTs
@Serializable
enum class TrainType {
    BLACK,
    BLUE,
    GREEN,
    ORANGE,
    PURPLE,
    RED,
    WHITE,
    YELLOW,
    LOCOMOTIVE
}

@GenerateTs
@Serializable
enum class TicketToRideFieldType {
    EUROPE,
    USSR
}

@GenerateTs
@Serializable
enum class TicketToRideGamePhase {
    CHOOSE_START_ROUTES,
    PLAYER_TURN
}

typealias TrainCards = MutableMap<TrainType, Int>

@GenerateTs
@Serializable
data class TicketToRideGameSettings(
    val id: String = "",
    var fieldType: TicketToRideFieldType = TicketToRideFieldType.EUROPE,
    var twoStepsTurn: Boolean = false
)

@GenerateTs
@Serializable
data class TicketToRidePlayerPublicState(
    val playerId: String = "",
    var points: Int = 0,
    var cardsCount: Int = 0,
    var trains: Int = 0,
    var stations: Int = 0
)

@GenerateTs
@Serializable
data class BuiledPathStats(
    val length: Int = 0,
    val count: Int = 0
)

@GenerateTs
@Serializable
data class RouteStatistics(
    val routeId: String = "",
    val points: Int = 0
)

@GenerateTs
@Serializable
data class PlayerStatistics(
    val playerId: String = "",
    var routeStatistics: MutableList<RouteStatistics> = mutableListOf(),
    var buildedPaths: MutableList<BuiledPathStats> = mutableListOf(),
    var stations: Int = 0,
    var longestPath: Boolean = false
)

@GenerateTs
@Serializable
data class TicketToRideGameStatistics(
    var turnCount: Int = 0,
    var playersStatistics: MutableList<PlayerStatistics> = mutableListOf()
)

@GenerateTs
@Serializable
data class RailPath(
    val id: String = "",
    val playerId: String = ""
)

@GenerateTs
@Serializable
data class Station(
    val cityId: String = "",
    val playerId: String = "",
    val railPathId: String = ""
)

@GenerateTs
@Serializable
data class LongestPath(
    val playerId: String = "",
    val pathIds: MutableList<String> = mutableListOf()
)

@GenerateTs
@Serializable
data class TicketToRidePublicGameState(
    var phase: TicketToRideGamePhase = TicketToRideGamePhase.CHOOSE_START_ROUTES,
    var activePlayerIndex: Int = 0,
    var winnersIds: MutableList<String> = mutableListOf(),
    var playersStates: MutableList<TicketToRidePlayerPublicState> = mutableListOf(),
    var openedTrainCards: MutableList<TrainType> = mutableListOf(),
    var buildedRailPaths: MutableList<RailPath> = mutableListOf(),
    var stations: MutableList<Station> = mutableListOf(),
    var lastPlayerId: String? = null,
    var longestPath: LongestPath? = null,
    var turnStepCounter: Int = 0,
    var statistics: TicketToRideGameStatistics = TicketToRideGameStatistics()
)

@GenerateTs
@Serializable
data class TicketToRidePlayerPrivateState(
    val playerId: String = "",
    var trainCards: TrainCards = initTrainCards(),
    var routesToChoose: MutableList<String> = mutableListOf(),
    var routes: MutableList<String> = mutableListOf(),
    var finsishedRoutes: MutableList<String> = mutableListOf()
)

@GenerateTs
@Serializable
data class TicketToRidePrivateGameState(
    var playersStates: MutableList<TicketToRidePlayerPrivateState> = mutableListOf(),
    var routesDeck: MutableList<String> = mutableListOf(),
    var routesDiscardPile: MutableList<String> = mutableListOf(),
    var openedCardsGetCount: Int = 0
)

// ---------------------------------------------------------------- actions

@GenerateTs(typeLiteral = "SubmitNewRoutesAction")
@Serializable
data class SubmitNewRoutesAction(
    val type: String = "SubmitNewRoutesAction",
    val routesIds: MutableList<String> = mutableListOf()
)

@GenerateTs(typeLiteral = "GetOpenedTrainCardAction")
@Serializable
data class GetOpenedTrainCardAction(
    val type: String = "GetOpenedTrainCardAction",
    val cardIndex: Int = 0
)

@GenerateTs(typeLiteral = "GetClosedTrainCardsAction")
@Serializable
data class GetClosedTrainCardsAction(val type: String = "GetClosedTrainCardsAction")

@GenerateTs(typeLiteral = "GetNewRoutesAction")
@Serializable
data class GetNewRoutesAction(val type: String = "GetNewRoutesAction")

@GenerateTs(typeLiteral = "BuildRailPathAction")
@Serializable
data class BuildRailPathAction(
    val type: String = "BuildRailPathAction",
    val railPathId: String = "",
    val buildCards: TrainCards = initTrainCards()
)

@GenerateTs(typeLiteral = "BuildStationAction")
@Serializable
data class BuildStationAction(
    val type: String = "BuildStationAction",
    val cityId: String = "",
    val railPathId: String = "",
    val buildCards: TrainCards = initTrainCards()
)

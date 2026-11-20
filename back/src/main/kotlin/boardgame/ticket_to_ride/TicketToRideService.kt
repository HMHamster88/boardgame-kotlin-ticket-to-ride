package boardgame.ticket_to_ride

import boardgame.api.BotAction
import boardgame.api.BotGameContext
import boardgame.api.Game
import boardgame.api.GameBackModule
import boardgame.api.GameBackService
import boardgame.api.GameContext
import boardgame.api.GameStatePayload
import boardgame.api.GameStaticSettings
import boardgame.api.GameStatus
import boardgame.api.decodeTree
import boardgame.api.encodeTree
import boardgame.api.shuffledBy
import boardgame.api.str
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

class TicketToRideGameModule : GameBackModule {
    override fun createService(): GameBackService = TicketToRideGameBackService()
}

class TicketToRideGameBackService : GameBackService {

    override val type: String = TICKET_TO_RIDE_TYPE
    override val version: String = BuildInfo.version
    override val homepage: String = "https://github.com/HMHamster88/boardgame-kotlin-ticket-to-ride"
    override val gameStaticSettings: GameStaticSettings = GameStaticSettings(minPlayers = 2, maxPlayers = 6)

    override val localizedName: JsonObject = buildJsonObject {
        putJsonObject("en") { put(TICKET_TO_RIDE_TYPE, "Ticket to Ride") }
        putJsonObject("ru") { put(TICKET_TO_RIDE_TYPE, "Билет на поезд") }
    }

    override fun getDefaultSettings(): JsonObject =
        encodeTree(TicketToRideGameSettings()).jsonObject

    override fun startGame(game: Game, settings: JsonObject): GameStatePayload {
        val gameSettings = decodeTree<TicketToRideGameSettings>(settings)
        val publicPlayers = game.players.map {
            TicketToRidePlayerPublicState(
                playerId = it.userId,
                trains = START_TRAINS_COUNT,
                stations = START_STATIONS_COUNT
            )
        }
        val statistics = TicketToRideGameStatistics(
            playersStatistics = publicPlayers.map { PlayerStatistics(playerId = it.playerId) }.toMutableList()
        )
        val fieldData = Fields.datas.getValue(gameSettings.fieldType)

        val publicState = TicketToRidePublicGameState(
            phase = TicketToRideGamePhase.CHOOSE_START_ROUTES,
            activePlayerIndex = randomInt(0, game.players.size - 1),
            playersStates = publicPlayers.toMutableList(),
            statistics = statistics,
            openedTrainCards = randomTrainCards(OPENED_TRAIN_CARDS_COUNT)
        )

        val routesDeck = fieldData.routes.filter { !it.isLong }.map { it.id }.shuffledBy().toMutableList()
        val longRoutesDeck = fieldData.routes.filter { it.isLong }.map { it.id }.shuffledBy().toMutableList()

        val privatePlayers = game.players.map { player ->
            val cards = initTrainCards()
            repeat(START_TRAIN_CARDS_COUNT) {
                val type = TrainType.entries.random()
                cards[type] = (cards[type] ?: 0) + 1
            }
            val routesToChoose = mutableListOf<String>()
            repeat(START_ROUTES_COUNT) {
                if (routesDeck.isNotEmpty()) routesToChoose += routesDeck.removeAt(0)
            }
            if (longRoutesDeck.isNotEmpty()) routesToChoose += longRoutesDeck.removeAt(0)
            TicketToRidePlayerPrivateState(
                playerId = player.userId,
                trainCards = cards,
                routesToChoose = routesToChoose
            )
        }
        val privateState = TicketToRidePrivateGameState(
            playersStates = privatePlayers.toMutableList(),
            routesDeck = routesDeck
        )

        game.status = GameStatus.STARTED
        return GameStatePayload(
            id = game.id,
            publicState = encodeTree(publicState),
            privateState = encodeTree(privateState)
        )
    }

    override suspend fun performAction(ctx: GameContext, action: JsonElement, playerId: String): JsonElement? {
        val actionObject = action.jsonObject
        val actionType = actionObject.str("type") ?: return null
        if (ctx.publicState is JsonNull || ctx.privateState == null) return null

        val settings = decodeTree<TicketToRideGameSettings>(ctx.settings)
        val fieldData = Fields.datas.getValue(settings.fieldType)
        val publicState = decodeTree<TicketToRidePublicGameState>(ctx.publicState)
        val privateState = decodeTree<TicketToRidePrivateGameState>(ctx.privateState!!)
        val statistics = publicState.statistics
        val game = ctx.game
        val activePlayer = game.players.getOrNull(publicState.activePlayerIndex)
        val activePlayerId = activePlayer?.userId
        val privatePlayerState = privateState.playersStates.firstOrNull { it.playerId == playerId } ?: return null
        val publicPlayerState = publicState.playersStates.firstOrNull { it.playerId == playerId } ?: return null
        val isActivePlayer = playerId == activePlayerId
        val playerStats = statistics.playersStatistics.firstOrNull { it.playerId == playerId } ?: return null

        fun notify(peerId: String?, message: String) {
            ctx.notify(peerId, message, buildJsonObject {})
        }

        fun nextTurn() {
            privateState.openedCardsGetCount = 0
            if (settings.twoStepsTurn) {
                publicState.turnStepCounter++
                if (publicState.turnStepCounter > 1) {
                    publicState.turnStepCounter = 0
                } else {
                    return
                }
            }
            if (playerId == publicState.lastPlayerId) {
                countPoints(publicState, privateState, settings.fieldType, statistics)
                val winner = publicState.playersStates.maxByOrNull { it.points }
                if (winner != null) {
                    publicState.winnersIds = mutableListOf(winner.playerId)
                    game.status = GameStatus.FINISHED
                }
                return
            }
            publicState.activePlayerIndex = (publicState.activePlayerIndex + 1) % game.players.size
            statistics.turnCount++
            publicState.phase = TicketToRideGamePhase.PLAYER_TURN
        }

        fun checkRoutes() {
            val routesToCheck = privatePlayerState.routes
                .filter { it !in privatePlayerState.finsishedRoutes }
            val newFinished = getFinishedRoutes(settings.fieldType, publicState, playerId, routesToCheck)
            privatePlayerState.finsishedRoutes =
                (newFinished + privatePlayerState.finsishedRoutes).distinct().toMutableList()
        }

        when (actionType) {
            "GetOpenedTrainCardAction" -> {
                val get = decodeTree<GetOpenedTrainCardAction>(action)
                if (!isActivePlayer) return null
                if (privatePlayerState.routesToChoose.isNotEmpty()) {
                    notify(playerId, "chooseRoutesFirst")
                    return null
                }
                val openedCard = publicState.openedTrainCards.getOrNull(get.cardIndex) ?: return null
                if (openedCard == TrainType.LOCOMOTIVE && privateState.openedCardsGetCount > 0) {
                    notify(playerId, "youCantGetLocomotiveAsSecondCard")
                    return null
                }
                privatePlayerState.trainCards[openedCard] =
                    (privatePlayerState.trainCards[openedCard] ?: 0) + 1
                publicState.openedTrainCards[get.cardIndex] = TrainType.entries.random()

                val locomotives = publicState.openedTrainCards.count { it == TrainType.LOCOMOTIVE }
                if (locomotives >= MAX_OPENED_LOCOMOTIVES) {
                    publicState.openedTrainCards = randomTrainCards(OPENED_TRAIN_CARDS_COUNT)
                    notify(null, "tooMuchOpenedLocomotives")
                }

                privateState.openedCardsGetCount++
                if (openedCard == TrainType.LOCOMOTIVE || privateState.openedCardsGetCount >= 2) {
                    nextTurn()
                }
            }

            "GetClosedTrainCardsAction" -> {
                if (!isActivePlayer) return null
                if (privatePlayerState.routesToChoose.isNotEmpty()) {
                    notify(playerId, "chooseRoutesFirst")
                    return null
                }
                if (privateState.openedCardsGetCount > 0) {
                    notify(playerId, "chooseOpenedCard")
                    return null
                }
                randomTrainCards(CLOSED_CARD_GET_COUNT).forEach { card ->
                    privatePlayerState.trainCards[card] = (privatePlayerState.trainCards[card] ?: 0) + 1
                }
                nextTurn()
            }

            "GetNewRoutesAction" -> {
                if (!isActivePlayer) return null
                if (privateState.openedCardsGetCount > 0) {
                    notify(playerId, "chooseOpenedCard")
                    return null
                }
                if (privatePlayerState.routesToChoose.isNotEmpty()) {
                    notify(playerId, "chooseRoutesFirst")
                    return null
                }
                privatePlayerState.routesToChoose = takeFromDeck(privateState.routesDeck, NEW_ROUTES_COUNT)
                nextTurn()
            }

            "SubmitNewRoutesAction" -> {
                val submit = decodeTree<SubmitNewRoutesAction>(action)
                val filtered = submit.routesIds.filter { it in privatePlayerState.routesToChoose }
                val discarded = privatePlayerState.routesToChoose.filter { it !in filtered }
                privatePlayerState.routes += filtered
                privateState.routesDiscardPile += discarded
                privatePlayerState.routesToChoose.clear()
                if (publicState.phase == TicketToRideGamePhase.CHOOSE_START_ROUTES &&
                    privateState.playersStates.all { it.routesToChoose.isEmpty() }
                ) {
                    publicState.phase = TicketToRideGamePhase.PLAYER_TURN
                }
            }

            "BuildRailPathAction" -> {
                val build = decodeTree<BuildRailPathAction>(action)
                if (!isActivePlayer) return null
                if (privateState.openedCardsGetCount > 0) {
                    notify(playerId, "chooseOpenedCard")
                    return null
                }
                if (privatePlayerState.routesToChoose.isNotEmpty()) {
                    notify(playerId, "chooseRoutesFirst")
                    return null
                }
                val playerCards = privatePlayerState.trainCards
                val buildCards = build.buildCards
                if (!checkBuildCards(buildCards, playerCards)) return null

                val railPath = fieldData.railPaths.firstOrNull { it.id == build.railPathId } ?: return null
                val buildLocoCount = buildCards[TrainType.LOCOMOTIVE] ?: 0
                if (railPath.locomotiveCount > buildLocoCount) return null
                val railLength = railPath.rects.size
                if (publicPlayerState.trains < railLength) return null
                if (getAllTrainCardsCount(buildCards) > railLength) return null

                if (railPath.isTunnel) {
                    val tunnelCards = randomTrainCards(TUNNEL_CARDS_COUNT)
                    tunnelCards.forEach { card ->
                        if ((buildCards[card] ?: 0) > 0) {
                            buildCards[card] = (buildCards[card] ?: 0) + 1
                        }
                    }
                    if (!checkBuildCards(buildCards, playerCards)) {
                        notify(playerId, "failedToBuildTunnel")
                        nextTurn()
                        return finish(ctx, publicState, privateState)
                    }
                }

                substractTrainCards(playerCards, buildCards)
                publicPlayerState.points += pointsByRailLength[railLength] ?: 0
                publicState.buildedRailPaths += RailPath(id = railPath.id, playerId = playerId)
                publicPlayerState.trains -= railLength

                var pathStats = playerStats.buildedPaths.firstOrNull { it.length == railLength }
                if (pathStats == null) {
                    pathStats = BuiledPathStats(length = railLength, count = 1)
                    playerStats.buildedPaths += pathStats
                } else {
                    pathStats = pathStats.copy(count = pathStats.count + 1)
                    val index = playerStats.buildedPaths.indexOfFirst { it.length == railLength }
                    playerStats.buildedPaths[index] = pathStats
                }

                checkRoutes()
                nextTurn()
                if (publicPlayerState.trains <= LAST_LOOP_TRAIN_COUNT) {
                    publicState.lastPlayerId = playerId
                    notify(null, "lastRound")
                }
            }

            "BuildStationAction" -> {
                val build = decodeTree<BuildStationAction>(action)
                if (!isActivePlayer) return null
                if (privateState.openedCardsGetCount > 0) {
                    notify(playerId, "chooseOpenedCard")
                    return null
                }
                if (privatePlayerState.routesToChoose.isNotEmpty()) {
                    notify(playerId, "chooseRoutesFirst")
                    return null
                }
                if (publicPlayerState.stations <= 0) return null
                if (!checkBuildCards(build.buildCards, privatePlayerState.trainCards)) return null
                if (getRequiredStaionCardsCount(publicPlayerState) > getAllTrainCardsCount(build.buildCards)) return null
                if (fieldData.cities.none { it.id == build.cityId }) return null
                if (fieldData.railPaths.none { it.id == build.railPathId }) return null

                substractTrainCards(privatePlayerState.trainCards, build.buildCards)
                publicState.stations += Station(
                    cityId = build.cityId,
                    playerId = playerId,
                    railPathId = build.railPathId
                )
                publicPlayerState.stations--
                checkRoutes()
                nextTurn()
            }
        }

        return finish(ctx, publicState, privateState)
    }

    private fun finish(
        ctx: GameContext,
        publicState: TicketToRidePublicGameState,
        privateState: TicketToRidePrivateGameState
    ): JsonElement? {
        ctx.updatePublicState(encodeTree(publicState))
        ctx.updatePrivateState(encodeTree(privateState))
        return null
    }

    private fun randomTrainCards(count: Int): MutableList<TrainType> =
        MutableList(count) { TrainType.entries.random() }

    private fun takeFromDeck(deck: MutableList<String>, count: Int): MutableList<String> {
        val taken = mutableListOf<String>()
        repeat(count) {
            if (deck.isNotEmpty()) taken += deck.removeAt(0)
        }
        return taken
    }

    private fun countPoints(
        publicState: TicketToRidePublicGameState,
        privateState: TicketToRidePrivateGameState,
        fieldType: TicketToRideFieldType,
        statistics: TicketToRideGameStatistics
    ) {
        val fieldData = Fields.datas.getValue(fieldType)
        publicState.longestPath = findLongestPath(getCityGraph(fieldType), publicState, fieldData)
        publicState.longestPath?.let { longest ->
            val player = publicState.playersStates.firstOrNull { it.playerId == longest.playerId }
            if (player != null) player.points += longestPathPoints
            statistics.playersStatistics.firstOrNull { it.playerId == longest.playerId }?.longestPath = true
        }

        privateState.playersStates.forEach { privatePlayer ->
            val publicPlayer = publicState.playersStates.firstOrNull { it.playerId == privatePlayer.playerId }
                ?: return@forEach
            val routeStats = mutableListOf<RouteStatistics>()
            privatePlayer.routes.forEach { routeId ->
                val route = fieldData.routes.firstOrNull { it.id == routeId } ?: return@forEach
                if (routeId in privatePlayer.finsishedRoutes) {
                    publicPlayer.points += route.points
                    routeStats += RouteStatistics(routeId = route.id, points = route.points)
                } else {
                    publicPlayer.points -= route.points
                    routeStats += RouteStatistics(routeId = route.id, points = -route.points)
                }
            }
            publicPlayer.points += publicPlayer.stations * stationPoints
            statistics.playersStatistics.firstOrNull { it.playerId == privatePlayer.playerId }?.let { stats ->
                stats.routeStatistics = routeStats
                stats.stations = publicPlayer.stations
            }
        }
    }

    private val cityGraphs = mutableMapOf<TicketToRideFieldType, CityGraph>()

    private fun getCityGraph(fieldType: TicketToRideFieldType): CityGraph =
        cityGraphs.getOrPut(fieldType) { createCityGraph(Fields.datas.getValue(fieldType)) }

    private fun checkCityNode(
        cityNode: CityGraphNode,
        targetCityId: String,
        visitedNodesIds: MutableSet<String>,
        playerRailIds: Set<String>
    ): Boolean {
        visitedNodesIds.add(cityNode.cityId)
        if (cityNode.cityId == targetCityId) return true
        cityNode.rails.forEach { (railId, subNode) ->
            if (subNode.cityId in visitedNodesIds || railId !in playerRailIds) return@forEach
            if (checkCityNode(subNode, targetCityId, visitedNodesIds, playerRailIds)) return true
        }
        return false
    }

    private fun checkRoute(cityGraph: CityGraph, route: Route, playerRailIds: Set<String>): Boolean {
        val startNode = cityGraph[route.from] ?: error("Invalid cityId \"${route.from}\"")
        return checkCityNode(startNode, route.to, mutableSetOf(), playerRailIds)
    }

    private fun getFinishedRoutes(
        fieldType: TicketToRideFieldType,
        publicState: TicketToRidePublicGameState,
        playerId: String,
        routeIds: List<String>
    ): List<String> {
        val field = Fields.datas.getValue(fieldType)
        val cityGraph = getCityGraph(fieldType)
        val playerRailIds = publicState.buildedRailPaths
            .filter { it.playerId == playerId }
            .map { it.id }
            .toMutableSet()
        publicState.stations.filter { it.playerId == playerId }.forEach { playerRailIds += it.railPathId }
        return field.routes
            .filter { it.id in routeIds }
            .filter { checkRoute(cityGraph, it, playerRailIds) }
            .map { it.id }
    }

    override suspend fun nextBotAction(ctx: BotGameContext): BotAction? = null

    companion object {
        private const val START_TRAIN_CARDS_COUNT = 4
        private const val OPENED_TRAIN_CARDS_COUNT = 5
        private const val START_TRAINS_COUNT = 45
        private const val START_STATIONS_COUNT = 3
        private const val START_ROUTES_COUNT = 3
        private const val NEW_ROUTES_COUNT = 3
        private const val MAX_OPENED_LOCOMOTIVES = 3
        private const val CLOSED_CARD_GET_COUNT = 2
        private const val LAST_LOOP_TRAIN_COUNT = 2
        private const val TUNNEL_CARDS_COUNT = 3
    }
}

private fun randomInt(min: Int, max: Int): Int =
    if (max <= min) min else min + kotlin.random.Random.nextInt(max - min + 1)

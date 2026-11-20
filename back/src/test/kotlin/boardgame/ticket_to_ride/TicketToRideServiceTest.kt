package boardgame.ticket_to_ride

import boardgame.api.Game
import boardgame.api.GameContext
import boardgame.api.GameStatePayload
import boardgame.api.Player
import boardgame.api.decodeTree
import boardgame.api.encodeTree
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TicketToRideServiceTest {

    private val service = TicketToRideGameBackService()

    private class FakeContext(
        override val game: Game,
        initialSettings: JsonObject,
        initialPublic: JsonElement,
        initialPrivate: JsonElement?
    ) : GameContext {
        private var settingsValue = initialSettings
        private var publicValue = initialPublic
        private var privateValue = initialPrivate
        val notifications = mutableListOf<String>()

        override val settings: JsonObject get() = settingsValue
        override val publicState: JsonElement get() = publicValue
        override val privateState: JsonElement? get() = privateValue

        override fun updatePublicState(value: JsonElement) {
            publicValue = value
        }

        override fun updatePrivateState(value: JsonElement?) {
            privateValue = value
        }

        override fun updateSettings(value: JsonElement) {
            settingsValue = value.jsonObject
        }

        override fun notify(peerId: String?, message: String, params: JsonElement?) {
            notifications += message
        }

        fun replacePrivate(value: JsonElement) {
            privateValue = value
        }
    }

    private fun game(): Game = Game(
        id = "ttr-test",
        owner = "p1",
        name = "Ticket to Ride",
        type = TICKET_TO_RIDE_TYPE,
        players = mutableListOf(
            Player("p1", "Alice", "#ff0000", online = true, isBot = false),
            Player("p2", "Bob", "#0000ff", online = true, isBot = false)
        ),
        created = boardgame.api.nowIso()
    )

    private fun context(game: Game, settings: JsonObject, state: GameStatePayload): FakeContext =
        FakeContext(game, settings, state.publicState, state.privateState)

    private fun publicStateOf(ctx: FakeContext) = decodeTree<TicketToRidePublicGameState>(ctx.publicState)
    private fun privateStateOf(ctx: FakeContext) = decodeTree<TicketToRidePrivateGameState>(ctx.privateState!!)

    @Test
    fun startGameDealsRoutesAndTrainCards() {
        val game = game()
        val settings = service.getDefaultSettings()
        val payload = service.startGame(game, settings)
        val publicState = decodeTree<TicketToRidePublicGameState>(payload.publicState)
        val privateState = decodeTree<TicketToRidePrivateGameState>(payload.privateState!!)

        assertEquals(TicketToRideGamePhase.CHOOSE_START_ROUTES, publicState.phase)
        assertEquals(2, publicState.playersStates.size)
        assertEquals(5, publicState.openedTrainCards.size)
        assertTrue(publicState.playersStates.all { it.trains == 45 && it.stations == 3 && it.points == 0 })
        assertTrue(privateState.playersStates.all { getAllTrainCardsCount(it.trainCards) == 4 })
        assertTrue(privateState.playersStates.all { it.routesToChoose.size == 4 })
        assertTrue(privateState.routesDeck.isNotEmpty())
        assertTrue(game.status == boardgame.api.GameStatus.STARTED)
    }

    @Test
    fun choosingRoutesStartsTheTurnPhaseAndDrawingEndsTheTurn() = runBlocking {
        val game = game()
        val settings = service.getDefaultSettings()
        val ctx = context(game, settings, service.startGame(game, settings))

        game.players.forEach { player ->
            val choose = privateStateOf(ctx).playersStates
                .first { it.playerId == player.userId }
                .routesToChoose
                .take(2)
            service.performAction(ctx, encodeTree(SubmitNewRoutesAction(routesIds = choose.toMutableList())), player.userId)
        }
        assertEquals(TicketToRideGamePhase.PLAYER_TURN, publicStateOf(ctx).phase)

        val turnCount = publicStateOf(ctx).statistics.turnCount
        val active = game.players[publicStateOf(ctx).activePlayerIndex].userId
        service.performAction(ctx, encodeTree(GetClosedTrainCardsAction()), active)

        val after = publicStateOf(ctx)
        assertEquals(turnCount + 1, after.statistics.turnCount)
    }

    @Test
    fun buildingARailPathSpendsCardsAndScoresPoints() = runBlocking {
        val game = game()
        val settings = service.getDefaultSettings()
        val ctx = context(game, settings, service.startGame(game, settings))
        game.players.forEach { player ->
            val choose = privateStateOf(ctx).playersStates
                .first { it.playerId == player.userId }
                .routesToChoose
                .take(2)
            service.performAction(ctx, encodeTree(SubmitNewRoutesAction(routesIds = choose.toMutableList())), player.userId)
        }

        val settingsValue = decodeTree<TicketToRideGameSettings>(ctx.settings)
        val field = Fields.datas.getValue(settingsValue.fieldType)
        val path = field.railPaths.first { !it.isTunnel && it.locomotiveCount == 0 && it.rects.size in 1..8 }
        val activeId = game.players[publicStateOf(ctx).activePlayerIndex].userId

        val privateState = privateStateOf(ctx)
        val activeCards = privateState.playersStates.first { it.playerId == activeId }
        activeCards.trainCards = initTrainCards(mapOf(TrainType.RED to 10))
        ctx.replacePrivate(encodeTree(privateState))

        val before = publicStateOf(ctx)
        val beforeActive = before.playersStates.first { it.playerId == activeId }
        val buildCards = initTrainCards(mapOf(TrainType.RED to path.rects.size))
        service.performAction(
            ctx,
            encodeTree(BuildRailPathAction(railPathId = path.id, buildCards = buildCards)),
            activeId
        )

        val after = publicStateOf(ctx)
        val afterActive = after.playersStates.first { it.playerId == activeId }
        assertTrue(after.buildedRailPaths.any { it.id == path.id && it.playerId == activeId })
        assertEquals(beforeActive.points + (pointsByRailLength[path.rects.size] ?: 0), afterActive.points)
        assertEquals(beforeActive.trains - path.rects.size, afterActive.trains)
        assertEquals(10 - path.rects.size, privateStateOf(ctx).playersStates.first { it.playerId == activeId }.trainCards[TrainType.RED])
    }
}

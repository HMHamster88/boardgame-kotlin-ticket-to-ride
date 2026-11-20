package boardgame.ticket_to_ride

fun initTrainCards(values: Map<TrainType, Int> = emptyMap()): TrainCards =
    mutableMapOf<TrainType, Int>().apply {
        TrainType.entries.forEach { put(it, values[it] ?: 0) }
    }

fun getColorTrainTypesCount(trainCards: TrainCards): Int =
    trainCards.count { (type, count) -> count > 0 && type != TrainType.LOCOMOTIVE }

fun checkBuildCards(buildCards: TrainCards, availableCards: TrainCards): Boolean {
    if (getColorTrainTypesCount(buildCards) > 1) return false
    if (buildCards.any { (type, count) -> count > (availableCards[type] ?: 0) }) return false
    return true
}

fun getAllTrainCardsCount(trainCards: TrainCards): Int = trainCards.values.sum()

fun substractTrainCards(source: TrainCards, toSubstract: TrainCards) {
    toSubstract.forEach { (type, count) -> source[type] = (source[type] ?: 0) - count }
}

fun getRequiredStaionCardsCount(playerState: TicketToRidePlayerPublicState): Int = 4 - playerState.stations

class CityGraphNode(val cityId: String) {
    val rails = mutableMapOf<String, CityGraphNode>()
}

typealias CityGraph = MutableMap<String, CityGraphNode>

private fun <T> getMaxElement(values: List<T>, key: (T) -> Int): T? =
    values.maxByOrNull(key)

private fun <T> getMaxElementWithDefault(values: List<T>, key: (T) -> Int, default: T): T =
    values.maxByOrNull(key) ?: default

private fun addToMapArray(key: String, value: RailPathData, map: MutableMap<String, MutableList<RailPathData>>) {
    map.getOrPut(key) { mutableListOf() }.add(value)
}

private fun anotherCityId(cityId: String, path: RailPathData): String =
    if (cityId == path.from) path.to else path.from

fun createCityGraph(field: FieldData): CityGraph {
    val pathsByCityId = mutableMapOf<String, MutableList<RailPathData>>()
    field.railPaths.forEach { path ->
        addToMapArray(path.from, path, pathsByCityId)
        addToMapArray(path.to, path, pathsByCityId)
    }

    val result: CityGraph = field.cities.associateTo(mutableMapOf()) { city ->
        city.id to CityGraphNode(city.id)
    }

    result.forEach { (cityId, cityNode) ->
        val cityPaths = pathsByCityId[cityId] ?: error("No paths with cityId \"$cityId\"")
        cityPaths.forEach { path ->
            val other = result[anotherCityId(cityId, path)] ?: error("Unknown city in ${path.id}")
            cityNode.rails[path.id] = other
        }
    }
    return result
}

private fun findLongestRoadFromCity(
    cityNode: CityGraphNode,
    path: Set<String>,
    playerPathIds: Set<String>
): Set<String> {
    val subPaths = cityNode.rails.mapNotNull { (railId, subNode) ->
        if (railId !in playerPathIds || railId in path) return@mapNotNull null
        findLongestRoadFromCity(subNode, path + railId, playerPathIds)
    }
    return getMaxElementWithDefault(subPaths, { it.size }, path)
}

private fun findLongestPathForPlayer(
    cityGraph: CityGraph,
    buildedPlayerPaths: List<RailPathData>
): Set<String> {
    val playerCityIds = mutableSetOf<String>()
    val playerPathIds = mutableSetOf<String>()
    buildedPlayerPaths.forEach { path ->
        playerPathIds.add(path.id)
        playerCityIds.add(path.from)
        playerCityIds.add(path.to)
    }
    val longestPaths = playerCityIds.mapNotNull { cityId ->
        cityGraph[cityId]?.let { findLongestRoadFromCity(it, emptySet(), playerPathIds) }
    }
    return getMaxElement(longestPaths, { it.size }) ?: emptySet()
}

fun findLongestPath(
    cityGraph: CityGraph,
    publicState: TicketToRidePublicGameState,
    fieldData: FieldData
): LongestPath? {
    val railPathsByIds = fieldData.railPaths.associateBy { it.id }
    val longestPaths = publicState.playersStates.mapNotNull { player ->
        val builded = publicState.buildedRailPaths
            .filter { it.playerId == player.playerId }
            .mapNotNull { railPathsByIds[it.id] }
        val longest = findLongestPathForPlayer(cityGraph, builded)
        if (longest.isEmpty()) null else LongestPath(player.playerId, longest.toMutableList())
    }
    return getMaxElement(longestPaths, { it.pathIds.size })
}

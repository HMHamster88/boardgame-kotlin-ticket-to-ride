import { TrainType, type TrainCards, type TicketToRidePlayerPublicState } from "./types.js"

export function getColorTrainTypesCount(trainCards: TrainCards): number {
    return Object.entries(trainCards)
        .filter(([type, count]) => count > 0 && type !== TrainType.LOCOMOTIVE).length
}

export function checkBuildCards(buildCards: TrainCards, availableCards: TrainCards): boolean {
    if (getColorTrainTypesCount(buildCards) > 1) return false
    return Object.entries(availableCards).every(([type, available]) => (buildCards[type as TrainType] ?? 0) <= available)
}

export function getAllTrainCardsCount(trainCards: TrainCards): number {
    return Object.values(trainCards).reduce((total, count) => total + count, 0)
}

export function substractTrainCards(source: TrainCards, toSubstract: TrainCards) {
    Object.entries(toSubstract).forEach(([type, count]) => {
        source[type as TrainType] -= count
    })
}

export function getRequiredStaionCardsCount(playerPublicState: TicketToRidePlayerPublicState): number {
    return 4 - playerPublicState.stations
}

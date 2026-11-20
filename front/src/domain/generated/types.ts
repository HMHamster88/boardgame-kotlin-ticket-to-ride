// Generated from Kotlin models by the module's generateTs task. Do not edit.
// Only model types shared with the back-end are generated; front-only helpers stay hand-written.

export interface BuildRailPathAction {
    type: 'BuildRailPathAction'
    railPathId: string
    buildCards: Record<TrainType, number>
}

export interface BuildStationAction {
    type: 'BuildStationAction'
    cityId: string
    railPathId: string
    buildCards: Record<TrainType, number>
}

export interface BuiledPathStats {
    length: number
    count: number
}

export interface GetClosedTrainCardsAction {
    type: 'GetClosedTrainCardsAction'
}

export interface GetNewRoutesAction {
    type: 'GetNewRoutesAction'
}

export interface GetOpenedTrainCardAction {
    type: 'GetOpenedTrainCardAction'
    cardIndex: number
}

export interface LongestPath {
    playerId: string
    pathIds: string[]
}

export interface PlayerStatistics {
    playerId: string
    routeStatistics: RouteStatistics[]
    buildedPaths: BuiledPathStats[]
    stations: number
    longestPath: boolean
}

export enum RailColor {
    BLACK = 'BLACK',
    BLUE = 'BLUE',
    GREEN = 'GREEN',
    GRAY = 'GRAY',
    ORANGE = 'ORANGE',
    PURPLE = 'PURPLE',
    RED = 'RED',
    WHITE = 'WHITE',
    YELLOW = 'YELLOW',
}

export interface RailPath {
    id: string
    playerId: string
}

export interface RouteStatistics {
    routeId: string
    points: number
}

export interface Station {
    cityId: string
    playerId: string
    railPathId: string
}

export interface SubmitNewRoutesAction {
    type: 'SubmitNewRoutesAction'
    routesIds: string[]
}

export enum TicketToRideFieldType {
    EUROPE = 'EUROPE',
    USSR = 'USSR',
}

export enum TicketToRideGamePhase {
    CHOOSE_START_ROUTES = 'CHOOSE_START_ROUTES',
    PLAYER_TURN = 'PLAYER_TURN',
}

export interface TicketToRideGameSettings {
    id: string
    fieldType: TicketToRideFieldType
    twoStepsTurn: boolean
}

export interface TicketToRideGameStatistics {
    turnCount: number
    playersStatistics: PlayerStatistics[]
}

export interface TicketToRidePlayerPrivateState {
    playerId: string
    trainCards: Record<TrainType, number>
    routesToChoose: string[]
    routes: string[]
    finsishedRoutes: string[]
}

export interface TicketToRidePlayerPublicState {
    playerId: string
    points: number
    cardsCount: number
    trains: number
    stations: number
}

export interface TicketToRidePrivateGameState {
    playersStates: TicketToRidePlayerPrivateState[]
    routesDeck: string[]
    routesDiscardPile: string[]
    openedCardsGetCount: number
}

export interface TicketToRidePublicGameState {
    phase: TicketToRideGamePhase
    activePlayerIndex: number
    winnersIds: string[]
    playersStates: TicketToRidePlayerPublicState[]
    openedTrainCards: TrainType[]
    buildedRailPaths: RailPath[]
    stations: Station[]
    lastPlayerId?: string
    longestPath?: LongestPath
    turnStepCounter: number
    statistics: TicketToRideGameStatistics
}

export enum TrainType {
    BLACK = 'BLACK',
    BLUE = 'BLUE',
    GREEN = 'GREEN',
    ORANGE = 'ORANGE',
    PURPLE = 'PURPLE',
    RED = 'RED',
    WHITE = 'WHITE',
    YELLOW = 'YELLOW',
    LOCOMOTIVE = 'LOCOMOTIVE',
}


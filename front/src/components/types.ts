import type { PlayerGameInstanceSettings, PlayerGameSettings } from "boardgame-web-common/front";
import type { TrainType } from '../domain';

export interface SelectableTrainCard {
    type: TrainType
    selected: boolean
}

export interface TicketToRidePlayerGameSettings extends PlayerGameSettings {
    showLinesForSelectedRoute: boolean
    showCitiesForSelectedRoute: boolean
}

export interface TicketToRidePlayerGameInstanceSettings extends PlayerGameInstanceSettings {
    selectedRoutesIds: string[]
}
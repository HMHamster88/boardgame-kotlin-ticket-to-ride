import type { GameFrontService, PlayerGameInstanceSettings, PlayerGameSettings } from "boardgame-web-common/front";
import type { Component } from "vue";

import GameView from "./components/GameView.vue";
import GameIcon from "./components/GameIcon.vue";
import PlayerComponent from "./components/PlayerComponent.vue";
import Settings from "./components/Settings.vue";
import StatisticsComponent from "./components/StatisticsComponent.vue";
import { createOrMigrateObject, type ObjectMigration } from "boardgame-web-common";
import type { TicketToRidePlayerGameInstanceSettings, TicketToRidePlayerGameSettings } from "./components/types.ts";
import PlayerGameSettingsComponent from './components/PlayerGameSettingsComponent.vue'

export const gameType = "TICKET_TO_RIDE"

const playerSettngsMigrations: ObjectMigration<TicketToRidePlayerGameSettings>[] = []
const playerGameInstanceSettingsMigrations: ObjectMigration<TicketToRidePlayerGameInstanceSettings>[] = []

export class TicketToRideFrontService implements GameFrontService {

    gameIconComponent: Component = GameIcon
    playerSettingsComponent: Component | undefined = PlayerGameSettingsComponent
    createOrMigratePlayerGameSettings: ((settings: PlayerGameSettings | undefined) => PlayerGameSettings) | undefined =
        (settings: PlayerGameSettings | undefined) => {
            return createOrMigrateObject(settings as TicketToRidePlayerGameSettings, playerSettngsMigrations, () => {
                const newSettings: TicketToRidePlayerGameSettings = {
                    version: 0,
                    showLinesForSelectedRoute: true,
                    showCitiesForSelectedRoute: true
                }
                return newSettings
            })
        }
    createOrMigratePlayerGameInstanceSettings: ((settings: PlayerGameInstanceSettings | undefined) => PlayerGameInstanceSettings) | undefined =
        (settings: PlayerGameInstanceSettings | undefined) => {
            return createOrMigrateObject(settings as TicketToRidePlayerGameInstanceSettings, playerGameInstanceSettingsMigrations, () => {
                const newSettings: TicketToRidePlayerGameInstanceSettings = {
                    version: 0,
                    selectedRoutesIds: []
                }
                return newSettings
            })
        }
    canAddBot: boolean = false
    type: string = gameType
    settingsComponent: Component = Settings
    gameViewComponent: Component = GameView
    playerComponent: Component = PlayerComponent
    statisticsComponent: Component | undefined = StatisticsComponent
    localization: any = {
        en: {
            TICKET_TO_RIDE: 'Ticket to Ride',
            youCantGetLocomotiveAsSecondCard: 'You cant get locomotive as secondCard',
            tooMuchOpenedLocomotives: 'Three locomotives were drawn. Discard all cards.',
            chooseRoutesFirst: 'Choose routes first',
            chooseOpenedCard: 'Choose opened card',
            failedToBuildTunnel: 'Failed to build tunnel',
            lastRound: 'Last round'
        },
        ru: {
            TICKET_TO_RIDE: 'Билет на поезд',
            youCantGetLocomotiveAsSecondCard: 'Вы не можете брать локомотив второй картой',
            tooMuchOpenedLocomotives: 'Выпало три локомотива. Сброс всех карт.',
            chooseRoutesFirst: 'Сначала выберите маршруты',
            chooseOpenedCard: 'Выберите открытую карту',
            failedToBuildTunnel: 'Не получилось построить тунель',
            lastRound: 'Последний раунд'
        }
    }
    gameStaticSettings = {
        minPlayers: 2,
        maxPlayers: 6
    }

}
import EUROPE from "./EUROPE.json"
import USSR from "./USSR.json"
import { RailColor, TicketToRideFieldType } from "../generated/types.js"

export interface Size {
    width: number
    height: number
}

export interface RailData {
    x: number
    y: number
    transform: string
}

export interface RailPathData {
    id: string
    color: RailColor
    isTunnel: boolean
    locomotiveCount: number
    rects: RailData[]
    from: string
    to: string
}

export interface CityData {
    id: string
    cx: number
    cy: number
}

export interface Route {
    id: string
    from: string
    to: string
    points: number
    isLong: boolean
}

export interface FieldData {
    size: Size
    railPaths: RailPathData[]
    rectSize: Size
    cities: CityData[]
    cityRadius: number
    routes: Route[]
}

export const fieldsDatas: Record<TicketToRideFieldType, FieldData> = {
    [TicketToRideFieldType.EUROPE]: EUROPE as FieldData,
    [TicketToRideFieldType.USSR]: USSR as FieldData
}

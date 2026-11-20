export * from "./generated/types.js"

import { RailColor, type TrainType } from "./generated/types.js"

export type TrainCards = Record<TrainType, number>

export const pointsByRailLength: Record<number, number> = {
    1: 1,
    2: 2,
    3: 4,
    4: 7,
    5: 10,
    6: 15,
    7: 18,
    8: 21
}

export const stationPoints = 4
export const longestPathPoints = 10

export function trainTypeFromRailColor(railColor: RailColor): TrainType | undefined {
    return railColor === RailColor.GRAY ? undefined : (railColor as unknown as TrainType)
}

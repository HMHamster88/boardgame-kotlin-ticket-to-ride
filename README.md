# boardgame-kotlin-ticket-to-ride

Kotlin Ticket to Ride module and its Vue front.

## Layout

```
back/    :back    Kotlin game plugin (rules, state, bot actions)
front/            Vue Module Federation remote (copied from boardgame-web-ticket-to-ride/front)
```

## Status

Scaffold: `front/` copied; the Kotlin module is not created yet and the front does not compile until
the domain extraction below is done.

## Front copy TODO

The front imports types plus scoring helpers (`longestPathPoints`, `pointsByRailLength`,
`stationPoints`, `TrainType`, `TicketToRideFieldType`) from the old TS `ticket-to-ride-back`.
Extract them into `front/src/domain/` before deleting the dependency.

`front/package.json` now depends on `boardgame-web-common` via `file:../../core/common`.

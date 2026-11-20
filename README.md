# boardgame-kotlin-ticket-to-ride

Kotlin Ticket to Ride module and its Vue front.

## Layout

```
back/    :back    Kotlin game plugin (rules, state, bot actions, field data)
front/            Vue Module Federation remote (copied from boardgame-web-ticket-to-ride/front)
```

## Status

Implemented: full base rules — start routes, train-card drafting (opened/closed/locomotives), route
building with tunnels, stations, route completion, scoring (rail points, routes, stations, longest
path) and the last-round/winner logic. Field data for `EUROPE` and `USSR` is bundled as resources and
mirrored in the front domain.

Bots are not implemented (`nextBotAction` returns null; the front disables "Add bot").

Verified: `:back:test`, the release asset, and a two-player launcher smoke test (start, choose routes,
draw cards). The front builds against generated Kotlin types.

## Build / test

```bash
gradle :back:test
gradle :back:jar        # -> back/build/libs/back-<version>.jar
```

## Development build

```bash
gradle devBuild         # :back:generateTs + npm run build-front + :back:jar
gradle devFront         # front only (-> front/dist)
```

The launcher's `DEV=true` watcher reloads the module when `back/build/libs/back-<version>.jar`
changes and copies `front/dist`. Requires `npm` on `PATH`.

IntelliJ IDEA: the shared **Build TTR (dev)** run configuration runs `devBuild`.

## Version

1. `-PttrVersion=…`
2. `RELEASE_VERSION`
3. the latest reachable git tag (`v0.2.0` → `0.2.0`)
4. default `0.1.0`

Tag the release before building; the **Build TTR release** configuration then produces
`ticket-to-ride-<version>.zip` and `back-<version>.jar` with `version.properties` matching the tag.

## Release packaging

```bash
gradle releaseBuild     # -> back/build/dist/ticket-to-ride-<version>.zip
gradle :back:releaseZip # same, but assumes front/dist is already built
```

The asset contains `back/ticket-to-ride.jar` (classes + `classes.dex` + field data/service) and
`front/**`. The core installs it as `games-modules/ticket-to-ride/<version>/`.

IntelliJ IDEA: the shared **Build TTR release** run configuration runs `releaseBuild`.

## Publishing a release

```bash
gradle publishRelease                 # latest release
gradle publishRelease -PghDraft=true  # draft for review
```

Runs `releaseBuild`, pushes the local `v<version>` tag and creates the GitHub release with generated
notes and the module zip as its only asset. Requires `gh` installed/authenticated, a clean tree at the
tagged commit, and an `origin` remote (create the GitHub repo and add it before the first release).

## TypeScript model codegen

```bash
gradle :back:generateTs   # -> front/src/domain/generated/types.ts
```

Models/enums are discovered via `@GenerateTs` on the Kotlin definitions. The front domain combines the
generated wire types with front-only data:

- `front/src/domain/fields/fieldData.ts` — rail/city/route types and `fieldsDatas` (JSON copied from
  the old module's field data; the backend bundles the same JSON as resources);
- `front/src/domain/types.ts` — scoring constants and `trainTypeFromRailColor`;
- `front/src/domain/utils.ts` — card helpers used by the views.

After changing Kotlin models:

```bash
gradle :back:generateTs
git diff --exit-code front/src/domain/generated/types.ts   # CI guard
npm run build-front
```

The front depends on `boardgame-web-common` via `file:../../core/common`.

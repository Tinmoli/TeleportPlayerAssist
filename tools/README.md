# Release tooling

`publish-modrinth.mjs` uploads the built jars to [Modrinth](https://modrinth.com/mod/teleportplayerassist).
Nothing here runs automatically: a release is always a manual decision made after the build has
been tested in a real client and server.

## Why one version object per jar

The build produces `n` jars per release (four loaders across nine Minecraft versions, minus the
NeoForge builds before 1.20.2). Each jar becomes its **own** Modrinth version object:

| Field | Value |
|---|---|
| `version_number` | the mod version alone, for example `1.0.8` |
| `name` | `1.0.8 · 26.3 · NeoForge` |
| `game_versions` | exactly one entry, the Minecraft version of that jar |
| `loaders` | exactly one entry, `fabric` / `quilt` / `forge` / `neoforge` |
| `version_type` | `release` for a normal release |
| `environment` | `client_and_server` |

Modrinth allows the same `version_number` on several objects and tells them apart by
`game_versions` + `loaders`. That is deliberate: putting four loaders into one object would give
it a single `primary_file`, and the one-click installer would hand players a jar for the wrong
loader.

`version_type` must be `release` for a stable build, because the in-game update check only looks
at release entries unless `update.includePrerelease` is enabled
(`common/src/main/java/tpa/update/UpdateChecker.java`).

## Dry run first

```bash
# Prints all 35 payloads. Reads dist/ and CHANGELOG.md, sends nothing, needs no token.
node tools/publish-modrinth.mjs

# One jar only: the quickest way to prove the token and the tag mapping work.
MODRINTH_TOKEN=... node tools/publish-modrinth.mjs --only 26.3-neoforge --no-dry-run
```

Useful flags: `--dist <dir>` (default `dist`), `--version <ver>` (default read from the jar names),
`--version-type release|beta|alpha`, `--only <mc>-<loader>`, `--rollback <log>`.

## Publishing from GitHub Actions

`.github/workflows/publish.yml` is `workflow_dispatch` only. It builds all nine versions, then a
single `publish` job uploads the jars **serially** — a matrix of nine parallel upload jobs could be
interrupted halfway and leave the project in a half-published state.

Inputs: `version`, `version_type`, `dry_run` (default **true**), `create_release`,
`publish_scope` (`all` or `one`), and `only` (`<mc>-<loader>`, used when the scope is `one`).

Required repository secret: `MODRINTH_TOKEN` — a Personal Access Token with `CREATE_VERSION` and
`READ_PROJECT`, sent as a bare `Authorization` header (no `Bearer` prefix).

## What the script guarantees

- **Idempotent.** Existing versions are fetched first; a jar whose `game_versions` + `loaders`
  pair is already published under the same `version_number` is skipped instead of duplicated.
- **Game versions are validated** against `/v2/tag/game_version` before anything is sent. An
  unknown version would upload fine and then be invisible in every search result.
- **The changelog is not hand-written.** It is cut from the matching `## [<version>]` section of
  `CHANGELOG.md`, in English, so the site text and the repository text cannot drift apart.
- **Failures are recoverable.** Every created version id is appended to
  `.modrinth-publish-<version>.log`; `--rollback <log>` deletes exactly those versions.

# Release tooling

`publish-modrinth.mjs` uploads the built jars to [Modrinth](https://modrinth.com/mod/teleportplayerassist).
Releases are manual: nothing runs on a push, and publishing is always a decision taken after the
build has been tested in a real client and server.

## Local use

```bash
# Dry run: prints every payload, sends nothing, needs no token.
node tools/publish-modrinth.mjs

# One jar only: the quickest way to prove the token and the version mapping work.
MODRINTH_TOKEN=... node tools/publish-modrinth.mjs --only 26.3-neoforge --no-dry-run
```

Flags: `--dist <dir>` (default `dist`), `--version <ver>`, `--version-type release|beta|alpha`,
`--only <mc>-<loader>`, `--rollback <log>`, `--no-dry-run`.

## From GitHub Actions

Run the **Publish TPA** workflow manually. It builds all nine versions, then uploads the jars one
after another. Inputs: `version`, `version_type`, `dry_run` (default `true`), `create_release`,
`publish_scope` (`all` / `one`) and `only`. Needs the repository secret `MODRINTH_TOKEN`, a
Personal Access Token with `CREATE_VERSION` and `READ_PROJECT`.

Each jar is published as its own version, tagged with a single Minecraft version and a single
loader, so the one-click installer always resolves the right file. The changelog is taken from the
matching section of `CHANGELOG.md`. Every version id created during a run is written to
`.modrinth-publish-<version>.log`, which `--rollback` can use to undo it.

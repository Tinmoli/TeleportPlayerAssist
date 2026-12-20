# Release tooling

`publish-modrinth.mjs` uploads the built jars to [Modrinth](https://modrinth.com/mod/teleportplayerassist).
The same script is used by the release workflow and by manual runs.

## Release flow (build first, then tag, then publish)

1. Bump `version` in the root `gradle.properties` and add a `## [<version>]` section to `CHANGELOG.md` in the same commit. That section becomes both the Modrinth changelog and the GitHub Release notes.
2. Commit and push to `main`. **Build TPA** (`.github/workflows/build.yml`) builds all eleven Minecraft versions and uploads the jars as workflow artifacts; it never publishes.
3. When that build is green, create and push a tag equal to the version (no `v` prefix):

   ```bash
   git tag 1.0.9
   git push origin 1.0.9
   ```

4. Pushing the tag triggers **Publish TPA** (`.github/workflows/publish.yml`): it verifies the tag equals `gradle.properties` version and that `CHANGELOG.md` has the matching section, builds all eleven versions again, then uploads the 41 jars one after another to Modrinth and creates GitHub Release `<version>` with the same jars and notes.

- All-or-nothing: the `publish` job only starts when every `build` matrix job has succeeded, so one failed Minecraft version blocks the whole release. Before uploading, the publish job also verifies that exactly the expected 41 jars (11 versions; NeoForge absent for 1.20.1, 26.4 and 26.4.1) are present and refuses to publish a partial set.
- A tag whose name does not match `gradle.properties` version or has no `CHANGELOG.md` section fails in the `prepare` job before anything is built or uploaded.
- Required repository secret: `MODRINTH_TOKEN` (Settings → Secrets and variables → Actions). It needs `CREATE_VERSION` and `READ_PROJECT` permissions. The GitHub Release uses the workflow's built-in `GITHUB_TOKEN` (`contents: write`), so no extra secret is needed for it.
- If Modrinth upload succeeds but the GitHub Release step fails, re-run the workflow manually with `dry_run=false`: the Modrinth script skips versions that already exist and the release step creates or updates the release.
- `version_type` for tag releases is `release`.

## Manual run from GitHub Actions

Run **Publish TPA** via *Run workflow* (`workflow_dispatch`) for a dry run, a single-target test, or a custom version/scope. Inputs: `version`, `version_type`, `dry_run` (default `true`), `create_release`, `publish_scope` (`all` / `one`) and `only`.

Each jar is published as its own version, tagged with a single Minecraft version and a single loader, so the one-click installer always resolves the right file. The changelog is read from the matching section of `CHANGELOG.md`. Every version id created during a run is written to `.modrinth-publish-<version>.log`, which `--rollback` can undo.

## Local use

```bash
# Dry run: prints every payload, sends nothing, needs no token.
node tools/publish-modrinth.mjs

# Real run from this machine: one jar first to prove the token and the version mapping work.
MODRINTH_TOKEN=... node tools/publish-modrinth.mjs --only 26.3-neoforge --no-dry-run
```

Flags: `--dist <dir>` (default `dist`), `--version <ver>`, `--version-type release|beta|alpha`, `--only <mc>-<loader>`, `--rollback <log>`, `--no-dry-run`.

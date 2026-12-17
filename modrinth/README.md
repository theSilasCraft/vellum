# Modrinth listing

Release metadata for the Vellum Modrinth page.

Current listing: project `wmkZeX5W`, at <https://modrinth.com/mod/vellum-field-guide>.
Modrinth rejects the plain slug `vellum` as taken, so the URL uses `vellum-field-guide` while
the project title stays Vellum.

- `project.json` — title, slug, summary, categories, licence and environment.
- `body.md` — long project description.
- `versions.json` — all 48 version records (1.9.4–1.21.11): version number, name, loader,
  Minecraft version, required API dependency, jar path and changelog.
- `changelog.md` — release notes for 1.0.0.
- `gallery.json` — captions and ordering for the seven preview renders in `docs/PREVIEWS/`.
- `icon.png` — 512x512 square project icon.

## Publish

Create a personal Modrinth token at <https://modrinth.com/settings/pats> with these scopes:

- `PROJECT_CREATE`
- `PROJECT_READ`
- `PROJECT_WRITE`
- `VERSION_CREATE`
- `VERSION_READ`
- `VERSION_WRITE`

Check the local files without network access:

```bash
python3 tools/publish-modrinth.py --dry-run
```

Publish or update the listing:

```bash
python3 tools/publish-modrinth.py --token-file /path/to/token
```

The token can also come from `MODRINTH_TOKEN`. Keep it out of the repository.

The script creates the listing as a draft if it does not exist, updates the description and page
text of the existing listing, uploads each missing version from `dist/`, uploads the seven
gallery images and submits the project for review. Running it again is safe: it skips versions
and gallery images that already exist, and it verifies that all 48 versions are present with the
expected Minecraft version, loader and dependencies. Modrinth staff review new projects and
project edits, so the public page can stay hidden until Modrinth approves it.

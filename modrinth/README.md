# Modrinth listing

Release metadata for the Vellum Modrinth page.

Current listing: project `wmkZeX5W`, version `HlI2mqbe`, at
<https://modrinth.com/mod/vellum-field-guide>. Modrinth rejects the plain slug `vellum` as taken,
so the URL uses `vellum-field-guide` while the project title stays Vellum.

- `project.json` — title, slug, summary, categories, licence and environment.
- `body.md` — long project description.
- `version.json` — version 1.0.0 metadata for Minecraft 1.21.11, Fabric, with the
  required Fabric API project dependency (`P7dR8mSH`).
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

Publish, upload the version and gallery, and submit the project for review:

```bash
python3 tools/publish-modrinth.py --token-file /path/to/token
```

The token can also come from `MODRINTH_TOKEN`. Keep it out of the repository.

The script creates the listing as a draft, attaches the icon, uploads
`dist/vellum-1.0.0.jar`, uploads the seven gallery images, then submits the project for review.
Modrinth staff review new projects, so the page is not public until Modrinth approves it. Running
the script again resumes safely: it skips the project, version and gallery images that already
exist.

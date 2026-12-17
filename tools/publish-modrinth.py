#!/usr/bin/env python3
"""Create, fill, update and submit the Vellum listing on Modrinth.

Usage:
  python3 tools/publish-modrinth.py --dry-run
  python3 tools/publish-modrinth.py --token-file /tmp/vellum-modrinth-token

Token scopes needed: PROJECT_CREATE, PROJECT_READ, PROJECT_WRITE, VERSION_CREATE,
VERSION_READ, VERSION_WRITE. The token is read from --token-file or MODRINTH_TOKEN
and is never printed.
"""
from __future__ import annotations

import argparse
import json
import os
import struct
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LISTING = ROOT / "modrinth"
API = "https://api.modrinth.com/v2"
API_V3 = "https://api.modrinth.com/v3"
USER_AGENT = "Vellum-Modrinth-Publisher/1.1 (local release tool)"
MAX_ICON = 256 * 1024
MAX_GALLERY_IMAGE = 5 * 1024 * 1024
REQUIRED_SCOPES = (
    "PROJECT_CREATE",
    "PROJECT_READ",
    "PROJECT_WRITE",
    "VERSION_CREATE",
    "VERSION_READ",
    "VERSION_WRITE",
)
FABRIC_API = "P7dR8mSH"
LEGACY_FABRIC_API = "9CJED7xi"
LEGACY_LOADER_MCS = {"1.9.4", "1.10.2", "1.11.2", "1.12.2", "1.13.2"}
LEGACY_API_OFF_MCS = {"1.13.2"}
EXPECTED_VERSIONS = 48


class PublishError(Exception):
    pass


def load_json(path: Path):
    with path.open(encoding="utf-8") as handle:
        return json.load(handle)


def read_text(path: Path) -> str:
    return path.read_text(encoding="utf-8").strip()


def png_size(blob: bytes) -> tuple[int, int]:
    if len(blob) < 24 or blob[:8] != b"\x89PNG\r\n\x1a\n":
        raise PublishError("icon.png is not a PNG file")
    return struct.unpack(">II", blob[16:24])


def mc_key(version: str):
    return tuple(int(part) for part in version.split("."))


def load_package():
    project = load_json(LISTING / "project.json")
    versions = load_json(LISTING / "versions.json")
    gallery = load_json(LISTING / "gallery.json")
    manifest = load_json(ROOT / "dist" / "manifest.json")
    body = read_text(LISTING / project["body_file"])
    icon = LISTING / "icon.png"
    prepared = []
    for version in versions:
        changelog = read_text(LISTING / version["changelog_file"])
        jar = (LISTING / version["jar"]).resolve()
        prepared.append((version, changelog, jar))
    return project, prepared, gallery, body, manifest, icon


def validate_package(project, prepared, gallery, body, manifest, icon):
    problems = []
    if not (3 <= len(project["title"]) <= 64):
        problems.append("title must be 3-64 characters")
    if not (3 <= len(project["slug"]) <= 64):
        problems.append("slug must be 3-64 characters")
    if not (3 <= len(project["description"]) <= 255):
        problems.append("description must be 3-255 characters")
    if not body or len(body) > 65536:
        problems.append("body.md must exist and be at most 65536 characters")

    if not icon.is_file():
        problems.append(f"missing icon {icon}")
    else:
        blob = icon.read_bytes()
        if len(blob) > MAX_ICON:
            problems.append(f"icon is {len(blob)} bytes; Modrinth allows at most {MAX_ICON}")
        try:
            width, height = png_size(blob)
            if width != height or width < 256:
                problems.append(f"icon is {width}x{height}; use a square PNG of at least 256x256")
        except PublishError as exc:
            problems.append(str(exc))

    if len(prepared) != EXPECTED_VERSIONS:
        problems.append(f"versions.json must list {EXPECTED_VERSIONS} versions, found {len(prepared)}")
    manifest_mcs = sorted((row["minecraft"] for row in manifest), key=mc_key)
    if len(manifest_mcs) != EXPECTED_VERSIONS:
        problems.append(f"dist/manifest.json must list {EXPECTED_VERSIONS} versions, found {len(manifest_mcs)}")
    seen_numbers = set()
    seen_mcs = set()
    for version, changelog, jar in prepared:
        label = version.get("version_number", "?")
        if not changelog or len(changelog) > 65536:
            problems.append(f"{label}: changelog must exist and be at most 65536 characters")
        game_versions = version.get("game_versions")
        loaders = version.get("loaders")
        if not isinstance(game_versions, list) or len(game_versions) != 1:
            problems.append(f"{label}: game_versions must contain exactly one Minecraft version")
            continue
        mc = str(game_versions[0])
        if mc in seen_mcs:
            problems.append(f"duplicate Minecraft version {mc}")
        seen_mcs.add(mc)
        if label in seen_numbers:
            problems.append(f"duplicate version_number {label}")
        seen_numbers.add(label)
        if version.get("version_type") != "release":
            problems.append(f"{label}: version_type must be release")
        if version.get("environment", "client_only") != "client_only":
            problems.append(f"{label}: environment must be client_only")
        legacy = mc in LEGACY_LOADER_MCS
        expected_loader = "legacy-fabric" if legacy else "fabric"
        if loaders != [expected_loader]:
            problems.append(f"{label}: loaders must be [{expected_loader!r}] for Minecraft {mc}")
        expected_dep = None if mc in LEGACY_API_OFF_MCS else (LEGACY_FABRIC_API if legacy else FABRIC_API)
        deps = version.get("dependencies", [])
        dep_ids = [dep.get("project_id") for dep in deps]
        if expected_dep is None:
            if dep_ids:
                problems.append(f"{label}: Minecraft {mc} must not declare an API dependency")
        elif deps != [{"project_id": expected_dep, "dependency_type": "required"}]:
            problems.append(f"{label}: dependency must be {expected_dep} (required)")

        expected_number = "1.0.0" if mc == "1.21.11" else f"1.0.0+{mc}"
        if label != expected_number:
            problems.append(f"{label}: version_number should be {expected_number!r} for Minecraft {mc}")
        if not version.get("name") or len(version["name"]) > 64:
            problems.append(f"{label}: name must be 1-64 characters")

        if not jar.is_file():
            problems.append(f"{label}: missing jar {jar}")
            continue
        try:
            with zipfile.ZipFile(jar) as archive:
                names = archive.namelist()
                meta = json.loads(archive.read("fabric.mod.json").decode("utf-8"))
            if meta.get("id") != "vellum":
                problems.append(f"{jar.name}: mod id is {meta.get('id')!r}, expected 'vellum'")
            if meta.get("version") != label:
                problems.append(f"{jar.name}: jar version {meta.get('version')!r} != {label!r}")
            if meta.get("environment") != "client":
                problems.append(f"{jar.name}: environment is {meta.get('environment')!r}, expected 'client'")
            if "dev.vellum.Vellum" not in meta.get("entrypoints", {}).get("client", []):
                problems.append(f"{jar.name}: client entrypoint dev.vellum.Vellum missing")
            depends = meta.get("depends", {})
            mc_dep = depends.get("minecraft")
            if mc_dep not in (mc, "~" + mc):
                problems.append(f"{jar.name}: minecraft dependency {mc_dep!r} does not match {mc!r}")
            if "java" not in depends or "fabricloader" not in depends:
                problems.append(f"{jar.name}: missing java or fabricloader dependency")
            for api in ("fabric-api", "legacy-fabric-api"):
                want = (api == "legacy-fabric-api" and expected_dep == LEGACY_FABRIC_API) or (
                    api == "fabric-api" and expected_dep == FABRIC_API
                )
                if want != (api in depends):
                    problems.append(f"{jar.name}: {api} dependency {'missing' if want else 'unexpected'}")
            if "dev/vellum/Vellum.class" not in names:
                problems.append(f"{jar.name}: entrypoint class missing")
            if sum(1 for name in names if name.startswith("assets/vellum/")) < 30:
                problems.append(f"{jar.name}: assets missing")
            if sum(1 for name in names if "LICENSE" in name) < 2:
                problems.append(f"{jar.name}: licences missing")
        except (KeyError, ValueError, zipfile.BadZipFile) as exc:
            problems.append(f"cannot verify jar {jar.name}: {exc}")

    if sorted(seen_mcs, key=mc_key) != manifest_mcs:
        problems.append("versions.json and dist/manifest.json do not list the same Minecraft versions")

    if not (1 <= len(gallery) <= 64):
        problems.append("gallery.json must have 1-64 images")
    featured = 0
    for item in gallery:
        image = (LISTING / item["file"]).resolve()
        if not image.is_file():
            problems.append(f"missing gallery image {image}")
            continue
        if image.stat().st_size > MAX_GALLERY_IMAGE:
            problems.append(f"gallery image {image.name} is larger than 5 MiB")
        if item.get("featured"):
            featured += 1
        if len(item.get("title", "")) > 2048 or len(item.get("description", "")) > 2048:
            problems.append(f"gallery caption for {image.name} is too long")
    if featured > 1:
        problems.append("only one gallery image can be featured")
    if problems:
        raise PublishError("; ".join(problems))


def call(method: str, url: str, token: str | None = None, *, body: bytes | None = None,
         headers: dict[str, str] | None = None, allow: tuple[int, ...] = (200, 204),
         retries: int = 3):
    for attempt in range(retries):
        request_headers = {"User-Agent": USER_AGENT, "Accept": "application/json"}
        if token:
            request_headers["Authorization"] = f"Bearer {token}"
        if headers:
            request_headers.update(headers)
        request = urllib.request.Request(url, data=body, headers=request_headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=180) as response:
                status = response.status
                raw = response.read()
                response_headers = response.headers
        except urllib.error.HTTPError as exc:
            status = exc.code
            raw = exc.read()
            response_headers = exc.headers
        if status in allow:
            data = json.loads(raw) if raw else None
            return status, data, raw
        if status == 429 and attempt < retries - 1:
            delay = 5.0
            retry_after = response_headers.get("Retry-After") if response_headers else None
            if retry_after:
                try:
                    delay = min(30.0, max(1.0, float(retry_after)))
                except ValueError:
                    pass
            time.sleep(delay)
            continue
        detail = raw.decode("utf-8", "replace")[:1200]
        raise PublishError(f"{method} {url.split('?', 1)[0]} failed with HTTP {status}: {detail}")
    raise PublishError(f"{method} {url.split('?', 1)[0]} failed after retries")


def multipart(fields: list[dict]) -> tuple[bytes, str]:
    boundary = "----vellum" + uuid.uuid4().hex
    out = bytearray()
    for field in fields:
        name = field["name"]
        filename = field.get("filename")
        disposition = f'form-data; name="{name}"'
        if filename:
            disposition += f'; filename="{filename}"'
        out.extend(f"--{boundary}\r\n".encode())
        out.extend(f"Content-Disposition: {disposition}\r\n".encode())
        if field.get("content_type"):
            out.extend(f"Content-Type: {field['content_type']}\r\n".encode())
        out.extend(b"\r\n")
        out.extend(field["data"])
        out.extend(b"\r\n")
    out.extend(f"--{boundary}--\r\n".encode())
    return bytes(out), f"multipart/form-data; boundary={boundary}"


def read_token(path: str | None) -> str:
    if path:
        token = Path(path).expanduser().read_text(encoding="utf-8").strip()
    else:
        token = os.environ.get("MODRINTH_TOKEN", "").strip()
    if token.lower().startswith("bearer "):
        token = token[7:].strip()
    if not token:
        raise PublishError(
            "no token: pass --token-file PATH or set MODRINTH_TOKEN "
            "(create one at https://modrinth.com/settings/pats with scopes "
            f"{', '.join(REQUIRED_SCOPES)})"
        )
    return token


def find_project(token: str, slug: str):
    status, data, _ = call("GET", f"{API}/project/{slug}", token=token, allow=(200, 404))
    return data if status == 200 else None


def create_project(token: str, project, body: str, icon_bytes: bytes):
    payload = {
        "title": project["title"],
        "slug": project["slug"],
        "description": project["description"],
        "body": body,
        "categories": project["categories"],
        "additional_categories": project.get("additional_categories", []),
        "client_side": project["client_side"],
        "server_side": project["server_side"],
        "license_id": project["license_id"],
        "project_type": project["project_type"],
        "is_draft": True,
        "requested_status": project.get("requested_status", "approved"),
        "initial_versions": [],
        "gallery_items": [],
    }
    body_bytes, content_type = multipart([
        {"name": "data", "content_type": "application/json",
         "data": json.dumps(payload, ensure_ascii=False).encode("utf-8")},
        {"name": "icon", "filename": "icon.png", "content_type": "image/png", "data": icon_bytes},
    ])
    _, created, _ = call("POST", f"{API}/project", token=token, body=body_bytes,
                         headers={"Content-Type": content_type}, allow=(200,))
    return created


def update_project_details(token: str, project_id: str, project, body: str):
    payload = {
        "description": project["description"],
        "body": body,
    }
    call("PATCH", f"{API}/project/{project_id}", token=token,
         body=json.dumps(payload, ensure_ascii=False).encode("utf-8"),
         headers={"Content-Type": "application/json"}, allow=(200, 204))


def list_versions(token: str, project_id: str):
    _, existing, _ = call("GET", f"{API}/project/{project_id}/version", token=token, allow=(200,))
    return existing or []


def upload_version(token: str, project_id: str, version, changelog: str, jar_path: Path):
    payload = {
        "project_id": project_id,
        "name": version["name"],
        "version_number": version["version_number"],
        "changelog": changelog,
        "dependencies": [
            {
                "version_id": None,
                "project_id": dep["project_id"],
                "file_name": None,
                "dependency_type": dep["dependency_type"],
            }
            for dep in version["dependencies"]
        ],
        "game_versions": version["game_versions"],
        "version_type": version["version_type"],
        "loaders": version["loaders"],
        "environment": version.get("environment", "client_only"),
        "featured": True,
        "status": "listed",
        "file_parts": ["file"],
        "primary_file": "file",
    }
    jar_bytes = jar_path.read_bytes()
    body_bytes, content_type = multipart([
        {"name": "data", "content_type": "application/json",
         "data": json.dumps(payload, ensure_ascii=False).encode("utf-8")},
        {"name": "file", "filename": jar_path.name, "content_type": "application/java-archive",
         "data": jar_bytes},
    ])
    _, created, _ = call("POST", f"{API}/version", token=token, body=body_bytes,
                         headers={"Content-Type": content_type}, allow=(200,))
    return created


def upload_gallery(token: str, project_id: str, gallery):
    _, current, _ = call("GET", f"{API}/project/{project_id}", token=token, allow=(200,))
    existing = {item.get("title") for item in (current or {}).get("gallery", [])}
    uploaded = 0
    for item in sorted(gallery, key=lambda entry: entry.get("ordering", 0)):
        if item["title"] in existing:
            continue
        image_path = (LISTING / item["file"]).resolve()
        query = urllib.parse.urlencode({
            "ext": image_path.suffix.lstrip("."),
            "featured": "true" if item.get("featured") else "false",
            "title": item["title"],
            "description": item.get("description", ""),
            "ordering": str(item.get("ordering", 0)),
        })
        call("POST", f"{API}/project/{project_id}/gallery?{query}", token=token,
             body=image_path.read_bytes(), headers={"Content-Type": "image/png"}, allow=(204,))
        uploaded += 1
    return uploaded


def submit_for_review(token: str, project_id: str):
    _, state, _ = call("GET", f"{API_V3}/project/{project_id}", token=token, allow=(200,))
    if state.get("in_review") or state.get("status") in ("processing", "approved", "scheduled"):
        return state, False
    _, _, _ = call("PATCH", f"{API_V3}/project/{project_id}", token=token,
                   body=json.dumps({"in_review": True}).encode("utf-8"),
                   headers={"Content-Type": "application/json"}, allow=(200, 204))
    _, state, _ = call("GET", f"{API_V3}/project/{project_id}", token=token, allow=(200,))
    return state, True


def verify_live_versions(token: str, project_id: str, prepared):
    live = list_versions(token, project_id)
    by_number = {item.get("version_number"): item for item in live}
    problems = []
    for version, _, _ in prepared:
        number = version["version_number"]
        item = by_number.get(number)
        if not item:
            problems.append(f"missing live version {number}")
            continue
        mc = version["game_versions"][0]
        if item.get("game_versions") != [mc]:
            problems.append(f"{number}: live game_versions {item.get('game_versions')} != [{mc!r}]")
        if item.get("loaders") != version["loaders"]:
            problems.append(f"{number}: live loaders {item.get('loaders')} != {version['loaders']}")
        dep_ids = sorted(dep.get("project_id") for dep in item.get("dependencies", []))
        want_ids = sorted(dep["project_id"] for dep in version["dependencies"])
        if dep_ids != want_ids:
            problems.append(f"{number}: live dependencies {dep_ids} != {want_ids}")
        if not item.get("files"):
            problems.append(f"{number}: live version has no file")
    if problems:
        raise PublishError("; ".join(problems))
    return len(live)


def main() -> int:
    parser = argparse.ArgumentParser(description="Publish the Vellum listing to Modrinth.")
    parser.add_argument("--dry-run", action="store_true", help="validate and print the package only")
    parser.add_argument("--token-file", help="file that contains the Modrinth token")
    args = parser.parse_args()

    project, prepared, gallery, body, manifest, icon = load_package()
    validate_package(project, prepared, gallery, body, manifest, icon)
    icon_bytes = icon.read_bytes()
    width, height = png_size(icon_bytes)

    legacy_count = sum(1 for v, _, _ in prepared if v["loaders"] == ["legacy-fabric"])
    fabric_count = len(prepared) - legacy_count
    total_bytes = sum(jar.stat().st_size for _, _, jar in prepared)
    mcs = sorted((v["game_versions"][0] for v, _, _ in prepared), key=mc_key)

    print(f"Project: {project['title']} (slug: {project['slug']})")
    print(f"Summary: {len(project['description'])} chars; body: {len(body)} chars")
    print(f"Categories: {', '.join(project['categories'])}; licence: {project['license_id']}; "
          f"client={project['client_side']}, server={project['server_side']}")
    print(f"Icon: {width}x{height}, {len(icon_bytes)} bytes")
    print(f"Versions: {len(prepared)} ({fabric_count} Fabric, {legacy_count} Legacy Fabric), "
          f"Minecraft {mcs[0]}-{mcs[-1]}, {total_bytes} bytes of jars")
    print(f"Gallery: {len(gallery)} images")
    if args.dry_run:
        for version, changelog, jar in prepared:
            print(f"  {version['version_number']:<14} mc={version['game_versions'][0]:<8} "
                  f"loader={version['loaders'][0]:<13} deps="
                  f"{','.join(dep['project_id'] for dep in version['dependencies']) or 'none'} "
                  f"jar={jar.name}")
        print("Dry run OK. No network request was made.")
        return 0

    token = read_token(args.token_file)
    existing = find_project(token, project["slug"])
    if existing:
        if existing.get("title") != project["title"]:
            raise PublishError(
                f"slug {project['slug']!r} is already used by {existing.get('title')!r}"
            )
        project_id = existing["id"]
        print(f"Using existing project {project_id}")
        update_project_details(token, project_id, project, body)
        print("Updated project description and page text")
    else:
        try:
            created = create_project(token, project, body, icon_bytes)
        except PublishError as exc:
            detail = str(exc).lower()
            if "slug" in detail or "collision" in detail or "exists" in detail:
                raise PublishError(
                    f"{exc} — if the slug exists, the token needs these read scopes to see it: "
                    f"{', '.join(REQUIRED_SCOPES)}"
                ) from None
            raise
        project_id = created["id"]
        print(f"Created draft project {project_id}")

    existing_versions = {item.get("version_number") for item in list_versions(token, project_id)}
    uploaded = 0
    present = 0
    for version, changelog, jar in prepared:
        number = version["version_number"]
        if number in existing_versions:
            present += 1
            print(f"Already present: {number}")
            continue
        created = upload_version(token, project_id, version, changelog, jar)
        uploaded += 1
        existing_versions.add(number)
        print(f"Uploaded: {number} ({created.get('id')})")

    uploaded_images = upload_gallery(token, project_id, gallery)
    print(f"Versions: {uploaded} uploaded, {present} already present")
    print(f"Gallery: uploaded {uploaded_images} new image(s)")

    state, submitted = submit_for_review(token, project_id)
    action = "Submitted for review" if submitted else "Already submitted or reviewed"
    print(f"{action}: status={state.get('status')}, in_review={state.get('in_review')}, "
          f"requested_status={state.get('requested_status')}")
    live_count = verify_live_versions(token, project_id, prepared)
    print(f"Verified {live_count} live versions on the project")
    print(f"Project page: https://modrinth.com/mod/{project['slug']}")
    print("Modrinth review decides when the project becomes public.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except PublishError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)

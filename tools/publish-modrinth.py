#!/usr/bin/env python3
"""Create, fill and submit the Vellum listing on Modrinth.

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
USER_AGENT = "Vellum-Modrinth-Publisher/1.0 (local release tool)"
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


def load_package():
    project = load_json(LISTING / "project.json")
    version = load_json(LISTING / "version.json")
    gallery = load_json(LISTING / "gallery.json")
    body = read_text(LISTING / project["body_file"])
    changelog = read_text(LISTING / version["changelog_file"])
    icon = LISTING / "icon.png"
    jar = (LISTING / version["jar"]).resolve()
    return project, version, gallery, body, changelog, icon, jar


def validate_package(project, version, gallery, body, changelog, icon, jar):
    problems = []
    if not (3 <= len(project["title"]) <= 64):
        problems.append("title must be 3-64 characters")
    if not (3 <= len(project["slug"]) <= 64):
        problems.append("slug must be 3-64 characters")
    if not (3 <= len(project["description"]) <= 255):
        problems.append("description must be 3-255 characters")
    if not body or len(body) > 65536:
        problems.append("body.md must exist and be at most 65536 characters")
    if not changelog or len(changelog) > 65536:
        problems.append("changelog.md must exist and be at most 65536 characters")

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

    if not jar.is_file():
        problems.append(f"missing jar {jar}")
    else:
        try:
            with zipfile.ZipFile(jar) as archive:
                meta = json.loads(archive.read("fabric.mod.json").decode("utf-8"))
            if meta.get("id") != "vellum":
                problems.append(f"jar mod id is {meta.get('id')!r}, expected 'vellum'")
            if meta.get("version") != version["version_number"]:
                problems.append(
                    f"jar version {meta.get('version')!r} != version.json {version['version_number']!r}"
                )
            if meta.get("environment") != "client":
                problems.append(f"jar environment is {meta.get('environment')!r}, expected 'client'")
            depends = meta.get("depends", {})
            if depends.get("minecraft") != "~1.21.11":
                problems.append(f"jar minecraft range is {depends.get('minecraft')!r}, expected '~1.21.11'")
            if "fabric-api" not in depends:
                problems.append("jar does not depend on fabric-api")
            if version["game_versions"] != ["1.21.11"]:
                problems.append("version.json should list only Minecraft 1.21.11")
            if version["loaders"] != ["fabric"]:
                problems.append("version.json should list only the fabric loader")
        except (KeyError, ValueError, zipfile.BadZipFile) as exc:
            problems.append(f"cannot verify jar metadata: {exc}")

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

    if not version.get("dependencies"):
        problems.append("version.json has no Fabric API dependency")
    if problems:
        raise PublishError("; ".join(problems))


def call(method: str, url: str, token: str | None = None, *, body: bytes | None = None,
         headers: dict[str, str] | None = None, allow: tuple[int, ...] = (200, 204)):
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
    except urllib.error.HTTPError as exc:
        status = exc.code
        raw = exc.read()
    if status not in allow:
        detail = raw.decode("utf-8", "replace")[:1200]
        raise PublishError(f"{method} {url.split('?', 1)[0]} failed with HTTP {status}: {detail}")
    data = json.loads(raw) if raw else None
    return status, data, raw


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


def upload_version(token: str, project_id: str, version, changelog: str, jar_path: Path):
    _, existing, _ = call("GET", f"{API}/project/{project_id}/version", token=token, allow=(200,))
    for item in existing or []:
        if item.get("version_number") == version["version_number"]:
            return item, False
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
    return created, True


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


def main() -> int:
    parser = argparse.ArgumentParser(description="Publish the Vellum listing to Modrinth.")
    parser.add_argument("--dry-run", action="store_true", help="validate and print the package only")
    parser.add_argument("--token-file", help="file that contains the Modrinth token")
    args = parser.parse_args()

    project, version, gallery, body, changelog, icon, jar = load_package()
    validate_package(project, version, gallery, body, changelog, icon, jar)
    icon_bytes = icon.read_bytes()
    width, height = png_size(icon_bytes)

    print(f"Project: {project['title']} (slug: {project['slug']})")
    print(f"Summary: {len(project['description'])} chars; body: {len(body)} chars; changelog: {len(changelog)} chars")
    print(f"Categories: {', '.join(project['categories'])}; licence: {project['license_id']}; "
          f"client={project['client_side']}, server={project['server_side']}")
    print(f"Icon: {width}x{height}, {len(icon_bytes)} bytes")
    print(f"Version: {version['version_number']} ({version['version_type']}), "
          f"minecraft={', '.join(version['game_versions'])}, loaders={', '.join(version['loaders'])}, "
          f"environment={version.get('environment')}")
    print(f"Jar: {jar.name}, {jar.stat().st_size} bytes")
    print(f"Dependencies: {', '.join(dep['project_id'] + ' (' + dep['dependency_type'] + ')' for dep in version['dependencies'])}")
    featured = next((item for item in gallery if item.get("featured")), gallery[0])
    print(f"Gallery: {len(gallery)} images, featured={featured['title']!r}")
    if args.dry_run:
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

    uploaded_version, is_new = upload_version(token, project_id, version, changelog, jar)
    print(f"{'Uploaded' if is_new else 'Already present:'} version {uploaded_version.get('version_number')} "
          f"({uploaded_version.get('id')})")

    uploaded_images = upload_gallery(token, project_id, gallery)
    print(f"Gallery: uploaded {uploaded_images} new image(s)")

    state, submitted = submit_for_review(token, project_id)
    action = "Submitted for review" if submitted else "Already submitted or reviewed"
    print(f"{action}: status={state.get('status')}, in_review={state.get('in_review')}, "
          f"requested_status={state.get('requested_status')}")
    print(f"Project page: https://modrinth.com/mod/{project['slug']}")
    print("Modrinth review decides when the project becomes public.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except PublishError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        sys.exit(1)

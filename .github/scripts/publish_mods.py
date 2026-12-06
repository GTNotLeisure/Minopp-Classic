import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
from urllib.error import HTTPError
from urllib.parse import quote
from urllib.request import Request, urlopen
from uuid import uuid4
from zipfile import ZipFile


MODRINTH = "https://api.modrinth.com/v2"
CURSEFORGE = "https://minecraft.curseforge.com/api"
USER_AGENT = "GTNotLeisure/Minopp-Classic release publisher"
CONFIG = Path(__file__).resolve().parents[1] / "release-targets.json"


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def gh(*arguments):
    result = subprocess.run(["gh", *arguments], capture_output=True, text=True, encoding="utf-8")
    if result.returncode:
        raise RuntimeError(f"GitHub command failed: {' '.join(arguments[:2])} (exit {result.returncode})")
    return result.stdout


def request_json(url, headers=None, body=None, missing_ok=False):
    request = Request(url, data=body, headers={"User-Agent": USER_AGENT, **(headers or {})})
    try:
        with urlopen(request, timeout=120) as response:
            return json.load(response)
    except HTTPError as error:
        if error.code == 404 and missing_ok:
            return None
        detail = " ".join(error.read(8192).decode("utf-8", errors="replace").split())
        for name, value in (headers or {}).items():
            if name.lower() in ("authorization", "x-api-token"):
                detail = detail.replace(value, "[redacted]")
        raise RuntimeError(
            f"{request.get_method()} {request.host}{request.selector.split('?')[0]}: HTTP {error.code}: {detail[:2000]}"
        ) from None


def multipart(fields, file_field, path):
    boundary = "minopp-" + uuid4().hex
    parts = []
    for name, value in fields.items():
        parts.append(
            f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n'
            f"Content-Type: application/json\r\n\r\n".encode("utf-8")
            + json.dumps(value, ensure_ascii=False).encode("utf-8")
            + b"\r\n"
        )
    parts.append(
        f'--{boundary}\r\nContent-Disposition: form-data; name="{file_field}"; '
        f'filename="{path.name}"\r\nContent-Type: application/java-archive\r\n\r\n'.encode("utf-8")
        + path.read_bytes()
        + b"\r\n"
    )
    parts.append(f"--{boundary}--\r\n".encode("utf-8"))
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def prepare_release(repository, tag, work):
    if tag == "dev-build" or not tag or any(char in tag for char in '/\\"\r\n'):
        raise ValueError("A release tag without path separators or quotes is required")
    release = json.loads(gh("api", f"repos/{repository}/releases/tags/{quote(tag, safe='')}"))
    if release["draft"] or release["tag_name"] != tag:
        raise ValueError("Only an existing published release with the requested tag can be used")
    if not (release.get("body") or "").strip():
        raise ValueError("The final GitHub Release changelog is empty")
    config = read_json(CONFIG)
    assets = {asset["name"]: asset for asset in release["assets"]}
    required = [f"{target['prefix']}-{tag}.jar" for target in config["targets"]]
    missing = sorted(set(required) - assets.keys())
    if missing:
        raise ValueError("Missing production release assets: " + ", ".join(missing))
    folder = work / "jars"
    folder.mkdir(parents=True, exist_ok=True)
    gh(
        "release",
        "download",
        tag,
        "--repo",
        repository,
        "--dir",
        str(folder),
        "--clobber",
        *[argument for name in required for argument in ("--pattern", name)],
    )
    changelog = release["body"]
    write_json(work / "release.json", release)
    (work / "CHANGELOG.md").write_text(changelog, encoding="utf-8")
    for target, name in zip(config["targets"], required):
        path = folder / name
        if path.stat().st_size != assets[name]["size"]:
            raise ValueError(f"Incomplete release download: {name}")
        data = path.read_bytes()
        digest = "sha256:" + hashlib.sha256(data).hexdigest()
        if assets[name].get("digest") and assets[name]["digest"] != digest:
            raise ValueError(f"Release asset digest mismatch: {name}")
        with ZipFile(path) as jar:
            if not any(name.endswith(".class") for name in jar.namelist()):
                raise ValueError(f"Production archive has no compiled classes: {path.name}")
            metadata = (
                "fabric.mod.json"
                if target["loader"] == "fabric"
                else (
                    "mcmod.info"
                    if target["minecraft"] in ("1.7.10", "1.12.2")
                    else "META-INF/mods.toml"
                    if target["loader"] == "forge"
                    else "META-INF/neoforge.mods.toml"
                )
            )
            if metadata not in jar.namelist():
                raise ValueError(f"Production archive is missing {metadata}: {path.name}")
        target["file"] = name
        target["sha256"] = digest.removeprefix("sha256:")
        target["sha512"] = hashlib.sha512(data).hexdigest()
        target["name"] = f"{tag} [{target['loader'].title()} {target['minecraft']}]"
        target["version"] = f"{tag}-{target['loader']}-{target['minecraft']}"
    return config, changelog, "beta" if release["prerelease"] else "release", assets


def platform_metadata(platform, project, config, changelog, channel, token):
    headers = {"Authorization": token} if platform == "modrinth" else {"X-Api-Token": token}
    if platform == "modrinth":
        owner = request_json(f"{MODRINTH}/project/{quote(project, safe='')}", headers)
        versions = {item["version"] for item in request_json(f"{MODRINTH}/tag/game_version", headers)}
        loaders = {item["name"] for item in request_json(f"{MODRINTH}/tag/loader", headers)}
        print(f"Modrinth project {owner['id']}: {owner['status']}")
        for name, dependency in config["dependencies"].items():
            request_json(f"{MODRINTH}/project/{dependency['modrinth']}", headers)
        for target in config["targets"]:
            if target["minecraft"] not in versions or target["loader"] not in loaders:
                raise ValueError(f"Unsupported Modrinth target: {target['id']}")
            target["metadata"] = {
                "project_id": owner["id"],
                "name": target["name"],
                "version_number": target["version"],
                "version_type": channel,
                "changelog": changelog,
                "game_versions": [target["minecraft"]],
                "loaders": [target["loader"]],
                "featured": False,
                "file_parts": ["file"],
                "primary_file": "file",
                "dependencies": [
                    {"project_id": config["dependencies"][name]["modrinth"], "dependency_type": "required"}
                    for name in target["dependencies"]
                ],
            }
    else:
        if not project.isdecimal():
            raise ValueError("CurseForge requires a numeric project ID")
        types = request_json(f"{CURSEFORGE}/game/version-types", headers)
        groups = {
            item["id"]: "minecraft" if item["slug"].startswith("minecraft") else item["slug"]
            for item in types
            if item["slug"].startswith("minecraft") or item["slug"] in ("modloader", "environment")
        }
        versions = {}
        for item in request_json(f"{CURSEFORGE}/game/versions", headers):
            group = groups.get(item["gameVersionTypeID"])
            if group:
                versions.setdefault((group, item["name"]), []).append(item["id"])
        for target in config["targets"]:
            labels = [
                ("minecraft", target["minecraft"]),
                (
                    "modloader",
                    {"forge": "Forge", "neoforge": "NeoForge", "fabric": "Fabric"}[target["loader"]],
                ),
                ("environment", "Client"),
                ("environment", "Server"),
            ]
            for group, name in labels:
                if len(versions.get((group, name), [])) != 1:
                    raise ValueError(f"CurseForge label must resolve uniquely in {group}: {name}")
            target["metadata"] = {
                "displayName": target["name"],
                "changelog": changelog,
                "changelogType": "markdown",
                "releaseType": channel,
                "gameVersions": [versions[label][0] for label in labels],
            }
            if target["dependencies"]:
                target["metadata"]["relations"] = {
                    "projects": [
                        {
                            "slug": config["dependencies"][name]["curseforge_slug"],
                            "projectID": config["dependencies"][name]["curseforge"],
                            "type": "requiredDependency",
                        }
                        for name in target["dependencies"]
                    ]
                }
    return headers


def load_receipt(platform, project, repository, tag, assets, work):
    name = f"publication-{platform}.json"
    path = work / name
    if name in assets:
        gh(
            "release",
            "download",
            tag,
            "--repo",
            repository,
            "--pattern",
            name,
            "--dir",
            str(work),
            "--clobber",
        )
        receipt = read_json(path)
        if (receipt["platform"], receipt["project"], receipt["tag"]) != (platform, project, tag):
            raise ValueError(f"Publication receipt does not match the requested project: {name}")
        return path, receipt
    return path, {"platform": platform, "project": project, "tag": tag, "targets": {}}


def existing_modrinth(target, headers):
    version = request_json(
        f"{MODRINTH}/version_file/{target['sha512']}?algorithm=sha512", headers, missing_ok=True
    )
    if version is None:
        return None
    expected = target["metadata"]
    fields = ("project_id", "version_number", "changelog", "version_type", "loaders", "game_versions")
    if any(version[field] != expected[field] for field in fields):
        raise ValueError(f"Existing Modrinth upload has different metadata: {target['id']}")
    dependencies = {(item["project_id"], item["dependency_type"]) for item in version["dependencies"]}
    if dependencies != {(item["project_id"], item["dependency_type"]) for item in expected["dependencies"]}:
        raise ValueError(f"Existing Modrinth upload has different dependencies: {target['id']}")
    return version["id"]


def publish(platform, project, target, path, headers):
    if platform == "modrinth":
        previous = existing_modrinth(target, headers)
        if previous:
            print(f"Recovered existing Modrinth version for {target['id']}")
            return previous
    field = "data" if platform == "modrinth" else "metadata"
    body, content_type = multipart({field: target["metadata"]}, "file", path)
    url = f"{MODRINTH}/version" if platform == "modrinth" else f"{CURSEFORGE}/projects/{project}/upload-file"
    # A timed-out POST may already have succeeded. Do not automatically retry uploads.
    result = request_json(url, {**headers, "Content-Type": content_type}, body)
    return result["id"]


def run(arguments):
    work = arguments.work_dir.resolve()
    work.mkdir(parents=True, exist_ok=True)
    project = os.environ.get(arguments.platform.upper() + "_PROJECT_ID", "")
    token = os.environ.get(arguments.platform.upper() + "_TOKEN", "")
    if not project or not token:
        raise ValueError(f"Missing {arguments.platform.upper()} project ID or token")
    config, changelog, channel, assets = prepare_release(arguments.repository, arguments.tag, work)
    headers = platform_metadata(arguments.platform, project, config, changelog, channel, token)
    receipt_path, receipt = load_receipt(
        arguments.platform, project, arguments.repository, arguments.tag, assets, work
    )
    changelog_hash = hashlib.sha256(changelog.encode("utf-8")).hexdigest()
    for target in config["targets"]:
        target["metadata_sha256"] = hashlib.sha256(
            json.dumps(target["metadata"], sort_keys=True, ensure_ascii=False).encode("utf-8")
        ).hexdigest()
        previous = receipt["targets"].get(target["id"])
        if previous and (
            previous["sha256"] != target["sha256"] or previous["metadata_sha256"] != target["metadata_sha256"]
        ):
            raise ValueError(f"Already published target changed: {target['id']}; use a new release tag")
    write_json(
        work / "publication-plan.json",
        {
            "platform": arguments.platform,
            "project": project,
            "tag": arguments.tag,
            "channel": channel,
            "targets": config["targets"],
        },
    )
    if arguments.dry_run:
        print(
            f"Dry run: all {len(config['targets'])} {arguments.platform} targets validated; no uploads performed"
        )
        return
    for target in config["targets"]:
        if target["id"] in receipt["targets"]:
            print(f"Already published: {target['id']}")
            continue
        print(f"Publishing {arguments.platform}: {target['file']}", flush=True)
        identifier = publish(arguments.platform, project, target, work / "jars" / target["file"], headers)
        receipt["targets"][target["id"]] = {
            "id": identifier,
            "file": target["file"],
            "sha256": target["sha256"],
            "changelog_sha256": changelog_hash,
            "metadata_sha256": target["metadata_sha256"],
        }
        write_json(receipt_path, receipt)
        gh("release", "upload", arguments.tag, str(receipt_path), "--repo", arguments.repository, "--clobber")
        print(f"Published {target['id']}: {identifier}", flush=True)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with Path(summary).open("a", encoding="utf-8") as output:
            output.write(f"### {arguments.platform}: {arguments.tag}\n\n")
            output.write("| Target | Published ID |\n| --- | --- |\n")
            for target, result in receipt["targets"].items():
                output.write(f"| {target} | {result['id']} |\n")


def main():
    parser = argparse.ArgumentParser(description="Publish verified GitHub Release production mods")
    parser.add_argument("--platform", choices=("modrinth", "curseforge"), required=True)
    parser.add_argument(
        "--repository",
        default=os.environ.get("GITHUB_REPOSITORY"),
        required=not os.environ.get("GITHUB_REPOSITORY"),
    )
    parser.add_argument("--tag", required=True)
    parser.add_argument("--work-dir", type=Path, required=True)
    parser.add_argument("--dry-run", action="store_true")
    run(parser.parse_args())


if __name__ == "__main__":
    try:
        main()
    except (RuntimeError, ValueError, OSError) as error:
        print(f"Publication failed: {error}", file=sys.stderr)
        sys.exit(1)

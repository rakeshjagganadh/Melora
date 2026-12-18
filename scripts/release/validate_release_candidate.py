#!/usr/bin/env python3
"""TEST/RELEASE TOOLING: build and validate a MELORA Stable release candidate.

Never writes distribution/updates.json unless an explicit ``finalize --out``
path says so. ``prepare`` writes its candidate only after every check passes.
No signing material is read or printed; only public certificate fingerprints
are compared.
"""
from __future__ import annotations

import argparse
import copy
import glob
import hashlib
import json
import re
import sys
import zipfile
from pathlib import Path

PACKAGE = "org.melora.music"
CHANNEL = "stable"
SCHEMA = 2
ARTIFACT_PREFIX = "https://github.com/rakeshjagganadh/Melora/releases/download/"
NOTES_PREFIX = "https://raw.githubusercontent.com/rakeshjagganadh/Melora/"
ABIS = {"universal", "arm64-v8a", "armeabi-v7a", "x86_64"}
ABI_ORDER = {"universal": 0, "arm64-v8a": 1, "armeabi-v7a": 2, "x86_64": 3}
SHA256 = re.compile(r"^[0-9a-f]{64}$")
APK_NAME = re.compile(r"^Melora-full-(universal|arm64-v8a|armeabi-v7a|x86_64)-release\.apk$")
VERSION_NAME = re.compile(r"^\d+(?:\.\d+){1,3}$")
FULL_BUILD_MARKER = "assets/melora-full-build.txt"


def is_int(value) -> bool:
    return isinstance(value, int) and not isinstance(value, bool)


def load_json(path: Path):
    with path.open(encoding="utf-8") as handle:
        return json.load(handle)


def write_json(path: Path, value) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as handle:
        json.dump(value, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def write_report(path: Path, errors: list[str], ok_message: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    report = "\n".join(errors) if errors else ok_message
    path.write_text(report + "\n", encoding="utf-8")
    print(report)


def load_required(path: Path, errors: list[str], label: str):
    try:
        return load_json(path)
    except (OSError, UnicodeDecodeError, json.JSONDecodeError) as exc:
        errors.append(f"cannot read {label} {path}: {exc}")
        return None


def sha256_of(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def add(errors: list[str], condition: bool, message: str) -> None:
    if not condition:
        errors.append(message)


def normalize_cert(value: str) -> str:
    return str(value).strip().lower().replace(":", "").replace(" ", "")


def valid_version_name(value) -> bool:
    return isinstance(value, str) and bool(VERSION_NAME.fullmatch(value))


def check_notes(
    notes,
    version_name: str,
    repo_root: Path,
    errors: list[str],
    require_file: bool,
) -> None:
    add(errors, isinstance(notes, dict) and bool(notes), "releaseNotes must be a non-empty object")
    if not isinstance(notes, dict):
        return
    if require_file:
        add(errors, "en" in notes, "releaseNotes.en is required for the candidate release")
    for language, url in notes.items():
        add(
            errors,
            isinstance(language, str) and language.strip() != "" and language == language.strip(),
            "release note language key is blank or malformed",
        )
        add(
            errors,
            isinstance(url, str) and url.startswith(NOTES_PREFIX) and len(url) > len(NOTES_PREFIX),
            f"unapproved notes URL: {url!r}",
        )
        if language == "en":
            add(
                errors,
                isinstance(url, str) and url.endswith(f"/changelogs/{version_name}/en-US.md"),
                f"English notes URL must point to changelogs/{version_name}/en-US.md",
            )
            if require_file:
                expected = repo_root / "changelogs" / version_name / "en-US.md"
                add(errors, expected.is_file(), f"missing release notes file: {expected}")


def check_artifact(
    artifact,
    release_tag: str,
    errors: list[str],
    *,
    seen_keys: set[tuple[str, str]],
    seen_files: set[str],
) -> None:
    if not isinstance(artifact, dict):
        errors.append("artifact entry must be an object")
        return
    variant = artifact.get("variant")
    abi = artifact.get("abi")
    file_name = artifact.get("fileName") or ""
    url = artifact.get("url") or ""
    add(errors, variant == "full", f"only Full artifacts are permitted, got {variant!r}")
    add(errors, abi in ABIS, f"invalid ABI {abi!r}")
    match = APK_NAME.fullmatch(file_name) if isinstance(file_name, str) else None
    add(errors, match is not None, f"invalid artifact filename {file_name!r}")
    if match is not None:
        add(errors, match.group(1) == abi, f"artifact ABI does not match filename {file_name!r}")
    add(
        errors,
        not ("foss" in str(file_name).lower() or "vivo" in str(file_name).lower()),
        "FOSS/Vivo artifact in Stable manifest",
    )
    add(errors, isinstance(url, str) and url.startswith(ARTIFACT_PREFIX), f"unapproved artifact URL {url!r}")
    suffix = url[len(ARTIFACT_PREFIX):] if isinstance(url, str) and url.startswith(ARTIFACT_PREFIX) else ""
    add(errors, suffix == f"{release_tag}/{file_name}", "artifact URL tag/filename mismatch")
    add(errors, is_int(artifact.get("sizeBytes")) and artifact.get("sizeBytes", 0) > 0, "artifact sizeBytes must be positive")
    add(errors, bool(isinstance(artifact.get("sha256"), str) and SHA256.fullmatch(artifact.get("sha256") or "")), "artifact sha256 must be lowercase 64-hex")
    key = (str(variant), str(abi))
    add(errors, key not in seen_keys, f"duplicate artifact variant/ABI {key}")
    seen_keys.add(key)
    add(errors, file_name not in seen_files, f"duplicate artifact filename {file_name!r}")
    seen_files.add(file_name)


def check_manifest(
    manifest,
    signing,
    artifacts_dir: Path | None,
    repo_root: Path,
    expected_package: str,
    expected_channel: str,
    expected_version_name: str | None = None,
    expected_version_code: int | None = None,
    expected_tag: str | None = None,
    apk_certs: list[str] | None = None,
    skip_artifacts: bool = False,
    skip_notes_file: bool = False,
    allow_empty_releases: bool = False,
) -> list[str]:
    errors: list[str] = []
    apk_certs = apk_certs or []
    expected_supplied = (
        expected_version_name is not None or expected_version_code is not None or expected_tag is not None
    )
    if expected_supplied:
        add(
            errors,
            expected_version_name is not None and expected_version_code is not None and expected_tag is not None,
            "expected versionName, versionCode and tag must be supplied together",
        )

    if not isinstance(manifest, dict):
        return ["manifest must be a JSON object"]
    if not isinstance(signing, dict):
        errors.append("signing manifest must be a JSON object")
        signing = {}

    add(errors, manifest.get("schemaVersion") == SCHEMA, f"schemaVersion must be {SCHEMA}")
    add(errors, manifest.get("packageId") == expected_package, "packageId mismatch")
    add(errors, manifest.get("packageName") == expected_package, "legacy packageName mismatch")
    add(errors, manifest.get("channel") == expected_channel, "channel mismatch")
    suggested = manifest.get("suggestedVersionCode")
    add(errors, is_int(suggested) and suggested > 0, "suggestedVersionCode must be positive")

    packages = manifest.get("packages")
    add(errors, isinstance(packages, list) and bool(packages), "legacy packages array must not be empty")
    packages = packages if isinstance(packages, list) else []
    package_codes: list[int] = []
    for package in packages:
        if not isinstance(package, dict):
            errors.append("legacy package entry must be an object")
            continue
        add(errors, valid_version_name(package.get("versionName")), "invalid legacy package versionName")
        add(errors, is_int(package.get("versionCode")) and package.get("versionCode", 0) > 0, "invalid legacy package versionCode")
        if is_int(package.get("versionCode")):
            package_codes.append(package["versionCode"])
    add(errors, len(set(package_codes)) == len(package_codes), "duplicate legacy package versionCode")
    if package_codes and is_int(suggested):
        add(errors, suggested == max(package_codes), "suggestedVersionCode must equal latest package")

    releases = manifest.get("releases")
    add(errors, isinstance(releases, list), "releases must be an array")
    releases = releases if isinstance(releases, list) else []
    release_dicts: list[dict] = []
    for release in releases:
        if isinstance(release, dict):
            release_dicts.append(release)
        else:
            errors.append("release entry must be an object")

    if not release_dicts:
        if expected_supplied:
            errors.append("releases must not be empty when an expected candidate release is supplied")
        elif not allow_empty_releases:
            errors.append("releases must not be empty; supply an expected release or --allow-empty-releases")

    release_codes: list[int] = []
    seen_tags: set[str] = set()
    seen_versions: set[str] = set()
    target_release: dict | None = None
    if expected_supplied and is_int(expected_version_code):
        matches = [r for r in release_dicts if r.get("versionCode") == expected_version_code]
        add(errors, len(matches) == 1, "expected candidate release must appear exactly once")
        if len(matches) == 1:
            target_release = matches[0]

    previous_code: int | None = None
    for release in release_dicts:
        version_name = release.get("versionName")
        version_code = release.get("versionCode")
        tag = release.get("tag")
        is_target = target_release is not None and release is target_release

        add(errors, valid_version_name(version_name), f"invalid release versionName {version_name!r}")
        add(errors, is_int(version_code) and version_code > 0, "release versionCode must be positive")
        if is_int(version_code):
            release_codes.append(version_code)
            if previous_code is not None:
                add(errors, version_code < previous_code, "release versionCodes must be strictly descending")
            previous_code = version_code
        if isinstance(version_name, str):
            add(errors, tag == f"v{version_name}", "release tag must be v<versionName>")
            add(errors, version_name not in seen_versions, f"duplicate release versionName {version_name!r}")
            seen_versions.add(version_name)
        if isinstance(tag, str):
            add(errors, tag not in seen_tags, f"duplicate release tag {tag!r}")
            seen_tags.add(tag)
        if release.get("publishedAt") is not None:
            add(errors, isinstance(release.get("publishedAt"), str), "publishedAt must be a string when present")
        if release.get("minAppVersion") is not None:
            add(errors, valid_version_name(release.get("minAppVersion")), "minAppVersion must be a dotted version when present")

        if is_target:
            add(errors, version_name == expected_version_name, "candidate release versionName mismatch")
            add(errors, version_code == expected_version_code, "candidate release versionCode mismatch")
            add(errors, tag == expected_tag, "candidate release tag mismatch")

        check_notes(
            release.get("releaseNotes"),
            version_name if isinstance(version_name, str) else "",
            repo_root,
            errors,
            require_file=is_target and not skip_notes_file,
        )

        artifacts = release.get("artifacts")
        add(errors, isinstance(artifacts, list) and bool(artifacts), "release artifacts must not be empty")
        artifacts = artifacts if isinstance(artifacts, list) else []
        seen_keys: set[tuple[str, str]] = set()
        seen_files: set[str] = set()
        release_tag = tag if isinstance(tag, str) else ""
        for artifact in artifacts:
            check_artifact(artifact, release_tag, errors, seen_keys=seen_keys, seen_files=seen_files)
        if is_target:
            add(
                errors,
                any(isinstance(a, dict) and a.get("abi") == "universal" for a in artifacts),
                "candidate release must include a universal APK",
            )

    if release_codes:
        add(errors, len(set(release_codes)) == len(release_codes), "duplicate release versionCode")
        if package_codes:
            add(errors, set(release_codes).issubset(set(package_codes)), "every release versionCode must appear in legacy packages")
        if target_release is not None:
            add(errors, target_release.get("versionCode") == max(release_codes), "candidate release must be the newest release")
            add(errors, target_release.get("versionCode") == suggested, "candidate release must equal suggestedVersionCode")

    fingerprints = signing.get("fingerprints")
    add(errors, isinstance(fingerprints, list) and bool(fingerprints), "signing manifest has no fingerprints")
    fingerprints = fingerprints if isinstance(fingerprints, list) else []
    for fingerprint in fingerprints:
        add(
            errors,
            isinstance(fingerprint, str) and bool(SHA256.fullmatch(fingerprint)),
            "signing fingerprint must be lowercase 64-hex",
        )
    trusted = {f.strip().lower() for f in fingerprints if isinstance(f, str)}
    add(errors, signing.get("packageId") == expected_package, "signing manifest packageId mismatch")

    certs = [normalize_cert(c) for c in apk_certs]
    for cert in certs:
        add(errors, bool(SHA256.fullmatch(cert)), "APK signer certificate must be lowercase 64-hex after normalization")
        add(errors, cert in trusted, "APK signer is not MELORA-trusted")

    if target_release is not None and not skip_artifacts:
        add(errors, bool(certs), "signer certificate(s) required for artifact validation")
        artifacts = target_release.get("artifacts") if isinstance(target_release.get("artifacts"), list) else []
        manifest_files = [a.get("fileName") for a in artifacts if isinstance(a, dict)]
        if artifacts_dir is None:
            errors.append("artifacts directory required for byte validation")
        else:
            discovered = {p.name for p in artifacts_dir.glob("*.apk")} if artifacts_dir.is_dir() else set()
            add(errors, artifacts_dir.is_dir(), f"artifacts directory missing: {artifacts_dir}")
            add(
                errors,
                discovered == set(manifest_files),
                "artifact APK set mismatch: manifest and artifacts directory differ",
            )
            for artifact in artifacts:
                if not isinstance(artifact, dict):
                    continue
                file_name = artifact.get("fileName") or ""
                path = artifacts_dir / file_name
                if not path.is_file():
                    continue
                add(errors, path.stat().st_size == artifact.get("sizeBytes"), f"size mismatch for {file_name}")
                add(errors, sha256_of(path) == artifact.get("sha256"), f"checksum mismatch for {file_name}")
                try:
                    with zipfile.ZipFile(path) as apk_zip:
                        add(
                            errors,
                            FULL_BUILD_MARKER in apk_zip.namelist(),
                            f"Full build marker missing in {file_name}",
                        )
                except zipfile.BadZipFile:
                    add(errors, False, f"APK is not a valid zip archive: {file_name}")

    return errors


def discover(artifacts_dir: Path) -> list[tuple[str, str, Path]]:
    found = []
    for raw in sorted(glob.glob(str(artifacts_dir / "Melora-full-*.apk"))):
        path = Path(raw)
        match = APK_NAME.fullmatch(path.name)
        if match:
            found.append((path.name, match.group(1), path))
    found.sort(key=lambda item: (ABI_ORDER.get(item[1], 99), item[0]))
    return found


def cmd_prepare(args) -> int:
    errors: list[str] = []
    out_report = Path(args.out_report)
    if args.skip_artifacts or args.skip_notes_file:
        errors.append("prepare must not skip artifact or release-note validation")
    if not valid_version_name(args.version_name):
        errors.append(f"invalid versionName {args.version_name!r}")
    if args.tag != f"v{args.version_name}":
        errors.append("tag must be v<versionName>")

    base = load_required(Path(args.base_manifest), errors, "base manifest")
    signing = load_required(Path(args.signing), errors, "signing manifest")
    if base is None or signing is None:
        write_report(out_report, errors, "PREPARE OK")
        return 1

    repo_root = Path(args.repo_root)
    errors.extend(
        check_manifest(
            base,
            signing,
            None,
            repo_root,
            args.package_id,
            args.channel,
            apk_certs=[],
            skip_artifacts=True,
            skip_notes_file=True,
            allow_empty_releases=True,
        )
    )

    base_releases = base.get("releases") if isinstance(base.get("releases"), list) else []
    if any(
        isinstance(r, dict) and (r.get("versionCode") == args.version_code or r.get("tag") == args.tag)
        for r in base_releases
    ):
        errors.append("base manifest already contains this release versionCode or tag")

    artifacts_dir = Path(args.artifacts_dir)
    found = discover(artifacts_dir) if artifacts_dir.is_dir() else []
    add(errors, bool(found), "no Full APK artifacts found")
    if artifacts_dir.is_dir():
        unexpected = sorted(p.name for p in artifacts_dir.glob("*.apk") if p.name not in {name for name, _, _ in found})
        add(errors, not unexpected, f"unexpected APK file(s) in artifacts directory: {unexpected}")
    abis = [abi for _, abi, _ in found]
    add(errors, "universal" in abis, "universal APK is required")
    add(errors, len(set(abis)) == len(abis), "duplicate APK ABI in artifacts directory")

    packages: list[dict] = []
    for package in base.get("packages", []) if isinstance(base.get("packages"), list) else []:
        if isinstance(package, dict) and is_int(package.get("versionCode")) and package.get("versionCode") != args.version_code:
            packages.append({"versionName": package.get("versionName"), "versionCode": package["versionCode"]})
    packages.append({"versionName": args.version_name, "versionCode": args.version_code})
    packages.sort(key=lambda p: p["versionCode"], reverse=True)

    notes_url = f"{NOTES_PREFIX}main/changelogs/{args.version_name}/en-US.md"
    artifacts = []
    for file_name, abi, path in found:
        base_url = args.asset_base_url or f"{ARTIFACT_PREFIX}{args.tag}"
        artifacts.append(
            {
                "variant": "full",
                "abi": abi,
                "fileName": file_name,
                "url": f"{base_url.rstrip('/')}/{file_name}",
                "sizeBytes": path.stat().st_size,
                "sha256": sha256_of(path),
            }
        )

    preserved = [
        copy.deepcopy(r)
        for r in base_releases
        if isinstance(r, dict) and r.get("versionCode") != args.version_code and r.get("tag") != args.tag
    ]
    target_release = {
        "versionName": args.version_name,
        "versionCode": args.version_code,
        "tag": args.tag,
        "publishedAt": args.published_at,
        "minAppVersion": args.min_app_version,
        "releaseNotes": {"en": notes_url},
        "artifacts": artifacts,
    }
    releases = sorted([*preserved, target_release], key=lambda r: r.get("versionCode", 0), reverse=True)

    candidate = {
        "schemaVersion": SCHEMA,
        "packageId": PACKAGE,
        "packageName": PACKAGE,
        "channel": CHANNEL,
        "suggestedVersionCode": args.version_code,
        "packages": packages,
        "releases": releases,
    }

    errors.extend(
        check_manifest(
            candidate,
            signing,
            artifacts_dir,
            repo_root,
            args.package_id,
            args.channel,
            args.version_name,
            args.version_code,
            args.tag,
            apk_certs=args.apk_cert,
            skip_artifacts=False,
            skip_notes_file=False,
        )
    )
    if errors:
        write_report(out_report, errors, "PREPARE OK")
        return 1
    write_json(Path(args.out), candidate)
    write_report(out_report, [], "PREPARE OK: candidate manifest generated")
    return 0


def cmd_validate(args) -> int:
    errors: list[str] = []
    manifest = load_required(Path(args.manifest), errors, "manifest")
    signing = load_required(Path(args.signing), errors, "signing manifest")
    if manifest is None or signing is None:
        write_report(Path(args.out_report), errors, "VALIDATE OK")
        return 1
    errors.extend(
        check_manifest(
            manifest,
            signing,
            Path(args.artifacts_dir) if args.artifacts_dir else None,
            Path(args.repo_root),
            args.package_id,
            args.channel,
            args.version_name,
            args.version_code,
            args.tag,
            apk_certs=args.apk_cert,
            skip_artifacts=args.skip_artifacts,
            skip_notes_file=args.skip_notes_file,
            allow_empty_releases=args.allow_empty_releases,
        )
    )
    if errors:
        write_report(Path(args.out_report), errors, "VALIDATE OK")
        return 1
    write_report(Path(args.out_report), [], "VALIDATE OK: manifest passes all requested checks")
    return 0


def cmd_finalize(args) -> int:
    errors: list[str] = []
    manifest = load_required(Path(args.manifest), errors, "manifest")
    urls = load_required(Path(args.asset_map), errors, "asset map")
    if manifest is None or urls is None:
        print("\n".join(errors))
        return 1
    if not isinstance(manifest, dict) or not isinstance(urls, dict):
        print("manifest and asset map must be JSON objects")
        return 1

    releases = manifest.get("releases") if isinstance(manifest.get("releases"), list) else []
    if args.tag:
        targets = [r for r in releases if isinstance(r, dict) and r.get("tag") == args.tag]
        add(errors, len(targets) == 1, "finalize tag must match exactly one release")
    else:
        targets = releases
        add(errors, len(targets) == 1, "finalize without --tag requires exactly one release")

    for release in targets:
        if not isinstance(release, dict):
            errors.append("release entry must be an object")
            continue
        tag = release.get("tag") or ""
        for artifact in release.get("artifacts", []) if isinstance(release.get("artifacts"), list) else []:
            if not isinstance(artifact, dict):
                errors.append("artifact entry must be an object")
                continue
            file_name = artifact.get("fileName")
            url = urls.get(f"{tag}/{file_name}") or urls.get(file_name)
            if not url:
                errors.append(f"missing actual release asset URL for {file_name}")
                continue
            artifact["url"] = url
            add(
                errors,
                isinstance(url, str) and url.startswith(ARTIFACT_PREFIX) and url[len(ARTIFACT_PREFIX):] == f"{tag}/{file_name}",
                f"actual asset URL does not match tag/filename for {file_name}",
            )
    if errors:
        print("\n".join(errors))
        return 1
    write_json(Path(args.out), manifest)
    print("FINALIZE OK: manifest uses actual GitHub release asset URLs")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)

    def common(command, *, expected_required: bool) -> None:
        command.add_argument("--package-id", default=PACKAGE)
        command.add_argument("--channel", default=CHANNEL)
        command.add_argument("--version-name", required=expected_required, default=None)
        command.add_argument("--version-code", type=int, required=expected_required, default=None)
        command.add_argument("--tag", required=expected_required, default=None)
        command.add_argument("--signing", required=True)
        command.add_argument("--repo-root", required=True)
        command.add_argument("--apk-cert", action="append", default=[])
        command.add_argument("--skip-artifacts", action="store_true")
        command.add_argument("--skip-notes-file", action="store_true")
        command.add_argument("--out-report", required=True)

    prepare = sub.add_parser("prepare")
    common(prepare, expected_required=True)
    prepare.add_argument("--base-manifest", required=True)
    prepare.add_argument("--artifacts-dir", required=True)
    prepare.add_argument("--out", required=True)
    prepare.add_argument("--asset-base-url", default=None)
    prepare.add_argument("--published-at", default="")
    prepare.add_argument("--min-app-version", default="2.5.1")
    prepare.set_defaults(handler=cmd_prepare)

    validate = sub.add_parser("validate")
    common(validate, expected_required=False)
    validate.add_argument("--manifest", required=True)
    validate.add_argument("--artifacts-dir", default=None)
    validate.add_argument(
        "--allow-empty-releases",
        action="store_true",
        help="allow releases=[] only for baseline structural validation with no expected release",
    )
    validate.set_defaults(handler=cmd_validate)

    finalize = sub.add_parser("finalize")
    finalize.add_argument("--manifest", required=True)
    finalize.add_argument("--asset-map", required=True)
    finalize.add_argument("--out", required=True)
    finalize.add_argument("--tag", default=None)
    finalize.set_defaults(handler=cmd_finalize)

    args = parser.parse_args()
    return int(args.handler(args))


if __name__ == "__main__":
    sys.exit(main())

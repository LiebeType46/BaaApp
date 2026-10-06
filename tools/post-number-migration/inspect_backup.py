"""Inspect a stopped-device backup without modifying the original archive or device."""
import argparse
from contextlib import closing
import json
import sqlite3
import tarfile
import tempfile
import uuid
import xml.etree.ElementTree as ET
from pathlib import Path


def inspect(archive_path):
    with tarfile.open(archive_path) as archive, tempfile.TemporaryDirectory() as directory:
        names = {name.removeprefix("./"): name for name in archive.getnames()}
        for suffix in ("", "-journal", "-wal", "-shm"):
            name = "databases/locations.db" + suffix
            if name in names:
                member = archive.getmember(names[name])
                if not member.isfile():
                    raise ValueError("Database backup is not a regular file")
                with archive.extractfile(member) as source:
                    Path(directory, "locations.db" + suffix).write_bytes(source.read())
        owner = None
        prefs_name = "shared_prefs/baa_prefs.xml"
        if prefs_name in names:
            with archive.extractfile(names[prefs_name]) as source:
                preferences = ET.parse(source).getroot()
                owner = next((item.text for item in preferences if item.get("name") == "public_id"), None)
        if not Path(directory, "locations.db").is_file():
            raise ValueError("Database is missing from the backup")
        with closing(sqlite3.connect(Path(directory, "locations.db"))) as db:
            if db.execute("PRAGMA integrity_check").fetchone()[0] != "ok":
                raise ValueError("SQLite integrity check failed")
            version = db.execute("PRAGMA user_version").fetchone()[0]
            rows = db.execute("SELECT * FROM locations")
            columns = [column[0] for column in rows.description]
            posts = [dict(zip(columns, row)) for row in rows]
        invalid = 0
        missing_photos = 0
        mapping = []
        for post in posts:
            number = post.get("localPostNo")
            if version >= 15:
                try:
                    if str(uuid.UUID(number)) != number:
                        invalid += 1
                except (ValueError, TypeError, AttributeError):
                    invalid += 1
            photo = post.get("photoUri")
            if photo and photo.startswith("photos/") and "files/" + photo not in names:
                missing_photos += 1
            mapping.append({key: post.get(key) for key in
                            ("localPostNo", "legacyLocalPostNo", "ownerPublicId", "serverPostNo", "postNoSynced")})
            if version < 15:
                mapping[-1]["legacyLocalPostNo"] = post.get("id")
                mapping[-1]["serverPostNo"] = post.get("serverLocationId")
        pending = sum(not post.get("postNoSynced") for post in posts)
        current_pending = sum(not post.get("postNoSynced") and post.get("ownerPublicId") == owner
                              for post in posts) if owner else None
        return {"schemaVersion": version, "integrity": "ok", "postCount": len(posts),
                "invalidUuidCount": invalid, "uuidPendingTotal": pending,
                "currentAccountPresent": bool(owner), "uuidPendingCurrentAccount": current_pending,
                "missingPhotoCount": missing_photos, "mapping": mapping}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    report = inspect(args.archive)
    args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({key: value for key, value in report.items() if key != "mapping"}, indent=2))
    if report["invalidUuidCount"]:
        raise SystemExit("Invalid UUIDs found; do not continue")

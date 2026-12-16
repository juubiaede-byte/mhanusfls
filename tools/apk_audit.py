#!/usr/bin/env python3
"""Offline, read-only APK inventory and DEX string extractor.

Usage:
  python tools/apk_audit.py path/to/input.apk --out reports/apk-audit.json

Uses only Python's standard library. It does not execute the APK, contact its
servers, decrypt traffic, or attempt to bypass application protections.
"""
from __future__ import annotations
import argparse
import hashlib
import json
import re
import zipfile
from pathlib import Path


def read_uleb128(data: bytes, offset: int) -> tuple[int, int]:
    value = shift = 0
    while True:
        if offset >= len(data) or shift > 28:
            raise ValueError("Invalid ULEB128")
        byte = data[offset]
        offset += 1
        value |= (byte & 0x7F) << shift
        if not byte & 0x80:
            return value, offset
        shift += 7


def dex_strings(data: bytes) -> list[str]:
    if len(data) < 0x70 or not data.startswith(b"dex\n"):
        return []
    count = int.from_bytes(data[0x38:0x3C], "little")
    table = int.from_bytes(data[0x3C:0x40], "little")
    if count > 2_000_000 or table + count * 4 > len(data):
        raise ValueError("Invalid DEX string table")
    found = []
    for i in range(count):
        off = int.from_bytes(data[table + i * 4:table + i * 4 + 4], "little")
        if off >= len(data):
            continue
        _, pos = read_uleb128(data, off)  # UTF-16 length; byte scan below is adequate for ASCII tokens.
        end = data.find(b"\x00", pos)
        if end < 0:
            continue
        raw = data[pos:end]
        try:
            value = raw.decode("utf-8", errors="replace")
        except Exception:
            continue
        if value:
            found.append(value)
    return found


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--out", type=Path, default=Path("apk-audit.json"))
    args = parser.parse_args()
    apk = args.apk
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    dex_entries, native_entries, other_entries = [], [], []
    all_strings: set[str] = set()
    with zipfile.ZipFile(apk) as zf:
        for info in zf.infolist():
            name = info.filename
            if name.endswith(".dex"):
                dex_entries.append({"name": name, "size": info.file_size})
                all_strings.update(dex_strings(zf.read(name)))
            elif name.startswith("lib/") and name.endswith(".so"):
                native_entries.append({"name": name, "size": info.file_size})
            elif name in ("AndroidManifest.xml", "resources.arsc") or name.startswith("res/"):
                other_entries.append({"name": name, "size": info.file_size})
    urls = sorted(s for s in all_strings if re.match(r"(?i)^https?://", s))
    keywords = sorted(s for s in all_strings if re.search(
        r"(?i)(api_url|web_url|telegram_url|firebase|remote.?config|m3u8|extm3u|vlc|player|rootbeer|pcap)", s
    ))
    report = {
        "input": apk.name,
        "size_bytes": apk.stat().st_size,
        "sha256": digest,
        "dex_files": dex_entries,
        "native_libraries": native_entries,
        "resource_inventory_count": len(other_entries),
        "resource_inventory_sample": other_entries[:100],
        "http_urls_found_in_dex": urls,
        "keyword_strings_found_in_dex": keywords,
        "limitations": [
            "This is a static inventory, not Java/Kotlin decompilation.",
            "DEX strings can be unused, obsolete, dynamically assembled, or obfuscated.",
            "Absence of a string does not prove absence of a feature.",
            "No app code is executed and no network request is made."
        ]
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(report, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(json.dumps({k: report[k] for k in (
        "input", "size_bytes", "sha256", "dex_files", "native_libraries",
        "http_urls_found_in_dex", "keyword_strings_found_in_dex"
    )}, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()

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



def binary_xml_text_tree(data: bytes):
    # Decode the string pool and element/text events from compiled Android XML.
    if len(data) < 8 or int.from_bytes(data[:2], 'little') != 0x0003:
        return None
    strings, stack, root = [], [], None
    offset = 8
    def len8(pos):
        first = data[pos]; pos += 1
        if first & 0x80: return (((first & 0x7f) << 8) | data[pos]), pos + 1
        return first, pos
    while offset + 8 <= len(data):
        typ = int.from_bytes(data[offset:offset+2], 'little')
        hs = int.from_bytes(data[offset+2:offset+4], 'little')
        size = int.from_bytes(data[offset+4:offset+8], 'little')
        if size < 8 or offset + size > len(data): raise ValueError('Invalid binary XML chunk')
        if typ == 1:
            count = int.from_bytes(data[offset+8:offset+12], 'little')
            flags = int.from_bytes(data[offset+16:offset+20], 'little')
            start = int.from_bytes(data[offset+20:offset+24], 'little')
            if count > 100000 or hs + count*4 > size: raise ValueError('Invalid string pool')
            for i in range(count):
                rel = int.from_bytes(data[offset+hs+i*4:offset+hs+i*4+4], 'little')
                pos = offset + start + rel
                if flags & 0x100:
                    _, pos = len8(pos); n, pos = len8(pos)
                    value = data[pos:pos+n].decode('utf-8', 'replace')
                else:
                    n = int.from_bytes(data[pos:pos+2], 'little')
                    value = data[pos+2:pos+2+n*2].decode('utf-16le', 'replace')
                strings.append(value)
        elif typ == 0x0102:
            idx = int.from_bytes(data[offset+20:offset+24], 'little')
            if idx >= len(strings): raise ValueError('Invalid element name')
            node = {'tag': strings[idx], 'text': [], 'children': []}
            if stack: stack[-1]['children'].append(node)
            else: root = node
            stack.append(node)
        elif typ == 0x0104 and stack:
            idx = int.from_bytes(data[offset+16:offset+20], 'little')
            if idx < len(strings): stack[-1]['text'].append(strings[idx])
        elif typ == 0x0103 and stack:
            stack.pop()
        offset += size
    return root


def extract_defaults_map(apk):
    try: tree = binary_xml_text_tree(apk.read('res/xw.xml'))
    except KeyError: return {}
    if not tree or tree.get('tag') != 'defaultsMap': return {}
    result = {}
    for entry in tree.get('children', []):
        fields = {child['tag']: ''.join(child.get('text', [])) for child in entry.get('children', [])}
        if fields.get('key') and 'value' in fields: result[fields['key']] = fields['value']
    return result

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--out", type=Path, default=Path("apk-audit.json"))
    args = parser.parse_args()
    apk = args.apk
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    dex_entries, native_entries, other_entries = [], [], []
    all_strings: set[str] = set()
    default_config = {}
    with zipfile.ZipFile(apk) as zf:
        default_config = extract_defaults_map(zf)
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
        "compiled_resource_defaults_res_xw_xml": default_config,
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
        "http_urls_found_in_dex", "keyword_strings_found_in_dex", "compiled_resource_defaults_res_xw_xml"
    )}, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()

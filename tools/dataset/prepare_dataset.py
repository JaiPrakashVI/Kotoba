#!/usr/bin/env python3
"""
Kotoba Dataset Preprocessing Pipeline (Build-time only).

Downloads, validates, normalizes, and converts reputable open-licensed Japanese
educational datasets into compact Room-compatible JSON assets for offline bundling.

Sources:
- KANJIDIC2 via davidluzgouveia/kanji-data (MIT / CC BY-SA 4.0)
- JLPT Vocabulary (elzup/jlpt-word-list or jamsinclair/open-anki-jlpt-decks, CC BY-SA)
- KanjiVG (Ulrich Apel, CC BY-SA 3.0) — authentic 109x109 stroke paths & radicals

WaniKani fields are intentionally excluded.
"""

import argparse
import csv
import hashlib
import io
import json
import re
import sys
import unicodedata
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

SOURCES = {
    "kanji_data": "https://raw.githubusercontent.com/davidluzgouveia/kanji-data/master/kanji-jouyou.json",
    "vocab_n5": "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n5.csv",
    "vocab_n4": "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n4.csv",
    "vocab_n3": "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n3.csv",
    "kanjivg_zip": "https://github.com/KanjiVG/kanjivg/releases/download/r20250816/kanjivg-20250816-all.zip",
    "kanjivg_zip_fallback": "https://github.com/KanjiVG/kanjivg/releases/download/r20240807/kanjivg-20240807-all.zip",
    "kanjivg_zip_fallback2": "https://github.com/KanjiVG/kanjivg/archive/refs/heads/master.zip",
}

KANJI_RE = re.compile(r"[\u4e00-\u9fff\u3400-\u4dbf]")
TAG_NS = "{http://kanjivg.tagaini.net}"

# Basic Hepburn romanization for kana display/search
DIGRAPH_MAP = {
    "きゃ": "kya", "きゅ": "kyu", "きょ": "kyo",
    "しゃ": "sha", "しゅ": "shu", "しょ": "sho",
    "ちゃ": "cha", "ちゅ": "chu", "ちょ": "cho",
    "にゃ": "nya", "にゅ": "nyu", "にょ": "nyo",
    "ひゃ": "hya", "ひゅ": "hyu", "ひょ": "hyo",
    "みゃ": "mya", "みゅ": "myu", "みょ": "myo",
    "りゃ": "rya", "りゅ": "ryu", "りょ": "ryo",
    "ぎゃ": "gya", "ぎゅ": "gyu", "ぎょ": "gyo",
    "じゃ": "ja", "じゅ": "ju", "じょ": "jo",
    "びゃ": "bya", "びゅ": "byu", "びょ": "byo",
    "ぴゃ": "pya", "ぴゅ": "pyu", "ぴょ": "pyo",
}

KANA_MAP = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
    "か": "ka", "き": "ki", "く": "ku", "け": "ke", "こ": "ko",
    "さ": "sa", "し": "shi", "す": "su", "せ": "se", "そ": "so",
    "た": "ta", "ち": "chi", "つ": "tsu", "て": "te", "と": "to",
    "な": "na", "に": "ni", "ぬ": "nu", "ね": "ne", "の": "no",
    "は": "ha", "ひ": "hi", "ふ": "fu", "へ": "he", "ほ": "ho",
    "ま": "ma", "み": "mi", "む": "mu", "め": "me", "も": "mo",
    "や": "ya", "ゆ": "yu", "よ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "を": "o", "ん": "n",
    "が": "ga", "ぎ": "gi", "ぐ": "gu", "げ": "ge", "ご": "go",
    "ざ": "za", "じ": "ji", "ず": "zu", "ぜ": "ze", "ぞ": "zo",
    "だ": "da", "ぢ": "ji", "づ": "zu", "で": "de", "ど": "do",
    "ば": "ba", "び": "bi", "ぶ": "bu", "べ": "be", "ぼ": "bo",
    "ぱ": "pa", "ぴ": "pi", "ぷ": "pu", "ぺ": "pe", "ぽ": "po",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
    "ゃ": "ya", "ゅ": "yu", "ょ": "yo", "ー": "-",
}


def kata_to_hira(s: str) -> str:
    out = []
    for c in s:
        o = ord(c)
        if 0x30A1 <= o <= 0x30F6:
            out.append(chr(o - 0x60))
        else:
            out.append(c)
    return "".join(out)


def kana_to_romaji(s: str) -> str:
    h = kata_to_hira(s)
    res = []
    i = 0
    while i < len(h):
        c = h[i]
        if c == "っ" and i + 1 < len(h):
            nxt = DIGRAPH_MAP.get(h[i + 1:i + 3]) or KANA_MAP.get(h[i + 1], "")
            if nxt and nxt[0].isalpha():
                res.append(nxt[0])
            i += 1
            continue
        if i + 1 < len(h) and h[i:i + 2] in DIGRAPH_MAP:
            res.append(DIGRAPH_MAP[h[i:i + 2]])
            i += 2
            continue
        res.append(KANA_MAP.get(c, c))
        i += 1
    return "".join(res)


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def normalize_text(text: str) -> str:
    return unicodedata.normalize("NFC", text.strip())


def download(url: str, dest: Path, timeout: int = 60) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "KotobaDatasetBuilder/1.0"})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        data = resp.read()
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(data)
    return data


def build_kanji(cache_dir: Path, checksums: dict):
    path = cache_dir / "kanji-jouyou.json"
    data = path.read_bytes() if path.exists() else download(SOURCES["kanji_data"], path)
    checksums["kanji-jouyou.json"] = {
        "url": SOURCES["kanji_data"],
        "sha256": sha256_bytes(data),
        "bytes": len(data),
    }
    raw = json.loads(data.decode("utf-8"))
    kanji_rows = []
    seen = set()
    for ch, meta in raw.items():
        ch = normalize_text(ch)
        if not ch or ch in seen:
            continue
        jlpt_new = meta.get("jlpt_new")
        if jlpt_new not in (5, 4, 3):
            continue
        meanings = [normalize_text(m) for m in meta.get("meanings", []) if m.strip()]
        on = [normalize_text(r) for r in meta.get("readings_on", []) if r.strip()]
        kun = [normalize_text(r) for r in meta.get("readings_kun", []) if r.strip()]
        strokes = int(meta.get("strokes") or 0)
        if not meanings or strokes <= 0:
            continue
        seen.add(ch)
        code_hex = f"{ord(ch):05x}"
        kanji_rows.append({
            "id": f"k_{code_hex}",
            "character": ch,
            "meanings": meanings,
            "onyomi": on,
            "kunyomi": kun,
            "jlpt": f"N{jlpt_new}",
            "strokes": strokes,
            "radical": "",
            "components": [],
            "grade": meta.get("grade"),
            "freq": meta.get("freq"),
            "mnemonic": "",
            "source": "KANJIDIC2 via davidluzgouveia/kanji-data (MIT / CC BY-SA 4.0)",
        })
    level_order = {"N5": 0, "N4": 1, "N3": 2}
    kanji_rows.sort(key=lambda r: (level_order.get(r["jlpt"], 9), r["freq"] if r["freq"] else 99999, r["strokes"]))
    return kanji_rows


def build_vocab(cache_dir: Path, checksums: dict):
    vocab_rows = []
    seen_keys = set()
    for level in ("N5", "N4", "N3"):
        key = f"vocab_{level.lower()}"
        url = SOURCES[key]
        path = cache_dir / f"vocab_{level.lower()}.csv"
        try:
            data = path.read_bytes() if path.exists() else download(url, path)
        except Exception as e:
            print(f"Warning: could not fetch {url}: {e}", file=sys.stderr)
            continue
        checksums[path.name] = {
            "url": url,
            "sha256": sha256_bytes(data),
            "bytes": len(data),
        }
        text = data.decode("utf-8-sig")
        reader = csv.DictReader(io.StringIO(text))
        for idx, row in enumerate(reader):
            expr = normalize_text(row.get("expression", "") or row.get("word", "") or row.get("kanji", ""))
            reading = normalize_text(row.get("reading", "") or row.get("kana", "") or expr)
            meaning = normalize_text(row.get("meaning", "") or row.get("english", ""))
            if not expr or not meaning:
                continue
            if not reading:
                reading = expr
            dedup = (expr, reading)
            if dedup in seen_keys:
                continue
            seen_keys.add(dedup)
            related = list(dict.fromkeys(KANJI_RE.findall(expr)))
            tags = normalize_text(row.get("tags", ""))
            pos = ""
            if tags:
                clean_tags = [t for t in tags.split() if not t.startswith("JLPT") and t != "Intermediate_Japanese"]
                pos = ", ".join(clean_tags[:3])
            meanings = [m.strip() for m in re.split(r"[;,]", meaning) if m.strip()]
            if not meanings:
                meanings = [meaning]
            vid = f"v_{level.lower()}_{idx:04d}"
            vocab_rows.append({
                "id": vid,
                "word": expr,
                "reading": reading,
                "romaji": kana_to_romaji(reading),
                "meanings": meanings,
                "pos": pos,
                "jlpt": level,
                "kanji": related,
                "source": "open-anki-jlpt-decks (CC BY-SA 4.0 / JMdict)",
            })
    return vocab_rows


def parse_kanjivg_svg(svg_bytes: bytes):
    root = ET.fromstring(svg_bytes)
    strokes = []
    components = set()
    radical = ""
    for g in root.iter():
        if g.tag.endswith("g"):
            el = g.attrib.get(f"{TAG_NS}element", "")
            rad_attr = g.attrib.get(f"{TAG_NS}radical", "")
            if rad_attr == "general" and el and not radical:
                radical = el
            elif el and len(el) == 1:
                components.add(el)
        elif g.tag.endswith("path"):
            d = g.attrib.get("d", "").strip()
            pid = g.attrib.get("id", "")
            if d:
                strokes.append({"d": d, "id": pid})
    return strokes, radical, list(components)


def build_strokes_and_metadata(cache_dir: Path, kanji_rows: list, checksums: dict):
    zip_path = cache_dir / "kanjivg.zip"
    if not zip_path.exists():
        downloaded = False
        for key in ("kanjivg_zip", "kanjivg_zip_fallback", "kanjivg_zip_fallback2"):
            try:
                print(f"Downloading KanjiVG from {SOURCES[key]}...")
                download(SOURCES[key], zip_path, timeout=90)
                checksums["kanjivg.zip"] = {
                    "url": SOURCES[key],
                    "sha256": sha256_bytes(zip_path.read_bytes()),
                    "bytes": zip_path.stat().st_size,
                }
                downloaded = True
                break
            except Exception as e:
                print(f"Failed {SOURCES[key]}: {e}", file=sys.stderr)
        if not downloaded:
            print("Warning: KanjiVG unavailable; skipping stroke import.", file=sys.stderr)
            return {}

    target_codes = {f"{ord(k['character']):05x}": k for k in kanji_rows}
    # Also include basic hiragana/katakana stroke paths if present in KanjiVG
    kana_chars = list(
        "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをん"
        "アイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワヲン"
    )
    kana_codes = {f"{ord(ch):05x}": ch for ch in kana_chars}

    stroke_map = {}
    with zipfile.ZipFile(zip_path, "r") as zf:
        for name in zf.namelist():
            if not name.endswith(".svg"):
                continue
            base = Path(name).stem
            if base in target_codes or base in kana_codes:
                try:
                    svg_bytes = zf.read(name)
                    strokes, radical, components = parse_kanjivg_svg(svg_bytes)
                    if not strokes:
                        continue
                    char_id = f"k_{base}" if base in target_codes else f"kana_{base}"
                    stroke_map[char_id] = [s["d"] for s in strokes]
                    if base in target_codes:
                        k = target_codes[base]
                        if radical and not k["radical"]:
                            k["radical"] = radical
                        comp_filtered = [c for c in components if c != k["character"]]
                        k["components"] = comp_filtered[:8]
                except Exception as e:
                    print(f"SVG parse error {name}: {e}", file=sys.stderr)
    return stroke_map


def validate_and_report(kanji_rows: list, vocab_rows: list, stroke_map: dict, out_dir: Path, checksums: dict):
    counts_k = {"N5": 0, "N4": 0, "N3": 0, "N2": 0, "N1": 0}
    for k in kanji_rows:
        counts_k[k["jlpt"]] = counts_k.get(k["jlpt"], 0) + 1
    counts_v = {"N5": 0, "N4": 0, "N3": 0, "N2": 0, "N1": 0}
    for v in vocab_rows:
        counts_v[v["jlpt"]] = counts_v.get(v["jlpt"], 0) + 1

    report = {
        "kanji_total": len(kanji_rows),
        "kanji_by_level": counts_k,
        "vocab_total": len(vocab_rows),
        "vocab_by_level": counts_v,
        "stroke_sets_total": len(stroke_map),
        "kanji_with_strokes": sum(1 for k in kanji_rows if k["id"] in stroke_map),
        "checksums": checksums,
        "disclaimer": (
            "JLPT no longer publishes exhaustive official kanji/vocabulary lists. "
            "Level assignments are commonly accepted study classifications."
        ),
    }
    (out_dir / "dataset_report.json").write_text(
        json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(json.dumps(report, indent=2))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--cache", default="tools/dataset/cache")
    parser.add_argument("--out", default="app/src/main/assets/data")
    args = parser.parse_args()

    cache_dir = Path(args.cache)
    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)
    checksums = {}

    kanji_rows = build_kanji(cache_dir, checksums)
    vocab_rows = build_vocab(cache_dir, checksums)
    stroke_map = build_strokes_and_metadata(cache_dir, kanji_rows, checksums)

    (out_dir / "kanji_seed.json").write_text(
        json.dumps(kanji_rows, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    (out_dir / "vocab_seed.json").write_text(
        json.dumps(vocab_rows, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    (out_dir / "strokes_seed.json").write_text(
        json.dumps(stroke_map, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    validate_and_report(kanji_rows, vocab_rows, stroke_map, out_dir, checksums)


if __name__ == "__main__":
    main()

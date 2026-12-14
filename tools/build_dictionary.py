#!/usr/bin/env python3
"""Download openly licensed dictionary data and build assets/dict.db.gz.

Sources (see data/licenses and the generated NOTICE):
  CC-CEDICT (zh-en)     CC BY-SA 4.0
  CFDICT (zh-fr)        CC BY-SA 3.0
  Tatoeba sentences     CC BY 2.0 FR

English-French headwords are single-word Tatoeba pairs, not a separate
copyrighted bilingual dictionary. French conjugation tables are generated
by the app, not copied from Wiktionary.
"""

from __future__ import annotations

import gzip
import hashlib
import io
import re
import sqlite3
import tarfile
import bz2
import unicodedata
import urllib.request
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CACHE = ROOT / "tools" / "cache"
ASSETS = ROOT / "app" / "src" / "main" / "assets"
LICENSES = ROOT / "data" / "licenses"
UA = "cijing-dictionary-build/1.0 (offline dictionary; educational)"
DB_VERSION = "1"

CEDICT_URL = "https://www.mdbg.net/chinese/export/cedict/cedict_1_0_ts_utf-8_mdbg.txt.gz"
CFDICT_URL = "https://chine.in/assets/cfdict/cfdict.u8"
CMN_URL = "https://downloads.tatoeba.org/exports/per_language/cmn/cmn_sentences.tsv.bz2"
ENG_URL = "https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2"
FRA_URL = "https://downloads.tatoeba.org/exports/per_language/fra/fra_sentences.tsv.bz2"
LINKS_URL = "https://downloads.tatoeba.org/exports/links.tar.bz2"

LINE_RE = re.compile(r"^(\S+)\s+(\S+)\s+\[([^\]]*)\]\s+/(.*)/\s*$")
WORD_RE = re.compile(r"^[A-Za-zÀ-ÖØ-öø-ÿŒœÆæ][A-Za-zÀ-ÖØ-öø-ÿŒœÆæ'-]{1,23}$")
EDGE_PUNCT = " \t\"'“”«».,;:!?()[]…—¿¡"
INF_RE = re.compile(r"^(?:se |s')?([A-Za-zÀ-ÖØ-öø-ÿŒœÆæ'-]{3,})$", re.IGNORECASE)

TONE = {
    "a": "āáǎàa",
    "e": "ēéěèe",
    "i": "īíǐìi",
    "o": "ōóǒòo",
    "u": "ūúǔùu",
    "ü": "ǖǘǚǜü",
}

SEED_VERBS = """
être avoir aller faire dire pouvoir vouloir savoir voir venir tenir prendre mettre
devoir falloir pleuvoir boire croire écrire lire suivre vivre ouvrir offrir couvrir
souffrir partir sortir dormir mentir sentir servir courir mourir cueillir accueillir
envoyer renvoyer manger commencer appeler jeter acheter lever préférer espérer céder
régler payer essayer nettoyer appuyer parler finir choisir réussir vendre attendre
entendre rendre perdre répondre descendre monter entrer rentrer arriver rester
retourner tomber passer devenir revenir prévenir appartenir obtenir comprendre
apprendre reprendre permettre promettre mettre admettre conduire produire traduire
construire détruire cuire joindre craindre peindre atteindre éteindre connaître
reconnaître paraître apparaître disparaître naître renaître plaire taire rire sourire
conclure vaincre convaincre battre combattre résoudre asseoir voir revoir prévoir
recevoir apercevoir décevoir valoir pouvoir savoir vouloir aller faire être avoir
s'appeler se lever se coucher s'asseoir se souvenir s'habiller se promener
acheter racheter geler peler modeler harceler jeter projeter épeler renouveler
protéger célébrer considérer révéler créer étudier travailler aimer donner trouver
demander jouer porter utiliser regarder écouter entendre penser croire sembler
devenir paraître tenir venir tenir retenir soutenir habiter vivre mourir naître
commencer manger changer voyager partager téléphoner répéter répéter espérer
""".split()


def download(url: str, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists() and dest.stat().st_size > 0:
        print(f"cache {dest.name}")
        return
    print(f"GET {url}")
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=180) as response, dest.open("wb") as out:
        while True:
            chunk = response.read(1 << 20)
            if not chunk:
                break
            out.write(chunk)
    print(f"saved {dest.name} {dest.stat().st_size}")


def fold_latin(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", "", fold_gloss(text))


def fold_gloss(text: str) -> str:
    text = text.lower().replace("œ", "oe").replace("æ", "ae")
    text = unicodedata.normalize("NFD", text)
    text = "".join(ch for ch in text if unicodedata.category(ch) != "Mn")
    text = re.sub(r"[^a-z0-9\s]+", " ", text)
    return re.sub(r"\s+", " ", text).strip()


def apply_tone(body: str, tone: int) -> str:
    if tone not in (1, 2, 3, 4):
        return body
    chars = list(body)
    if "a" in chars:
        index = chars.index("a")
    elif "e" in chars:
        index = chars.index("e")
    elif "ou" in body:
        index = body.index("o")
    else:
        index = next((i for i in range(len(chars) - 1, -1, -1) if chars[i] in "aeiouü"), -1)
    if index < 0:
        return body
    chars[index] = TONE[chars[index]][tone - 1]
    return "".join(chars)


def pinyin_fields(pinyin: str) -> tuple[str, str | None, str | None, str | None]:
    display, plain_parts, num_parts, initials = [], [], [], []
    for raw in pinyin.split():
        cap = raw[:1].isupper()
        token = raw.lower().replace("u:", "ü").replace("v", "ü")
        match = re.fullmatch(r"([a-zü]+)([1-5])?", token)
        if not match:
            continue
        body, tone_s = match.group(1), match.group(2)
        tone = int(tone_s) if tone_s else 5
        plain_body = body.replace("ü", "v")
        plain_parts.append(plain_body)
        num_parts.append(plain_body + str(tone))
        initials.append(plain_body[0])
        shown = apply_tone(body, tone)
        if cap and shown:
            shown = shown[0].upper() + shown[1:]
        display.append(shown)
    plain = "".join(plain_parts) or None
    numbered = "".join(num_parts) or None
    ini = "".join(initials)
    if len(ini) < 2:
        ini = None
    return " ".join(display), plain, numbered, ini


def gloss_of(raw: str) -> str:
    parts = [part.strip() for part in raw.split("/") if part.strip()]
    return "\n".join(parts)


def read_dict(path: Path, gzipped: bool) -> list[tuple[str, str, str, str]]:
    opener = gzip.open if gzipped else open
    rows = []
    with opener(path, "rt", encoding="utf-8", errors="replace") as handle:
        for line in handle:
            if not line or line.startswith("#"):
                continue
            match = LINE_RE.match(line.rstrip("\n"))
            if not match:
                continue
            trad, simp, pinyin, gloss = match.groups()
            gloss = gloss_of(gloss)
            if not simp or not gloss:
                continue
            rows.append((trad, simp, pinyin.strip(), gloss))
    return rows


def load_sentences(path: Path) -> dict[int, str]:
    out = {}
    with bz2.open(path, "rt", encoding="utf-8", errors="replace") as handle:
        for line in handle:
            a, _, rest = line.partition("\t")
            _, _, text = rest.partition("\t")
            text = text.strip()
            if text:
                out[int(a)] = text
    return out


def load_ids(path: Path) -> set[int]:
    ids = set()
    with bz2.open(path, "rt", encoding="utf-8", errors="replace") as handle:
        for line in handle:
            head, _, _ = line.partition("\t")
            if head.isdigit():
                ids.add(int(head))
    return ids


def iter_links(path: Path):
    with tarfile.open(path, "r:bz2") as archive:
        member = archive.extractfile("links.csv")
        if member is None:
            raise SystemExit("links.csv missing from Tatoeba archive")
        for raw in io.TextIOWrapper(member, encoding="utf-8", errors="replace"):
            a, sep, b = raw.partition("\t")
            if sep and a.strip().isdigit() and b.strip().isdigit():
                yield int(a), int(b.strip())


def han_count(text: str) -> int:
    return sum(1 for ch in text if "\u3400" <= ch <= "\u9fff")


def good_zh(text: str) -> bool:
    count = han_count(text)
    return 2 <= count <= 28 and len(text) <= 42 and "http" not in text and "@" not in text


def good_lat(text: str) -> bool:
    return 2 <= len(text) <= 120 and "http" not in text and "@" not in text


def is_infinitive(token: str) -> bool:
    token = token.strip().lower().replace("’", "'")
    match = INF_RE.match(token)
    if not match:
        return False
    base = match.group(1)
    return base.endswith(("er", "ir", "re", "oir", "être")) and len(base) > 3


def save_headers() -> None:
    LICENSES.mkdir(parents=True, exist_ok=True)
    with gzip.open(CACHE / "cedict.txt.gz", "rt", encoding="utf-8") as handle:
        head = [next(handle) for _ in range(30)]
    (LICENSES / "cedict-header.txt").write_text("".join(head), encoding="utf-8")
    lines = (CACHE / "cfdict.u8").read_text(encoding="utf-8", errors="replace").splitlines(True)
    (LICENSES / "cfdict-header.txt").write_text("".join(lines[:40]), encoding="utf-8")


def write_notice(counts: dict[str, int]) -> None:
    text = f"""Lemme 词典数据说明
Lemme dictionary data notice
reverse.tsv: searchable single-word senses derived from CC-CEDICT and CFDICT under the respective terms below.

本应用内的词典数据库是对下列公开许可作品的改编汇编（结构化、检索键、例句节选）。
The bundled database is an adapted compilation of the works below (schema, search keys, and a short-sentence subset).

1. CC-CEDICT
   中文-英语。Chinese-English.
   作者 / Authors: CC-CEDICT editors, published by MDBG. Project founded by Paul Andrew Denisowski.
   许可 / License: Creative Commons Attribution-ShareAlike 4.0 International
   https://creativecommons.org/licenses/by-sa/4.0/
   来源 / Source: https://www.mdbg.net/chinese/dictionary?page=cc-cedict
   条目 / Entries: {counts.get("cedict", 0)}
   改动 / Changes: converted to SQLite; added toneless pinyin, initials, and full-text index; senses stored as separate lines.

2. CFDICT
   中文-法语。Chinese-French.
   作者 / Authors: David Houstin and CFDICT contributors, Chine Informations.
   许可 / License: Creative Commons Attribution-ShareAlike 3.0 Unported
   https://creativecommons.org/licenses/by-sa/3.0/
   来源 / Source: https://chine.in/mandarin/dictionnaire/CFDICT/
   版本 / Edition: 14 December 2024
   条目 / Entries: {counts.get("cfdict", 0)}
   改动 / Changes: same structural conversion as CC-CEDICT. No French definitions were rewritten.

3. Tatoeba
   例句，以及由单词对齐句对抽出的英-法词条。
   Example sentences, plus English-French headwords taken from single-word sentence pairs.
   作者 / Authors: Tatoeba contributors.
   许可 / License: Creative Commons Attribution 2.0 France (CC BY 2.0 FR)
   https://creativecommons.org/licenses/by/2.0/fr/
   https://tatoeba.org/en/terms_of_use
   例句 / Example rows: {counts.get("examples", 0)}
   英法词条 / EN-FR entries: {counts.get("enfr", 0)}
   改动 / Changes: only short sentences were kept, at most two per headword. Tatoeba text is stored unmodified.

法语变位表由应用内的语法规则生成，不是从 Wiktionary 或 Bescherelle 复制的词表。
French conjugation tables are generated by grammar rules in the app. They are not a copy of Wiktionary or Bescherelle.

聚合数据库中，各部分仍适用其原来的许可。CC BY-SA 内容的改编继续以 CC BY-SA 提供；Tatoeba 句子仍为 CC BY 2.0 FR。
Each part of the compilation keeps its original license. Adaptations of the CC BY-SA dictionaries stay under CC BY-SA. Tatoeba sentences remain CC BY 2.0 FR.

应用源代码与词典数据分开授权。见仓库根目录 LICENSE。
Application source code is licensed separately from the dictionary data. See LICENSE at the repository root.
"""
    text += '\nLemme lex.db — 词头、释义、读音、词形和例句经筛选、重排、合并及规范化，改编数据依 CC BY-SA 4.0 发布。\nhttps://creativecommons.org/licenses/by-sa/4.0/\n中文维基词典贡献者，按词头查阅 https://zh.wiktionary.org/wiki/ ，Kaikki.org / Tatu Ylonen, Wiktextract: Wiktionary as Machine-Readable Structured Data (LREC 2022). https://kaikki.org/zhwiktionary/\nFreeDict + WikDict (Karl Bartel, Wiktionary contributors), eng-zho / fra-zho 2026.12.07 https://freedict.org/downloads/\nOuimot 2026-11-17-r9 (含 AI 辅助编写的例句和释义) https://ouimot.9nal.xyz/licenses\n来源、快照 SHA256 和处理脚本：tools/lexicon-sources.json、tools/lexicon.py；Lemme 补充条目见 tools/editorial.json。\n'
    (ASSETS / "NOTICE.txt").write_text(text, encoding="utf-8")
    (LICENSES / "NOTICE.txt").write_text(text, encoding="utf-8")


def build() -> None:
    CACHE.mkdir(parents=True, exist_ok=True)
    ASSETS.mkdir(parents=True, exist_ok=True)
    download(CEDICT_URL, CACHE / "cedict.txt.gz")
    download(CFDICT_URL, CACHE / "cfdict.u8")
    download(CMN_URL, CACHE / "cmn_sentences.tsv.bz2")
    download(ENG_URL, CACHE / "eng_sentences.tsv.bz2")
    download(FRA_URL, CACHE / "fra_sentences.tsv.bz2")
    download(LINKS_URL, CACHE / "links.tar.bz2")
    save_headers()

    print("parsing dictionaries")
    cedict = read_dict(CACHE / "cedict.txt.gz", True)
    cfdict = read_dict(CACHE / "cfdict.u8", False)
    print(f"cedict {len(cedict)} cfdict {len(cfdict)}")

    print("loading sentences")
    cmn = load_sentences(CACHE / "cmn_sentences.tsv.bz2")
    fra = load_sentences(CACHE / "fra_sentences.tsv.bz2")
    eng_ids = load_ids(CACHE / "eng_sentences.tsv.bz2")
    print(f"cmn {len(cmn)} fra {len(fra)} eng ids {len(eng_ids)}")

    cmn_ids = set(cmn)
    fra_ids = set(fra)
    pair_ids: set[tuple[int, int]] = set()
    cmn_eng: list[tuple[int, int]] = []
    fra_eng: list[tuple[int, int]] = []
    cmn_fra: list[tuple[int, int]] = []
    needed_eng: set[int] = set()

    def kind(i: int) -> str | None:
        if i in cmn_ids:
            return "cmn"
        if i in fra_ids:
            return "fra"
        if i in eng_ids:
            return "eng"
        return None

    print("scanning links")
    seen_links = 0
    for left, right in iter_links(CACHE / "links.tar.bz2"):
        seen_links += 1
        if seen_links % 5_000_000 == 0:
            print(f"  links {seen_links}")
        key = (left, right) if left < right else (right, left)
        if key in pair_ids:
            continue
        ka, kb = kind(left), kind(right)
        if not ka or not kb or ka == kb:
            continue
        pair_ids.add(key)
        pair = {ka: left, kb: right}
        if "cmn" in pair and "eng" in pair:
            cmn_eng.append((pair["cmn"], pair["eng"]))
            needed_eng.add(pair["eng"])
        elif "fra" in pair and "eng" in pair:
            fra_eng.append((pair["fra"], pair["eng"]))
            needed_eng.add(pair["eng"])
        elif "cmn" in pair and "fra" in pair:
            cmn_fra.append((pair["cmn"], pair["fra"]))
    print(f"pairs cmn-eng {len(cmn_eng)} fra-eng {len(fra_eng)} cmn-fra {len(cmn_fra)}")

    print("loading english sentences used by pairs")
    eng: dict[int, str] = {}
    with bz2.open(CACHE / "eng_sentences.tsv.bz2", "rt", encoding="utf-8", errors="replace") as handle:
        for line in handle:
            head, _, rest = line.partition("\t")
            if not head.isdigit():
                continue
            sid = int(head)
            if sid not in needed_eng:
                continue
            text = rest.partition("\t")[2].strip()
            if text:
                eng[sid] = text
    print(f"eng texts {len(eng)}")

    db_path = CACHE / "dict.db"
    if db_path.exists():
        db_path.unlink()
    con = sqlite3.connect(db_path)
    con.execute("PRAGMA page_size=4096")
    con.execute("PRAGMA journal_mode=OFF")
    con.execute("PRAGMA synchronous=OFF")
    con.execute("PRAGMA temp_store=MEMORY")
    con.executescript(
        """
        CREATE TABLE meta(k TEXT PRIMARY KEY, v TEXT);
        CREATE TABLE entries(
          id INTEGER PRIMARY KEY,
          src INTEGER NOT NULL,
          simp TEXT NOT NULL,
          trad TEXT,
          pinyin TEXT,
          pinyin_num TEXT,
          plain TEXT,
          initials TEXT,
          gloss TEXT NOT NULL
        );
        CREATE TABLE examples(
          entry_id INTEGER NOT NULL,
          a TEXT NOT NULL,
          b TEXT NOT NULL
        );
        """
    )

    def add_rows(src: int, rows: list[tuple], verb_counts: dict[str, int]) -> tuple[int, dict[str, list[int]]]:
        payload = []
        heads: dict[str, list[int]] = defaultdict(list)
        start = con.execute("SELECT COALESCE(MAX(id),0) FROM entries").fetchone()[0]
        next_id = start
        for trad, simp, pinyin, gloss in rows:
            next_id += 1
            display, plain, numbered, initials = pinyin_fields(pinyin)
            trad_store = trad if trad and trad != simp else None
            payload.append((next_id, src, simp, trad_store, display or None, numbered, plain, initials, gloss))
            if 2 <= len(simp) <= 8:
                heads[simp].append(next_id)
            if trad_store and 2 <= len(trad_store) <= 8:
                heads[trad_store].append(next_id)
            if src == 2:
                for sense in gloss.split("\n"):
                    token = sense.strip()
                    if is_infinitive(token) and " " not in token.strip()[2:]:
                        verb_counts[token.strip().lower().replace("’", "'")] += 1
        con.executemany("INSERT INTO entries VALUES (?,?,?,?,?,?,?,?,?)", payload)
        return len(payload), heads

    verb_counts: dict[str, int] = defaultdict(int)
    n1, heads = add_rows(1, cedict, verb_counts)
    n2, heads2 = add_rows(2, cfdict, verb_counts)
    for key, ids in heads2.items():
        heads[key].extend(ids)
    print(f"inserted zh entries {n1 + n2}")

    # English-French single-word pairs.
    pair_counts: dict[tuple[str, str], int] = defaultdict(int)
    surfaces: dict[tuple[str, str], tuple[str, str]] = {}

    def short_phrase(text: str) -> str:
        text = " ".join(text.strip().strip(EDGE_PUNCT).split())
        if not text or any(ch.isdigit() for ch in text) or len(text) > 42:
            return ""
        words = text.split(" ")
        if not 1 <= len(words) <= 3:
            return ""
        if not all(WORD_RE.match(word.strip(EDGE_PUNCT)) for word in words):
            return ""
        return text

    def consider(en: str, fr: str) -> None:
        en, fr = short_phrase(en), short_phrase(fr)
        if not en or not fr:
            return
        if fold_latin(en) == fold_latin(fr):
            return
        key = (fold_latin(en), fold_latin(fr))
        if not key[0] or not key[1]:
            return
        pair_counts[key] += 1
        surfaces.setdefault(key, (en, fr))

    for fid, eid in fra_eng:
        fr, en = fra.get(fid), eng.get(eid)
        if fr and en and good_lat(fr) and good_lat(en):
            consider(en, fr)
    print(f"short pairs {len(pair_counts)}")
    min_count = 2 if len(pair_counts) > 12000 else 1
    grouped_en: dict[str, list[tuple[int, str, str]]] = defaultdict(list)
    grouped_fr: dict[str, list[tuple[int, str, str]]] = defaultdict(list)
    for key, count in pair_counts.items():
        if count < min_count:
            continue
        en_s, fr_s = surfaces[key]
        grouped_en[key[0]].append((count, en_s, fr_s))
        grouped_fr[key[1]].append((count, fr_s, en_s))

    def gloss_from(items: list[tuple[int, str, str]], side: int) -> tuple[str, str]:
        items.sort(reverse=True)
        head = items[0][side]
        senses = []
        seen = set()
        for _, en_s, fr_s in items[:4]:
            text = fr_s if side == 1 else en_s
            marker = text.lower()
            if marker not in seen:
                seen.add(marker)
                senses.append(text)
        return head, "\n".join(senses)

    enfr_rows = []
    next_id = con.execute("SELECT COALESCE(MAX(id),0) FROM entries").fetchone()[0]
    latin_heads: dict[str, list[int]] = defaultdict(list)

    def push_latin(src: int, groups: dict, head_side: int) -> int:
        nonlocal next_id
        made = 0
        batch = []
        keys = sorted(groups, key=lambda key: -max(item[0] for item in groups[key]))[:8000]
        for key in keys:
            head, gloss = gloss_from(groups[key], head_side)
            next_id += 1
            plain = fold_latin(head)
            batch.append((next_id, src, head, None, None, None, plain, None, gloss))
            latin_heads[head.lower()].append(next_id)
            if plain and plain != head.lower():
                latin_heads[plain].append(next_id)
            if src == 4:
                token = head.strip().lower().replace("’", "'")
                if is_infinitive(token):
                    verb_counts[token] += 1
            made += 1
        con.executemany("INSERT INTO entries VALUES (?,?,?,?,?,?,?,?,?)", batch)
        return made

    n3 = push_latin(3, grouped_en, 1)
    n4 = push_latin(4, grouped_fr, 1)
    print(f"enfr {n3} fren {n4} min_count {min_count}")

    print("indexing")
    con.executescript(
        """
        CREATE INDEX ix_simp ON entries(simp);
        CREATE INDEX ix_trad ON entries(trad);
        CREATE INDEX ix_plain ON entries(plain);
        CREATE INDEX ix_num ON entries(pinyin_num);
        CREATE INDEX ix_ini ON entries(initials);
        """
    )

    examples: list[tuple[int, str, str]] = []
    buckets: dict[int, list[tuple[int, str, str]]] = {}

    def offer(entry_id: int, a: str, b: str) -> None:
        size = len(a) + len(b)
        bucket = buckets.get(entry_id)
        if bucket is None:
            buckets[entry_id] = [(size, a, b)]
            return
        if any(item[1] == a and item[2] == b for item in bucket):
            return
        bucket.append((size, a, b))
        bucket.sort()
        del bucket[2:]

    def scan_zh(text: str, other: str) -> None:
        if not good_zh(text) or not good_lat(other):
            return
        n = len(text)
        seen_local = set()
        for i in range(n):
            for length in range(min(6, n - i), 1, -1):
                word = text[i : i + length]
                ids = heads.get(word)
                if not ids or word in seen_local:
                    continue
                seen_local.add(word)
                for entry_id in ids[:8]:
                    offer(entry_id, text, other)
                break

    def scan_lat(text: str, other: str, other_ok) -> None:
        if not good_lat(text) or not other_ok(other):
            return
        for token in re.findall(r"[A-Za-zÀ-ÖØ-öø-ÿŒœÆæ'-]+", text):
            ids = latin_heads.get(token.lower())
            if not ids:
                continue
            for entry_id in ids[:6]:
                offer(entry_id, text, other)

    print("linking examples")
    for cid, eid in cmn_eng:
        zh, en = cmn.get(cid), eng.get(eid)
        if zh and en:
            scan_zh(zh, en)
    for cid, fid in cmn_fra:
        zh, fr = cmn.get(cid), fra.get(fid)
        if zh and fr:
            scan_zh(zh, fr)
    for fid, eid in fra_eng:
        fr, en = fra.get(fid), eng.get(eid)
        if fr and en:
            scan_lat(fr, en, good_lat)
            scan_lat(en, fr, good_lat)
    for entry_id, bucket in buckets.items():
        for _, a, b in bucket:
            examples.append((entry_id, a, b))
    con.executemany("INSERT INTO examples(entry_id, a, b) VALUES (?,?,?)", examples)
    con.execute("CREATE INDEX ix_ex ON examples(entry_id)")
    print(f"examples {len(examples)}")

    print("building fts")
    con.execute("CREATE VIRTUAL TABLE gloss_fold USING fts4(gloss, tokenize=unicode61)")
    fold_rows = []
    for row_id, gloss in con.execute("SELECT id, gloss FROM entries"):
        folded = fold_gloss(gloss)
        if folded:
            fold_rows.append((row_id, folded))
    con.executemany("INSERT INTO gloss_fold(rowid, gloss) VALUES (?,?)", fold_rows)

    verbs = []
    seen_verbs = set()
    for verb in SEED_VERBS:
        verb = verb.strip().lower().replace("’", "'")
        if verb and verb not in seen_verbs:
            seen_verbs.add(verb)
            verbs.append(verb)
    ranked = sorted(verb_counts.items(), key=lambda item: (-item[1], item[0]))
    for verb, _count in ranked:
        if len(verbs) >= 4500:
            break
        if verb not in seen_verbs:
            seen_verbs.add(verb)
            verbs.append(verb)
    (ASSETS / "verbs.txt").write_text("\n".join(verbs) + "\n", encoding="utf-8")
    print(f"verbs {len(verbs)}")

    counts = {
        "cedict": n1,
        "cfdict": n2,
        "enfr": n3 + n4,
        "examples": len(examples),
    }
    for key, value in counts.items():
        con.execute("INSERT INTO meta VALUES (?,?)", (key, str(value)))
    con.execute("INSERT INTO meta VALUES ('version', ?)", (DB_VERSION,))
    sample = con.execute(
        "SELECT pinyin, plain, initials FROM entries WHERE simp='中国' AND src=1 LIMIT 1"
    ).fetchone()
    print("sample 中国", sample)
    if not sample or sample[1] != "zhongguo" or sample[2] != "zg":
        raise SystemExit(f"pinyin check failed: {sample}")
    fts_hit = con.execute(
        "SELECT rowid FROM gloss_fold WHERE gloss MATCH 'china*' LIMIT 1"
    ).fetchone()
    print("fts china", fts_hit)
    if not fts_hit:
        raise SystemExit("fts check failed")
    con.execute("ANALYZE")
    con.commit()
    con.execute("VACUUM")
    con.close()

    raw_size = db_path.stat().st_size
    gz_path = ASSETS / "dict.db.gz"
    with db_path.open("rb") as src, gzip.open(gz_path, "wb", compresslevel=9) as dst:
        while True:
            chunk = src.read(1 << 20)
            if not chunk:
                break
            dst.write(chunk)
    (ASSETS / "dict.version").write_text(DB_VERSION + "\n", encoding="utf-8")
    import reverse
    reverse.build()
    write_notice(counts)
    digest = hashlib.sha256(gz_path.read_bytes()).hexdigest()
    print(f"db bytes {raw_size}")
    print(f"gz bytes {gz_path.stat().st_size}")
    print(f"sha256 {digest}")
    print(f"entries cedict={n1} cfdict={n2} enfr={n3 + n4} examples={len(examples)}")


if __name__ == "__main__":
    build()

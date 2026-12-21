"""Lossless text representation for synthetic AI Plan catalog experiments."""

import argparse
from collections import Counter
from copy import deepcopy
from datetime import date, timedelta
import json
from pathlib import Path
import re


GROUPS = ("muscle", "badminton", "physicalQuality", "core", "recording")
VERSION = "profile-index-v1"
COLUMNS = "profile-columns-v2"
DECIMAL = "profile-decimal-v2"
TEXT = "profile-text-v3"
TIMELINE = "profile-timeline-v4"
VERSIONS = (VERSION, COLUMNS, DECIMAL, TEXT, TIMELINE)
ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
DECIMAL_DIGITS = "0123456789"
GUIDE = (
    f"\nCatalog encoding {VERSION}: use catalog.columns. The last five fields reference zero-based "
    "profiles in catalog.tables of the same field name. Within muscle profiles, only muscleGroup, role and "
    "status (or verificationStatus) indices refer to that table's symbols; coefficient is an original number. In the other four "
    "profile tables, integer indices refer to that table's symbols. Keep booleans, null and empty lists "
    "distinct. A missing relation does not establish a measured absence. Badminton level coefficients "
    "are in badmintonTransferCoefficients. A profile is shared metadata; each row remains a distinct exercise. "
    "Use its first field (stableKey or request alias), never a profile or symbol index, as the exercise identifier."
)
COLUMN_GUIDE = (
    "\nCatalog uses literal [stableKey, exerciseName] rows. For each field in catalog.refs, split its text "
    "into indices of the indicated fixed width using catalog.alphabet as the digits, left to right. "
    "Each index belongs to the exercise at that row position. selectable uses 0/1. Other indices select "
    "profiles in that field's table. In muscle, badminton and physicalQuality, the selected profile text "
    "uses profileWidth to read indices into that table's relations. Empty text means no relations. The "
    "relation's categories refer to that table's symbols; muscle coefficient is the original number. Core "
    "and recording profiles are decoded directly through their symbols. Retain null, false and real zero as "
    "distinct values. Use stableKey or the request alias as the identifier, never a profile/symbol code. "
    "Consult badmintonTransferCoefficients for the exact weights. Shared profiles do not combine exercises."
)
TEXT_GUIDE = (
    "\nCatalog identities are in catalog.identityLines: one stableKey TAB exerciseName per line, matching "
    "the order of the reference columns. Literal backslash, tab, CR and LF within either field use escaped text. "
    "Each future.days element is either an ISO date (NO_SCHEDULE, no items) or [ISO date, items] (SCHEDULED). "
    "In scheduled items, the final sets field indexes future.setLists; the set arrays there follow setColumns. "
    "Use actual ISO dates and item/stableKey identifiers in commands."
)
TIMELINE_GUIDE = (
    "\nFuture day position 0 is future.startDate; position n is that ISO date plus n calendar days. "
    "Each position is null (NO_SCHEDULE, no items) or an items list (SCHEDULED). The last sets field "
    "indexes future.setLists. In history only, a ~N string expands to historyText[N]. "
    "Return real ISO dates, stableKeys and item identifiers in commands."
)


def guide(catalog):
    if catalog["encoding"] == VERSION:
        return GUIDE
    if catalog["encoding"] in {TEXT, TIMELINE}:
        basis = COLUMN_GUIDE.replace("literal [stableKey, exerciseName] rows", "literal exercise identities")
        timeline = ("\nCatalog identities are one stableKey TAB exerciseName per line in identityLines. "
                    "Escaped backslash, tab, CR and LF are part of the literal identity.")
        return basis + (timeline + TIMELINE_GUIDE if catalog["encoding"] == TIMELINE else TEXT_GUIDE)
    return COLUMN_GUIDE


def dumps(value, *, sort_keys=False):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"), sort_keys=sort_keys, allow_nan=False)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def index(sequence, table, value):
    key = dumps(value)
    if key not in table:
        table[key] = len(sequence)
        sequence.append(value)
    return table[key]


def reference(sequence, code):
    require(type(code) is int and 0 <= code < len(sequence), "invalid index")
    return sequence[code]


def map_symbols(group, value, symbol, columns):
    def tree(node):
        if isinstance(node, list):
            return [tree(child) for child in node]
        if node is None or type(node) is bool:
            return node
        return symbol(node)

    if group != "muscle":
        return tree(value)
    fields = {"muscleGroup", "role", "status", "verificationStatus"}
    rows = []
    for relation in value:
        require(len(relation) == len(columns), "unknown muscle relation shape")
        rows.append([tree(cell) if column in fields else cell for column, cell in zip(columns, relation)])
    return rows


def pack_catalog(catalog):
    require("encoding" not in catalog and "tables" not in catalog, "catalog is already packed")
    columns = catalog["columns"]
    require(columns[:2] == ["stableKey", "exerciseName"] or columns[:2] == ["stableKey", "displayLabel"],
            "unknown identity columns")
    names = tuple(columns[-5:])
    require(names[:4] == GROUPS[:4] and names[4] in {"recording", "recordingContract"},
            "unknown metadata columns")
    source_rows = catalog["rows"]
    require(len({row[0] for row in source_rows}) == len(source_rows), "duplicate exercise identity")
    tables = {}
    packed = [row.copy() for row in source_rows]
    for field in names:
        position = columns.index(field)
        symbols, profiles, symbol_ids, profile_ids = [], [], {}, {}

        def symbol(value):
            require(type(value) is str, "unknown symbolic value type")
            return index(symbols, symbol_ids, value)

        for row in packed:
            require(len(row) == len(columns), "unknown exercise row shape")
            encoded = map_symbols(field, row[position], symbol, catalog["muscleColumns"])
            row[position] = index(profiles, profile_ids, encoded)
        tables[field] = {"symbols": symbols, "profiles": profiles}
    return {**catalog, "encoding": VERSION, "tables": tables, "rows": packed}


def unpack_catalog(catalog):
    require(catalog["encoding"] == VERSION, "unknown catalog encoding")
    columns = catalog["columns"]
    tables = catalog["tables"]
    decoded = [row.copy() for row in catalog["rows"]]
    require(set(tables) == set(columns[-5:]), "incomplete profile tables")
    for field in columns[-5:]:
        position = columns.index(field)
        table = tables[field]
        for row in decoded:
            row[position] = map_symbols(
                field, reference(table["profiles"], row[position]),
                lambda code: reference(table["symbols"], code), catalog["muscleColumns"]
            )
    return {**{key: value for key, value in catalog.items() if key not in {"encoding", "tables"}}, "rows": decoded}


def pack_codes(values, alphabet, width=1):
    require(all(type(value) is int and value >= 0 for value in values), "invalid index for packing")
    radix = len(alphabet)
    while max(values, default=0) >= radix ** width:
        width += 1
    return [width, "".join("".join(alphabet[(value // radix ** i) % radix] for i in reversed(range(width)))
                            for value in values)]


def unpack_codes(layout, alphabet):
    width, text = layout
    require(type(width) is int and width > 0 and len(text) % width == 0, "invalid index text width")
    digits = {char: pos for pos, char in enumerate(alphabet)}
    require(all(char in digits for char in text), "unknown index digit")
    return [sum(digits[char] * len(alphabet) ** i for i, char in enumerate(reversed(text[offset:offset+width])))
            for offset in range(0, len(text), width)]


def pack_columns(catalog, version):
    packed = pack_catalog(catalog)
    alphabet = DECIMAL_DIGITS if version == DECIMAL else ALPHABET
    fields = catalog["columns"][2:]
    require(fields[:-5] in ([], ["selectable"]), "unsupported selection columns")
    refs = {}
    for pos, field in enumerate(fields, 2):
        values = [row[pos] for row in packed["rows"]]
        if field == "selectable":
            require(all(type(value) is bool for value in values), "unexpected selectable value type")
        refs[field] = pack_codes([int(value) for value in values], alphabet)
    for field in fields[-5:-2]:
        table = packed["tables"][field]
        relations, seen = [], {}
        profiles = [[index(relations, seen, relation) for relation in profile] for profile in table["profiles"]]
        width, _ = pack_codes([max(0, len(relations) - 1)], alphabet)
        table["relations"] = relations
        table["profileWidth"] = width
        table["profiles"] = [pack_codes(values, alphabet, width)[1] for values in profiles]
    return {**packed, "encoding": version, "alphabet": alphabet, "refs": refs,
            "rows": [row[:2] for row in packed["rows"]]}


def unpack_columns(catalog):
    version = catalog["encoding"]
    require(version in {COLUMNS, DECIMAL, TEXT, TIMELINE}, "invalid column version")
    alphabet = DECIMAL_DIGITS if version == DECIMAL else ALPHABET
    require(catalog["alphabet"] == alphabet, "unexpected index alphabet")
    result = deepcopy(catalog)
    result["encoding"] = VERSION
    del result["alphabet"]
    layouts = result.pop("refs")
    fields = catalog["columns"][2:]
    require(set(layouts) == set(fields), "invalid reference columns")
    for field in fields:
        values = unpack_codes(layouts[field], alphabet)
        require(len(values) == len(result["rows"]), "missing exercise references")
        for row, value in zip(result["rows"], values):
            if field == "selectable":
                require(value in (0, 1), "invalid selection bit")
                row.append(bool(value))
            else:
                row.append(value)
    for field in fields[-5:-2]:
        table = result["tables"][field]
        relations = table.pop("relations")
        width = table.pop("profileWidth")
        table["profiles"] = [[reference(relations, ref) for ref in unpack_codes([width, text], alphabet)]
                             for text in table["profiles"]]
    return unpack_catalog(result)


ESCAPES = {"\\": "\\", "t": "\t", "r": "\r", "n": "\n"}
IDENTITY_ESCAPES = {value: "\\" + key for key, value in ESCAPES.items()}


def pack_identity(cells):
    return "\t".join("".join(IDENTITY_ESCAPES.get(char, char) for char in value) for value in cells)


def unpack_identity(line):
    def unescape(match):
        require(match[1] in ESCAPES, "invalid identity escape")
        return ESCAPES[match[1]]

    cells = line.split("\t")
    require(len(cells) == 2, "invalid identity row")
    require(all(not re.search(r"(?<!\\)(?:\\\\)*\\$", value) for value in cells), "trailing identity escape")
    return [re.sub(r"\\(.)", unescape, value) for value in cells]


def pack_future(future, relative=False):
    require(future["itemColumns"][-1] == "sets" and not {"setLists", "dayEncoding"} & set(future),
            "unexpected future schema")
    sets, seen, days = [], {}, []
    start = date.fromisoformat(future["days"][0][0]) if relative else None
    for offset, (day, state, items) in enumerate(future["days"]):
        if start:
            require(day == (start + timedelta(days=offset)).isoformat(), "non-contiguous future timeline")
        if state == "NO_SCHEDULE" and not items:
            days.append(None if start else day)
        else:
            require(state == "SCHEDULED", "unknown schedule state")
            encoded = [[*item[:-1], index(sets, seen, item[-1])] for item in items]
            days.append(encoded if start else [day, encoded])
    if start:
        return {**future, "days": days, "setLists": sets, "dayEncoding": "relative-days-v1", "startDate": start.isoformat()}
    return {**future, "days": days, "setLists": sets, "dayEncoding": "date-or-items-v1"}


def unpack_future(future):
    require(future["dayEncoding"] in {"date-or-items-v1", "relative-days-v1"}, "unknown day encoding")
    result = future.copy()
    sets = result.pop("setLists")
    encoding = result.pop("dayEncoding")
    if encoding == "relative-days-v1":
        start = date.fromisoformat(result.pop("startDate"))
        raw_days = [(start + timedelta(days=i)).isoformat() if items is None
                    else [(start + timedelta(days=i)).isoformat(), items] for i, items in enumerate(result["days"])]
    else:
        raw_days = future["days"]
    result["days"] = [
        [day, "NO_SCHEDULE", []] if isinstance(day, str) else
        [day[0], "SCHEDULED", [[*item[:-1], reference(sets, item[-1])] for item in day[1]]]
        for day in raw_days
    ]
    return result


def history_strings(history, function):
    if isinstance(history, list):
        return [history_strings(child, function) for child in history]
    if isinstance(history, dict):
        return {key: history_strings(value, function) for key, value in history.items()}
    return function(history) if isinstance(history, str) else history


def pack_history(history):
    counts = Counter()

    def count(value):
        require(not value.startswith("~"), "history uses reserved index prefix")
        if re.fullmatch(r"\d{4}-\d{2}-\d{2}|AI-INSIGHT-DATA-CONTRACT/\d+\.\d+\.\d+", value):
            counts[value] += 1
        return value

    history_strings(history, count)
    table = [value for value, frequency in counts.items() if frequency >= 2]
    codes = {value: f"~{i}" for i, value in enumerate(table)}
    return history_strings(history, lambda value: codes.get(value, value)), table


def transform_payload(payload, unpack=False, version=VERSION):
    catalog = payload["catalog"]
    if unpack and catalog["encoding"] in {TEXT, TIMELINE}:
        rows = [unpack_identity(line) for line in catalog["identityLines"].split("\n")] if catalog["identityLines"] else []
        staged = {**catalog, "rows": rows}
        del staged["identityLines"]
        restored = {**payload, "catalog": unpack_columns(staged), "future": unpack_future(payload["future"])}
        if catalog["encoding"] == TIMELINE:
            table = restored.pop("historyText")
            restored["history"] = history_strings(restored["history"], lambda value:
                reference(table, int(value[1:])) if value.startswith("~") else value)
        return restored
    if not unpack and version in {TEXT, TIMELINE}:
        staged = pack_columns(catalog, version)
        staged["identityLines"] = "\n".join(map(pack_identity, staged.pop("rows")))
        converted = {**payload, "catalog": staged, "future": pack_future(payload["future"], relative=version == TIMELINE)}
        if version == TIMELINE:
            require("historyText" not in payload, "reserved field in original")
            converted["history"], converted["historyText"] = pack_history(payload["history"])
        return converted
    if unpack:
        codec = unpack_catalog if payload["catalog"]["encoding"] == VERSION else unpack_columns
    elif version == VERSION:
        codec = pack_catalog
    else:
        require(version in {COLUMNS, DECIMAL}, "invalid packing version")
        codec = lambda catalog: pack_columns(catalog, version)
    return {**payload, "catalog": codec(payload["catalog"])}


def transform_request(request, unpack=False, version=VERSION):
    if "messages" not in request:
        return transform_payload(request, unpack, version)
    result = deepcopy(request)
    user = [part for part in result["messages"] if part["role"] == "user"]
    system = [part for part in result["messages"] if part["role"] == "system"]
    require(len(user) == len(system) == 1, "expected one system and one user message")
    original = json.loads(user[0]["content"])
    converted = transform_payload(original, unpack, version)
    user[0]["content"] = dumps(converted)
    if unpack:
        suffix = guide(original["catalog"])
        require(system[0]["content"].endswith(suffix), "missing packing instructions")
        system[0]["content"] = system[0]["content"].removesuffix(suffix)
    else:
        system[0]["content"] += guide(converted["catalog"])
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    parser.add_argument("--unpack", action="store_true")
    parser.add_argument("--format", choices=VERSIONS, default=VERSION)
    parser.add_argument("--tokenizer", type=Path)
    args = parser.parse_args()
    original = json.loads(args.source.read_bytes())
    changed = transform_request(original, args.unpack, args.format)
    if not args.unpack:
        restored = transform_request(changed, unpack=True)
        if "messages" in original:
            # Compare the typed user JSON, independent of its original formatting.
            for part in original["messages"]:
                if part["role"] == "user":
                    part["content"] = dumps(json.loads(part["content"]))
        require(dumps(restored, sort_keys=True) == dumps(original, sort_keys=True), "round trip changed input")
    args.destination.write_text(dumps(changed) + "\n", encoding="utf-8")
    if args.tokenizer:
        from tokenizers import Tokenizer

        tokenizer = Tokenizer.from_file(str(args.tokenizer / "tokenizer.json"))
        for label, request in [("source", original), ("destination", changed)]:
            text = "".join(part["content"] for part in request["messages"]) if "messages" in request else dumps(request)
            print(label, len(tokenizer.encode(text, add_special_tokens=False).ids))


if __name__ == "__main__":
    main()

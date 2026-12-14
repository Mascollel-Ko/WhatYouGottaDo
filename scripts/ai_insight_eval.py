"""Run a bounded, synthetic-only OpenRouter AI Insight Phase 2 experiment."""

import argparse
import csv
import hashlib
import json
import os
import re
import socket
import sys
import time
from datetime import datetime, timezone
from decimal import Decimal, InvalidOperation
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.parse import quote, urlencode
from urllib.request import HTTPRedirectHandler, Request, build_opener

REPO = Path(__file__).resolve().parents[1]
DOCS = REPO / "docs/experiments/ai-insight-phase2"
API = "https://openrouter.ai/api/v1/"
PRICE_CAP = {"prompt": 0, "completion": 0, "request": 0, "image": 0}
MAX_ATTEMPTS = 40
MAX_OUTPUT = 4096
FORMATS = {
    "A": (
        'JSON 객체 하나를 출력하세요. 구조는 {"observations":[{"claim":"확인 가능한 관측",'
        '"evidence":["필드 또는 날짜"]}],"interpretation":"해석","limitations":"주요 한계",'
        '"insight":"사용자에게 표시할 한국어 150~300자 한 문단"}입니다. '
        "관측은 실제 근거가 있는 핵심 1~3개로 제한하세요."
    ),
    "B": "한국어 150~300자 한 문단으로, 사용자에게 표시할 평가 문장만 출력하세요.",
}
STOP = {
    "authentication", "payment", "rate_limit", "cost_unverified",
    "nonzero_cost", "route_mismatch", "network_uncertain", "invalid_response",
}


class Blocked(Exception):
    """An experiment or request cannot safely proceed."""


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, request, fp, code, message, headers, newurl):
        return None


def utc_now():
    return datetime.now(timezone.utc).isoformat()


def read_json(path):
    return json.loads(path.read_bytes())


def checked_payload(root, spec, manifest):
    raw = (root / spec["file"]).read_bytes()
    if hashlib.sha256(raw).hexdigest() != spec["sha256"] or len(raw) != spec["bytes"]:
        raise Blocked("Input differs from the frozen synthetic fixture")
    data = json.loads(raw)
    if (data.get("schemaVersion"), data.get("summaryEngineVersion"), data.get("privacyPolicy")) != (
        manifest["schema"], manifest["engine"], "EXTERNAL_DEFAULT_V1",
    ):
        raise Blocked("Unsupported schema, summary engine, or privacy policy")
    return raw, data


def number(value):
    if value is None or isinstance(value, bool):
        return None
    try:
        amount = Decimal(str(value))
        return amount if amount.is_finite() else None
    except InvalidOperation:
        return None


def free(pricing):
    return isinstance(pricing, dict) and all(
        number(pricing.get(field)) == 0 for field in ("prompt", "completion")
    ) and all(number(value) == 0 for field, value in pricing.items() if field != "discount")


def http(path, key=None, body=None):
    headers = {"Accept": "application/json"}
    if key:
        headers["Authorization"] = "Bearer " + key
    encoded = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        encoded = json.dumps(body, ensure_ascii=False).encode()
    try:
        with build_opener(NoRedirect).open(Request(API + path, encoded, headers), timeout=100) as response:
            return response.status, json.loads(response.read())
    except HTTPError as error:
        try:
            return error.code, json.loads(error.read())
        except (UnicodeError, ValueError):
            return error.code, {}
    except URLError as error:
        if isinstance(error.reason, ConnectionRefusedError) or (
            isinstance(error.reason, socket.gaierror) and error.reason.errno == socket.EAI_AGAIN
        ):
            return 0, {"transport": "preconnect"}
        return 0, {"transport": "uncertain"}
    except (TimeoutError, OSError):
        return 0, {"transport": "uncertain"}
    except (UnicodeError, ValueError):
        return 200, {}


def public_data(path, transport=http):
    status, payload = transport(path)
    if status != 200 or not isinstance(payload, dict) or "data" not in payload:
        raise Blocked(f"Public metadata unavailable for {path} (HTTP {status})")
    return payload["data"]


def route(model, transport=http):
    model_id = model["id"]
    if not model_id.endswith(":free") or model_id.startswith(("openrouter/", "~")):
        raise Blocked("A specific free model ID is required")
    catalog = public_data("models", transport)
    entry = next((item for item in catalog if item.get("id") == model_id), {})
    if not free(entry.get("pricing")) or entry.get("canonical_slug") != model["canonical_slug"]:
        raise Blocked(f"Catalog does not confirm the frozen revision and zero price for {model_id}")
    listing = public_data(f"models/{quote(model_id, safe='/:')}/endpoints", transport)
    prefix = model["tag"] + "/"
    matches = [
        e for e in listing.get("endpoints", [])
        if e.get("tag") == model["tag"] or str(e.get("tag")).startswith(prefix)
    ]
    if len(matches) != 1:
        raise Blocked(f"Missing or ambiguous provider {model['tag']} for {model_id}")
    endpoint = matches[0]
    if (
        endpoint.get("tag") != model["tag"]
        or endpoint.get("model_id") != model_id
        or not str(endpoint.get("name", "")).endswith(" | " + model["canonical_slug"] + ":free")
        or endpoint.get("provider_name") != model["provider"]
        or not free(endpoint.get("pricing"))
        or endpoint.get("status") != 0
        or not {"max_tokens", "temperature", "reasoning"} <= set(endpoint.get("supported_parameters", []))
    ):
        raise Blocked(f"Pinned provider changed or is unavailable for {model_id}")
    if model["privacy"] == "safety_retention":
        data = public_data("endpoints/zdr", transport)
        if not any(
            all(e.get(k) == endpoint.get(k) for k in ("tag", "name", "model_id"))
            and isinstance(e.get("safety_retention"), bool)
            and free(e.get("pricing"))
            for e in data
        ):
            raise Blocked(f"ZDR or Safety Retention route not verified for {model_id}")
    elif model["privacy"] != "no_training":
        raise Blocked(f"Unknown privacy policy for {model_id}")
    return endpoint


def request_body(model, endpoint, prompt, raw, form, reasoning_profile="default"):
    instructions = prompt + "\n\n" + FORMATS[form]
    # This conservative byte check reserves space even without a provider tokenizer.
    input_limit = min(
        endpoint["context_length"] - MAX_OUTPUT,
        endpoint.get("max_prompt_tokens") or endpoint["context_length"],
    )
    if len(instructions.encode()) + len(raw) + 128 > input_limit:
        raise Blocked("Conservative context budget exceeded")
    if (endpoint.get("max_completion_tokens") or endpoint["context_length"]) < MAX_OUTPUT:
        raise Blocked("Provider output limit is below the frozen experiment setting")
    provider = {
        "only": [endpoint["tag"]], "allow_fallbacks": False, "data_collection": "deny",
        "require_parameters": True, "max_price": PRICE_CAP,
    }
    if model["privacy"] == "safety_retention":
        provider["zdr"] = True
    reasoning = {"exclude": True}
    if reasoning_profile in {"none", "minimal"}:
        reasoning["effort"] = reasoning_profile
    elif reasoning_profile == "bounded":
        reasoning["max_tokens"] = 1024
    return {
        "model": model["id"], "stream": False, "temperature": 0.2,
        "max_tokens": MAX_OUTPUT, "reasoning": reasoning, "provider": provider,
        "messages": [{"role": "system", "content": instructions},
                     {"role": "user", "content": raw.decode("utf-8")}],
    }


def separate_insight(text, form):
    if not isinstance(text, str) or not text.strip():
        return "empty_response", None
    if form == "B":
        return "ok", text
    try:
        obj = json.loads(text)
    except ValueError:
        return "format_error", None
    if not isinstance(obj, dict) or set(obj) != {"observations", "interpretation", "limitations", "insight"}:
        return "format_error", None
    if not all(isinstance(obj[k], str) and obj[k].strip() for k in ("interpretation", "limitations", "insight")):
        return "format_error", None
    obs = obj["observations"]
    if not isinstance(obs, list) or not 1 <= len(obs) <= 3 or not all(
        isinstance(row, dict) and set(row) == {"claim", "evidence"}
        and isinstance(row["claim"], str) and row["claim"].strip()
        and isinstance(row["evidence"], list) and row["evidence"]
        and all(isinstance(v, str) and v.strip() for v in row["evidence"])
        for row in obs
    ):
        return "format_error", None
    return "ok", obj["insight"]


def api_failure(status, data):
    if status == 0:
        return "network_preconnect" if data.get("transport") == "preconnect" else "network_uncertain"
    error = data.get("error") or {}
    message = str(error.get("message", "")).lower()
    if "context length" in message or "maximum context" in message or "context_length" in message:
        return "context_exceeded"
    if status == 429 and (error.get("metadata") or {}).get("limit_source") == "upstream_provider_shared_pool":
        return "provider_rate_limit"
    return {
        400: "bad_request", 401: "authentication", 402: "payment", 403: "authentication",
        404: "free_unavailable", 422: "bad_request", 429: "rate_limit",
    }.get(status, "provider_error" if status >= 500 else "invalid_response")


def completion(status, data, model, form, lookup):
    if not isinstance(data, dict):
        return {"status": "invalid_response"}
    usage = data.get("usage") or {}
    error = data.get("error") or {}
    metadata = error.get("metadata") or {}
    result = {
        "http": status, "error_code": error.get("code", status if status != 200 else None),
        "limit_source": metadata.get("limit_source"),
        "error_message": str(error.get("message", ""))[:500] or None,
        "response_model": data.get("model"), "provider": data.get("provider"),
        "generation_id": data.get("id"), "prompt_tokens": usage.get("prompt_tokens"),
        "completion_tokens": usage.get("completion_tokens"),
        "reasoning_tokens": (usage.get("completion_tokens_details") or {}).get("reasoning_tokens"),
        "cost_usd": usage.get("cost"), "cost_source": "chat.usage.cost" if "cost" in usage else None,
    }
    result["status"] = api_failure(status, data) if status != 200 or data.get("error") else "invalid_response"
    choices = data.get("choices") or []
    choice = choices[0] if len(choices) == 1 else {}
    result["finish_reason"] = choice.get("finish_reason")
    result["response"] = (choice.get("message") or {}).get("content")
    if status == 200 and not data.get("error"):
        if result["cost_usd"] is None or result["provider"] is None:
            generation = lookup(result["generation_id"]) if isinstance(result["generation_id"], str) else {}
            if result["cost_usd"] is None and generation.get("total_cost") is not None:
                result["cost_usd"] = generation["total_cost"]
                result["cost_source"] = "generation.total_cost"
            result["provider"] = result["provider"] or generation.get("provider_name")
        if result["finish_reason"] == "length":
            result["status"] = "truncated"
        elif result["finish_reason"] == "stop":
            result["status"], result["insight"] = separate_insight(result["response"], form)
        allowed_ids = {model["id"], model["id"].removesuffix(":free"),
                       model["canonical_slug"], model["canonical_slug"] + ":free"}
        if result["response_model"] not in allowed_ids or (
            result["provider"] is not None and result["provider"].casefold() != model["provider"].casefold()
        ) or usage.get("is_byok") is True:
            result["status"] = "route_mismatch"
    cost = number(result["cost_usd"])
    if cost is not None and cost != 0:
        result["status"] = "nonzero_cost"
    elif cost is None and status == 200:
        result["status"] = "cost_unverified"
    if result["status"] != "ok":
        result.pop("insight", None)
    else:
        insight = result["insight"].strip()
        result["insight_chars"] = len(insight)
        result["insight_single_paragraph"] = len(insight.splitlines()) == 1
    return result


def experiments(stage, models, extra_levels):
    if stage == "screen":
        combos = [(case, "16k", "A", 0) for case in "ABCDF"]
    elif stage == "depth":
        levels = ("16k", "standard", "extended", *extra_levels)
        combos = [(case, level, "A", 0) for case in "ACE" for level in levels]
    elif stage == "stress":
        # D and H share the exact input; a completed screen response can score both.
        combos = [(case, "16k", "A", 0) for case in "FAGHIJK"]
    else:
        combos = (
            [("A", "16k", "B", 0), ("B", "16k", "B", 0)] if stage == "format"
            else [("A", "16k", "A", 1), ("A", "16k", "A", 2)]
        )
    return [(model, *combo) for combo in combos for model in models]


def load_key():
    key = os.environ.get("OPENROUTER_API_KEY")
    if not key and os.environ.get("OPENROUTER_API_KEY_FILE"):
        key_path = Path(os.environ["OPENROUTER_API_KEY_FILE"]).resolve()
        if key_path.is_relative_to(REPO):
            raise Blocked("Keep the experiment key file outside the Git checkout")
        try:
            key = key_path.read_text(encoding="utf-8-sig")
        except OSError:
            raise Blocked("The configured OpenRouter experiment key file could not be read") from None
    if not key or not re.fullmatch(r"sk-or-v1-[A-Za-z0-9_-]{16,}", key.strip()):
        raise Blocked("Set OPENROUTER_API_KEY or OPENROUTER_API_KEY_FILE to a valid experiment API key")
    return key.strip()


def append_record(ledger, record, key):
    line = json.dumps(record, ensure_ascii=False)
    line = re.sub(r"sk-or-v1-[A-Za-z0-9_-]{16,}", "[REDACTED]", line.replace(key, "[REDACTED]"))
    with ledger.open("a", encoding="utf-8") as output:
        output.write(line + "\n")
        output.flush()
        os.fsync(output.fileno())


def run(args, manifest, prompt, transport=http):
    key = load_key()
    models = args.model or manifest["screenModels"]
    if args.stage != "screen" and not args.model:
        raise Blocked("Choose a screened model explicitly for follow-up stages")
    jobs = experiments(args.stage, list(dict.fromkeys(models)), args.extra_level)
    if args.case:
        jobs = [job for job in jobs if job[1] in args.case]
        if not jobs:
            raise Blocked("No chosen cases are part of this stage")
    args.output.mkdir(parents=True, exist_ok=True)
    ledger = args.output / "requests.jsonl"
    lock = args.output / ".running"
    try:
        lock.touch(exist_ok=False)
    except FileExistsError:
        raise Blocked("This experiment output is already locked") from None
    try:
        records = [json.loads(line) for line in ledger.read_text(encoding="utf-8").splitlines()] if ledger.exists() else []
        starts = {r["attempt_id"] for r in records if r["event"] == "start"}
        results = {r["attempt_id"]: r for r in records if r["event"] == "result"}
        if starts - results.keys():
            raise Blocked("Previous network attempt has no verified outcome")
        if any(r["status"] in {"cost_unverified", "nonzero_cost", "route_mismatch"} for r in results.values()):
            raise Blocked("Previous experiment has an unresolved cost or routing failure")
        attempted = {(r["model"], r["provider_tag"], r["sha256"], r["prompt_sha256"], r["format"], r["repeat"],
                      r.get("reasoning_profile", "default")) for r in results.values()}
        constrained_routes = {(r["model"], r["provider_tag"]) for r in results.values()
                              if r["status"] == "provider_rate_limit"}
        prompt_sha = hashlib.sha256(prompt.encode()).hexdigest()
        for name, case, level, form, repeat in jobs:
            if len(starts) >= MAX_ATTEMPTS:
                raise Blocked(f"Experiment reached its {MAX_ATTEMPTS}-attempt budget")
            model = manifest["models"][name]
            spec = manifest["cases"][case]["inputs"][level]
            route_key = (model["id"], model["tag"])
            identity = (*route_key, spec["sha256"], prompt_sha, form, repeat, args.reasoning_profile)
            if identity in attempted:
                continue
            raw, _ = checked_payload(args.fixtures, spec, manifest)
            info = {
                "stage": args.stage, "case": case, "level": level, "format": form, "repeat": repeat,
                "model": model["id"], "expected_provider": model["provider"], "provider_tag": model["tag"],
                "schema": manifest["schema"], "prompt": manifest["promptVersion"],
                "prompt_sha256": prompt_sha, "sha256": spec["sha256"], "payload_bytes": spec["bytes"],
                "reasoning_profile": args.reasoning_profile,
            }
            if route_key in constrained_routes:
                append_record(ledger, info | {"event": "excluded", "at": utc_now(), "reason": "provider_rate_limit"}, key)
                continue
            for attempt in range(2):
                try:
                    endpoint = route(model, transport)
                    body = request_body(model, endpoint, prompt, raw, form, args.reasoning_profile)
                except Blocked as error:
                    append_record(ledger, info | {"event": "excluded", "at": utc_now(), "reason": str(error)}, key)
                    print(f"{name} {case} {level}: {error}")
                    break
                attempt_id = len(starts) + 1
                if attempt_id > MAX_ATTEMPTS:
                    raise Blocked("Experiment reached its attempt budget")
                common = info | {"attempt_id": attempt_id, "at": utc_now(), "retry": bool(attempt)}
                append_record(ledger, common | {"event": "start"}, key)
                starts.add(attempt_id)
                started = time.monotonic()
                status, data = transport("chat/completions", key=key, body=body)
                elapsed = round((time.monotonic() - started) * 1000)

                def lookup(generation_id):
                    metadata_status, response = transport("generation?" + urlencode({"id": generation_id}), key=key)
                    return response.get("data") or {} if metadata_status == 200 and isinstance(response, dict) else {}

                result = completion(status, data, model, form, lookup)
                append_record(ledger, common | result | {"event": "result", "latency_ms": elapsed}, key)
                print(f"{name} {case} {level} {form}: {result['status']} ({elapsed} ms)")
                attempted.add(identity)
                if result["status"] in STOP:
                    raise Blocked(f"Experiment paused after {result['status']}")
                if result["status"] == "provider_rate_limit":
                    constrained_routes.add(route_key)
                if result["status"] != "network_preconnect":
                    break
                if not attempt:
                    time.sleep(3)
    finally:
        lock.unlink()


def prepare(args, manifest):
    for case, definition in manifest["cases"].items():
        for level, spec in definition["inputs"].items():
            raw, data = checked_payload(args.fixtures, spec, manifest)
            destination = args.output / "payloads" / spec["file"]
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(raw)
            print(f"{case}\t{level}\t{spec['bytes']}\t{data['weekly']['count']}\t{spec['sha256']}")


def export(output):
    ledger = output / "requests.jsonl"
    records = [json.loads(line) for line in ledger.read_text(encoding="utf-8").splitlines()] if ledger.exists() else []
    results = [record for record in records if record["event"] == "result"]
    columns = (
        "attempt_id", "stage", "case", "level", "format", "repeat", "reasoning_profile", "model", "response_model", "expected_provider",
        "provider", "at", "status", "http", "error_code", "limit_source", "retry", "finish_reason", "prompt_tokens",
        "completion_tokens", "reasoning_tokens", "latency_ms", "cost_usd", "cost_source", "schema", "prompt",
        "insight_chars", "insight_single_paragraph",
    )
    output.mkdir(parents=True, exist_ok=True)
    with (output / "api-metrics.tsv").open("w", encoding="utf-8", newline="") as file:
        writer = csv.DictWriter(file, fieldnames=columns, delimiter="\t", extrasaction="ignore")
        writer.writeheader()
        writer.writerows(results)
    with (output / "blind-review.jsonl").open("w", encoding="utf-8") as file:
        for row in sorted(results, key=lambda r: hashlib.sha256(r["at"].encode()).hexdigest()):
            if row.get("response") is not None:
                fields = ("attempt_id", "case", "level", "format", "repeat", "reasoning_profile", "status", "response", "insight")
                file.write(json.dumps({k: row.get(k) for k in fields}, ensure_ascii=False) + "\n")


def main():
    manifest = read_json(DOCS / "manifest.json")
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("routes", help="Check public pricing and pinned routes without inference")
    for mode in ("prepare", "run", "export"):
        command = sub.add_parser(mode)
        command.add_argument("--output", type=Path, required=True)
        if mode != "export":
            command.add_argument("--fixtures", type=Path, required=True)
        if mode == "run":
            command.add_argument("stage", choices=("screen", "depth", "stress", "format", "repeat"))
            command.add_argument("--model", action="append", choices=manifest["models"])
            command.add_argument("--case", action="append", choices=manifest["cases"])
            command.add_argument("--reasoning-profile", choices=("default", "none", "minimal", "bounded"), default="default")
            command.add_argument("--extra-level", action="append", choices=("24k", "32k"), default=[])
    args = parser.parse_args()
    try:
        if args.command == "routes":
            for name, model in manifest["models"].items():
                try:
                    endpoint = route(model)
                    print(name, model["id"], endpoint["tag"], endpoint["context_length"], model["privacy"], sep="\t")
                except Blocked as error:
                    print(f"{name}\tEXCLUDED\t{error}")
        elif args.command == "prepare":
            prepare(args, manifest)
        elif args.command == "export":
            export(args.output)
        else:
            run(args, manifest, (DOCS / "prompt-v0.md").read_text(encoding="utf-8").strip())
    except Blocked as error:
        parser.exit(2, str(error) + "\n")


if __name__ == "__main__":
    main()

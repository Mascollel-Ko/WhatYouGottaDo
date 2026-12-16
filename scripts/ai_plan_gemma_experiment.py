"""Measure and submit checked synthetic inputs to the pinned free Gemma endpoint."""

import argparse
from datetime import datetime, timezone
from decimal import Decimal, InvalidOperation
from email.utils import parsedate_to_datetime
import hashlib
import json
from pathlib import Path
import re
import time
from urllib import error, request

from ai_plan_pack import VERSION, VERSIONS, dumps, guide, require, transform_payload


ROOT = Path(__file__).resolve().parents[1]
MODEL = "google/gemma-4-31b-it:free"
REVISION = "google/gemma-4-31b-it-20260402"
PROVIDER = "Google AI Studio"
TAG = "google-ai-studio"
URL = "https://openrouter.ai/api/v1/"
ARCHIVES = {
    "final": ("ai-plan-final-request.json", "731a71afa5cd85460fd2562b62eaa5437f459328d100dd1860289b1dd40fe581"),
    "initial": ("ai-plan-synthetic-request.json", "28b5191cae3898b7cfe7434075d84be203553e908c05a91357a1a4f6b347d177"),
}
SAFE = re.compile(r"sk-or-v1-[a-z0-9_-]{16,}|[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}", re.I)
REQUEST_ID = re.compile(r"gen-[a-zA-Z0-9_-]{1,128}")


def load(path):
    return json.loads(path.read_bytes())


def write(path, value):
    path.write_text(dumps(value) + "\n", encoding="utf-8")


def digest(data):
    return hashlib.sha256(data).hexdigest()


class GemmaTokens:
    def __init__(self, directory):
        from jinja2 import StrictUndefined
        from jinja2.sandbox import ImmutableSandboxedEnvironment
        from tokenizers import Tokenizer

        self.tokenizer = Tokenizer.from_file(str(directory / "tokenizer.json"))
        self.config = load(directory / "tokenizer_config.json")
        self.template = ImmutableSandboxedEnvironment(undefined=StrictUndefined).from_string(
            (directory / "chat_template.jinja").read_text(encoding="utf-8")
        )

    def __call__(self, value):
        return len(self.tokenizer.encode(value, add_special_tokens=False).ids)

    def chat(self, messages):
        return self(self.template.render(
            messages=messages, tools=[], bos_token=self.config["bos_token"], add_generation_prompt=True,
            enable_thinking=True, raise_exception=lambda message: require(False, message),
        ))


def build(system, payload, schema):
    return {
        "model": MODEL, "stream": False, "temperature": 0.2, "max_tokens": 4096,
        "reasoning": {"effort": "low"},
        "provider": {"only": [TAG], "allow_fallbacks": False, "require_parameters": True,
                     "max_price": {"prompt": 0, "completion": 0, "request": 0, "image": 0}},
        "response_format": {"type": "json_object"},
        "messages": [
            {"role": "system", "content": system + "\nReturn one JSON object conforming to this schema: " + dumps(schema)},
            {"role": "user", "content": dumps(payload)},
        ],
    }


def originals(source, name):
    if name in ARCHIVES or name == "compound":
        file, sha = ARCHIVES["final" if name == "compound" else name]
        raw = (ROOT / "docs/validation/ai-plan-adjustment" / file).read_bytes()
        require(digest(raw.rstrip(b"\r\n")) == sha or digest(raw) == sha, "unrecognized archived synthetic request")
        before = json.loads(raw)
        payload = json.loads(before["messages"][1]["content"])
        schema = load(ROOT / "app/src/main/assets/ai-plan/response.json")["json_schema"]["schema"]
        prompt = (ROOT / "app/src/main/assets/ai-plan/prompt.txt").read_text(encoding="utf-8").strip()
        if name == "compound":
            payload["requestId"] = "synthetic-compound-01"
            prompt += ("\n합성 사례의 목표는 겹친 스쿼트 두 항목을 두 날짜로 분산하는 것이다. "
                       "두 번째 항목을 이동하고 부담을 줄이는 처방을 동시에 제안하라. "
                       "동일 항목의 이동과 처방 변경은 같은 batch로 연결한다.")
        return payload, prompt + "\nWrite the explanation in Korean.", schema
    index = load(source / "preregistered.json")
    require(name in index, "unregistered case")
    payload = load(source / "inputs" / (name + ".json"))
    require(payload["dataset"] == "SYNTHETIC_ONLY" and digest(dumps(payload).encode()) == index[name]["payloadSha256"],
            "phase 0.1 fixture was not preregistered")
    return payload, (source / "experiment-prompt.txt").read_text(encoding="utf-8"), load(source / "response-schema.json")


def measure(counter, request_body, payload, system, schema):
    body = dumps(request_body)
    user = request_body["messages"][1]["content"]
    return {
        "systemTokens": counter(system), "schemaTokens": counter(dumps(schema)),
        "systemWithSchemaTokens": counter(request_body["messages"][0]["content"]),
        **{field + "Tokens": counter(dumps(payload[field])) for field in ("catalog", "history", "future") if field in payload},
        "catalogBytes": len(dumps(payload.get("catalog", {})).encode()), "catalogChars": len(dumps(payload.get("catalog", {}))),
        "userTokens": counter(user), "chatTokens": counter.chat(request_body["messages"]),
        "userBytes": len(user.encode()), "userChars": len(user), "requestBytes": len(body.encode()), "requestChars": len(body),
    }


def ladder(counter, target):
    system = "This is a synthetic transport test. Ignore the padding and return exactly JSON with marker 'ok'."
    schema = {"type": "object", "required": ["marker"], "properties": {"marker": {"const": "ok"}}}
    sample = "Synthetic left-right practice was recorded for a test station. "
    padding = "".join(f"{n} {sample}" for n in range(target // 4 + 1))
    low, high = 0, len(padding)
    while low < high:
        middle = (low + high) // 2
        payload = {"dataset": "SYNTHETIC_ONLY", "padding": padding[:middle]}
        body = build(system, payload, schema)
        if counter.chat(body["messages"]) < target:
            low = middle + 1
        else:
            high = middle
    return {"dataset": "SYNTHETIC_ONLY", "padding": padding[:low]}, system, schema


class NoRedirect(request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def http(path, key=None, body=None):
    headers = {"Accept": "application/json", "Cache-Control": "no-store", "X-OpenRouter-Cache": "false"}
    if key:
        headers["Authorization"] = "Bearer " + key
    if body is not None:
        headers["Content-Type"] = "application/json"
    req = request.Request(URL + path, data=body, headers=headers)
    started = time.monotonic()
    try:
        response = request.build_opener(NoRedirect).open(req, timeout=95)
    except error.HTTPError as failure:
        response = failure
    with response:
        raw = response.read(1_000_001)
        require(len(raw) <= 1_000_000, "oversized response")
        return response.status, response.headers, json.loads(raw), round(1000 * (time.monotonic() - started))


def zero(value):
    try:
        return type(value) is not bool and Decimal(str(value)) == 0
    except InvalidOperation:
        return False


def free(pricing):
    return (zero(pricing.get("prompt")) and zero(pricing.get("completion")) and
            all(k == "discount" or zero(v) for k, v in pricing.items()))


def catalogue(path, key=None):
    status, _, response, _ = http(path, key)
    require(status == 200 and "data" in response, f"preflight status {status}")
    return response["data"]


def active(metadata):
    now = datetime.now(timezone.utc)
    for field in ("expiration_date", "deprecation_date"):
        if metadata.get(field):
            deadline = datetime.fromisoformat(metadata[field])
            require(now < (deadline if deadline.tzinfo else deadline.replace(tzinfo=timezone.utc)), "free route expired")


def preflight(key, size):
    account = catalogue("key", key)
    require(account.get("is_free_tier") is True, "free tier required")
    quota = account.get("free_model_daily_requests", {})
    require(quota.get("remaining") != 0, "free quota exhausted")
    listing = catalogue(f"models/{MODEL}/endpoints")
    active(listing)
    rows = [row for row in listing["endpoints"] if row["tag"].split("/")[0] == TAG]
    require(listing["id"] == MODEL and len(rows) == 1, "unexpected endpoint")
    route = rows[0]
    active(route)
    require(route["tag"] == TAG and route["provider_name"] == PROVIDER and route["status"] == 0 and
            route["model_id"] == MODEL and route["name"] == f"{PROVIDER} | {REVISION}:free" and
            free(route["pricing"]) and {"temperature", "max_tokens", "response_format", "reasoning"}
            <= set(route["supported_parameters"]), "endpoint policy mismatch")
    allowed = [row for row in catalogue("models/user", key) if row["id"] == MODEL]
    require(len(allowed) == 1 and allowed[0]["canonical_slug"] == REVISION and free(allowed[0]["pricing"]),
            "model missing from account's free catalogue")
    active(allowed[0])
    require(size + 4096 <= min(262_144, route["context_length"]) and
            size <= (route.get("max_prompt_tokens") or 262_144) and route["max_completion_tokens"] >= 4096,
            "context not verified")
    return {name: quota.get(name) for name in ("limit", "used", "remaining")}


def retry_delay(headers):
    values = [0]
    now = datetime.now(timezone.utc)
    if headers.get("X-RateLimit-Reset"):
        values.append(float(headers["X-RateLimit-Reset"]) / 1000 - now.timestamp())
    if headers.get("Retry-After"):
        value = headers["Retry-After"]
        values.append(float(value) if value.isdecimal() else (parsedate_to_datetime(value) - now).total_seconds())
    return max(values)


def upstream_codes(metadata):
    raw = metadata.get("raw")
    if isinstance(raw, str):
        try:
            raw = json.loads(raw)
        except ValueError:
            return {}
    if not isinstance(raw, dict):
        return {}
    details = raw.get("error", raw)
    if not isinstance(details, dict):
        return {}
    codes = {key: value for key, value in details.items()
             if key in {"code", "status"} and re.fullmatch(r"[A-Z0-9_]{1,80}", str(value))}
    for detail in details.get("details", []):
        if isinstance(detail, dict):
            for row in detail.get("violations", []):
                if isinstance(row, dict):
                    for key in ("quotaId", "quotaMetric", "quotaValue"):
                        value = row.get(key)
                        if isinstance(value, (str, int)) and re.fullmatch(r"[\w./-]{1,180}", str(value)):
                            codes[key] = value
    return codes


def execute(key, body, measured, output, label):
    raw = dumps(body).encode()
    require(not SAFE.search(raw.decode()), "sensitive marker in synthetic transmission")
    quota = preflight(key, len(raw))
    receipt = {"case": label, "startedAt": datetime.now(timezone.utc).isoformat(),
               "quotaBefore": quota, "localChatTokens": measured["chatTokens"],
               "requestSha256": digest(raw), "requestBytes": len(raw)}
    write(output, receipt)
    try:
        status, headers, response, elapsed = http("chat/completions", key, raw)
    except (OSError, ValueError) as failure:
        receipt["transportError"] = type(failure).__name__
        write(output, receipt)
        return receipt
    receipt.update({"status": status, "elapsedMs": elapsed})
    if status != 200:
        metadata = (response.get("error") or {}).get("metadata") or {}
        for field in ("limit_source", "provider_name"):
            if isinstance(metadata.get(field), str) and not SAFE.search(metadata[field]):
                receipt[field] = metadata[field][:120]
        receipt["upstreamCodes"] = upstream_codes(metadata)
        receipt["headers"] = {name: headers.get(name) for name in
                              ("Retry-After", "X-RateLimit-Reset", "X-OpenRouter-Error-Origin")}
        try:
            receipt["retryDelaySeconds"] = round(retry_delay(headers))
        except (TypeError, ValueError, OverflowError):
            receipt["retryDelaySeconds"] = None
    else:
        usage = response.get("usage") or {}
        cost, byok = usage.get("cost"), usage.get("is_byok")
        generation = response.get("id", "")
        if (cost is not None and not zero(cost)) or (byok is not None and byok is not False):
            raise ValueError("billing was charged or BYOK was used")
        if cost is None or byok is None:
            require(REQUEST_ID.fullmatch(generation), "invalid generation id")
            info = catalogue("generation?id=" + generation, key)
            require(info["id"] == generation and zero(info.get("total_cost")) and info.get("is_byok") is False,
                    "free billing not verified")
        receipt.update({"model": response.get("model"), "provider": response.get("provider"), "usage": usage,
                        "verifiedCostUsd": 0, "verifiedBYOK": False})
        require(receipt["provider"] == PROVIDER and receipt["model"] in {MODEL, REVISION + ":free"}, "unexpected response route")
        choices = response.get("choices", [])
        require(len(choices) == 1, "unexpected response choices")
        item, = choices
        content = item.get("message", {}).get("content")
        if isinstance(content, str) and not SAFE.search(content):
            receipt["content"] = content
        receipt["finish"] = item.get("finish_reason")
    write(output, receipt)
    return receipt


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--source", required=True, type=Path)
    cli.add_argument("--tokenizer", required=True, type=Path)
    cli.add_argument("--out", required=True, type=Path)
    cli.add_argument("--key-file", type=Path)
    cli.add_argument("--format", choices=VERSIONS, default=VERSION)
    cli.add_argument("cases", nargs="+", help="case[.label], or tokens-N[.label]")
    args = cli.parse_args()
    counter = GemmaTokens(args.tokenizer)
    args.out.mkdir(parents=True, exist_ok=True)
    key = args.key_file.read_text(encoding="utf-8-sig").strip() if args.key_file else None
    if key:
        require(re.fullmatch(r"sk-or-v1-[a-zA-Z0-9_-]{16,}", key), "invalid credential format")
    prior = [load(path) for path in args.out.glob("*-response.json")] if key else []
    delay = 0
    if prior:
        last = max(prior, key=lambda row: row["startedAt"])
        cooldown = max(65, last.get("retryDelaySeconds") or 0) + last.get("elapsedMs", 0) / 1000
        delay = max(0, cooldown - (datetime.now(timezone.utc) - datetime.fromisoformat(last["startedAt"])).total_seconds())
        require(delay <= 180, "Retry-After exceeds this experiment's wait window")
    for label in args.cases:
        require(re.fullmatch(r"[\w.-]+", label) and ".." not in label, "invalid case label")
        name = label.split(".")[0]
        if name.startswith("tokens-"):
            original, system, schema = ladder(counter, int(name.split("-")[1]))
            packed, instructions = original, system
        else:
            original, system, schema = originals(args.source, name)
            packed = transform_payload(original, version=args.format)
            instructions = system + guide(packed["catalog"])
            restored = transform_payload(packed, unpack=True)
            require(dumps(restored, sort_keys=True) == dumps(original, sort_keys=True), "lossy packing")
        before, after = build(system, original, schema), build(instructions, packed, schema)
        measured = {"original": measure(counter, before, original, system, schema),
                    "packed": measure(counter, after, packed, instructions, schema)}
        for variant, body in [("original", before), ("packed", after)]:
            write(args.out / f"{label}-{variant}.json", body)
        write(args.out / f"{label}-measure.json", measured)
        print(label, measured["original"]["chatTokens"], "->", measured["packed"]["chatTokens"], flush=True)
        if key:
            path = args.out / f"{label}-response.json"
            require(not path.exists(), "already attempted this label")
            if delay:
                time.sleep(delay)
            receipt = execute(key, after, measured["packed"], path, label)
            print(label, receipt.get("status"), receipt.get("limit_source"), receipt.get("usage", {}).get("prompt_tokens"), flush=True)
            if receipt.get("status") in {401, 402, 403} or receipt.get("limit_source") == "openrouter_free_tier_daily":
                break
            delay = max(65, receipt.get("retryDelaySeconds") or 0)
            if delay > 180:
                break


if __name__ == "__main__":
    main()

"""Replay checked-in synthetic fixtures against exact free OpenRouter routes."""
import argparse
import copy
import json
import time
from pathlib import Path

from ai_plan_gemma_experiment import URL, NoRedirect, SAFE, free, load, write
from urllib import error, request

ROOT = Path(__file__).resolve().parents[1]
SHORT = ROOT / "app/src/debug/assets/ai-diagnostic/short.json"
CASES = ROOT / "docs/validation/ai-plan-compression/synthetic-cases.json"
OPENER = request.build_opener(NoRedirect)


def call(path, key=None, body=None):
    headers = {"Accept": "application/json", "Cache-Control": "no-store"}
    if key:
        headers["Authorization"] = f"Bearer {key}"
    if body is not None:
        headers.update({"Content-Type": "application/json", "X-OpenRouter-Cache": "false"})
        body = json.dumps(body, ensure_ascii=False, separators=(",", ":")).encode()
    start = time.monotonic()
    try:
        with OPENER.open(request.Request(URL + path, data=body, headers=headers), timeout=115) as response:
            return response.status, json.load(response), {}, round((time.monotonic() - start) * 1000)
    except error.HTTPError as failure:
        raw = SAFE.sub("[redacted]", failure.read(8192).decode(errors="replace").replace(key or "\0", "[redacted]"))
        try:
            details = json.loads(raw)
        except ValueError:
            details = {"error": {"message": raw}}
        selected = {k: failure.headers[k] for k in ("Retry-After", "X-RateLimit-Reset", "X-OpenRouter-Error-Origin")
                    if k in failure.headers}
        return failure.code, details, selected, round((time.monotonic() - start) * 1000)


def data(path, key=None):
    status, value, _, _ = call(path, key)
    if status != 200:
        raise ValueError(f"{path} HTTP {status}")
    return value["data"]


def active(item):
    from datetime import datetime, timezone
    now = datetime.now(timezone.utc)
    for name in ("expiration_date", "deprecation_date"):
        value = item.get(name)
        if value:
            end = datetime.fromisoformat(value.replace("Z", "+00:00"))
            if end.tzinfo is None:
                end = end.replace(tzinfo=timezone.utc)
            if now >= end:
                return False
    return True


def coaching_fixture(cases):
    from ai_plan_gemma_experiment import build
    context = json.loads(cases["mixed_later_1w"]["original"]["messages"][1]["content"])
    directory = ROOT / "app/src/main/assets/ai-coach"
    prompt = "\n\n".join((directory / name).read_text(encoding="utf-8").strip()
                           for name in ("common.txt", "overall.txt", "output_format.txt"))
    schema = {"type": "object", "additionalProperties": False, "required": ["diagnosis", "improvement"],
              "properties": {field: {"type": "array", "items": {"type": "string"}}
                             for field in ("diagnosis", "improvement")}}
    return build(prompt, context["history"], schema)


def run(key, route, case, fixture, reasoning_tokens=None):
    model, tag = route.split("@")
    entry = {"model": model, "tag": tag, "case": case}
    try:
        account = data("key", key)
        quota = account.get("free_model_daily_requests", {})
        entry["quota"] = {name: quota.get(name) for name in ("limit", "used", "remaining")}
        assert account["is_free_tier"] is True and quota.get("remaining") != 0, "eligible free account required"
        public = next(item for item in data("models") if item["id"] == model)
        allowed = next(item for item in data("models/user", key) if item["id"] == model)
        quote = data(f"models/{model}/endpoints")
        endpoints = [row for row in quote["endpoints"] if row["tag"] == tag or row["tag"].startswith(tag + "/")]
        assert len(endpoints) == 1 and endpoints[0]["tag"] == tag and quote["id"] == model, "ambiguous route"
        endpoint = endpoints[0]
        rev = public["canonical_slug"]
        provider = endpoint["provider_name"]
        returned_revision = rev + (":free" if model.endswith(":free") else "")
        assert endpoint["model_id"] == model and endpoint["name"] == f"{provider} | {returned_revision}", "wrong endpoint revision"
        assert all(active(item) for item in (public, allowed, quote, endpoint)), "retired"
        assert allowed["canonical_slug"] == rev and endpoint["status"] == 0, "unavailable route"
        assert all(free(item["pricing"]) for item in (public, allowed, endpoint)), "unverified pricing"
        assert all("text" in public["architecture"][f"{direction}_modalities"] for direction in ("input", "output")), "non-text route"
        params = set(endpoint["supported_parameters"])
        assert "max_tokens" in params and params.intersection(("response_format", "structured_outputs")), "JSON not supported"
        body = copy.deepcopy(fixture)
        body.update(model=model, provider={"only": [tag], "allow_fallbacks": False, "require_parameters": True,
            "max_price": {"prompt": 0, "completion": 0, "request": 0, "image": 0}})
        for field in ("reasoning", "temperature"):
            if field not in params:
                body.pop(field, None)
        body["max_tokens"] = min(body.get("max_tokens", 4096), endpoint["max_completion_tokens"])
        body["stream"] = False
        if "temperature" in params:
            body["temperature"] = 0.2
        if "reasoning" in params:
            body["reasoning"] = ({"max_tokens": reasoning_tokens} if reasoning_tokens else {"effort": "low"})
        system = body["messages"][0]["content"]
        marker = "\nReturn one JSON object conforming to this schema: "
        body["response_format"] = {"type": "json_object"}
        if "structured_outputs" in params:
            schema = (json.JSONDecoder().raw_decode(system.split(marker, 1)[1])[0] if marker in system else
                      {"type": "object", "additionalProperties": False, "required": ["diagnosis", "improvement"],
                       "properties": {field: {"type": "array", "items": {"type": "string"}}
                                      for field in ("diagnosis", "improvement")}})
            body["response_format"] = {"type": "json_schema", "json_schema": {
                "name": "workout_response", "strict": True, "schema": schema}}
        size = len(json.dumps(body, ensure_ascii=False, separators=(",", ":")).encode())
        assert size <= min(endpoint.get("max_prompt_tokens") or endpoint["context_length"],
                           endpoint["context_length"] - body["max_tokens"]), "context budget"
        entry.update(provider=provider, bytes=size, posted=True)
        status, response, headers, elapsed = call("chat/completions", key, body)
        entry.update(http=status, timeMs=elapsed, headers=headers)
        if status != 200 or response.get("error"):
            entry["error"] = response.get("error")
            return entry
        usage = response.get("usage", {})
        entry.update(generation=response.get("id"), actualModel=response.get("model"),
                     actualProvider=response.get("provider"), usage=usage)
        choice = response["choices"][0]
        content = choice.get("message", {}).get("content")
        entry.update(finish=choice.get("finish_reason"), content=SAFE.sub("[redacted]", content) if content else content)
        if "is_byok" in usage and "cost" in usage:
            billing = (usage["cost"], usage["is_byok"])
        else:
            generation = data("generation?id=" + response["id"], key)
            billing = (generation.get("total_cost"), generation.get("is_byok"))
        entry.update(cost=billing[0], byok=billing[1])
        assert billing == (0, False), "billing not verified"
        assert response.get("provider") == provider and response.get("model") in (model, returned_revision), "route mismatch"
        assert choice.get("finish_reason") == "stop", "generation incomplete"
        entry["answer"] = json.loads(entry["content"])
        if isinstance(entry["answer"], dict) and case not in ("short", "coach"):
            submitted = json.loads(body["messages"][1]["content"])
            entry["identifierMatches"] = submitted.get("requestId") == entry["answer"].get("requestId")
    except (AssertionError, KeyError, ValueError, StopIteration, OSError, IndexError, TypeError) as exc:
        entry["failure"] = SAFE.sub("[redacted]", str(exc)) if isinstance(exc, (ValueError, AssertionError)) else type(exc).__name__
    return entry


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--key-file", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--route", action="append", required=True)
    parser.add_argument("--case", action="append", default=[])
    parser.add_argument("--reasoning-tokens", type=int, help="explicit provider reasoning budget for a controlled comparison")
    args = parser.parse_args()
    key = args.key_file.read_text(encoding="utf-8-sig").strip()
    cases = load(CASES)
    rows = []
    for route in args.route:
        for case in args.case or ["short"]:
            if case == "short":
                source = load(SHORT)
            elif case == "coach":
                source = coaching_fixture(cases)
            elif case in ("experiment-raw", "experiment-v1", "experiment-v2", "experiment-v4"):
                source = load(ROOT / f"app/src/main/assets/ai-model-tests/{case.removeprefix('experiment-')}.json")
            else:
                name, variant = case.split(":")
                source = cases[name][variant]
            row = run(key, route, case, source, args.reasoning_tokens)
            rows.append(row)
            write(args.out, rows)
            print(row["model"], case, row.get("http"), row.get("finish"), row.get("failure"), flush=True)
            time.sleep(1)


if __name__ == "__main__":
    main()

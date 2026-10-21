"""Følg en opencode-jsonl live: python tools/oc-watch.py <oc-slug.jsonl> (Ctrl+C stopper)."""
import json
import sys
import time

path = sys.argv[1]
seen = set()
with open(path, encoding="utf-8") as f:
    while True:
        line = f.readline()
        if not line:
            time.sleep(0.5)
            continue
        try:
            ev = json.loads(line)
        except json.JSONDecodeError:
            continue
        part = ev.get("part") or {}
        pid = part.get("partID") or part.get("id")
        if ev.get("type") == "tool_use" and pid not in seen:
            seen.add(pid)
            inp = (part.get("state") or {}).get("input") or {}
            arg = inp.get("filePath") or inp.get("path") or inp.get("command") or inp.get("pattern") or ""
            print(f"[{part.get('tool')}] {str(arg)[:140]}", flush=True)
        elif ev.get("type") == "text" and pid not in seen and part.get("text"):
            seen.add(pid)
            print(f"\n{part['text'].strip()}\n", flush=True)

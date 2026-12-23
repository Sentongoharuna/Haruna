"""Run once per minute on an operator host. Exit 2 for a degraded service."""
import json
import sqlite3
import sys
import time
from pathlib import Path
from urllib.request import Request, urlopen

ENDPOINT = "https://du-call-network.haruna52.chatgpt.site/health"


def check():
    start = time.monotonic()
    try:
        with urlopen(Request(ENDPOINT, headers={"Cache-Control": "no-cache"}), timeout=9) as response:
            value = json.loads(response.read(8192))
        if value.get("service") != "DU" or value.get("ready") is not True:
            raise ValueError("Service not ready")
        return (1, round((time.monotonic()-start)*1000), int(value.get("relays87", 0)),
                int(value.get("wake") is True), int(value.get("turn") is True))
    except (OSError, ValueError, TypeError, AttributeError):
        return (0, None, 0, 0, 0)


def record(db, now, sample):
    with db:
        db.execute("CREATE TABLE IF NOT EXISTS checks(minute INTEGER PRIMARY KEY,up,ms,routes,wake,turn_config)")
        db.execute("INSERT OR REPLACE INTO checks VALUES(?,?,?,?,?,?)", (now, *sample))
        db.execute("DELETE FROM checks WHERE minute<=?", (now-1440,))
    total, up, latency, pushed, backed = db.execute(
        "SELECT count(*),sum(up),avg(ms),sum(wake),sum(routes>=3) FROM checks").fetchone()
    ok, ms, routes, wake, turn = sample
    warnings = []
    if not ok:
        warnings.append("Signalling health check failed")
    else:
        if not wake:
            warnings.append("Firebase wake unavailable")
        if not turn or routes < 3:
            warnings.append("Fewer than three dedicated TURN routes configured")
    return dict(utc_minute=now, reachable=bool(ok), response_ms=ms, dedicated_routes=routes,
                push_configured=bool(wake), warnings=warnings,
                last_24h=dict(observed_minutes=total, unobserved_minutes=1440-total,
                              successful_checks=up, mean_response_ms=latency,
                              minutes_push_configured=pushed, minutes_three_routes=backed))


if __name__ == "__main__":
    db = sqlite3.connect(Path(sys.argv[1]) if len(sys.argv)>1 else "health90.sqlite")
    state = record(db, int(time.time()//60), check())
    print(json.dumps(state))
    for warning in state["warnings"]:
        print(warning, file=sys.stderr)
    sys.exit(2 if state["warnings"] else 0)

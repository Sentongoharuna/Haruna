"""Generate or summarise anonymised locked-phone trials. Python 3 standard library."""
import argparse
import csv
from collections import defaultdict
from pathlib import Path
from statistics import median

fields = "device network mode locked repeat push_ms received_ms posted_ms focus_ms visible_ms audible_ms answer_to_audio_ms handover_gap_ms result".split()
intervals = ("10m", "1h", "6h", "overnight")


def template(path, repeats):
    with path.open("x", newline="") as f:
        writer = csv.writer(f, lineterminator="\n")
        writer.writerow(fields)
        for device in ("cover", "unfolded"):
            for network in ("WiFi", "cellular"):
                for mode in ("listener", "push-only", "both"):
                    for locked in intervals:
                        for i in range(1, repeats+1):
                            writer.writerow([device, network, mode, locked, i] + [""]*(len(fields)-5))


def report(path):
    groups = defaultdict(list)
    with path.open(newline="") as f:
        reader = csv.DictReader(f)
        if reader.fieldnames != fields:
            raise ValueError("Unexpected columns")
        for line, row in enumerate(reader, 2):
            status = row["result"]
            if status not in ("", "rang", "missed", "blocked"):
                raise ValueError(f"Line {line} has unknown result")
            for name in fields[5:-1]:
                if row[name] and (not row[name].isdigit() or int(row[name]) < 0):
                    raise ValueError(f"Line {line} requires non-negative integer milliseconds")
            if (status == "rang") != bool(row["audible_ms"]):
                raise ValueError(f"Line {line} requires a time only for audible ringing")
            groups[tuple(row[k] for k in fields[:4])].append(row)
    for group, rows in groups.items():
        done = [r for r in rows if r["result"]]
        times = [int(r["audible_ms"]) for r in done if r["result"] == "rang"]
        visible = sum(bool(r["visible_ms"]) for r in done)
        blocked = sum(r["result"] == "blocked" for r in done)
        print(*group, f"completed={len(done)}/{len(rows)}", f"blocked={blocked}",
              f"visible={visible}/{len(done)}", f"audible={len(times)}/{len(done)}", f"under3s={sum(t<3000 for t in times)}/{len(done)}",
              "median_ms="+(str(median(times)) if times else "unknown"))
        for key, limit in [("visible_ms", 3000), ("focus_ms", 3000), ("answer_to_audio_ms", 2000), ("handover_gap_ms", 1000)]:
            values = [int(r[key]) for r in done if r[key]]
            if values:
                print(" ", key, f"under_target={sum(v<limit for v in values)}/{len(values)}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("file", type=Path)
    parser.add_argument("--create", type=int, metavar="REPEATS")
    args = parser.parse_args()
    if args.create is None:
        report(args.file)
    elif args.create > 0:
        template(args.file, args.create)
    else:
        parser.error("Use at least one repetition")

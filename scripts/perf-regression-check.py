#!/usr/bin/env python3
"""
Parse JMeter JTL results and compare against a baseline.
Exit non-zero if regression is detected.
"""

import argparse
import csv
import json
import math
import statistics
import sys
import xml.etree.ElementTree as ET


def percentile(values, pct):
    if not values:
        return 0.0
    values_sorted = sorted(values)
    k = math.ceil((pct / 100.0) * len(values_sorted)) - 1
    k = max(0, min(k, len(values_sorted) - 1))
    return float(values_sorted[k])


def parse_csv(path):
    samples = []
    with open(path, "r", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        for row in reader:
            if not row:
                continue
            try:
                elapsed = float(row.get("elapsed") or row.get("Latency") or 0)
                ts = int(row.get("timeStamp") or 0)
                success = str(row.get("success", "true")).lower() == "true"
            except (ValueError, TypeError):
                continue
            samples.append((ts, elapsed, success))
    return samples


def parse_xml(path):
    samples = []
    tree = ET.parse(path)
    root = tree.getroot()
    for elem in root.iter():
        if elem.tag not in ("httpSample", "sample"):
            continue
        try:
            elapsed = float(elem.attrib.get("t", "0"))
            ts = int(elem.attrib.get("ts", "0"))
            success = elem.attrib.get("s", "true") == "true"
        except (ValueError, TypeError):
            continue
        samples.append((ts, elapsed, success))
    return samples


def parse_jtl(path):
    with open(path, "r", encoding="utf-8") as handle:
        head = handle.read(256)
    if head.lstrip().startswith("<?xml"):
        return parse_xml(path)
    return parse_csv(path)


def load_baseline(path):
    with open(path, "r", encoding="utf-8") as handle:
        return json.load(handle)


def main():
    parser = argparse.ArgumentParser(description="Compare JMeter results with baseline")
    parser.add_argument("--input", required=True, help="Path to JTL file")
    parser.add_argument("--baseline", required=True, help="Path to baseline JSON")
    parser.add_argument("--output", help="Optional summary JSON output path")
    args = parser.parse_args()

    baseline = load_baseline(args.baseline)
    base = baseline.get("baseline", {})
    tol = baseline.get("tolerance", {})
    min_samples = baseline.get("min_samples", 1)

    samples = parse_jtl(args.input)
    if not samples:
        print("No samples found in JTL file")
        sys.exit(2)

    timestamps = [s[0] for s in samples if s[0] > 0]
    elapsed = [s[1] for s in samples]
    failures = [s for s in samples if not s[2]]

    total = len(samples)
    error_count = len(failures)
    error_rate = error_count / total if total else 0.0
    avg_ms = statistics.mean(elapsed) if elapsed else 0.0
    p95_ms = percentile(elapsed, 95)

    duration_ms = (max(timestamps) - min(timestamps)) if len(timestamps) >= 2 else 0
    duration_s = duration_ms / 1000.0 if duration_ms > 0 else 0.0
    throughput = (total / duration_s) if duration_s > 0 else 0.0

    summary = {
        "samples": total,
        "errors": error_count,
        "error_rate": round(error_rate, 4),
        "avg_ms": round(avg_ms, 2),
        "p95_ms": round(p95_ms, 2),
        "throughput_rps": round(throughput, 2),
        "duration_s": round(duration_s, 2),
    }

    if args.output:
        with open(args.output, "w", encoding="utf-8") as handle:
            json.dump(summary, handle, ensure_ascii=False, indent=2)

    print("Performance summary:")
    print(json.dumps(summary, ensure_ascii=False, indent=2))

    if total < min_samples:
        print(f"Sample count {total} < min_samples {min_samples}")
        sys.exit(2)

    checks = []

    def check_upper(metric, value):
        base_value = base.get(metric)
        if base_value is None:
            return True, None
        multiplier = tol.get(metric, 1.0)
        max_allowed = base_value * multiplier
        return value <= max_allowed, max_allowed

    def check_lower(metric, value):
        base_value = base.get(metric)
        if base_value is None:
            return True, None
        multiplier = tol.get(metric, 1.0)
        min_allowed = base_value * multiplier
        return value >= min_allowed, min_allowed

    checks.append(("avg_ms",) + check_upper("avg_ms", avg_ms))
    checks.append(("p95_ms",) + check_upper("p95_ms", p95_ms))
    checks.append(("error_rate",) + check_upper("error_rate", error_rate))
    checks.append(("throughput_rps",) + check_lower("throughput_rps", throughput))

    failed = []
    for metric, ok, bound in checks:
        if not ok:
            failed.append((metric, bound))

    if failed:
        for metric, bound in failed:
            print(f"Regression detected: {metric} exceeds threshold {bound}")
        sys.exit(3)

    print("Performance regression check passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())

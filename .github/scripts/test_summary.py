#!/usr/bin/env python3
"""Prints a Markdown table of the test results that Gradle left in the build folders.

It reads the JUnit XML files of every test task, so it also covers tasks that Gradle skipped as up to
date. It runs no tests itself. CI appends the table to the summary page of the run; locally it shows
the last results:

    python3 .github/scripts/test_summary.py
"""

import pathlib
import xml.etree.ElementTree as ElementTree

ROOT = pathlib.Path(__file__).resolve().parents[2]


def collect():
    """Returns {Gradle task path: [tests, failed, skipped]} for every task with results."""
    totals = {}
    for report in ROOT.glob("**/build/test-results/*/TEST-*.xml"):
        parts = report.relative_to(ROOT).parts
        task = ":" + ":".join(parts[: parts.index("build")] + (parts[-2],))
        suite = ElementTree.parse(report).getroot()
        total = totals.setdefault(task, [0, 0, 0])
        total[0] += int(suite.get("tests", 0))
        total[1] += int(suite.get("failures", 0)) + int(suite.get("errors", 0))
        total[2] += int(suite.get("skipped", 0))
    return totals


def main():
    totals = collect()
    print("### Test results\n")
    if not totals:
        print("No test results found.")
        return
    print("| Task | Tests | Passed | Failed | Skipped |")
    print("|---|---|---|---|---|")
    for task, (tests, failed, skipped) in sorted(totals.items()):
        print(f"| `{task}` | {tests} | {tests - failed - skipped} | {failed} | {skipped} |")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Summarise backend tests, Checkstyle, JaCoCo and SpotBugs for a GitHub Actions run.

Writes a Markdown summary to $GITHUB_STEP_SUMMARY and emits workflow
annotations (::warning / ::error) for Checkstyle and SpotBugs findings.
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TARGET = ROOT / "backend" / "target"
MAX_ANNOTATIONS = 50
MAX_TABLE_ROWS = 100


def rel(path: str) -> str:
    try:
        return os.path.relpath(path, ROOT)
    except ValueError:
        return path


def escape_cell(text: str) -> str:
    return text.replace("|", "\\|").replace("\n", " ")


def annotate(level: str, file: str, line: str, title: str, message: str) -> None:
    message = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    def escape_property(value: str) -> str:
        return (value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
                .replace(",", "%2C").replace(":", "%3A"))

    file, line, title = (escape_property(value) for value in (file, line, title))
    print(f"::{level} file={file},line={line or 1},title={title}::{message}")


def pct(covered: int, missed: int) -> str:
    total = covered + missed
    return f"{100 * covered / total:.1f}%" if total else "n/a"


def tests() -> list[str]:
    reports = sorted((TARGET / "surefire-reports").glob("TEST-*.xml"))
    if not reports:
        return ["_No Surefire test reports found._"]
    suites = [ET.parse(path).getroot() for path in reports]
    metrics = ("tests", "failures", "errors", "skipped")
    totals = {metric: sum(int(suite.get(metric, "0")) for suite in suites)
              for metric in metrics}
    lines = [f"**{totals['tests']} test(s), {totals['failures']} failure(s), "
             f"{totals['errors']} error(s), {totals['skipped']} skipped**",
             "", "| Suite | Tests | Failures | Errors | Skipped |",
             "|---|---:|---:|---:|---:|"]
    for suite in suites:
        values = " | ".join(suite.get(metric, "0") for metric in metrics)
        lines.append(f"| {escape_cell(suite.get('name', ''))} | {values} |")
    for suite in suites:
        for case in suite.findall("testcase"):
            for failure in (*case.findall("failure"), *case.findall("error")):
                name = f"{case.get('classname', '')}.{case.get('name', '')}"
                message = failure.get("message") or failure.get("type") or "Test failed"
                lines.append(f"\n- **{escape_cell(name)}:** {escape_cell(message)}")
    return lines


def checkstyle() -> list[str]:
    path = TARGET / "checkstyle-result.xml"
    if not path.exists():
        return ["_No Checkstyle report found._"]
    counts: dict[str, int] = {}
    findings = []
    for f in ET.parse(path).getroot().iter("file"):
        for e in f.iter("error"):
            sev = e.get("severity", "error")
            counts[sev] = counts.get(sev, 0) + 1
            findings.append((sev, rel(f.get("name", "")), e.get("line", ""),
                             e.get("source", "").rsplit(".", 1)[-1], e.get("message", "")))
    detail = ", ".join(f"{k}: {v}" for k, v in sorted(counts.items()))
    lines = [f"**{len(findings)} violation(s)**" + (f" ({detail})" if detail else "")]
    if findings:
        lines += ["", "| Severity | Location | Rule | Message |", "|---|---|---|---|"]
        for sev, name, line, rule, msg in findings[:MAX_TABLE_ROWS]:
            lines.append(f"| {sev} | `{name}:{line}` | {rule} | {escape_cell(msg)} |")
        if len(findings) > MAX_TABLE_ROWS:
            lines.append(f"\n_…and {len(findings) - MAX_TABLE_ROWS} more._")
    for sev, name, line, rule, msg in findings[:MAX_ANNOTATIONS]:
        annotate("error" if sev == "error" else "warning", name, line, f"Checkstyle: {rule}", msg)
    return lines


def jacoco() -> list[str]:
    path = TARGET / "site" / "jacoco" / "jacoco.xml"
    if not path.exists():
        return ["_No JaCoCo report found._"]
    root = ET.parse(path).getroot()
    lines = ["| Metric | Covered | Missed | Coverage |", "|---|---:|---:|---:|"]
    for c in root.findall("counter"):
        covered, missed = int(c.get("covered", 0)), int(c.get("missed", 0))
        lines.append(f"| {c.get('type', '').title()} | {covered} | {missed} | {pct(covered, missed)} |")

    def package_pct(el: ET.Element, kind: str) -> str:
        c = next((x for x in el.findall("counter") if x.get("type") == kind), None)
        return "n/a" if c is None else pct(int(c.get("covered", 0)), int(c.get("missed", 0)))

    lines += ["", "| Package | Instructions | Branches |", "|---|---:|---:|"]
    for p in root.findall("package"):
        name = p.get("name", "").replace("/", ".")
        lines.append(f"| `{name}` | {package_pct(p, 'INSTRUCTION')} | {package_pct(p, 'BRANCH')} |")
    return lines


def spotbugs() -> list[str]:
    path = TARGET / "spotbugsXml.xml"
    if not path.exists():
        return ["_No SpotBugs report found._"]
    bugs = ET.parse(path).getroot().findall("BugInstance")
    lines = [f"**{len(bugs)} bug(s)**"]
    if bugs:
        lines += ["", "| Priority | Category | Type | Location |", "|---|---|---|---|"]
    prio = {"1": "High", "2": "Medium", "3": "Low"}
    for b in bugs[:MAX_TABLE_ROWS]:
        sl = b.find("SourceLine")
        loc = f"backend/src/main/java/{sl.get('sourcepath', '')}:{sl.get('start', '')}" if sl is not None else ""
        lines.append(f"| {prio.get(b.get('priority'), b.get('priority'))} | {b.get('category')} "
                     f"| {b.get('type')} | `{loc}` |")
    for b in bugs[:MAX_ANNOTATIONS]:
        sl = b.find("SourceLine")
        if sl is None:
            continue
        msg = b.findtext("LongMessage") or b.get("type", "")
        annotate("warning", "backend/src/main/java/" + sl.get("sourcepath", ""), sl.get("start", ""),
                 f"SpotBugs: {b.get('type')}", msg)
    return lines


def main() -> int:
    out = ["## Backend tests and analysis", "",
           "### Tests", "", *tests(), "",
           "### Checkstyle", "", *checkstyle(), "",
           "### JaCoCo coverage", "", *jacoco(), "",
           "### SpotBugs", "", *spotbugs(), ""]
    text = "\n".join(out)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    print(text)
    if summary:
        with open(summary, "a", encoding="utf-8") as fh:
            fh.write(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Collect public GitHub statistics for the Wattmeter repository.

Writes:
  docs/stats.json      history of weekly snapshots + current release/commit data
  docs/STATS.md        human-readable table
  docs/badges/*.svg    self-hosted badges (no shields.io)

Only public repository data is used. The workflow supplies GITHUB_TOKEN; no
personal access token or private traffic data is involved.
"""

import json
import os
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone
from pathlib import Path
from xml.sax.saxutils import escape

API = "https://api.github.com"
REPO = os.environ.get("GITHUB_REPOSITORY", "mrtaxi/wattmeter")
TOKEN = os.environ.get("GITHUB_TOKEN", "").strip()
ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs"
BADGES = DOCS / "badges"


def api(path, retries=1):
    url = API + path
    headers = {
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "wattmeter-stats",
    }
    if TOKEN:
        headers["Authorization"] = "Bearer " + TOKEN

    last = None
    for attempt in range(retries):
        req = urllib.request.Request(url, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=30) as response:
                return json.load(response)
        except urllib.error.HTTPError as exc:
            last = exc
            # GitHub returns 202 while it computes commit statistics.
            if exc.code == 202 and attempt + 1 < retries:
                time.sleep(3)
                continue
            if exc.code == 404:
                return None
            raise
    if last is not None:
        raise last
    return None


def iso_now():
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat()


def today():
    return datetime.now(timezone.utc).strftime("%Y-%m-%d")


def read_json(path):
    try:
        with path.open(encoding="utf-8") as handle:
            return json.load(handle)
    except (OSError, ValueError):
        return None


def write_if_changed(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        try:
            if path.read_text(encoding="utf-8") == text:
                return False
        except OSError:
            pass
    path.write_text(text, encoding="utf-8")
    return True


def collect_release(release):
    assets = []
    for asset in release.get("assets") or []:
        assets.append({
            "name": asset.get("name") or "",
            "downloads": int(asset.get("download_count") or 0),
            "size": int(asset.get("size") or 0),
        })
    downloads = sum(asset["downloads"] for asset in assets)
    return {
        "tag": release.get("tag_name") or "",
        "name": release.get("name") or release.get("tag_name") or "",
        "published_at": release.get("published_at") or "",
        "prerelease": bool(release.get("prerelease")),
        "downloads": downloads,
        "assets": assets,
    }


def activity_from_commits():
    """Fallback while GitHub is still computing /stats/commit_activity.

    Counts public commits into Monday-based UTC weeks. Includes automated
    commits on purpose: the goal is visible movement, not human-only effort.
    """
    now = datetime.now(timezone.utc)
    since = now - timedelta(weeks=52)
    start = (since.replace(hour=0, minute=0, second=0, microsecond=0)
             - timedelta(days=since.weekday()))

    buckets = {}
    page = 1
    try:
        while page <= 20:
            query = (
                f"/repos/{REPO}/commits?since={since.isoformat()}"
                f"&until={now.isoformat()}&per_page=100&page={page}"
            )
            rows = api(query)
            if not rows:
                break
            for row in rows:
                raw = ((row.get("commit") or {}).get("author") or {}).get("date")
                if not raw:
                    continue
                try:
                    dt = datetime.fromisoformat(raw.replace("Z", "+00:00"))
                except ValueError:
                    continue
                week = (dt.replace(hour=0, minute=0, second=0, microsecond=0)
                        - timedelta(days=dt.weekday()))
                key = int(week.timestamp())
                buckets[key] = buckets.get(key, 0) + 1
            if len(rows) < 100:
                break
            page += 1
    except Exception as exc:
        print(f"commit fallback failed: {exc}", file=sys.stderr)
        return []

    week = start
    while week <= now:
        buckets.setdefault(int(week.timestamp()), 0)
        week += timedelta(weeks=1)

    return [
        {"week": key, "total": buckets[key]}
        for key in sorted(buckets)
    ]


def badge(label, value, color="#A3E635"):
    label = str(label)
    value = str(value)
    label_width = max(48, int(len(label) * 6.6) + 12)
    value_width = max(34, int(len(value) * 6.6) + 12)
    width = label_width + value_width
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="20" '
        f'role="img" aria-label="{escape(label)}: {escape(value)}">'
        f'<rect width="{label_width}" height="20" fill="#555"/>'
        f'<rect x="{label_width}" width="{value_width}" height="20" fill="{color}"/>'
        f'<text x="{label_width / 2:.1f}" y="14" fill="#fff" '
        f'font-family="Verdana,DejaVu Sans,sans-serif" font-size="11" '
        f'text-anchor="middle">{escape(label)}</text>'
        f'<text x="{label_width + value_width / 2:.1f}" y="14" fill="#111" '
        f'font-family="Verdana,DejaVu Sans,sans-serif" font-size="11" '
        f'text-anchor="middle">{escape(value)}</text>'
        f'</svg>\n'
    )


def render_markdown(data):
    snapshots = data.get("snapshots") or []
    releases = data.get("releases") or []
    lines = [
        "# Repository statistics",
        "",
        f"Updated: `{data['generated_at']}`",
        "",
        f"Repository: <https://github.com/{REPO}>",
        "",
        "Downloads are cumulative release-asset downloads, not unique users.",
        "",
        "| Date | Stars | Forks | Watchers | Issues/PRs | Downloads | Commits/week |",
        "|---|---:|---:|---:|---:|---:|---:|",
    ]
    for snap in snapshots:
        lines.append(
            "| {date} | {stars} | {forks} | {watchers} | {issues} | {downloads} | {commits} |".format(
                date=snap.get("date", ""),
                stars=snap.get("stars", 0),
                forks=snap.get("forks", 0),
                watchers=snap.get("watchers", 0),
                issues=snap.get("open_issues", 0),
                downloads=snap.get("downloads", 0),
                commits=snap.get("commits_week", 0),
            )
        )
    if not snapshots:
        lines.append("| — | — | — | — | — | — | — |")

    lines += [
        "",
        "## Releases",
        "",
        "| Release | Published | Downloads | Pre-release |",
        "|---|---|---:|---|",
    ]
    for release in releases:
        lines.append(
            "| `{tag}` | {date} | {downloads} | {pre} |".format(
                tag=release.get("tag", ""),
                date=(release.get("published_at") or "")[:10],
                downloads=release.get("downloads", 0),
                pre="yes" if release.get("prerelease") else "",
            )
        )
    if not releases:
        lines.append("| — | — | — | — |")

    lines += [
        "",
        "The table and badges are generated weekly and when a release is "
        "published by `.github/workflows/stats.yml` from the public GitHub API.",
        "",
    ]
    return "\n".join(lines)


def main():
    repo = api(f"/repos/{REPO}")
    if not repo:
        print(f"cannot read repository {REPO}", file=sys.stderr)
        return 1

    releases_raw = api(f"/repos/{REPO}/releases?per_page=100") or []
    releases = [collect_release(r) for r in releases_raw if not r.get("draft")]
    releases.sort(key=lambda r: r.get("published_at") or "", reverse=True)

    activity_raw = api(f"/repos/{REPO}/stats/commit_activity", retries=4) or []
    activity = [
        {"week": int(w.get("week") or 0), "total": int(w.get("total") or 0)}
        for w in activity_raw
        if w.get("week")
    ]
    if not activity:
        activity = activity_from_commits()
    commits_week = activity[-1]["total"] if activity else 0

    total_downloads = sum(r["downloads"] for r in releases)
    latest_tag = releases[0]["tag"] if releases else "none"
    snapshot = {
        "date": today(),
        "stars": int(repo.get("stargazers_count") or 0),
        "forks": int(repo.get("forks_count") or 0),
        "watchers": int(repo.get("subscribers_count") or 0),
        "open_issues": int(repo.get("open_issues_count") or 0),
        "downloads": total_downloads,
        "release_downloads": {r["tag"]: r["downloads"] for r in releases},
        "commits_week": commits_week,
    }

    old = read_json(DOCS / "stats.json") or {}
    snapshots = old.get("snapshots") or []
    # A manual re-run on the same day replaces that day's snapshot.
    if snapshots and snapshots[-1].get("date") == snapshot["date"]:
        snapshots[-1] = snapshot
    else:
        snapshots.append(snapshot)
    snapshots.sort(key=lambda s: s.get("date", ""))

    data = {
        "repository": REPO,
        "generated_at": iso_now(),
        "snapshots": snapshots,
        "commit_activity": activity,
        "releases": releases,
    }

    write_if_changed(
        DOCS / "stats.json",
        json.dumps(data, ensure_ascii=False, indent=2) + "\n",
    )
    write_if_changed(DOCS / "STATS.md", render_markdown(data))

    if snapshots:
        last = snapshots[-1]
        write_if_changed(BADGES / "stars.svg",
                         badge("stars", last["stars"]))
        write_if_changed(BADGES / "forks.svg",
                         badge("forks", last["forks"]))
        write_if_changed(BADGES / "issues.svg",
                         badge("issues", last["open_issues"]))
        write_if_changed(BADGES / "downloads.svg",
                         badge("downloads", last["downloads"]))
        write_if_changed(BADGES / "release.svg",
                         badge("release", latest_tag, "#FF8A00"))

    print(
        f"{REPO}: stars={snapshot['stars']} forks={snapshot['forks']} "
        f"downloads={snapshot['downloads']} commits/week={snapshot['commits_week']} "
        f"releases={len(releases)}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

#!/usr/bin/env python3
"""Tidy the Radarr and Sonarr libraries. Runs on the NAS host, which holds the API keys.

    scp scripts/arr-library.py nas:/tmp/
    ssh nas sudo nix shell nixpkgs#python3 --command python3 /tmp/arr-library.py profiles [--apply]
    ssh nas sudo nix shell nixpkgs#python3 --command python3 /tmp/arr-library.py languages [--search]

profiles   Gives each movie and series the profile Recyclarr keeps for what is on disk: 4K if most of
           its files are 2160p, 1080p otherwise. Titles without files keep 4K if they already had a
           4K profile, picked by hand. Without --apply it only prints the plan.
languages  Lists the movies and series without a Spanish audio track, from the languages Radarr and
           Sonarr read from each file. Untagged tracks (und) are listed apart: they may well be
           Spanish, as in many DVD rips. With --search it asks Radarr and Sonarr to search for the
           tagged ones; the profiles' scores grab a Spanish release only if it beats the file.
"""
import collections
import json
import re
import subprocess
import sys
import urllib.request

APPS = {"radarr": 7878, "sonarr": 8989}
UHD_PROFILE, HD_PROFILE = "4K", "1080p"
UHD_PROFILES_BY_HAND = {"Ultra-HD", UHD_PROFILE}
UHD_MIN_HEIGHT = 1600  # 2160p, scope-cropped 4K (3840x1600) included
SPANISH = {"spa", "spanish", "es", "esp"}
UNTAGGED = {"und", "unknown"}


def client(app):
    key = re.search(r"<ApiKey>(.*?)</ApiKey>", open(f"/data/{app}/config.xml").read()).group(1)
    ip = subprocess.check_output(
        ["k3s", "kubectl", "-n", "arr", "get", "svc", app, "-o", "jsonpath={.spec.clusterIP}"]
    ).decode()

    def api(path, body=None, method=None):
        request = urllib.request.Request(
            f"http://{ip}:{APPS[app]}/api/v3/{path}",
            data=json.dumps(body).encode() if body is not None else None,
            # Allowed Hosts rejects the Service IP as Host.
            headers={"X-Api-Key": key, "Host": "localhost", "Content-Type": "application/json"},
            method=method,
        )
        return json.load(urllib.request.urlopen(request, timeout=300))

    return api


class Library:
    def __init__(self, app):
        self.app = app
        self.api = client(app)
        self.radarr = app == "radarr"
        self.items = self.api("movie" if self.radarr else "series")
        self._files = {}

    def files(self, item):
        if self.radarr:
            return [item["movieFile"]] if item.get("hasFile") else []
        if item["id"] not in self._files:
            self._files[item["id"]] = self.api(f"episodefile?seriesId={item['id']}")
        return self._files[item["id"]]

    def search(self, ids):
        command = {"name": "MoviesSearch", "movieIds": ids} if self.radarr else {"name": "EpisodeSearch", "episodeIds": ids}
        return self.api("command", command, "POST")

    def episode_ids(self, item):
        return {e["episodeFileId"]: e["id"] for e in self.api(f"episode?seriesId={item['id']}") if e.get("episodeFileId")}

    def set_profile(self, items, profile_id):
        editor, ids = ("movie/editor", "movieIds") if self.radarr else ("series/editor", "seriesIds")
        self.api(editor, {ids: [i["id"] for i in items], "qualityProfileId": profile_id}, "PUT")


def height(file):
    """The parsed quality's height, else the one read from the video itself."""
    parsed = file["quality"]["quality"].get("resolution") or 0
    if parsed:
        return parsed
    read = re.match(r"\d+x(\d+)", (file.get("mediaInfo") or {}).get("resolution", ""))
    return int(read.group(1)) if read else 0


def audio_languages(file):
    """The tagged audio languages of a file; untagged tracks are left out."""
    raw = (file.get("mediaInfo") or {}).get("audioLanguages", "")
    return {lang.strip().lower() for lang in re.split(r"[/,]", raw) if lang.strip()} - UNTAGGED


def profiles(library, apply):
    ids = {p["name"]: p["id"] for p in library.api("qualityprofile")}
    names = {v: k for k, v in ids.items()}
    moves = collections.defaultdict(list)
    for item in library.items:
        heights = [h for h in map(height, library.files(item)) if h]
        if heights:
            uhd = sum(h >= UHD_MIN_HEIGHT for h in heights) * 2 > len(heights)
        else:
            uhd = names[item["qualityProfileId"]] in UHD_PROFILES_BY_HAND
        target = UHD_PROFILE if uhd else HD_PROFILE
        if item["qualityProfileId"] != ids[target]:
            moves[target].append(item)

    print(f"== {library.app}: {len(library.items)} titles")
    for target, items in moves.items():
        sources = collections.Counter(names[i["qualityProfileId"]] for i in items)
        print(f"   -> {target}: {len(items)} {dict(sources)}")
    uhd = [i["title"] for i in moves[UHD_PROFILE]]
    if uhd:
        print(f"   new {UHD_PROFILE}: {', '.join(sorted(uhd))}")
    if apply:
        for target, items in moves.items():
            library.set_profile(items, ids[target])
        now = collections.Counter(
            names[i["qualityProfileId"]]
            for i in library.api("movie" if library.radarr else "series")
        )
        print(f"   applied: {dict(now)}")


def languages(library, search):
    print(f"== {library.app}: titles without Spanish audio")
    missing, untagged, to_search = [], [], []
    for item in library.items:
        files = library.files(item)
        if not files:
            continue
        langs = [audio_languages(f) for f in files]
        if not any(langs):
            untagged.append(item["title"])
            continue
        without = [f for f, l in zip(files, langs) if l and not l & SPANISH]
        if without:
            if library.radarr:
                to_search.append(item["id"])
            else:
                episodes = library.episode_ids(item)
                to_search += [episodes[f["id"]] for f in without if f["id"] in episodes]
            found = sorted(set().union(*(audio_languages(f) for f in without)))
            share = "" if library.radarr else f" ({len(without)}/{len(files)} episodes)"
            missing.append(f"{item['title']}{share}: {', '.join(found)}")
    for line in sorted(missing):
        print(f"   {line}")
    print(f"   total: {len(missing)}")
    if untagged:
        print(f"   untagged audio only ({len(untagged)}): {', '.join(sorted(untagged))}")
    if search and to_search:
        library.search(to_search)
        print(f"   searching {len(to_search)} {'movies' if library.radarr else 'episodes'}")


def main():
    if len(sys.argv) < 2 or sys.argv[1] not in ("profiles", "languages"):
        sys.exit(__doc__)
    for app in APPS:
        library = Library(app)
        if sys.argv[1] == "profiles":
            profiles(library, "--apply" in sys.argv)
        else:
            languages(library, "--search" in sys.argv)


if __name__ == "__main__":
    main()

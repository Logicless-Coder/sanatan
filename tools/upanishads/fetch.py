"""Downloads the raw Wikisource pages for the Upanishads into a work folder.

    python3 tools/upanishads/fetch.py work

Sanskrit comes from sa.wikisource. English comes from the proofread scans of Max Müller's
translation (Sacred Books of the East, vols. 1 and 15) on en.wikisource. Go slowly: the site
limits how fast pages can be read.
"""
import os, sys, time, urllib.parse, urllib.request

SANSKRIT = {
    "isha": ["ईशोपनिषत्"],
    "kena": ["केनोपनिषद्"],
    "katha": [f"कठोपनिषत्/{a}/{v}" for a in ("प्रथमोध्यायः", "द्वितीयोध्यायः")
              for v in ("प्रथमवल्ली", "द्वितीयवल्ली", "तृतीयवल्ली")],
    "mundaka": ["मुण्डकोपनिषद्"],
    "mandukya": ["माण्डुक्योपनिषत्"],
}
ENGLISH = {"isha": (1, 425, 428), "kena": (1, 261, 267), "katha": (15, 61, 84), "mundaka": (15, 87, 102)}


def get(site, title, out):
    url = f"https://{site}.wikisource.org/w/index.php?action=raw&title=" + urllib.parse.quote(title)
    req = urllib.request.Request(url, headers={"User-Agent": "sanskrit-text-tools/1.0"})
    for attempt in range(5):
        try:
            data = urllib.request.urlopen(req).read()
            break
        except Exception as e:
            print("retry", title, e)
            time.sleep(20 * (attempt + 1))
    else:
        raise SystemExit("could not fetch " + title)
    open(out, "wb").write(data)
    time.sleep(1)


if __name__ == "__main__":
    work = sys.argv[1]
    os.makedirs(work, exist_ok=True)
    for name, titles in SANSKRIT.items():
        for i, t in enumerate(titles, 1):
            get("sa", t, f"{work}/sa-{name}-{i}.txt")
    for name, (vol, a, b) in ENGLISH.items():
        for p in range(a, b + 1):
            get("en", f"Page:Sacred Books of the East - Volume {vol}.djvu/{p}", f"{work}/en-{name}-{p}.txt")

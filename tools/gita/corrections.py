"""Applies the reviewed corrections to data/bhagavad-gita.json, in place. Safe to run twice.

    python3 tools/gita/corrections.py data/bhagavad-gita.json

Every reading below was found by checking the Wikisource chapter pages against two other
editions (the Mahabharata's Bhishma Parva 25-42 on sa.wikisource, and the Sanskrit printed in
Besant's book) and against the metre, which should give 8 or 11 syllables to a quarter.
"""
import json, re, sys

FIXES = {  # verse: (as transcribed, corrected)
    "1.22": ("निरिक्षेऽहं", "निरीक्षेऽहं"),
    "2.6": ("जिजीविषाम- स्तेऽवस्थिताः", "जिजीविषामस्तेऽवस्थिताः"),
    "5.5": ("स: पश्यति", "स पश्यति"),
    "5.8": ("पश्यञ्श्रृण्वन्", "पश्यञ्शृण्वन्"),
    "16.19": ("क्रुरान्", "क्रूरान्"),
    "18.51": ("विशुद्ध्या युक्तो", "विशुद्धया युक्तो"),
}
# In these verses the narrator speaks the first line and Arjuna the second, so the
# speaker's name belongs between the lines, not above the verse.
SPEAKER_LINE = {"1.21": 1, "1.28": 1}


def smart_quotes(s):
    s = re.sub(r"\s+", " ", s).strip()
    s = re.sub(r'(^|[\s(\[—“‘])"', r"\1“", s).replace('"', "”")
    return re.sub(r"(^|[\s(\[—“])'", r"\1‘", s).replace("'", "’")


def main(path):
    doc = json.load(open(path, encoding="utf-8"))
    for ch in doc["chapters"]:
        for v in ch["verses"]:
            v["sa"] = re.sub("[\u200c\u200d]", "", v["sa"])  # invisible joiners that split conjuncts
            if v["id"] in FIXES:
                bad, good = FIXES[v["id"]]
                assert bad in v["sa"] or good in v["sa"], v["id"]
                v["sa"] = v["sa"].replace(bad, good)
            if v["id"] in SPEAKER_LINE:
                v["speakerLine"] = SPEAKER_LINE[v["id"]]
            if v["en"]:
                v["en"] = smart_quotes(v["en"])
    doc["category"] = "From the Mahabharata"
    doc["order"] = 1
    doc["cover"] = "#A33B12"
    note = "Checked against two other editions. Misprints corrected in 1.22, 2.6, 5.5, 5.8, 16.19 and 18.51."
    doc["notes"] = [n for n in doc["notes"] if not n.startswith("Checked against")] + [note]
    json.dump(doc, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main(sys.argv[1])

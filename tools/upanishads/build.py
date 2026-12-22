"""Builds data/<name>-upanishad.json for five Upanishads from the pages saved by fetch.py.

    python3 tools/upanishads/build.py work data

Misprints in the Wikisource transcriptions are corrected only through FIXES below, so every
change to the source text can be reviewed there.
"""
import json, re, sys

DIGITS = str.maketrans("०१२३४५६७८९", "0123456789")
SA = "https://sa.wikisource.org/wiki/"
EN = "https://en.wikisource.org/wiki/Sacred_Books_of_the_East/Volume_"
LICENSE = ("Sanskrit text: ancient work, public domain; transcription by Wikisource contributors (CC BY-SA 4.0).")
MULLER = " English: F. Max Müller, The Upanishads (Sacred Books of the East, {}), public domain."

BHADRAM = ("ॐ भद्रं कर्णेभिः शृणुयाम देवा\nभद्रं पश्येमाक्षभिर्यजत्राः ।\n"
           "स्थिरैरङ्गैस्तुष्टुवांसस्तनूभि-\nर्व्यशेम देवहितं यदायुः ॥\nॐ शान्तिः शान्तिः शान्तिः ॥")

TEXTS = {
    "isha": dict(
        title="ईशोपनिषत्", titleEn="Isha Upanishad", cover="#23407A", page="ईशोपनिषत्",
        start="॥ अथ ईशोपनिषत् ॥", english="1/Vâgasaneyi-samhitâ-upanishad", vol="vol. 1, 1879",
        invocation="ॐ पूर्णमदः पूर्णमिदं पूर्णात् पूर्णमुदच्यते ।\nपूर्णस्य पूर्णमादाय पूर्णमेवावशिष्यते ॥\nॐ शान्तिः शान्तिः शान्तिः ॥",
        chapters=[("ईशोपनिषत्", None, 18)]),
    "kena": dict(
        title="केनोपनिषत्", titleEn="Kena Upanishad", cover="#1F5C4D", page="केनोपनिषद्",
        start="==प्रथमः खण्डः==", english="1/Talavakâra-upanishad", vol="vol. 1, 1879",
        invocation="ॐ आप्यायन्तु ममाङ्गानि वाक्प्राणश्चक्षुः श्रोत्रमथो बलमिन्द्रियाणि च सर्वाणि । सर्वं ब्रह्मौपनिषदं माऽहं ब्रह्म निराकुर्यां मा मा ब्रह्म निराकरोदनिराकरणमस्त्वनिराकरणं मेऽस्तु । तदात्मनि निरते य उपनिषत्सु धर्मास्ते मयि सन्तु ते मयि सन्तु ।\nॐ शान्तिः शान्तिः शान्तिः ॥",
        chapters=[("प्रथमः खण्डः", "First Part", 9), ("द्वितीयः खण्डः", "Second Part", 5),
                  ("तृतीयः खण्डः", "Third Part", 12), ("चतुर्थः खण्डः", "Fourth Part", 9)]),
    "katha": dict(
        title="कठोपनिषत्", titleEn="Katha Upanishad", cover="#7B1E42", page="कठोपनिषद्",
        start="ॐ उशन्", english="15/Katha-upanishad", vol="vol. 15, 1884",
        invocation="ॐ सह नाववतु ।\nसह नौ भुनक्तु ।\nसह वीर्यं करवावहै ।\nतेजस्वि नावधीतमस्तु ।\nमा विद्विषावहै ॥\nॐ शान्तिः शान्तिः शान्तिः ॥",
        chapters=[("प्रथमा वल्ली", "First Chapter, First Section", 29), ("द्वितीया वल्ली", "First Chapter, Second Section", 25),
                  ("तृतीया वल्ली", "First Chapter, Third Section", 17), ("प्रथमा वल्ली", "Second Chapter, First Section", 15),
                  ("द्वितीया वल्ली", "Second Chapter, Second Section", 15), ("तृतीया वल्ली", "Second Chapter, Third Section", 19)],
        parts=[("1.1", 0), ("1.2", 0), ("1.3", 0), ("2.1", 0), ("2.2", 0), ("2.3", 0)]),
    "mundaka": dict(
        title="मुण्डकोपनिषत्", titleEn="Mundaka Upanishad", cover="#8A5A00", page="मुण्डकोपनिषद्",
        start="॥ प्रथममुण्डके प्रथमः खण्डः ॥", english="15/Mundaka-upanishad", vol="vol. 15, 1884",
        invocation=BHADRAM,
        chapters=[("प्रथममुण्डके प्रथमः खण्डः", "First Mundaka, First Part", 9), ("प्रथममुण्डके द्वितीयः खण्डः", "First Mundaka, Second Part", 13),
                  ("द्वितीयमुण्डके प्रथमः खण्डः", "Second Mundaka, First Part", 10), ("द्वितीयमुण्डके द्वितीयः खण्डः", "Second Mundaka, Second Part", 11),
                  ("तृतीयमुण्डके प्रथमः खण्डः", "Third Mundaka, First Part", 10), ("तृतीयमुण्डके द्वितीयः खण्डः", "Third Mundaka, Second Part", 11)],
        parts=[("1.1", 0), ("1.2", 0), ("2.1", 0), ("2.2", 0), ("3.1", 0), ("3.2", 0)]),
    "mandukya": dict(
        title="माण्डूक्योपनिषत्", titleEn="Mandukya Upanishad", cover="#4B3478", page="माण्डुक्योपनिषत्",
        start="हरिः ओम् ।", english=None, vol=None, invocation=BHADRAM,
        chapters=[("माण्डूक्योपनिषत्", None, 12)]),
}

FIXES = {  # (as transcribed, corrected); each must occur in the source
    "kena": [("शशाकादतुम्", "शशाकादातुम्"), ("सह्येनन्नेदिष्ठं", "स ह्येनन्नेदिष्ठं"),
             ("यद्देतद्गच्छतीव", "यदेतद्गच्छतीव"), ("तसै तपो", "तस्यै तपो")],
    "katha": [("विषयाँ स्तेषु", "विषयाँस्तेषु"), ("प्राक्षरीरस्य", "प्राक् शरीरस्य"), ("यथा सर्वे प्रभिद्यन्ते", "यदा सर्वे प्रभिद्यन्ते"),
              ("नाम पुत्र आस ॥", "नाम पुत्र आस ॥ १ ॥"), ("जरयंति", "जरयन्ति"), ("सर्वेंद्रियाणां", "सर्वेन्द्रियाणां")],
    "mundaka": [("प्रवदेत ब्रह्माऽथर्वा तं", "प्रवदेत ब्रह्माऽथर्वा तां"), ("ज्ञानमयं तापः", "ज्ञानमयं तपः"), ("जायाते", "जायते"),
                ("तत्वतो", "तत्त्वतो"), ("एतस्माज्जायते प्रणो", "एतस्माज्जायते प्राणो"), ("अग्नीर्मूर्धा", "अग्निर्मूर्धा"),
                ("वायुः प्रणो", "वायुः प्राणो"), ("श्रद्ध सत्यं", "श्रद्धा सत्यं"), ("धनुः शारो", "धनुः शरो"),
                ("प्रणो ह्येष", "प्राणो ह्येष"), ("कर्मण वा", "कर्मणा वा"), ("सर्वे एकीभवन्ति", "सर्व एकीभवन्ति"),
                ("प्रतिष्ठितः ॥\nमनोमयः", "प्रतिष्ठितः ।\nमनोमयः"), ("निमग्नोऽ\nनीशया", "निमग्नो-\nऽनीशया"), ("समुद्रेऽ\nस्तं", "समुद्रे-\nऽस्तं"),
                ("प्रशान्ताः\n", "प्रशान्ताः ।\n")],
    "isha": [("भस्मांतँ", "भस्मान्तँ")],
    "mandukya": [],
}


def syllables(s):
    return len(re.findall(r"[अ-औॠॡॐ]|[क-हळ](?!्)", s))


def clean_source(s):
    s = re.sub(r"<ref.*?</ref>", " ", s, flags=re.S)
    s = re.sub(r"\[https?://\S+ ([^\]]*)\]", r"\1", s)
    s = re.sub("[\u200c\u200d]", "", s).replace("ꣳ", "ँ").replace("|", "।")
    s = re.sub(r"</?(?:poem|span|pre|div)[^>]*>", "", s)
    return "\n".join(l.strip() for l in s.split("\n") if l.strip())


def layout(lines):
    """Quarter-lines when the source prints quarters, half-lines when it doesn't, one paragraph for prose."""
    quarters = [l for l in lines if syllables(l) > 6]
    if len(lines) >= 4 and all(10 <= syllables(l) <= 13 for l in quarters):
        return "\n".join(lines)
    text = ""
    for l in lines:
        text += l[:-1] if l.endswith("-") else l + " "
    text = re.sub(r"\s+", " ", text).strip()
    halves = [h.strip() for h in re.split(r"(?<=।) ", text)]
    if all(syllables(h) <= 28 for h in halves):
        return "\n".join(halves)
    return text


def verses(name, start):
    pages, i = [], 1
    while True:
        try:
            pages.append(open(f"{sys.argv[1]}/sa-{name}-{i}.txt", encoding="utf-8").read())
        except FileNotFoundError:
            break
        i += 1
    s = clean_source("\n".join(pages))
    for bad, good in FIXES[name]:
        assert bad in s, (name, bad)
        s = s.replace(bad, good)
    s = s[s.index(start):]
    if start.startswith(("॥", "=")):
        s = s[len(start):]
    out, pos = [], 0
    for m in re.finditer(r"॥\s*([०-९.]+)[ \t]*(?:॥|(?=\n))", s):
        lines = []
        for l in s[pos:m.start()].split("\n"):
            l = re.sub(r"\s+", " ", l).strip()
            heading = l.startswith(("॥", "=", "[[", "{{", "इति काठकोपनिषदि"))
            if l and not heading:
                # A hyphen inside a line marks the join between two quarters.
                lines += re.sub(r"(?<=\S)-(?=\S)", "-\n", l).split("\n")
        out.append((m.group(1).translate(DIGITS), layout(lines)))
        pos = m.end()
    return out


def translation(name, counts):
    _, a, b = {"isha": (1, 425, 428), "kena": (1, 261, 267), "katha": (15, 61, 84), "mundaka": (15, 87, 102)}[name]
    s = ""
    for p in range(a, b + 1):
        t = open(f"{sys.argv[1]}/en-{name}-{p}.txt", encoding="utf-8").read()
        s += re.sub(r"<noinclude>.*?</noinclude>", "", t, flags=re.S) + " "
    s = re.sub(r"<ref[^>]*/>", "", s)
    s = re.sub(r"<ref.*?</ref>", "", s, flags=re.S)
    s = s.split("{{rule|5em}}\n\n{{smaller block")[0]
    s = re.sub(r"\{\{hws\|[^}]*\}\}\s*", "", s)
    s = re.sub(r"\{\{hwe\|[^|]*\|([^}]*)\}\}", r"\1", s)
    s = re.sub(r"\{\{(?:sc|small-caps|sp)\|([^{}]*)\}\}", r"\1", s)
    s = re.sub(r"\{\{gap[^}]*\}\}", " ", s)
    s = re.sub(r"\{\{center.*?\}\}+", "\n", s)
    s = re.sub(r"\{\{[^}]*\}\}", " ", s)
    s = re.sub(r"</?br\s*/?>", "\n", s)
    # Müller prints some Sanskrit letters as italics: italic k is "ch", italic g is "j", and so on.
    for k, v in (("Kh", "Chh"), ("kh", "chh"), ("K", "Ch"), ("k", "ch"), ("G", "J"), ("g", "j"), ("S", "Sh"), ("s", "sh")):
        s = s.replace(f"''{k}''", v)
    s = s.replace("''nâk''", "nâch").replace("''Rik''", "Rik").replace("''Rig''", "Rig").replace("''", "")
    out, cur = [], None
    for l in s.split("\n"):
        l = l.strip()
        m = re.match(r"(\d+)\.\s+(.*)", l)
        if m:
            out.append((int(m.group(1)), [m.group(2)]))
        elif l and out:
            out[-1][1].append(l)
    # The Katha's printed numbers jump from 14 to 18 in one section, so go by order, not number.
    assert len(out) == sum(counts), (name, len(out), sum(counts))
    # A stage direction printed after a verse, "(Yama ... says:)", introduces the next one.
    for (_, a_), (_, b_) in zip(out, out[1:]):
        if len(a_) > 1 and re.match(r"\(.*:\)$", a_[-1]):
            b_.insert(0, a_.pop())
    res = []
    for _, parts in out:
        t = re.sub(r"\s+", " ", " ".join(parts)).strip()
        t = t.replace("sacrificef ", "sacrifice ").replace("whichs ", "which ").replace("Whean ", "When ").replace("knowlede ", "knowledge ")
        t = t.replace("can be can gained", "can be gained").replace("Vishvarûtpî", "Vishvarûpî").replace("desires,is", "desires, is")
        t = t.replace("renunciation ,", "renunciation,").replace("first, thrown", "first thrown").replace("all - the", "all the").replace("immortality,- this", "immortality, this")
        t = re.sub(r'(^|[\s(\[—“‘])"', r"\1“", t).replace('"', "”")
        res.append(re.sub(r"(^|[\s(\[—“])'", r"\1‘", t).replace("'", "’"))
    return res


for name, t in TEXTS.items():
    counts = [c[2] for c in t["chapters"]]
    sa = verses(name, t["start"])
    assert len(sa) == sum(counts), (name, len(sa), counts, [x[0] for x in sa])
    en = translation(name, counts) if t["english"] else [None] * len(sa)
    chapters, k = [], 0
    for ci, (title, title_en, n) in enumerate(t["chapters"]):
        vs = []
        for i in range(1, n + 1):
            num, text = sa[k]
            assert int(num.split(".")[-1]) == i, (name, ci, i, num)
            prefix = t["parts"][ci][0] + "." if "parts" in t else f"{ci + 1}." if len(counts) > 1 else ""
            vs.append({"id": f"{prefix}{i}", "speaker": None, "sa": text, "en": en[k], "hi": None})
            k += 1
        ch = {"number": ci + 1, "title": title, "titleEn": title_en, "verses": vs}
        if ci == 0:
            ch["invocation"] = t["invocation"]
        chapters.append(ch)
    notes = []
    if FIXES[name]:
        notes.append(f"{len(FIXES[name])} small slips in the transcription were corrected. The list is kept with the app's source code.")
    if t["english"]:
        notes.append("Müller marked some Sanskrit sounds with italic letters. They are spelled out here as they sound, with ch and j.")
    else:
        notes.append("Max Müller did not translate this Upanishad, so it has no English yet.")
    doc = {"id": f"{name}-upanishad", "title": t["title"], "titleEn": t["titleEn"], "category": "Upanishads", "cover": t["cover"], "order": 10 + list(TEXTS).index(name),
           "source": SA + t["page"], "license": LICENSE + (MULLER.format(t["vol"]) if t["english"] else ""),
           "translationSource": {"en": EN + t["english"] if t["english"] else None, "hi": None}, "notes": notes, "chapters": chapters}
    json.dump(doc, open(f"{sys.argv[2]}/{name}-upanishad.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(name, len(sa))

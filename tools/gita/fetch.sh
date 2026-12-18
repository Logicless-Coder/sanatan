#!/usr/bin/env bash
# Downloads the raw sources into $1 (default ./work). Wikimedia rate-limits fast; keep the sleeps.
set -euo pipefail
W=${1:-work}; mkdir -p "$W/gita" ; A="SanatanResearch/0.1"
i=1
for t in अर्जुनविषादयोगः साङ्ख्ययोगः कर्मयोगः ज्ञानकर्मसंन्यासयोगः कर्मसंन्यासयोगः आत्मसंयमयोगः ज्ञानविज्ञानयोगः अक्षरब्रह्मयोगः राजविद्याराजगुह्ययोगः विभूतियोगः विश्वरूपदर्शनयोगः भक्तियोगः क्षेत्रक्षेत्रज्ञविभागयोगः गुणत्रयविभागयोगः पुरुषोत्तमयोगः दैवासुरसम्पद्विभागयोगः श्रद्धात्रयविभागयोगः मोक्षसंन्यासयोगः; do
  curl -sf -A "$A" -G https://sa.wikisource.org/w/index.php --data-urlencode "title=भगवद्गीता/$t" --data action=raw -o "$W/gita/$(printf %02d $i).wiki"
  i=$((i+1)); sleep 2
done
# Besant 4th ed. proofread pages 1..288, 50 per request
python3 - "$W" <<'PY'
import json,sys,time,urllib.request,urllib.parse
W=sys.argv[1];P={}
for s in range(1,289,50):
    titles='|'.join(f'Page:Bhagavad Gita - Annie Besant 4th edition.djvu/{i}' for i in range(s,min(s+50,289)))
    q=urllib.parse.urlencode(dict(action='query',prop='revisions',rvprop='content',rvslots='main',format='json',formatversion=2,titles=titles))
    for attempt in range(5):
        try:
            r=urllib.request.urlopen(urllib.request.Request('https://en.wikisource.org/w/api.php?'+q,headers={'User-Agent':'SanatanResearch/0.1'}))
            d=json.load(r);break
        except Exception: time.sleep(45)
    for p in d['query']['pages']:
        if 'revisions' in p: P[int(p['title'].rsplit('/',1)[1])]=p['revisions'][0]['slots']['main']['content']
    time.sleep(20)
json.dump(P,open(f'{W}/bpages.json','w'),ensure_ascii=False)
PY

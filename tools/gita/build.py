import json,re,sys
w=json.load(open(sys.argv[2])); b=json.load(open(sys.argv[3]))
saT=['अर्जुनविषादयोगः','साङ्ख्ययोगः','कर्मयोगः','ज्ञानकर्मसंन्यासयोगः','कर्मसंन्यासयोगः','आत्मसंयमयोगः','ज्ञानविज्ञानयोगः','अक्षरब्रह्मयोगः','राजविद्याराजगुह्ययोगः','विभूतियोगः','विश्वरूपदर्शनयोगः','भक्तियोगः','क्षेत्रक्षेत्रज्ञविभागयोगः','गुणत्रयविभागयोगः','पुरुषोत्तमयोगः','दैवासुरसम्पद्विभागयोगः','श्रद्धात्रयविभागयोगः','मोक्षसंन्यासयोगः']
enT=["Arjuna's Despondency","Sankhya (Knowledge)","Action","Knowledge, Action and Renunciation","Renunciation of Action","Self-Restraint (Meditation)","Knowledge and Realisation","The Imperishable Brahman","The Royal Knowledge and Royal Secret","Divine Manifestations","Vision of the Universal Form","Devotion","The Field and Its Knower","The Three Gunas","The Supreme Person","Divine and Demonic Natures","The Threefold Faith","Liberation through Renunciation"]
fix={(5,2):'श्रीभगवानुवाच',(15,1):'श्रीभगवानुवाच'}
chs=[]
for c in w:
    ch=c['ch']; vs=[]
    for v in c['verses']:
        n=v['v']; bv=b[str(ch)][str(n+1 if ch==13 else n)]
        sp=v['speaker'] or fix.get((ch,n))
        vs.append({"id":f"{ch}.{n}","speaker":sp,"sa":"\n".join(v['lines']),"en":bv['en'] or None,"hi":None})
    colo=c['extra'][-1] if c['extra'] else None
    colo='\n'.join(l.strip() for l in colo.split('\n') if l.strip()) if colo else None
    chs.append({"number":ch,"title":saT[ch-1],"titleEn":enT[ch-1],"colophon":colo,"verses":vs})
doc={"id":"bhagavad-gita","title":"श्रीमद्भगवद्गीता","titleEn":"Bhagavad Gita",
 "source":"https://sa.wikisource.org/wiki/भगवद्गीता",
 "license":"Sanskrit text: ancient work, public domain; transcription from Sanskrit Wikisource (CC BY-SA 4.0 for the site's contributions; attribute Wikisource contributors). English: Annie Besant, The Bhagavad-Gita, 4th ed. 1922 (Madras: G. A. Natesan), public domain, transcribed on English Wikisource.",
 "translationSource":{"en":"https://en.wikisource.org/wiki/Bhagavad-Gita_(Besant_4th)","hi":None},
 "notes":["700 verses in the standard numbering. Besant numbers chapter 13 with 35 verses (Arjuna's opening question as 13.1); that extra verse is not in the Wikisource text and is left out, so Besant 13.n+1 maps to 13.n here.","Speaker lines for 5.2 and 15.1 are missing on Wikisource and were added from Besant's Sanskrit text.","Besant renders 11.15-11.50 as blank verse, not prose.","English chapter titles are editorial."],
 "chapters":chs}
open(sys.argv[1],'w').write(json.dumps(doc,ensure_ascii=False,indent=1))
print(sum(len(c['verses']) for c in chs))

import json,re,sys
P={int(k):v for k,v in json.load(open(sys.argv[1])).items()}
R=[(11,27),(28,55),(56,70),(71,85),(86,96),(97,112),(113,123),(124,135),(136,147),(148,162),(163,187),(188,195),(196,208),(209,218),(219,227),(228,236),(237,247),(248,274)]
dig=str.maketrans('०१२३४५६७८९','0123456789')
FR=re.compile(r'\{\{float right\|\{\{larger\|(?:\{\{SIC\|[^|]*\|)?\(?\d+\)(?:\}\})?\}\}\}\}')
def clean(s):
    s=re.sub(r'<ref[^>]*/>','',s); s=re.sub(r'<ref[^>]*>.*?</ref>','',s,flags=re.S)
    s=re.sub(r'\[\[[^\]|]*\|([^\]]*)\]\]',r'\1',s); s=re.sub(r'\[\[([^\]]*)\]\]',r'\1',s)
    for _ in range(6):
        s=re.sub(r'\{\{(?:SIC|sic)\|([^{}|]*)\|([^{}|]*)\}\}',r'\2',s)
        s=re.sub(r'\{\{(?:c|center|sc|smaller|larger|em|i|u|nowrap|larger block|block center|fine block)\|([^{}]*)\}\}',r'\1',s)
        s=re.sub(r'\{\{lang(?: block)?\|sa\|[^{}]*\}\}','',s)
        s=re.sub(r'\{\{[^{}]*\}\}',' ',s)
    s=re.sub(r'\{\{|\}\}|</?poem>|<[^>]+>|\{\|.*?\|\}',' ',s,flags=re.S)
    s=re.sub(r'^\s*(?:block center\|)?\|?\s*width=\S+\s*\|','',s.strip())
    s=re.sub(r'\|\s*$','',s.strip())
    s=re.sub(r"'''?",'',s)
    s=re.sub(r'[^\n]*[\u0900-\u097F][^\n]*','',s)
    return re.sub(r'\s+',' ',s).strip()
out={}
for ch,(a,b) in enumerate(R,1):
    t=' '.join(re.sub(r'<noinclude>.*?</noinclude>','',P[i],flags=re.S) for i in range(a,b+1))
    vs={}
    ms=list(re.finditer(r'॥\s*([०-९]+)\s*॥',t))
    for m in ms:
        n=int(m.group(1).translate(dig))
        f=FR.search(t,m.end())
        seg=t[m.end():f.start() if f else len(t)]
        # speaker: look back from verse number to previous float/verse marker
        prevf=max([x.end() for x in FR.finditer(t,0,m.start())]+[0])
        back=t[prevf:m.start()]
        sp=re.search(r'([\u0900-\u097F]+\s*उवाच|श्रीभगवानुवाच)',back)
        en=clean(seg)
        en=re.sub(r'\s*(?:block center\|)?width=\S+\|\s*',' ',en).strip()
        es=None
        mm=re.search(r'\b((?:The Blessed Lord|Arjuna|Sanjaya|Dhritarâshtra) said:)\s*',en)
        if mm: es=mm.group(1); en=(en[:mm.start()]+' '+en[mm.end():]).strip()
        if n in vs: continue
        vs[n]=dict(en=en,en_speaker=es,sa_speaker=sp.group(1) if sp else None)
    out[ch]=vs
json.dump(out,open(sys.argv[2],'w'),ensure_ascii=False,indent=1)
N=[47,72,43,42,29,47,30,28,34,42,55,20,35,27,20,24,28,78]
for ch,n in enumerate(N,1):
    ks=sorted(out[ch]); print(ch,len(ks),'ok' if ks==list(range(1,n+1)) else ks)

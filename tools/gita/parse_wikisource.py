import re,json,sys,os
D=sys.argv[1]
dig=str.maketrans('०१२३४५६७८९','0123456789')
out=[];issues=[]
for i in range(1,19):
    t=open(f'{D}/{i:02d}.wiki').read()
    poems=re.findall(r'<poem>(.*?)</poem>',t,re.S)
    verses=[];extra=[]
    for p in poems:
        m=re.search(r'[॥|]{1,2}\s*([0-9०-९]+)\s*[-–.]\s*([0-9०-९]+)\s*[॥|]{1,2}',p)
        if not m: extra.append(p.strip()); continue
        ch,v=int(m.group(1).translate(dig)),int(m.group(2).translate(dig))
        if ch!=i: issues.append((i,'chapter mismatch',ch,v))
        body=p[:m.start()]
        speaker=None;lines=[]
        for ln in body.split('\n'):
            s=ln.strip()
            if not s: continue
            sm=re.fullmatch(r"'''(.*?)'''",s)
            if sm:
                x=sm.group(1).strip()
                if x.rstrip(' ।').endswith('वाच'): speaker=x.rstrip(' ।')
                continue
            if s in('ॐ','श्रीपरमात्मने नमः','अथ श्रीमद्भगवद्गीता'): continue
            lines.append(re.sub(r'\s+',' ',s))
        verses.append(dict(v=v,speaker=speaker,lines=lines,tail=p[m.end():].strip()))
    out.append(dict(ch=i,verses=verses,extra=extra))
json.dump(out,open(''+sys.argv[2]+'','w'),ensure_ascii=False,indent=1)
for c in out:
    vs=[x['v'] for x in c['verses']]
    print(c['ch'],len(vs),'seq ok' if vs==list(range(1,len(vs)+1)) else ('SEQ',vs), 'extra',len(c['extra']), [len(x['lines']) for x in c['verses'] if len(x['lines'])!=2], [x['tail'][:40] for x in c['verses'] if x['tail']])
print(issues)

import struct,glob,sys,os
SIZES={3:5,4:5,5:9,6:9,7:3,8:3,9:5,10:5,11:5,12:5,15:4,16:3,17:5,18:5,19:3,20:3}
def transform(data, fint, fstr):
    n=struct.unpack('>H',data[8:10])[0]; i=10; idx=1; out=bytearray(data[:10]); ci=cs=0
    while idx<n:
        t=data[i]
        if t==1:
            l=struct.unpack('>H',data[i+1:i+3])[0]; s=data[i+3:i+3+l]; ns=fstr(s)
            if ns!=s: cs+=1
            out+=b'\x01'+struct.pack('>H',len(ns))+ns; i+=3+l
        else:
            size=SIZES[t]; chunk=data[i:i+size]
            if t==3:
                v=struct.unpack('>i',chunk[1:5])[0]; nv=fint(v&0xffffffff)
                if nv is not None and nv!=(v&0xffffffff):
                    chunk=b'\x03'+struct.pack('>I',nv); ci+=1
            out+=chunk; i+=size
            if t in (5,6): idx+=1
        idx+=1
    out+=data[i:]; return bytes(out),ci,cs
# --- palette ---
EXPLICIT={
 0xE26FE8:0x4C8DFF, 0xA855F7:0x7AA8FF, 0xEC8AF1:0x6FA3FF, 0xF8D4FA:0xD6E4FF, 0x2E1636:0x15233D,
 0xB98CFF:0x8B7CF6, 0x7C3AED:0x6D5DE8, 0x6366F1:0x14B8A6, 0xFF6B95:0xF2555A, 0xE11D48:0xDC3C45, 0xF97316:0xD9962B,
 0x2DD4BF:0x2DD4BF,
}
def neutral(rgb):
    r,g,b=(rgb>>16)&255,(rgb>>8)&255,rgb&255
    if max(r,g,b)-min(r,g,b)>60 or (r==g==b): return None
    y=round(0.299*r+0.587*g+0.114*b)
    nr,ng,nb=[max(0,min(255,x)) for x in (y-2,y,y+4)]
    return (nr<<16)|(ng<<8)|nb
def fint(u):
    a=u>>24
    if a<0x30: return None
    rgb=u&0xFFFFFF
    if rgb in EXPLICIT: return (a<<24)|EXPLICIT[rgb]
    nn=neutral(rgb)
    return None if nn is None else (a<<24)|nn
S=lambda x:x.encode('utf-8')
STR={
 S('§d§l⬢ NRXN-C §8» §7'): S('§9§lNRXN §8» §7'),
 S('§d§l⬢ NRXN-C §8» §7\x01'): S('§9§lNRXN §8» §7\x01'),
 S('§d⬢ §fNRXN-C'): S('§fNorynex'),
 S('§d☠ §7Gestorben bei §fX \x01 §7/ §fY \x01 §7/ §fZ \x01'): S('§c☠ §7Gestorben bei §fX \x01 §7/ §fY \x01 §7/ §fZ \x01'),
 S('§7Clan: §d(NRXN)'): S('§7Clan: §9(NRXN)'),
 S('Pink'):S('Blau'), S('Lila'):S('Violett'), S('Ozean'):S('Türkis'), S('Kirsche'):S('Rot'), S('Sonne'):S('Gold'),
 S('SMP BETTER'): S('NORYNEX'),
}
def fstr(s):
    if s in STR: return STR[s]
    if b'3.5.4' in s: return s.replace(b'3.5.4', sys.argv[3].encode())
    if s.startswith(b'{"pack":{"description":"\xc2\xa7dNorynex'): return s.replace(b'\xc2\xa7dNorynex',b'\xc2\xa79Norynex',1)
    return s
src,dst=sys.argv[1],sys.argv[2]
tot=[0,0]
for f in glob.glob(src+'/**/*.class',recursive=True):
    rel=os.path.relpath(f,src); d=open(f,'rb').read()
    # Farben werden zur Laufzeit von Palette umgeleitet; statisch nur die Akzent-Paletten in Theme
    fi = (lambda u: ((u>>24)<<24)|EXPLICIT[u&0xFFFFFF] if (u&0xFFFFFF) in EXPLICIT else None) if rel.endswith('/Theme.class') else (lambda u: None)
    nd,ci,cs=transform(d,fi,fstr)
    os.makedirs(os.path.dirname(dst+'/'+rel),exist_ok=True); open(dst+'/'+rel,'wb').write(nd)
    if ci or cs: print(rel.split('/')[-1], 'farben',ci,'texte',cs)

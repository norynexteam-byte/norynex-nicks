import struct, sys
def patch(data, old, new):
    assert data[:4]==b'\xca\xfe\xba\xbe'
    n=struct.unpack('>H',data[8:10])[0]; i=10; idx=1; out=bytearray(data[:10]); hits=0
    while idx<n:
        t=data[i]
        if t==1:
            l=struct.unpack('>H',data[i+1:i+3])[0]; s=data[i+3:i+3+l]
            if s==old:
                out+=b'\x01'+struct.pack('>H',len(new))+new; hits+=1
            else: out+=data[i:i+3+l]
            i+=3+l
        else:
            size={3:5,4:5,5:9,6:9,7:3,8:3,9:5,10:5,11:5,12:5,15:4,16:3,17:5,18:5,19:3,20:3}[t]
            out+=data[i:i+size]; i+=size
            if t in (5,6): idx+=1
        idx+=1
    out+=data[i:]
    return bytes(out),hits
src,dst=sys.argv[1],sys.argv[2]
d=open(src,'rb').read()
old='(?:Gegner|Spieler)\u0001+(\u0001)'.encode()   # modified-UTF8: \u0001 is a single byte 0x01
new='(?!)\u0001+(\u0001)'.encode()
d,h=patch(d,old,new)
print('hits',h)
open(dst,'wb').write(d)

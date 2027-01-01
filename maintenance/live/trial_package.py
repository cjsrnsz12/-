from pathlib import Path
import zipfile,struct,hashlib,sys
base,dex,out=map(Path,sys.argv[1:])
assert hashlib.sha256(base.read_bytes()).hexdigest()=='1b1211b8328b08538e697566e25ba3d4440a5b409352134738c03830d85278fd'
with zipfile.ZipFile(base) as src:
    raw=bytearray(src.read('AndroidManifest.xml'));at=8;strings=[];changed=0
    while at<len(raw):
        kind,header,size=struct.unpack_from('<HHI',raw,at)
        if kind==1:
            count,styles,flags,start=struct.unpack_from('<IIII',raw,at+8)
            assert not flags&256
            for i in range(count):
                pos=at+start+struct.unpack_from('<I',raw,at+header+4*i)[0]
                n=struct.unpack_from('<H',raw,pos)[0];assert n<32768
                strings.append(raw[pos+2:pos+2+n*2].decode('utf-16-le'))
                if strings[-1]=='1.2.79':
                    raw[pos+2:pos+2+n*2]='1.2.80'.encode('utf-16-le');changed+=1
        elif kind==0x102 and strings[struct.unpack_from('<I',raw,at+20)[0]]=='manifest':
            attrstart,attrsize,attrcount=struct.unpack_from('<HHH',raw,at+24)
            for i in range(attrcount):
                pos=at+16+attrstart+attrsize*i
                if strings[struct.unpack_from('<I',raw,pos+4)[0]]=='versionCode':
                    assert struct.unpack_from('<I',raw,pos+16)[0]==100
                    struct.pack_into('<I',raw,pos+16,101);changed+=1
        at+=size
    assert changed==2
    with zipfile.ZipFile(out,'w') as out:
        for entry in src.infolist():
            if entry.filename.startswith('META-INF/'):
                continue
            data=bytes(raw) if entry.filename=='AndroidManifest.xml' else dex.read_bytes() if entry.filename=='classes3.dex' else src.read(entry)
            entry.extra=b''
            if entry.compress_type==0:
                align=16384 if entry.filename.endswith('.so') else 4
                offset=out.fp.tell()+30+len(entry.filename.encode())+6
                n=(-offset)%align
                entry.extra=struct.pack('<HHH',0xd935,n+2,align)+bytes(n)
            out.writestr(entry,data)

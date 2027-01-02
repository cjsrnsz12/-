"""Repackage v1.2.81 with reviewed classes3.dex and version-only manifest edits.

python3 package.py BASE_APK CLASSES3_DEX UNSIGNED_APK
Sign outside the repository, using the original release certificate.
"""
from pathlib import Path
import hashlib
import struct
import sys
import zipfile

base,dex,output=map(Path,sys.argv[1:])
assert hashlib.sha256(base.read_bytes()).hexdigest()=='6e708c10d451928e12adb5c14593dd6d49af63269dad3b365cc943b7d9b197e5'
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
                if strings[-1]=='1.2.81':
                    raw[pos+2:pos+2+n*2]='1.2.82'.encode('utf-16-le');changed+=1
        elif kind==0x102 and strings[struct.unpack_from('<I',raw,at+20)[0]]=='manifest':
            attrstart,attrsize,attrcount=struct.unpack_from('<HHH',raw,at+24)
            for i in range(attrcount):
                pos=at+16+attrstart+attrsize*i
                if strings[struct.unpack_from('<I',raw,pos+4)[0]]=='versionCode':
                    assert struct.unpack_from('<I',raw,pos+16)[0]==102
                    struct.pack_into('<I',raw,pos+16,103);changed+=1
        at+=size
    assert changed==2
    with zipfile.ZipFile(output,'w') as out:
        for entry in src.infolist():
            if entry.filename.startswith('META-INF/'):
                continue
            data=bytes(raw) if entry.filename=='AndroidManifest.xml' else dex.read_bytes() if entry.filename=='classes3.dex' else src.read(entry)
            out.writestr(entry,data)
print('Preserved resources, permissions and other DEX; patched version 1.2.82/code103.')

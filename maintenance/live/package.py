from pathlib import Path
import struct,zipfile,subprocess,hashlib,json,re
root=Path(__file__).resolve().parent;src=root/'base.dat'
with zipfile.ZipFile(src) as z:
 raw=bytearray(z.read('AndroidManifest.xml'));at=8;strings=[];count_version=0
 while at<len(raw):
  kind,header,size=struct.unpack_from('<HHI',raw,at)
  if kind==1:
   count,styles,flags,start=struct.unpack_from('<IIII',raw,at+8);assert not flags&256
   for i in range(count):
    pos=at+start+struct.unpack_from('<I',raw,at+header+4*i)[0];n=struct.unpack_from('<H',raw,pos)[0];assert n<32768
    strings.append(raw[pos+2:pos+2+n*2].decode('utf-16-le'))
    if strings[-1]=='1.2.75':raw[pos+2:pos+2+n*2]='1.2.76'.encode('utf-16-le');count_version+=1
  elif kind==0x102 and strings[struct.unpack_from('<I',raw,at+20)[0]]=='manifest':
   attrstart,attrsize,attrcount=struct.unpack_from('<HHH',raw,at+24)
   for i in range(attrcount):
    pos=at+16+attrstart+attrsize*i;name=struct.unpack_from('<I',raw,pos+4)[0]
    if strings[name]=='versionCode':
     assert struct.unpack_from('<I',raw,pos+16)[0]==96;struct.pack_into('<I',raw,pos+16,97);count_version+=1
  at+=size
 assert count_version==2
 with zipfile.ZipFile(root/'unsigned.apk','w') as out:
  for entry in z.infolist():
   if entry.filename.startswith('META-INF/'):continue
   data=bytes(raw) if entry.filename=='AndroidManifest.xml' else (root/'code/build/apk/classes.dex').read_bytes() if entry.filename=='classes3.dex' else z.read(entry)
   out.writestr(entry,data)
print('manifest version patch and preserved ZIP entries ready')

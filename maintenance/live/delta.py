import json,zipfile,hashlib,base64,zlib,struct,shutil
from pathlib import Path
p=Path('../..')
new=Path('aligned.apk')
b=new.read_bytes()
def raw(z,a,name):
 f=z.getinfo(name)
 pos=f.header_offset+30+sum(struct.unpack_from('<HH',a,f.header_offset+26))
 return a[pos:pos+f.compress_size]
delta=[];last=0
with zipfile.ZipFile(new) as z:
 assert z.testzip() is None
 for f in sorted(z.infolist(),key=lambda f:f.header_offset):
  if f.compress_size<4096 or f.filename in ['classes3.dex','AndroidManifest.xml'] or f.filename.startswith('META-INF/'):continue
  pos=f.header_offset+30+sum(struct.unpack_from('<HH',b,f.header_offset+26))
  delta.extend([base64.b64encode(b[last:pos]).decode(),[f.filename]])
  last=pos+f.compress_size
 delta.append(base64.b64encode(b[last:]).decode())
 assert b==b''.join(base64.b64decode(k) if isinstance(k,str) else raw(z,b,k[0]) for k in delta)
(p/'aligned-delta.txt').write_text(base64.b64encode(zlib.compress(json.dumps(delta).encode(),9)).decode())

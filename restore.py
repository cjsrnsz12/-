from pathlib import Path
import json,zlib,hashlib,base64,zipfile
src=Path("AbyssHelper-latest.apk").read_bytes()
assert hashlib.sha256(src).hexdigest()=="1b1211b8328b08538e697566e25ba3d4440a5b409352134738c03830d85278fd"
ops=json.loads(zlib.decompress(base64.b64decode(Path("release.delta").read_bytes())))
data=b"".join(base64.b64decode(x) if isinstance(x,str) else src[x[0]:x[0]+x[1]] for x in ops)
assert hashlib.sha256(data).hexdigest()=="d6d6700793546495139c2da980c12a2f4f7cdb4810975477226a11cd5e7cc4c3"
p=Path("Nyacro-1.2.80.apk")
p.write_bytes(data)
with zipfile.ZipFile(p) as z:
 assert z.testzip() is None
 assert "1.2.80".encode("utf-16le") in z.read("AndroidManifest.xml")

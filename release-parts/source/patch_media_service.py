"""Append an explicit non-exported media service, preserving every old XML node."""
import struct


def add_media_service(raw):
    u32=lambda b,o:struct.unpack_from('<I',b,o)[0]
    chunks=[];at=8
    while at<len(raw):
        kind,header,size=struct.unpack_from('<HHI',raw,at);assert size>=header and at+size<=len(raw)
        chunks.append((kind,raw[at:at+size]));at+=size
    pool=next(data for kind,data in chunks if kind==1)
    header=struct.unpack_from('<H',pool,2)[0];count=u32(pool,8);styles=u32(pool,12);flags=u32(pool,16);start=u32(pool,20)
    assert styles==0 and u32(pool,24)==0
    utf8=bool(flags&256);strings=[]
    def length8(data,pos):
        n=data[pos];return (((n&127)<<8)|data[pos+1],pos+2) if n&128 else (n,pos+1)
    def length16(data,pos):
        n=struct.unpack_from('<H',data,pos)[0];return (((n&32767)<<16)|struct.unpack_from('<H',data,pos+2)[0],pos+4) if n&32768 else (n,pos+2)
    for i in range(count):
        p=start+u32(pool,header+i*4)
        if utf8:_,p=length8(pool,p);n,p=length8(pool,p);enc='utf-8'
        else:n,p=length16(pool,p);n*=2;enc='utf-16-le'
        strings.append(pool[p:p+n].decode(enc))
    additions=[]
    def index(value):
        if value in strings:return strings.index(value)
        if value not in additions:additions.append(value)
        return count+additions.index(value)
    name=index('name');exported=index('exported');service_type=index('foregroundServiceType')
    assert max(name,exported,service_type)<count,'Existing platform attribute IDs required'
    ns=index('http://schemas.android.com/apk/res/android');none=0xffffffff
    service=index('service');permission=index('uses-permission')
    class_value=index('kr.abyss.helper.ChristmasPlaybackService')
    permissions=['android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK','android.permission.WAKE_LOCK']
    new_permissions=[value for value in permissions if value not in strings]
    permission_values=[index(value) for value in new_permissions]
    ids=next(data for kind,data in chunks if kind==0x180)
    resource=lambda i:u32(ids,8+i*4)
    assert resource(name)==0x01010003 and resource(exported)==0x01010010 and resource(service_type)>0
    def attr(key,value,typ=3):
        return (resource(key),struct.pack('<IIIHBBI',ns,key,value if typ==3 else none,8,0,typ,value))
    def element(tag,attrs):
        attrs=sorted(attrs,key=lambda row:row[0]);body=b''.join(value for _,value in attrs)
        first=struct.pack('<HHIII',0x102,16,36+len(body),0,none)
        ext=struct.pack('<IIHHHHHH',none,tag,20,20,len(attrs),0,0,0)
        end=struct.pack('<HHIIIII',0x103,16,24,0,none,none,tag)
        return first+ext+body+end
    service_xml=element(service,[attr(name,class_value),attr(exported,0,0x12),attr(service_type,2,0x11)])
    permission_xml=b''.join(element(permission,[attr(name,value)]) for value in permission_values)
    def encode_length(n):return bytes([0x80|(n>>8),n&255]) if n>127 else bytes([n])
    old_blob=pool[start:];blob=bytearray(old_blob);offsets=[u32(pool,header+i*4) for i in range(count)]
    for value in additions:
        offsets.append(len(blob))
        if utf8:
            data=value.encode('utf-8');blob.extend(encode_length(len(value.encode('utf-16-le'))//2)+encode_length(len(data))+data+b'\0')
        else:
            data=value.encode('utf-16-le');blob.extend(struct.pack('<H',len(data)//2)+data+b'\0\0')
    while len(blob)%4:blob.append(0)
    new_start=header+len(offsets)*4;new_pool=bytearray(pool[:header])
    struct.pack_into('<I',new_pool,4,new_start+len(blob));struct.pack_into('<I',new_pool,8,len(offsets));struct.pack_into('<I',new_pool,16,flags&~1);struct.pack_into('<I',new_pool,20,new_start)
    new_pool.extend(b''.join(struct.pack('<I',o) for o in offsets));new_pool.extend(blob)
    output=[];inserted_permissions=inserted_service=False
    for kind,data in chunks:
        if kind==1:data=bytes(new_pool)
        if kind==0x102 and strings[u32(data,20)]=='application':
            output.append(permission_xml);inserted_permissions=True
        if kind==0x103 and strings[u32(data,20)]=='application':
            output.append(service_xml);inserted_service=True
        output.append(data)
    assert inserted_permissions and inserted_service
    content=b''.join(output)
    return struct.pack('<HHI',3,8,8+len(content))+content

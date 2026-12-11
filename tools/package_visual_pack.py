"""Build a byte-reproducible, uncompressed ZIP using only Python's stdlib.

Canonical LF text and fixed DOS timestamps make the same SHA-1 usable by the
local JAR, Gradle build and public release. Binary artwork comes from the ledger.
"""
from pathlib import Path
import base64, hashlib, json, struct, zlib

ROOT=Path(__file__).resolve().parents[1]

def canonical_entries():
    entries={}
    for file in (ROOT/'resourcepack').rglob('*'):
        if file.is_file() and file.suffix not in ('.png','.ogg'):
            entries[file.relative_to(ROOT/'resourcepack').as_posix()]=file.read_text(encoding='utf-8-sig').encode('utf-8')
    for path,data in json.loads((ROOT/'resourcepack-source/binary-assets.json').read_text(encoding='utf-8')).items():
        if not path.startswith('assets/') or '..' in Path(path).parts:raise ValueError(path)
        entries[path]=base64.b64decode(data,validate=True)
    return entries

def write_zip(destination,entries):
    destination.parent.mkdir(parents=True,exist_ok=True)
    directory=bytearray()
    with destination.open('wb') as output:
        for path,data in sorted(entries.items()):
            name=path.encode('utf-8');crc=zlib.crc32(data);offset=output.tell();size=len(data)
            # UTF-8, STORED, midnight on 1980-01-01; no filesystem attributes.
            output.write(struct.pack('<IHHHHHIIIHH',0x04034b50,20,0x800,0,0,33,crc,size,size,len(name),0))
            output.write(name);output.write(data)
            directory.extend(struct.pack('<IHHHHHHIIIHHHHHII',0x02014b50,20,20,0x800,0,0,33,crc,size,size,len(name),0,0,0,0,0,offset))
            directory.extend(name)
        offset=output.tell();output.write(directory)
        output.write(struct.pack('<IHHHHIIH',0x06054b50,0,0,len(entries),len(entries),len(directory),offset,0))

if __name__=='__main__':
    destination=ROOT/'src/main/resources/visual-pack/CazaJefes-Visual.zip'
    write_zip(destination,canonical_entries())
    digest=hashlib.sha1(destination.read_bytes()).hexdigest()
    destination.with_suffix('.sha1').write_text(digest+'\n',encoding='ascii')
    print(json.dumps({'sha1':digest,'bytes':destination.stat().st_size,'path':str(destination)}))

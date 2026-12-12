"""Validate what a 1.21.11 item baker actually needs, not just file existence."""
from pathlib import Path
import json,base64,struct
ROOT=Path(__file__).resolve().parents[1]

def audit(root=ROOT):
    pack=root/'resourcepack';assets=json.loads((root/'resourcepack-source/binary-assets.json').read_text(encoding='utf-8'))
    models=0;faces=0
    for file in (pack/'assets/cazajefes/models').rglob('*.json'):
        model=json.loads(file.read_text(encoding='utf-8'));textures=model.get('textures',{});atlas=set()
        def resolve(name):
            seen=set()
            while name.startswith('#'):
                if name in seen:raise ValueError(('Texture cycle',file,name))
                seen.add(name);name=textures[name[1:]]
            return name
        def texture(name):
            name=resolve(name)
            if not name.startswith('cazajefes:'):return
            path=name.split(':',1)[1]
            # Vanilla 1.21.11 items atlas sources item/; boss/ is NOT registered.
            if not path.startswith(('item/','block/')):raise ValueError(('Unstitched texture',file,name))
            atlas.add(path.split('/',1)[0]);key='assets/cazajefes/textures/'+path+'.png'
            if key not in assets:raise ValueError(('Missing PNG',file,key))
            png=base64.b64decode(assets[key],validate=True)
            if png[:8]!=b'\x89PNG\r\n\x1a\n':raise ValueError(('Invalid PNG',key))
            width,height=struct.unpack('>II',png[16:24])
            if not width or not height or width&(width-1) or height&(height-1):raise ValueError(('Non power-of-two PNG',key))
        for reference in textures.values():texture(reference)
        for element in model.get('elements',[]):
            for a,b in zip(element['from'],element['to']):
                if not(-16<=a<b<=32):raise ValueError(('Invalid model bounds',file,a,b))
            rotation=element.get('rotation')
            if rotation and (rotation['axis'] not in ('x','y','z') or rotation['angle'] not in (-45,-22.5,0,22.5,45)):raise ValueError(('Unsupported rotation',file))
            for face in element['faces'].values():texture(face['texture']);faces+=1
        if len(atlas)>1:raise ValueError(('Mixed block and item atlases',file,atlas))
        models+=1
    for file in (pack/'assets/cazajefes/items').rglob('*.json'):
        reference=json.loads(file.read_text(encoding='utf-8'))['model']['model']
        if reference.startswith('cazajefes:') and not (pack/'assets/cazajefes/models'/(reference.split(':',1)[1]+'.json')).exists():raise ValueError(('Missing model',file,reference))
    figures=json.loads((root/'src/main/resources/visual-pack-figures.json').read_text(encoding='utf-8'))
    fingerprints=[f['fingerprint'] for f in figures.values()]
    if len(set(fingerprints))!=len(figures):raise ValueError('Duplicate creature meshes')
    for figure in figures.values():
        if figure['elements']>96:raise ValueError('Figure exceeds mesh budget')
    result={'models':models,'faces':faces,'creatureFigures':len(figures),'maximumFigureElements':max(f['elements'] for f in figures.values()),'atlas':'minecraft:items','result':'passed'}
    print(json.dumps(result));return result

if __name__=='__main__':audit()

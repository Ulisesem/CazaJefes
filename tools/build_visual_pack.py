"""Original CazaJefes pixel assets, geometric models and synthesized mono audio.

Authoring: Python 3 + Pillow + ffmpeg. Normal Gradle builds decode the committed
binary-assets.json instead and need neither Python nor ffmpeg.
"""
from pathlib import Path
import argparse, base64, hashlib, json, math, random, shutil, struct, subprocess, tempfile, wave, zipfile
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
PACK=ROOT/'resourcepack'
ASSETS=PACK/'assets/cazajefes'
FAMILIES={
 'executioner':('#ff733c','#ffd18c'), 'archer':('#a8e467','#f6ffb0'),
 'arcane':('#b46aff','#ffd7ff'), 'tide':('#42d7eb','#d0ffff'),
 'ember':('#ff5726','#ffe175'), 'void':('#8852ed','#b4ffff'),
 'sky':('#9ecfff','#ffffff'), 'wild':('#80cd59','#f2df8a'),
 'venom':('#acd24e','#ef95f8'), 'bastion':('#d6a764','#e9f5ff')}
def save_json(path,data):
 path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def save_png(name,image):
 path=ASSETS/'textures'/name;path.parent.mkdir(parents=True,exist_ok=True);image.save(path,optimize=True)
def item(name,texture):
 save_json(ASSETS/'items'/f'{name}.json',{'model':{'type':'minecraft:model','model':f'cazajefes:item/{name}'}})
 save_json(ASSETS/'models/item'/f'{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'cazajefes:{texture}'}})

def icons():
 palette=list(FAMILIES.values())
 for index in range(32):
  primary,accent=palette[index%len(palette)]
  im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
  # Dark gold setting, faceted crystal and an individual rune encoded in its facets.
  d.ellipse((4,23,28,29),fill=(0,0,0,45))
  d.polygon([(16,2),(28,11),(25,24),(16,30),(7,24),(4,11)],fill='#202337',outline='#ceb77a',width=1)
  d.polygon([(16,5),(25,12),(22,23),(16,27),(10,23),(7,12)],fill=primary)
  d.polygon([(16,5),(16,27),(10,23),(7,12)],fill=tuple(max(0,int(primary[i:i+2],16)//2) for i in (1,3,5)))
  d.line([(16,6),(24,12),(21,21)],fill=accent,width=2)
  d.line([(12,12),(12,20),(19,20),(19,15)],fill='#ffffff',width=1)
  for bit in range(5):
   if index&(1<<bit):d.rectangle((11+bit*2,23,11+bit*2,24),fill=accent)
  d.point((9,10),fill='white');d.point((26,22),fill=accent)
  save_png(f'item/essence_{index}.png',im);item(f'essence_{index}',f'item/essence_{index}')
  book=Image.new('RGBA',(32,32));b=ImageDraw.Draw(book)
  b.polygon([(6,6),(24,3),(27,25),(9,29),(4,24)],fill='#181b2b',outline='#e0b55b')
  b.polygon([(9,7),(23,5),(25,24),(10,27)],fill=primary)
  b.line([(7,7),(9,27)],fill='#ab743a',width=3);b.line([(11,26),(24,23)],fill='#fff0bb',width=2)
  b.ellipse((13,11,22,20),fill='#202337',outline=accent)
  b.line([(17,12),(17,18),(20,15),(14,15)],fill=accent,width=1)
  for bit in range(5):
   if index&(1<<bit):b.point((13+bit*2,22),fill='white')
  save_png(f'item/book_{index}.png',book);item(f'book_{index}',f'item/book_{index}')
 for i in range(8):
  im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);c,a=palette[i]
  for j in range(3):
   x=4+j*8;y=11+(j%2)*3;d.polygon([(x,y),(x+5,y-7),(x+9,y),(x+5,y+12)],fill=c,outline=a)
  save_png(f'item/material_{i}.png',im);item(f'material_{i}',f'item/material_{i}')
 for name in ['tribute','compass','back','next','recipes','armor','sword','bow','crossbow','trident','border','accent']:
  im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);gold='#efcb7e';blue='#63d9f0';dark='#20283e'
  if name in ('back','next'):
   pts=[(7,16),(18,6),(18,12),(27,12),(27,20),(18,20),(18,26)]
   if name=='next':pts=[(32-x,y) for x,y in pts]
   d.polygon(pts,fill=blue,outline=gold)
  elif name=='tribute':d.polygon([(16,2),(25,10),(17,29),(9,23),(6,12)],fill=blue,outline=gold);d.line([(16,5),(12,21)],fill='white',width=2)
  elif name=='compass':
   d.ellipse((3,3,29,29),fill=dark,outline=gold,width=2);d.polygon([(20,7),(18,18),(10,25),(13,13)],fill=blue);d.line((16,1,16,5),fill=gold,width=2)
  elif name=='armor':d.polygon([(4,8),(10,4),(13,9),(19,9),(22,4),(28,8),(25,16),(22,15),(22,28),(10,28),(10,15),(7,16)],fill=dark,outline=blue);d.line((16,10,16,24),fill=gold,width=2)
  elif name in ('sword','trident'):
   d.line((8,27,23,6),fill=gold,width=4);d.line((12,19,23,7),fill=blue,width=5);d.line((8,18,19,26),fill=gold,width=3)
   if name=='trident':d.line([(16,6),(20,12),(27,9),(27,2)],fill=blue,width=3)
  elif name in ('bow','crossbow'):
   d.arc((5,2,27,30),-85,85,fill=gold,width=3);d.line((17,3,17,29),fill=blue,width=1);d.line((7,16,29,16),fill=blue,width=2)
   if name=='crossbow':d.line((7,9,18,24),fill=gold,width=4)
  elif name=='recipes':
   d.rounded_rectangle((3,5,29,27),3,fill=dark,outline=gold);d.line((16,6,16,25),fill=blue)
   for x in (7,20):
    for y in (11,16,21):d.line((x,y,x+5,y),fill=blue)
  elif name=='accent':d.rectangle((1,1,30,30),fill='#111d30',outline='#308697');d.line((3,3,28,3),fill=blue)
  else:d.rectangle((1,1,30,30),fill='#111422',outline='#242c42')
  save_png(f'item/{name}.png',im);item(name,f'item/{name}')

def geometry():
 for family,(primary,accent) in FAMILIES.items():
  texture=Image.new('RGBA',(16,16),primary);d=ImageDraw.Draw(texture)
  for y in range(16):
   for x in range(16):
    if (x+y)%5==0:d.point((x,y),fill=accent)
    if (x*3+y)%11==0:d.point((x,y),fill='#272039')
  save_png(f'item/boss/{family}.png',texture)
  boxes=[]
  def cube(x,y,z,w,h,depth):
   boxes.append({'from':[round(x-w/2,3),round(y-h/2,3),round(z-depth/2,3)],'to':[round(x+w/2,3),round(y+h/2,3),round(z+depth/2,3)],'faces':{f:{'uv':[0,0,16,16],'texture':'#skin'} for f in ['north','south','east','west','up','down']}})
  # One draw model per boss: open geometry leaves the creature and its weapon readable.
  n=12 if family in ['arcane','void','tide'] else 8
  for j in range(n):
   a=j*math.tau/n;x=8+11*math.cos(a);z=8+11*math.sin(a)
   if family=='sky':cube(x,8+math.sin(a)*4,z,2,1,4)
   elif family=='ember':cube(x,8+(j%3)*2,z,1.5,4+j%3,1.5)
   elif family=='bastion':cube(x,8,z,3,2.5,3)
   elif family=='archer':cube(x,8,z,1,1,4);cube(x,9,z,2,1,2)
   elif family=='executioner':cube(x,8,z,2,1.5,2);cube(x,10,z,.8,3,.8)
   elif family=='wild':cube(x,8,z,2,1,4);cube(x,9,z,1,1,2)
   elif family=='venom':cube(x,8+(j%2)*2,z,1,3,1)
   else:cube(x,8,z,1.2,2.5,1.2)
  save_json(ASSETS/'models/item/boss'/f'{family}.json',{'textures':{'skin':f'cazajefes:item/boss/{family}','particle':f'cazajefes:item/boss/{family}'},'elements':boxes,'display':{'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[1,1,1]},'head':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[1,1,1]}}})
  save_json(ASSETS/'items/boss'/f'{family}.json',{'model':{'type':'minecraft:model','model':f'cazajefes:item/boss/{family}'}})
 # A cut obsidian core with luminous fractures; actual impact remains controlled by the AI.
 tex=Image.new('RGBA',(16,16),'#242032');d=ImageDraw.Draw(tex)
 d.line([(0,3),(5,6),(3,10),(11,13),(15,11)],fill='#ffb14b',width=2);d.line([(11,0),(9,7),(15,9)],fill='#fa5426',width=2)
 save_png('item/attack/meteor.png',tex)
 faces={f:{'uv':[0,0,16,16],'texture':'#core'} for f in ['north','south','east','west','up','down']}
 save_json(ASSETS/'models/item/attack/meteor.json',{'textures':{'core':'cazajefes:item/attack/meteor','particle':'cazajefes:item/attack/meteor'},'elements':[{'from':[2,2,2],'to':[14,14,14],'faces':faces},{'from':[4,4,0],'to':[12,12,16],'faces':faces}],'display':{'head':{'rotation':[15,0,22.5],'translation':[0,0,0],'scale':[1.7,1.7,1.7]}}})
 save_json(ASSETS/'items/attack/meteor.json',{'model':{'type':'minecraft:model','model':'cazajefes:item/attack/meteor'}})

def interface():
 im=Image.new('RGBA',(256,256));d=ImageDraw.Draw(im)
 d.rounded_rectangle((0,0,175,132),5,fill='#101322',outline='#a18453',width=1)
 d.rectangle((2,16,173,129),fill='#171d30')
 d.line((6,15,169,15),fill='#4d8f9d');d.line((6,112,169,112),fill='#4d8f9d')
 for x in [0,175]:
  for y in [0,132]:d.rectangle((max(0,x-5),max(0,y-3),min(175,x+5),min(132,y+3)),fill='#e2bd73')
 # Slot grid remains at exactly the vanilla 18 px spacing; player inventory is unobscured.
 for row in range(6):
  for column in range(9):
   x=7+column*18;y=17+row*18
   d.rectangle((x,y,x+17,y+17),fill='#131929',outline='#303d53')
 save_png('gui/forja.png',im)
 save_json(ASSETS/'font/interface.json',{'providers':[{'type':'space','advances':{'\ue101':-8,'\ue102':-169}},{'type':'bitmap','file':'cazajefes:gui/forja.png','ascent':13,'height':256,'chars':['\ue100']}]})
 preview=Image.new('RGB',(800,420),'#0c1020');preview.paste(im.resize((352,512)),(24,45),im.resize((352,512)))
 dr=ImageDraw.Draw(preview);dr.text((25,16),'CAZAJEFES / IDENTIDAD VISUAL 1.62',fill='#e2bd73')
 for i in range(32):
  icon=Image.open(ASSETS/f'textures/item/essence_{i}.png').resize((40,40),Image.Resampling.NEAREST)
  preview.paste(icon,(402+(i%8)*47,60+(i//8)*57),icon)
 for i,name in enumerate(['tribute','compass','back','recipes','armor','sword','bow','crossbow']):
  icon=Image.open(ASSETS/f'textures/item/{name}.png').resize((40,40),Image.Resampling.NEAREST);preview.paste(icon,(402+i*47,320),icon)
 (ROOT/'docs/visual').mkdir(parents=True,exist_ok=True);preview.save(ROOT/'docs/visual/preview.png')

def mappings():
 for obsolete in (PACK/'assets/minecraft/items').glob('*.json'):obsolete.unlink()
 bindings={}
 def bind(material,number,name):bindings.setdefault(material,[]).append({'threshold':number,'model':{'type':'minecraft:model','model':f'cazajefes:item/{name}'}})
 for i in range(32):
  bind('magma_cream',620000+i,f'essence_{i}')
  for material in ['book','enchanted_book']:bind(material,620100+i,f'book_{i}')
 bind('prismarine_shard',620200,'tribute');bind('compass',620201,'compass')
 mats=['amethyst_shard','echo_shard','blaze_powder','prismarine_crystals','heart_of_the_sea','nautilus_shell','ghast_tear','phantom_membrane','turtle_scute','armadillo_scute','nether_star','magma_cream','paper','emerald','diamond','iron_ingot','gold_ingot','feather','string','fire_charge','flint','bone','rotten_flesh','ender_pearl','quartz','coal','honeycomb','glowstone_dust','redstone','rabbit_foot','fermented_spider_eye']
 for material in mats:
  for i in range(8):bind(material,620210+i,f'material_{i}')
 for material,i,name in [('nether_star',300,'back'),('arrow',301,'next'),('book',302,'recipes'),('enchanted_book',302,'recipes'),('diamond_chestplate',303,'armor'),('netherite_chestplate',303,'armor'),('diamond_sword',304,'sword'),('netherite_sword',304,'sword'),('bow',305,'bow'),('crossbow',306,'crossbow'),('trident',307,'trident'),('black_stained_glass_pane',308,'border'),('blue_stained_glass_pane',309,'accent'),('cyan_stained_glass_pane',309,'accent'),('light_blue_stained_glass_pane',309,'accent')]:bind(material,620000+i,name)
 for material,entries in bindings.items():
  source=ROOT/'resourcepack-source/vanilla'/f'{material}.json'
  fallback=json.loads(source.read_text(encoding='utf-8'))['model'] if source.exists() else {'type':'minecraft:model','model':f'minecraft:item/{material}'}
  # Every custom entry is delimited; foreign higher custom data returns to vanilla.
  out=[]
  for entry in sorted(entries,key=lambda x:x['threshold']):
   out.extend([entry,{'threshold':entry['threshold']+1,'model':fallback}])
  # A boundary and the next entry can share a threshold. Keep the actual entry.
  unique={}
  for entry in out:
   key=entry['threshold']
   if key not in unique or entry['model'].get('model','').startswith('cazajefes:'):unique[key]=entry
  save_json(PACK/'assets/minecraft/items'/f'{material}.json',{'model':{'type':'minecraft:range_dispatch','property':'minecraft:custom_model_data','index':0,'fallback':fallback,'entries':[unique[k] for k in sorted(unique)]}})

def audio(ffmpeg):
 sounds={};rate=22050
 with tempfile.TemporaryDirectory() as temp:
  for n,family in enumerate(FAMILIES):
   for stage in ['prepare','impact','recovery']:
    duration={'prepare':.72,'impact':.42,'recovery':.32}[stage];size=int(rate*duration);rng=random.Random(n*37+len(stage));samples=[]
    base=130+n*21
    for j in range(size):
     t=j/rate;u=t/duration;envelope=(math.sin(math.pi*min(1,u))**.5)*(1-u)**.6
     f=base*(1+u*1.8) if stage=='prepare' else base*(2-u) if stage=='impact' else base*3
     tone=math.sin(math.tau*(f*t))*.5+math.sin(math.tau*base*1.5*t)*.2
     if stage=='impact':tone=tone*.7+(rng.random()*2-1)*.28*(1-u)
     samples.append(int(max(-1,min(1,tone*envelope*.48))*32767))
    wav=Path(temp)/'sound.wav'
    with wave.open(str(wav),'wb') as file:file.setnchannels(1);file.setsampwidth(2);file.setframerate(rate);file.writeframes(struct.pack('<'+'h'*size,*samples))
    destination=ASSETS/'sounds/combat'/f'{family}_{stage}.ogg';destination.parent.mkdir(parents=True,exist_ok=True)
    subprocess.run([str(ffmpeg),'-hide_banner','-loglevel','error','-y','-i',str(wav),'-c:a','libvorbis','-q:a','3',str(destination)],check=True)
    sounds[f'{family}.{stage}']={'subtitle':f'subtitles.cazajefes.{stage}','sounds':[{'name':f'cazajefes:combat/{family}_{stage}','volume':.7,'attenuation_distance':32}]}
 save_json(ASSETS/'sounds.json',sounds)
 for language,labels in {'es_es':('Cargando ataque','Ataque liberado','Recuperación'),'en_us':('Charging attack','Attack released','Recovery'),'pt_br':('Carregando ataque','Ataque liberado','Recuperação')}.items():save_json(ASSETS/'lang'/f'{language}.json',{f'subtitles.cazajefes.{key}':text for key,text in zip(['prepare','impact','recovery'],labels)})

def build():
 save_json(PACK/'pack.mcmeta',{'pack':{'description':'CazaJefes · Forja del Umbral | Java 1.21.11','pack_format':75,'min_format':[75,0],'max_format':[75,0]}})
 ledger={f.relative_to(PACK).as_posix():base64.b64encode(f.read_bytes()).decode() for f in sorted(PACK.rglob('*')) if f.suffix in ['.png','.ogg']}
 save_json(ROOT/'resourcepack-source/binary-assets.json',ledger)
 # Reproducible ZIP makes the configured SHA-1 independent of the build timestamp.
 destination=ROOT/'src/main/resources/visual-pack/CazaJefes-Visual.zip';destination.parent.mkdir(parents=True,exist_ok=True)
 from package_visual_pack import canonical_entries,write_zip
 write_zip(destination,canonical_entries())
 data=destination.read_bytes();manifest={'minecraft':'1.21.11','sha1':hashlib.sha1(data).hexdigest(),'sha256':hashlib.sha256(data).hexdigest(),'bytes':len(data),'familyModels':len(FAMILIES),'audioClips':30,'essenceIcons':32,'bookIcons':32}
 figures=ROOT/'src/main/resources/visual-pack-figures.json'
 if figures.exists():
  catalog=json.loads(figures.read_text(encoding='utf-8'));manifest.update(creatureFigures=len(catalog),maximumFigureElements=max(f['elements'] for f in catalog.values()))
 save_json(ROOT/'docs/visual/manifest.json',manifest);print(json.dumps(manifest))

if __name__=='__main__':
 parser=argparse.ArgumentParser();parser.add_argument('--ffmpeg',default=shutil.which('ffmpeg'));args=parser.parse_args()
 if not args.ffmpeg:parser.error('ffmpeg is required to author original OGG clips')
 icons();geometry();interface();mappings();audio(args.ffmpeg)
 from boss_figures import build as figures
 figures(ROOT,FAMILIES)
 for family in FAMILIES:
  obsolete=ASSETS/f'textures/boss/{family}.png'
  if obsolete.exists():obsolete.unlink()
 obsolete=ASSETS/'textures/attack/meteor.png'
 if obsolete.exists():obsolete.unlink()
 build()

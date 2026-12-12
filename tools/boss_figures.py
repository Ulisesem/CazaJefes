"""Creature-specific, open 3D silhouettes; one ItemDisplay per boss.

All face textures live in item/ so Minecraft 1.21.11 stitches them into the
items atlas. Geometry leaves the original creature, weapon and hitbox readable.
"""
from pathlib import Path
import json, math, hashlib
from PIL import Image, ImageDraw

LABELS={'ARMADILLO':'Coraza del peregrino','AXOLOTL':'Branquias de aurora','BEE':'Panal de la reina','BLAZE':'Corona de la caldera','BOGGED':'Osario de las esporas','BREEZE':'Espiral del vendaval','CAMEL':'Arcos del oasis','CAT':'Luna del acechador','CAVE_SPIDER':'Telar de la penumbra','CHICKEN':'Plumaje del alba','COW':'Astas de la pradera','CREAKING':'Raíces del crepúsculo','DOLPHIN':'Aletas de la corriente','DONKEY':'Herradura del caminante','DROWNED':'Tridente de las mareas','ELDER_GUARDIAN':'Ojo del arrecife ancestral','ENDERMAN':'Umbral fracturado','ENDERMITE':'Fragmentos del umbral','EVOKER':'Códice de la invocación','FOX':'Llama de las nueve sendas','GHAST':'Máscara del lamento','GIANT':'Corona del coloso','GLOW_SQUID':'Tentáculos de luz','GOAT':'Astas de la cumbre','GUARDIAN':'Ojo del arrecife','HOGLIN':'Colmillos de la forja','HORSE':'Herradura del amanecer','HUSK':'Diadema del desierto','IRON_GOLEM':'Bastión de hierro','LLAMA':'Estandarte del altiplano','MAGMA_CUBE':'Jaula de la caldera','MOOSHROOM':'Jardín carmesí','MULE':'Herradura del guardián','OCELOT':'Garras de la selva','PANDA':'Santuario de bambú','PARROT':'Plumas del prisma','PHANTOM':'Alas de la pesadilla','PIG':'Sello de la abundancia','PIGLIN_BRUTE':'Colmillos del tesoro','PILLAGER':'Emblema de la andanada','POLAR_BEAR':'Garras de la escarcha','RABBIT':'Orejas de la luna','RAVAGER':'Yelmo del asedio','SHEEP':'Corona del vellón','SHULKER':'Relicario del vacío','SKELETON':'Arco del osario','SLIME':'Prisma gelatinoso','SNIFFER':'Jardín de los ancestros','SPIDER':'Telar de la viuda','SQUID':'Corona abisal','STRAY':'Arco del invierno','TURTLE':'Caparazón de jade','VINDICATOR':'Estandarte del verdugo','WARDEN':'Costillas de sculk','WITCH':'Códice de la alquimia','WITHER_SKELETON':'Obeliscos del eclipse','WOLF':'Garras de la luna','ZOGLIN':'Colmillos del ocaso','ZOMBIE':'Corona del sepulturero'}

class Mesh:
 def __init__(self):self.boxes=[]
 def box(self,x,y,z,w,h,d,skin='metal',axis=None,angle=0):
  element={'from':[round(8+x-w/2,4),round(8+y-h/2,4),round(8+z-d/2,4)],'to':[round(8+x+w/2,4),round(8+y+h/2,4),round(8+z+d/2,4)],'shade':False,'faces':{face:{'uv':[0,0,16,16],'texture':'#'+skin} for face in ('north','south','east','west','up','down')}}
  if angle:element['rotation']={'origin':[8+x,8+y,8+z],'axis':axis,'angle':angle,'rescale':False}
  self.boxes.append(element)
 def beam(self,a,b,t=.65,skin='glow'):
  delta=[b[i]-a[i] for i in range(3)];active=[i for i,d in enumerate(delta) if abs(d)>.001];center=[(a[i]+b[i])/2 for i in range(3)]
  dims=[t,t,t];axis=None;angle=0
  if len(active)==1:dims[active[0]]=abs(delta[active[0]])+t*.3
  elif len(active)==2:
   i,j=active
   if abs(abs(delta[i])-abs(delta[j]))>.01:raise ValueError(('Non-45 beam',a,b))
   dims[i]=math.hypot(delta[i],delta[j])+t*.3
   axis={ (0,1):'z',(0,2):'y',(1,2):'x'}[(i,j)]
   angle=45 if delta[i]*delta[j]>0 else -45
   if axis=='y':angle=-angle
  else:raise ValueError(('Invalid beam',a,b))
  self.box(*center,*dims,skin,axis,angle)
 def ring(self,r=11,y=0,plane='xz',z=9,skin='glow'):
  k=r*.42;points=[(r,k),(k,r),(-k,r),(-r,k),(-r,-k),(-k,-r),(k,-r),(r,-k)]
  points=[(a,y,b) if plane=='xz' else (a,y+b,z) for a,b in points]
  for a,b in zip(points,points[1:]+points[:1]):self.beam(a,b,.6,skin)
 def hex(self,x,y,z,s=2):
  p=[(x-2*s,y,z),(x-s,y-s,z),(x+s,y-s,z),(x+2*s,y,z),(x+s,y+s,z),(x-s,y+s,z)]
  for a,b in zip(p,p[1:]+p[:1]):self.beam(a,b,.6,'glow')

def design(entity,index):
 m=Mesh()
 if entity in ('BEE',):
  for x,y in [(0,7),(-7,7),(7,7),(-3.5,11),(3.5,11),(-3.5,3),(3.5,3)]:m.hex(x,y,8,1.5)
  for s in (-1,1):
   m.beam((s*9,4,2),(s*15,10,2),1,'edge');m.beam((s*15,10,2),(s*15,14,2),.8,'edge');m.beam((s*9,4,2),(s*15,4,2),.8,'edge')
 elif entity in ('SPIDER','CAVE_SPIDER'):
  m.ring(12,.5);m.ring(7,.5)
  for s in (-1,1):
   m.beam((s*6,.5,0),(s*13,.5,0));m.beam((0,.5,s*6),(0,.5,s*13))
   for j in (-1,1):m.beam((s*5,.5,j*5),(s*10,.5,j*10))
  for x in (-3,3):m.box(x,4,-11,1,4,1,'edge')
 elif entity in ('MAGMA_CUBE','SLIME','SHULKER'):
  for y in (-3,9):
   for s in (-1,1):
    m.beam((s*11,y,-11),(s*11,y,11),1,'metal');m.beam((-11,y,s*11),(11,y,s*11),1,'metal')
  for x in (-11,11):
   for z in (-11,11):
    m.box(x,2,z,1,7,1,'glow');m.box(x,11,z,2,3,2,'edge')
  if entity=='SHULKER':
   for x in (-5,5):m.box(x,7,11,3,1,1,'edge')
  else:
   for x in (-5,5):m.box(x,12,0,2,4,2,'glow','z',45)
 elif entity in ('BLAZE',):
  m.ring(10,0,skin='metal')
  for i in range(8):
   a=i*math.tau/8;x=10*math.cos(a);z=10*math.sin(a);h=5+(i%3)*2
   m.box(x,5+h/2,z,1.5,h,1.5,'glow');m.box(x,9+h/2,z,1,3,1,'edge','z',22.5 if i%2 else -22.5)
 elif entity=='WARDEN':
  for s in (-1,1):
   for y in (1,5,9):m.beam((s*8,y,9),(s*12,y,5),1,'glow');m.beam((s*12,y,5),(s*12,y,-5),.8,'metal')
   m.beam((s*8,10,2),(s*12,14,2),1,'edge');m.box(s*12,16,2,1,4,1,'glow')
  for y in (1,5,9):m.box(0,y,11,2,1,1,'edge')
 elif entity in ('EVOKER','WITCH'):
  m.box(-4,12,8,7,6,1,'edge','y',-22.5);m.box(4,12,8,7,6,1,'edge','y',22.5);m.box(0,12,8,1,7,2,'metal')
  for s in (-1,1):m.box(s*11,4,3,3,3,1,'glow','z',45);m.box(s*11,10,3,1,3,1,'edge')
  for x in (-6,0,6):
   if entity=='WITCH':m.box(x,3,11,2,3,2,'glow');m.box(x,5,11,1,1,1,'edge')
   else:m.box(x,3,11,2,2,1,'glow','z',45)
 elif entity in ('SKELETON','STRAY','BOGGED','PILLAGER'):
  for s in (-1,1):
   m.beam((s*5,1,9),(s*11,7,9),1,'metal');m.beam((s*11,7,9),(s*5,13,9),1,'metal');m.beam((s*5,1,9),(s*5,13,9),.3,'edge')
   m.beam((s*7,7,9),(s*14,7,9),.65,'glow')
  if entity=='PILLAGER':m.beam((-10,4,10),(10,4,10),1,'edge');m.box(0,10,10,3,3,1,'glow','z',45)
  elif entity=='BOGGED':
   for x in (-6,0,6):m.box(x,13,8,4,1,3,'glow');m.box(x,11,8,1,3,1,'edge')
  elif entity=='STRAY':
   for x in (-10,-6,6,10):m.box(x,1,9,1,4,1,'glow')
 elif entity in ('GUARDIAN','ELDER_GUARDIAN','ENDERMAN','ENDERMITE'):
  m.ring(10,7,'xy',10,'metal');m.ring(7,7,'xy',10,'glow')
  if entity in ('GUARDIAN','ELDER_GUARDIAN'):m.box(0,7,10,2,7,1,'edge')
  for s in (-1,1):m.box(s*12,7,10,3,3,1,'edge','z',45)
  if entity=='ELDER_GUARDIAN':
   for x in (-7,7):m.box(x,18,10,1,4,1,'edge')
 elif entity=='DROWNED':
  m.beam((0,0,10),(0,15,10),1,'metal');m.beam((-6,10,10),(6,10,10),1,'edge')
  for x in (-6,0,6):m.box(x,14,10,1,6,1,'glow')
  m.ring(11,.2)
 elif entity in ('SQUID','GLOW_SQUID','GHAST'):
  m.ring(10,8,skin='metal')
  for i in range(8):
   a=i*math.tau/8;x=11*math.cos(a);z=11*math.sin(a)
   m.box(x,3,z,1,8+(i%3),1,'glow');m.box(x,9,z,2,1,2,'edge')
  if entity=='GHAST':
   for x in (-5,5):m.box(x,10,10,3,1,1,'edge')
   m.box(0,6,11,3,3,1,'metal')
 elif entity in ('AXOLOTL','DOLPHIN','PARROT','PHANTOM'):
  for s in (-1,1):
   for j in range(4):
    x=s*(9+j*1.8);m.box(x,5+j,5-j*.7,1.5,7-j,1,'glow','z',s*22.5)
   m.beam((s*8,2,4),(s*14,8,4),.7,'edge')
  if entity=='DOLPHIN':m.ring(10,.2,skin='metal')
  elif entity=='PARROT':
   for x in (-3,0,3):m.box(x,13,8,1,5-abs(x)/2,1,'edge')
 elif entity=='BREEZE':
  for y,r in ((0,12),(5,9),(10,6)):m.ring(r,y,skin='glow' if y!=5 else 'edge')
 elif entity in ('TURTLE','ARMADILLO'):
  m.ring(11,1,skin='metal');m.ring(8,7,skin='glow')
  for s in (-1,1):
   for z in (-6,6):m.beam((s*11,1,z),(s*6,6,z),1,'edge')
  for x in (-4,4):m.box(x,9,0,5,1.5,7,'metal')
 elif entity in ('HORSE','DONKEY','MULE','CAMEL','LLAMA'):
  for s in (-1,1):
   m.beam((s*6,1,10),(s*11,6,10),1,'metal');m.beam((s*11,6,10),(s*11,12,10),1,'glow')
  m.beam((-6,1,10),(6,1,10),1,'edge');m.box(0,10,10,3,3,1,'edge','z',45)
  if entity in ('DONKEY','MULE'):
   for x in (-6,6):m.box(x,15,8,1,5,1,'edge')
  elif entity=='CAMEL':
   for x in (-5,5):m.box(x,15,8,4,2,2,'glow')
  elif entity=='LLAMA':
   for x in (-6,-2,2,6):m.box(x,5,11,1,3+(x%3),1,'glow')
 elif entity in ('PANDA','SNIFFER','CREAKING','MOOSHROOM'):
  for s in (-1,1):
   m.box(s*10,6,6,1,12,1,'metal');m.beam((s*10,8,6),(s*14,12,6),1,'glow')
   for y in (2,6,10):m.box(s*10,y,6,2,1,2,'edge')
  for x in (-6,0,6):
   if entity=='MOOSHROOM':m.box(x,14,9,4,1,4,'glow');m.box(x,12,9,1,3,1,'edge')
   else:m.box(x,13+abs(x)/3,9,3,1,2,'glow','z',45 if x>=0 else -45)
 elif entity in ('CAT','OCELOT','FOX','WOLF','POLAR_BEAR','RABBIT','CHICKEN','PIG','SHEEP'):
  for s in (-1,1):
   for j in range(3):m.box(s*(9+j*1.6),4+j,7,0.7,5,1,'glow','z',s*22.5)
  if entity=='RABBIT':
   for x in (-5,5):m.box(x,11,9,2,11,1,'edge','z',-22.5 if x<0 else 22.5)
  elif entity=='CHICKEN':
   for j in range(5):m.box((j-2)*3,12-abs(j-2),9,2,5,1,'edge','z',(j-2)*22.5)
  elif entity in ('CAT','WOLF','OCELOT'):m.ring(6,10,'xy',10,'edge')
  elif entity=='FOX':
   for x in (-5,0,5):m.box(x,11,10,2,6-abs(x)/2,1,'edge','z',22.5 if x>=0 else -22.5)
  elif entity=='SHEEP':m.ring(8,10,skin='edge')
  elif entity=='PIG':m.box(0,11,10,5,2,1,'edge')
 else:
  # War crests for undead, horned creatures and iron guardians.
  for s in (-1,1):
   m.beam((s*7,2,8),(s*12,7,8),1.3,'metal');m.box(s*12,10,8,1.5,7,1.5,'glow');m.beam((s*12,12,8),(s*8,16,8),1,'edge')
   if entity in ('IRON_GOLEM','RAVAGER'):m.box(s*11,5,1,4,3,5,'metal');m.box(s*11,7,1,4,1,5,'glow')
  m.box(0,13,10,3,3,1,'glow','z',45)
  for x in (-5,5):m.box(x,12,10,1,4,1,'edge')
  if entity in ('HOGLIN','ZOGLIN','PIGLIN_BRUTE','COW','GOAT'):m.beam((-7,3,9),(7,3,9),1,'edge')
 # Small engraved markers distinguish variants without copying whole meshes.
 for bit in range(6):
  if index&(1<<bit):m.box(-5+bit*2,1,12,0.6,1.2,.4,'edge')
 if len(m.boxes)>96:raise ValueError((entity,len(m.boxes)))
 return m.boxes

def build(root,families):
 root=Path(root);assets=root/'resourcepack/assets/cazajefes';definitions=[json.loads(f.read_text(encoding='utf-8')) for f in (root/'src/main/resources/bosses').rglob('*.json')]
 types=sorted({d['entity'] for d in definitions});by_type={d['entity']:d['combat']['packModel']['family'] for d in definitions};catalog={}
 palette={'BEE':('#e6ae32','#fff2b3'),'AXOLOTL':('#f59ac4','#a9fbf3'),'SLIME':('#73df89','#d3ffb3'),'STRAY':('#87d5ee','#f2ffff'),'BOGGED':('#8dc273','#ddedb9'),'MOOSHROOM':('#e66d60','#fff4d2'),'POLAR_BEAR':('#c8eeff','#ffffff'),'PIG':('#e8acaa','#ffedb6'),'WARDEN':('#2bb9b4','#b1f4dc'),'SQUID':('#6365a2','#afa0ef'),'GLOW_SQUID':('#62e3d4','#c5fff9')}
 for index,entity in enumerate(types):
  model=entity.lower();family=by_type[entity];primary,accent=palette.get(entity,families[family]);elements=design(entity,index)
  for name,color in [('metal','#243044'),('glow',primary),('edge',accent)]:
   im=Image.new('RGBA',(16,16),color);draw=ImageDraw.Draw(im)
   for p in range(16):
    draw.point((p,(p*3+index)%16),fill=accent if name=='metal' else '#294257')
   if name=='metal':draw.line((0,0,15,0),fill=primary,width=1);draw.line((0,0,0,15),fill=primary,width=1)
   target=assets/f'textures/item/boss/figures/{model}_{name}.png';target.parent.mkdir(parents=True,exist_ok=True);im.save(target,optimize=True)
  document={'ambientocclusion':False,'gui_light':'front','textures':{name:f'cazajefes:item/boss/figures/{model}_{name}' for name in ('metal','glow','edge')},'elements':elements,'display':{'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.8,.8,.8]},'gui':{'rotation':[20,35,0],'translation':[0,0,0],'scale':[.38,.38,.38]}}}
  document['textures']['particle']=document['textures']['glow']
  path=assets/f'models/item/boss/figures/{model}.json';path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(document,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
  path=assets/f'items/boss/figures/{model}.json';path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps({'model':{'type':'minecraft:model','model':f'cazajefes:item/boss/figures/{model}'}},indent=2)+'\n',encoding='utf-8')
  catalog[entity]={'model':model,'label':LABELS.get(entity,entity),'family':family,'elements':len(elements),'fingerprint':hashlib.sha256(json.dumps(elements,sort_keys=True).encode()).hexdigest()}
 (root/'src/main/resources/visual-pack-figures.json').write_text(json.dumps(catalog,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
 print('Creature figures:',len(catalog),'max elements:',max(c['elements'] for c in catalog.values()))
 return catalog

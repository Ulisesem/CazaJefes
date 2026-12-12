"""Offline geometric contact sheet of the exact authored model elements.
Not a Minecraft screenshot; useful for reviewing silhouettes before playtesting.
"""
from pathlib import Path
import json,math
from PIL import Image,ImageDraw,ImageFont,ImageStat
ROOT=Path(__file__).resolve().parents[1]
SELECTED=['BEE','BLAZE','SHULKER','SPIDER','WARDEN','EVOKER','GUARDIAN','DROWNED','MAGMA_CUBE','SLIME','PHANTOM','AXOLOTL','RAVAGER','ARMADILLO','FOX','SKELETON','MOOSHROOM','PANDA','RABBIT','PIGLIN_BRUTE']
def rotate(point,rotation):
 if not rotation:return point
 center=rotation['origin'];p=[point[i]-center[i] for i in range(3)];a=math.radians(rotation['angle']);c=math.cos(a);s=math.sin(a)
 if rotation['axis']=='x':p=[p[0],p[1]*c-p[2]*s,p[1]*s+p[2]*c]
 elif rotation['axis']=='y':p=[p[0]*c+p[2]*s,p[1],-p[0]*s+p[2]*c]
 else:p=[p[0]*c-p[1]*s,p[0]*s+p[1]*c,p[2]]
 return [p[i]+center[i] for i in range(3)]
def project(p):
 x,y,z=[v-8 for v in p];a=math.radians(28);b=math.radians(21)
 xx=x*math.cos(a)-z*math.sin(a);zz=x*math.sin(a)+z*math.cos(a)
 return xx,y*math.cos(b)-zz*math.sin(b),zz*math.cos(b)+y*math.sin(b)
def render(entity):
 model=json.loads((ROOT/f'resourcepack/assets/cazajefes/models/item/boss/figures/{entity.lower()}.json').read_text(encoding='utf-8'));polygons=[]
 groups=[('north',[0,1,2,3]),('south',[4,5,6,7]),('west',[0,4,7,3]),('east',[1,5,6,2]),('up',[3,2,6,7]),('down',[0,1,5,4])]
 for element in model['elements']:
  a,b=element['from'],element['to'];points=[[a[0],a[1],a[2]],[b[0],a[1],a[2]],[b[0],b[1],a[2]],[a[0],b[1],a[2]],[a[0],a[1],b[2]],[b[0],a[1],b[2]],[b[0],b[1],b[2]],[a[0],b[1],b[2]]]
  points=[project(rotate(p,element.get('rotation'))) for p in points]
  for face,indices in groups:
   texture=element['faces'][face]['texture'][1:];path=model['textures'][texture].split(':',1)[1];im=Image.open(ROOT/f'resourcepack/assets/cazajefes/textures/{path}.png').convert('RGB');color=tuple(int(v) for v in ImageStat.Stat(im).mean)
   shade={'north':1,'south':.64,'west':.72,'east':.85,'up':1,'down':.55}[face]
   color=tuple(int(c*shade) for c in color);p=[points[i] for i in indices]
   polygons.append((sum(q[2] for q in p)/4,[(110+q[0]*4.3,139-q[1]*4.3) for q in p],color))
 tile=Image.new('RGB',(232,225),'#141d2e');draw=ImageDraw.Draw(tile)
 for _,points,color in sorted(polygons,reverse=True):draw.polygon(points,fill=color,outline=tuple(int(c*.68) for c in color))
 return tile
def main():
 catalog=json.loads((ROOT/'src/main/resources/visual-pack-figures.json').read_text(encoding='utf-8'));sheet=Image.new('RGB',(1200,1000),'#0b1020');d=ImageDraw.Draw(sheet)
 fontfile=Path('C:/Windows/Fonts/segoeuib.ttf');font=ImageFont.truetype(str(fontfile),15) if fontfile.exists() else ImageFont.load_default()
 heading=ImageFont.truetype(str(fontfile),23) if fontfile.exists() else font
 d.text((18,10),'CAZAJEFES · FIGURAS POR CRIATURA',font=heading,fill='#f2d38d')
 d.text((18,42),'Vista geométrica de los modelos · No es una captura de Minecraft',font=font,fill='#92b3c8')
 for n,entity in enumerate(SELECTED):
  tile=render(entity);td=ImageDraw.Draw(tile);td.text((8,7),catalog[entity]['label'],font=font,fill='#f0d49c');td.text((8,28),entity.replace('_',' '),font=font,fill='#8aaec5');x=8+(n%5)*240;y=76+(n//5)*230;sheet.paste(tile,(x,y))
 destination=ROOT/'docs/visual/figures-preview.png';destination.parent.mkdir(parents=True,exist_ok=True);sheet.save(destination);print(destination)
if __name__=='__main__':main()

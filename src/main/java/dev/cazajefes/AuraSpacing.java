package dev.cazajefes;
import com.google.gson.JsonObject;
/** Expand only points inside the body's padded envelope, retaining the animated design outside it. */
final class AuraSpacing {
 static double gap(BossCatalog.Definition boss){return BossTuning.number(BossTuning.section(boss,"auraSpacing"),"bodyGap",.8,.2,3);}
 static JsonObject defaults(){var j=new JsonObject();j.addProperty("bodyGap",.8);return j;}
 static AuraShape.Point outside(AuraShape.Point point,double width,double height,double gap){
  double x=point.x(),y=point.y()-height*.5,z=point.z();
  double horizontal=Math.max(.1,width)*.5+gap,vertical=Math.max(.1,height)*.5+gap;
  double ratio=Math.max(Math.max(Math.abs(x)/horizontal,Math.abs(z)/horizontal),Math.abs(y)/vertical);
  if(ratio>=1)return point;
  if(ratio<1e-8)return new AuraShape.Point(horizontal,point.y(),0,point.accent());
  return new AuraShape.Point(x/ratio,y/ratio+height*.5,z/ratio,point.accent());
 }
}

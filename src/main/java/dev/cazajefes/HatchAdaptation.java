package dev.cazajefes;
import java.util.*;
import java.util.function.*;
/** Finite size fallback: collision checks decide, never a guess that a large body fits. */
final class HatchAdaptation {
 static double initial(double scale,double width,double height,boolean compact){
  if(!compact)return scale;
  return Math.min(scale,Math.max(.25,scale*Math.min(1,Math.min(1.7/Math.max(.1,width),2.85/Math.max(.1,height)))));
 }
 static List<Double> sizes(double preferred,double minimum,boolean enabled){
  if(!Double.isFinite(preferred)||preferred<=0)throw new IllegalArgumentException("Escala inválida");
  minimum=Math.min(preferred,Math.clamp(minimum,.25,2));var sizes=new ArrayList<Double>();sizes.add(preferred);
  if(enabled){double scale=preferred;for(int i=0;i<8&&scale>minimum+.0001;i++){scale=Math.max(minimum,scale*.78);sizes.add(scale);}if(sizes.getLast()>minimum+.0001)sizes.add(minimum);}
  return List.copyOf(sizes);
 }
 static List<Double> choices(double preferred,double baseWidth,double baseHeight,double minimum,boolean compact){
  var choices=new ArrayList<Double>();choices.add(preferred);
  double floor=Math.min(preferred,Math.clamp(minimum,.25,2));
  if(compact)for(double scale:sizes(Math.max(floor,initial(preferred,baseWidth*preferred,baseHeight*preferred,true)),floor,true)){
   if(Math.abs(choices.getLast()-scale)>.0001)choices.add(scale);
  }
  return List.copyOf(choices);
 }
 static boolean open(List<Double> sizes,DoubleConsumer resize,DoublePredicate attempt){
  for(double scale:sizes){resize.accept(scale);if(attempt.test(scale))return true;}return false;
 }
}

package dev.cazajefes;
import org.junit.Test;import static org.junit.Assert.*;
public class AuraSeparationTest {
 @Test public void everyDesignStaysOutsideSmallAndLargeBodies(){for(double width:new double[]{.35,2,8,14})for(double height:new double[]{1,4,12})for(var shape:BossParticles.Shape.values())for(var point:BossParticles.read(null,shape).geometry(3,height,.7,36)){
  var out=AuraSpacing.outside(point,width,height,.8);double separation=Math.max(Math.max(Math.abs(out.x())-width/2,Math.abs(out.z())-width/2),Math.abs(out.y()-height/2)-height/2);assertTrue(shape+" "+separation,separation>=.79999);
 }}
 @Test public void distantGeometryIsPreservedAndCenteredPointsRemainFinite(){var outside=new AuraShape.Point(10,1,2,true);assertEquals(outside,AuraSpacing.outside(outside,1,2,.8));var center=AuraSpacing.outside(new AuraShape.Point(0,1,0,false),1,2,.8);assertTrue(Double.isFinite(center.x()));assertTrue(center.x()>1);}
}

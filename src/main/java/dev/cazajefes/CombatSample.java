package dev.cazajefes;
import java.util.*;
/** Bounded rolling measurements; uses accepted health damage, not raw weapon damage. */
final class CombatSample {
 record Hit(long at,double damage){}
 record Proc(String id,int level,boolean defensive,long until){}
 private final Deque<Hit> hits=new ArrayDeque<>();private final Deque<Proc> procs=new ArrayDeque<>();
 private long touched;
 void hit(long now,double damage){if(!Double.isFinite(damage)||damage<=0)return;if(hits.size()>=256)hits.removeFirst();hits.addLast(new Hit(now,damage));touched=now;}
 void proc(long now,String id,int level,boolean defensive,int cooldown){if(procs.size()>=8)procs.removeFirst();procs.addLast(new Proc(id,level,defensive,now+1000L*cooldown));touched=now;}
 List<Hit> hits(long now,int seconds){while(!hits.isEmpty()&&now-hits.peekFirst().at()>seconds*1000L)hits.removeFirst();return List.copyOf(hits);}
 double damage(long now,int seconds){return hits(now,seconds).stream().mapToDouble(Hit::damage).sum();}
 double dps(long now,int seconds){var samples=hits(now,seconds);return samples.isEmpty()?0:damage(now,seconds)/Math.max(1,Math.min(seconds,(now-samples.getFirst().at())/1000.0));}
 List<Proc> procs(){return List.copyOf(procs);}long touched(){return touched;}
}

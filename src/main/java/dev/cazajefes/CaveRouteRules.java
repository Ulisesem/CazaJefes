package dev.cazajefes;
/** Elevated targets must be reached by jumping; overhead cover identifies an enclosed route. */
final class CaveRouteRules {
 static boolean allowed(double targetHeight,double tolerance,boolean onlyCaves,boolean bossCovered,boolean targetCovered){return Double.isFinite(targetHeight)&&targetHeight<=tolerance&&(!onlyCaves||bossCovered||targetCovered);}
}

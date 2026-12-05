package dev.cazajefes;
import org.junit.Test;import static org.junit.Assert.*;import java.util.*;
public class CounterCatalogTest {
 @Test public void everyCounterResolvesToExistingCraftablePowers(){Set<String> ids=new HashSet<>(RareCollections.ids()),pairs=new HashSet<>();for(var match:CounterCatalog.ALL){assertTrue(match.attack(),ids.contains(match.attack()));assertTrue(match.counter(),ids.contains(match.counter()));assertNotEquals(match.attack(),match.counter());assertTrue(pairs.add(match.attack()+":"+match.counter()));assertFalse(match.explanation().isBlank());}}
 @Test public void relationshipsWorkInBothDirectionsWithoutChangingDirection(){var poison=CounterCatalog.involving("poison");assertTrue(poison.stream().anyMatch(m->m.counter().equals("antidoto_carmesi")));assertTrue(CounterCatalog.involving("antidoto_carmesi").containsAll(poison));for(String id:CounterCatalog.ids())assertTrue(CounterCatalog.involving(id).size()<=28);}
 @Test public void recipeLinksAcceptOnlyExistingRareRecipes(){assertEquals("poison",CounterCatalog.recipeRare("crear_esencia_rare_poison"));assertNull(CounterCatalog.recipeRare("pvp_material_quitina"));assertNull(CounterCatalog.recipeRare("crear_esencia_rare_inventada"));}
}

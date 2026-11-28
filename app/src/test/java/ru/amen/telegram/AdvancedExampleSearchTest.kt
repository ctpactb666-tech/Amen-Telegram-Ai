package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class AdvancedExampleSearchTest{
 @Test fun privateNeverPublic(){assertTrue(ExampleSearch.select("Когда сбор",listOf(Example("1","Когда сбор","Вечером")),true).isEmpty())}
 @Test fun publicExact(){val e=Example("1","Когда сбор","Вечером",publicUse=true);assertEquals(listOf(e),ExampleSearch.select("Когда сбор?",listOf(e),true))}
 @Test fun disabledExcluded(){assertTrue(ExampleSearch.select("сбор",listOf(Example("1","сбор","ответ",enabled=false))).isEmpty())}
 @Test fun priorityBreaksTie(){val a=Example("1","сбор","а",priority=0);val b=Example("2","сбор","б",priority=2);assertEquals(b,ExampleSearch.select("сбор",listOf(a,b)).first())}
 @Test fun conflictNotNormal(){assertTrue(ExampleSearch.select("Ты идиот",listOf(Example("1","Ты идиот","ответ",category=ExampleCategory.NORMAL))).isEmpty())}
}

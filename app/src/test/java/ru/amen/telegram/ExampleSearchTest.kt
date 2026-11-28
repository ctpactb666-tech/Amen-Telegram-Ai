package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ExampleSearchTest {
    @Test fun relevantOnly(){
        val x=Example("1","Когда начинается сбор","В 21:00")
        val y=Example("2","Где находится магазин","В городе")
        assertEquals(listOf(x),ExampleSearch.select("Когда сбор?",listOf(y,x)))
    }
    @Test fun noMatch(){assertTrue(ExampleSearch.select("привет",listOf(Example("1","сбор","ответ"))).isEmpty())}
    @Test fun maximumThree(){assertEquals(3,ExampleSearch.select("сбор",(1..8).map{Example(it.toString(),"сбор","ответ")}).size)}
}

package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class GroupReplyAddressTest{
 @Test fun personal(){assertEquals("Лиза, Привет!",GroupReplyAddress.format("@group:123:Как дела","Лиза","Amen AI: Привет!"))}
 @Test fun general(){assertEquals("Привет!",GroupReplyAddress.format("@group:123:Всем привет","Лиза","Привет!"))}
 @Test fun privateUnchanged(){assertEquals("Ответ",GroupReplyAddress.format("@text:Привет","Лиза","Ответ"))}
 @Test fun noDoubleName(){assertEquals("Лиза, привет",GroupReplyAddress.format("@group:123:Привет","Лиза","Лиза, привет"))}
}

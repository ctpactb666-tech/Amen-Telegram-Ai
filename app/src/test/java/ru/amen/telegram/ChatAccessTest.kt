package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ChatAccessTest {
 @Test fun noGroupNoReply(){assertFalse(ChatAccess.allowed(false,true,1,setOf(1L)))}
 @Test fun noTopicNoReply(){assertFalse(ChatAccess.allowed(true,true,42,setOf(1L)))}
 @Test fun selectedTopic(){assertTrue(ChatAccess.allowed(true,true,42,setOf(42L)))}
 @Test fun regularGroup(){assertTrue(ChatAccess.allowed(true,false,0,emptySet()))}
 @Test fun greeting(){assertEquals("Доброе утро!",GreetingPolicy.reply("Доброе утро!"))}
 @Test fun notSubstring(){assertNull(GreetingPolicy.reply("Он написал доброе утро"))}
 @Test fun notLongerQuestion(){assertNull(GreetingPolicy.reply("Доброе утро, когда сбор?"))}
 @Test fun generalTopicIsNotImplicitlyAllowed(){assertFalse(ChatAccess.allowed(true,true,1,setOf(42L)))}
 @Test fun invalidForumTopicIsRejected(){assertFalse(ChatAccess.allowed(true,true,0,setOf(0L)))}
 @Test fun ordinaryGroupCannotUseForumTopic(){assertFalse(ChatAccess.allowed(true,false,42,setOf(42L)))}
 @Test fun multipleSelectedTopics(){assertTrue(ChatAccess.allowed(true,true,42,setOf(42L,99L)));assertFalse(ChatAccess.allowed(true,true,43,setOf(42L,99L)))}
}

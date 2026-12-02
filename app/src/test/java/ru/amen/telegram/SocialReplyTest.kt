package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class SocialReplyTest {
 @Test fun time(){assertEquals("Доброе утро!",DialoguePolicy.social("Привет",9,false));assertEquals("Добрый день!",DialoguePolicy.social("Привет",12,false));assertEquals("Добрый вечер!",DialoguePolicy.social("Привет",22,false))}
 @Test fun night(){assertTrue(DialoguePolicy.social("Спокойной ночи!",23,true)!!.contains("🌙"));assertNull(DialoguePolicy.social("Спокойной ночи, когда будет сбор?",23,true))}
 @Test fun bot(){val a=DialoguePolicy.quickHelp("Как создать бота в Telegram?")!!;assertTrue(a.contains("/newbot"));assertTrue(a.contains("/start"));assertNull(DialoguePolicy.quickHelp("Как создать бота для спама?"))}
 @Test fun punctuationAndContext(){assertEquals("Доброе утро!",DialoguePolicy.social("Привет! 😊",9,false));assertNull(DialoguePolicy.quick("Привет",9,false,true));assertNull(DialoguePolicy.social("Привет, как дела?",9,false))}
 @Test fun conversation(){assertTrue(DialoguePolicy.social("Что нового?",19,false)!!.contains("нового"));assertTrue(DialoguePolicy.acknowledgment("Пон"));assertFalse(DialoguePolicy.acknowledgment("Пон, а что делать?"));assertEquals("Москва",WeatherReply.city("Какая сегодня погода в Москве?")?.title);assertTrue(WeatherReply.requested("Какая погода в Москве?"))}
 @Test fun serious(){assertNull(DialoguePolicy.quick("Привет, у меня проблема",12,true))}
}

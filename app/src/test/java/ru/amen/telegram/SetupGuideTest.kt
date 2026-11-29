package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class SetupGuideTest {
 @Test fun initialStep(){assertEquals("Telegram Business",SetupGuide.next(SetupGuide.bot(false,false,false,false,false,false))?.destination)}
 @Test fun nextStep(){assertEquals("Модели",SetupGuide.next(SetupGuide.bot(true,true,false,false,false,false))?.destination)}
 @Test fun webSteps(){assertEquals("Модели",SetupGuide.next(SetupGuide.web(false,false,true))?.destination);assertNull(SetupGuide.next(SetupGuide.web(true,true,true)))}
 @Test fun finished(){assertNull(SetupGuide.next(SetupGuide.bot(true,true,true,true,true,true)))}
}

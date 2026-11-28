package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class ActivityWindowTest{
 @Test fun parse(){assertEquals(540,ActivityWindow.parse("09:00"));assertNull(ActivityWindow.parse("24:00"));assertNull(ActivityWindow.parse("9:00"))}
 @Test fun daytime(){assertTrue(ActivityWindow.permits(540,true,540,1380,100,0));assertFalse(ActivityWindow.permits(1380,true,540,1380,100,0))}
 @Test fun overnight(){assertTrue(ActivityWindow.permits(60,true,1320,420,100,0));assertFalse(ActivityWindow.permits(720,true,1320,420,100,0))}
 @Test fun pause(){assertFalse(ActivityWindow.permits(540,false,null,null,100,101));assertTrue(ActivityWindow.permits(540,false,null,null,101,101))}
 @Test fun invalid(){assertFalse(ActivityWindow.permits(540,true,540,540,100,0));assertFalse(ActivityWindow.permits(540,true,null,540,100,0))}
}

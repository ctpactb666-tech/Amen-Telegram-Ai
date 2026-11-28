package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class SenderPolicyTest{
 @Test fun personalNeverUsesOrdinaryBot(){assertFalse(SenderPolicy.permitsBotGroup(SenderMode.PERSONAL))}
 @Test fun botOnlyWhenExplicit(){assertTrue(SenderPolicy.permitsBotGroup(SenderMode.BOT))}
}

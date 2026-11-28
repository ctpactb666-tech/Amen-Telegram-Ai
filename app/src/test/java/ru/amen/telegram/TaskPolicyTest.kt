package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class TaskPolicyTest{
 private val t=AmenTask("1","test","",100,TaskPriority.NORMAL)
 @Test fun dueOnlyActive(){assertTrue(TaskPolicy.due(t,100));assertFalse(TaskPolicy.due(t,99));assertFalse(TaskPolicy.due(t.copy(status=TaskStatus.DONE),100));assertFalse(TaskPolicy.due(t.copy(notified=true),100))}
 @Test fun nextIgnoresCancelled(){assertEquals(200L,TaskPolicy.next(listOf(t.copy(status=TaskStatus.CANCELLED),t.copy(due=200)))!!)}
 @Test fun noDeadline(){assertEquals(0L,TaskPolicy.parseDue(""));assertNull(TaskPolicy.next(listOf(t.copy(due=0))))}
 @Test fun badDate(){assertTrue(runCatching{TaskPolicy.parseDue("31.02.2027 12:00")}.isFailure)}
 @Test fun priority(){assertEquals(TaskPriority.HIGH,TaskPolicy.sorted(listOf(t,t.copy(id="2",priority=TaskPriority.HIGH))).first().priority)}
}

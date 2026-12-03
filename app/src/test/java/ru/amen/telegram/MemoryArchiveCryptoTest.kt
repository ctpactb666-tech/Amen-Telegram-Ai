package ru.amen.telegram
import org.junit.Assert.*
import org.junit.Test
class MemoryArchiveCryptoTest{
 @Test fun roundTrip(){val text="Лиза — богиня".toByteArray();val p="test-pass-123".toCharArray();val sealed=MemoryArchiveCrypto.seal(text,p);assertArrayEquals(text,MemoryArchiveCrypto.open(sealed,p));assertFalse(sealed.contentEquals(MemoryArchiveCrypto.seal(text,p)))}
 @Test fun wrongPassword(){val sealed=MemoryArchiveCrypto.seal("memory".toByteArray(),"correct-password".toCharArray());assertTrue(runCatching{MemoryArchiveCrypto.open(sealed,"wrong-password".toCharArray())}.isFailure)}
 @Test fun corrupted(){val p="test-pass-123".toCharArray();val sealed=MemoryArchiveCrypto.seal("memory".toByteArray(),p);sealed[sealed.lastIndex]=(sealed.last().toInt() xor 1).toByte();assertTrue(runCatching{MemoryArchiveCrypto.open(sealed,p)}.isFailure)}
}

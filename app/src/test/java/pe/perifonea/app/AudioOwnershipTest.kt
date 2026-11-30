package pe.perifonea.app
import org.junit.Assert.*
import org.junit.Test
class AudioOwnershipTest{
    @Test fun exclusiveLeaseAndStaleRelease(){
        val gate=AudioLeaseGate();val studio=Any();val broadcast=Any()
        assertTrue(gate.acquire(studio));assertFalse(gate.acquire(broadcast));gate.release(broadcast)
        assertFalse(gate.available(broadcast));assertTrue(gate.acquire(studio));gate.release(studio)
        assertTrue(gate.acquire(broadcast));gate.release(studio);assertFalse(gate.available(studio))
    }
    @Test fun concurrentAdmissionHasOneWinner(){
        val gate=AudioLeaseGate();val ready=java.util.concurrent.CountDownLatch(1);val wins=java.util.concurrent.atomic.AtomicInteger()
        val threads=List(8){Thread{ready.await();if(gate.acquire(Any()))wins.incrementAndGet()}}
        threads.forEach{it.start()};ready.countDown();threads.forEach{it.join()}
        assertEquals(1,wins.get())
    }
}

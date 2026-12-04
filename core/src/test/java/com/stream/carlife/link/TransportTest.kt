package com.stream.carlife.link

import com.stream.carlife.Ch
import com.stream.carlife.Msg
import com.stream.carlife.Wire
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class TransportTest {
    private val clock = { System.currentTimeMillis() }

    // ---------------- StreamTransport: то, что уходит в USB, не меняется ни на байт ----------------

    /** Пишет каждый write() отдельной записью, flush отмечает отдельно. */
    private class RecordingOut : OutputStream() {
        val calls = Collections.synchronizedList(ArrayList<ByteArray>())
        @Volatile var flushes = 0
        override fun write(b: Int) {
            calls += byteArrayOf(b.toByte())
        }
        override fun write(b: ByteArray, off: Int, len: Int) {
            calls += b.copyOfRange(off, off + len)
        }
        override fun flush() {
            flushes++
        }
    }

    private class BlockingIn : InputStream() {
        val latch = CountDownLatch(1)
        override fun read(): Int {
            latch.await()
            return -1
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            latch.await()
            return -1
        }
        override fun close() = latch.countDown()
    }

    @Test
    fun streamWritesExactlyWriteSequence() {
        val out = RecordingOut()
        val t = StreamTransport(BlockingIn(), out, TransportCaps.USB_AOA, "test", clock = clock)
        val written = CountDownLatch(3)
        t.start({ _, _ -> }, { _, _ -> written.countDown() }, { })
        val cmd = Wire.cmdInner(Msg.MD_INFO, ByteArray(300) { it.toByte() })
        val video = Wire.dataInner(Msg.VIDEO_DATA, 7, ByteArray(40_000) { (it * 31).toByte() })
        val media = Wire.dataInner(0x00030006, 1, ByteArray(4096))
        t.send(Ch.CMD, cmd)
        t.send(Ch.VIDEO, video)
        t.send(Ch.MEDIA, media)
        assertTrue(written.await(5, TimeUnit.SECONDS))
        val expected = Wire.writeSequence(Ch.CMD, cmd) + Wire.writeSequence(Ch.VIDEO, video) + Wire.writeSequence(Ch.MEDIA, media)
        assertEquals("число write()", expected.size, out.calls.size)
        for (i in expected.indices) assertArrayEquals("write #$i", expected[i], out.calls[i])
        assertEquals("flush на сообщение", 3, out.flushes)
        assertEquals(0L, t.queuedVideoBytes)
        assertEquals(0, t.queuedVideoFrames)
        t.close()
    }

    @Test
    fun streamDropQueuedRemovesOnlyMatchingMediaData() {
        // писатель не запущен: всё лежит в очереди. h425: из неё уходит только MEDIA_DATA, остальное на месте
        val out = RecordingOut()
        val t = StreamTransport(BlockingIn(), out, TransportCaps.USB_AOA, "test", clock = clock)
        val data = Wire.dataInner(0x00030006, 1, ByteArray(4096))
        val pause = Wire.dataInner(0x00030003, 0, ByteArray(0))
        val tts = Wire.dataInner(0x00040006, 1, ByteArray(512))
        val video = Wire.dataInner(Msg.VIDEO_DATA, 7, ByteArray(1000))
        t.send(Ch.MEDIA, data)
        t.send(Ch.VIDEO, video)
        t.send(Ch.MEDIA, data)
        t.send(4, tts)
        t.send(Ch.MEDIA, pause)
        val dropped = t.dropQueued(Ch.MEDIA) { it.size >= 12 && Wire.u32(it, 8) == 0x00030006 }
        assertEquals(2, dropped)
        assertEquals(3, t.queueSize(Ch.MEDIA))
        assertEquals(1, t.queuedVideoFrames)
        t.close()
    }

    @Test
    fun streamReadsFramesAndReportsEof() {
        val pin = PipedInputStream(1 shl 16)
        val pout = PipedOutputStream(pin)
        var fdClosed = false
        val t = StreamTransport(pin, ByteArrayOutputStream(), TransportCaps.USB_AOA, "test", closeFd = { fdClosed = true }, clock = clock)
        val got = Collections.synchronizedList(ArrayList<Pair<Int, ByteArray>>())
        val reason = AtomicReference<String>()
        val closedLatch = CountDownLatch(1)
        t.start({ c, i -> got += c to i }, { _, _ -> }, { reason.set(it); closedLatch.countDown() })
        val ver = Wire.cmdInner(Msg.HU_PROTOCOL_VERSION, byteArrayOf(8, 2, 16, 0))
        val hb = Wire.dataInner(Msg.VIDEO_HEARTBEAT, 0, null)
        val wire = Wire.outerHeader(Ch.CMD, ver.size) + ver + Wire.outerHeader(Ch.VIDEO, hb.size) + hb
        for (b in wire) pout.write(b.toInt())   // по байту: границы чтения не важны
        pout.close()
        assertTrue(closedLatch.await(5, TimeUnit.SECONDS))
        assertEquals("EOF чтения (ГУ отключилось)", reason.get())
        assertEquals(2, got.size)
        assertEquals(Ch.CMD, got[0].first)
        assertArrayEquals(ver, got[0].second)
        assertEquals(Ch.VIDEO, got[1].first)
        assertEquals(wire.size.toLong(), t.rxBytes)
        t.close()
        assertTrue("close() закрывает дескриптор", fdClosed)
    }

    @Test
    fun streamCloseDoesNotCallOnClosed() {
        val inp = BlockingIn()
        val t = StreamTransport(inp, ByteArrayOutputStream(), TransportCaps.USB_AOA, "test", clock = clock)
        var calls = 0
        t.start({ _, _ -> }, { _, _ -> }, { calls++ })
        t.close()
        t.close()
        Thread.sleep(100)
        assertEquals(0, calls)
    }
}

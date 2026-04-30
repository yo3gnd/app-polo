package com.ham2k.polo

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class WSJTXWireFormatTest {
  private fun intField(value: Int): ByteArray = ByteBuffer
    .allocate(Int.SIZE_BYTES)
    .order(ByteOrder.BIG_ENDIAN)
    .putInt(value)
    .array()

  private fun longField(value: Long): ByteArray = ByteBuffer
    .allocate(Long.SIZE_BYTES)
    .order(ByteOrder.BIG_ENDIAN)
    .putLong(value)
    .array()

  private fun utf8Field(value: String?): ByteArray {
    val output = ByteArrayOutputStream()
    val writer = DataOutputStream(output)

    if (value == null) {
      writer.writeInt(-1)
    } else {
      val bytes = value.toByteArray(Charsets.UTF_8)
      writer.writeInt(bytes.size)
      writer.write(bytes)
    }

    writer.flush()
    return output.toByteArray()
  }

  private fun qDateTimeField(
    julianDay: Long,
    millisSinceUtcMidnight: Int,
    timeSpec: Int = 1
  ): ByteArray = ByteBuffer
    .allocate(13)
    .order(ByteOrder.BIG_ENDIAN)
    .putLong(julianDay)
    .putInt(millisSinceUtcMidnight)
    .put(timeSpec.toByte())
    .array()

  private fun packet(vararg fields: ByteArray): ByteArray {
    val output = ByteArrayOutputStream()
    fields.forEach(output::write)
    return output.toByteArray()
  }

  @Test
  fun `qDateTimeParts keeps pre epoch timestamps on the correct UTC day`() {
    val parts = WSJTXWireFormat.qDateTimeParts(-1L)

    assertEquals(2_440_587L, parts.julianDay)
    assertEquals(86_399_999, parts.millisSinceUtcMidnight)
    assertEquals(1, parts.timeSpec)
  }

  @Test
  fun `buildLoggedADIFPacket emits the expected wsjt type 12 packet bytes`() {
    val packetData = WSJTXLoggedADIFPacketData(
      magicNumber = 0xADBCCBDAL.toInt(),
      schemaNumber = 3,
      messageType = 12,
      senderId = "Ham2K-PoLo/26.2.9",
      adifText = "ADIF test from Ham2K PoLo\n<EOH>\n<CALL:6>N0CALL <EOR>\n"
    )

    val expected = packet(
      intField(0xADBCCBDAL.toInt()),
      intField(3),
      intField(12),
      utf8Field("Ham2K-PoLo/26.2.9"),
      utf8Field("ADIF test from Ham2K PoLo\n<EOH>\n<CALL:6>N0CALL <EOR>\n")
    )

    assertArrayEquals(expected, WSJTXWireFormat.buildLoggedADIFPacket(packetData))
  }

  @Test
  fun `buildQSOLoggedPacket emits the expected wsjt type 5 packet bytes`() {
    val packetData = WSJTXQSOLoggedPacketData(
      magicNumber = 0xADBCCBDAL.toInt(),
      schemaNumber = 3,
      messageType = 5,
      senderId = "Ham2K-PoLo/26.2.9",
      dateTimeOffMillis = Instant.parse("2026-04-29T21:31:45Z").toEpochMilli(),
      dxCall = "N0CALL",
      dxGrid = "EM29",
      txFrequencyHz = 14_069_000L,
      mode = "CW",
      reportSent = "599",
      reportReceived = "579",
      txPower = "5",
      comments = "test note",
      name = "Pat",
      dateTimeOnMillis = Instant.parse("2026-04-29T21:30:15Z").toEpochMilli(),
      operatorCall = "YO3GND",
      myCall = "YO3GND",
      myGrid = "",
      exchangeSent = "001",
      exchangeReceived = "123"
    )

    val expected = packet(
      intField(0xADBCCBDAL.toInt()),
      intField(3),
      intField(5),
      utf8Field("Ham2K-PoLo/26.2.9"),
      qDateTimeField(2_461_160L, 77_505_000),
      utf8Field("N0CALL"),
      utf8Field("EM29"),
      longField(14_069_000L),
      utf8Field("CW"),
      utf8Field("599"),
      utf8Field("579"),
      utf8Field("5"),
      utf8Field("test note"),
      utf8Field("Pat"),
      qDateTimeField(2_461_160L, 77_415_000),
      utf8Field("YO3GND"),
      utf8Field("YO3GND"),
      utf8Field(""),
      utf8Field("001"),
      utf8Field("123")
    )

    assertArrayEquals(expected, WSJTXWireFormat.buildQSOLoggedPacket(packetData))
  }
}

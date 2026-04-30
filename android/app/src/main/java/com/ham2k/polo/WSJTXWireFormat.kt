package com.ham2k.polo

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

internal data class WSJTXQDateTimeParts(
  val julianDay: Long,
  val millisSinceUtcMidnight: Int,
  val timeSpec: Int
)

internal data class WSJTXLoggedADIFPacketData(
  val magicNumber: Int,
  val schemaNumber: Int,
  val messageType: Int,
  val senderId: String,
  val adifText: String
)

internal data class WSJTXQSOLoggedPacketData(
  val magicNumber: Int,
  val schemaNumber: Int,
  val messageType: Int,
  val senderId: String,
  val dateTimeOffMillis: Long,
  val dxCall: String,
  val dxGrid: String,
  val txFrequencyHz: Long,
  val mode: String,
  val reportSent: String,
  val reportReceived: String,
  val txPower: String,
  val comments: String,
  val name: String,
  val dateTimeOnMillis: Long,
  val operatorCall: String,
  val myCall: String,
  val myGrid: String,
  val exchangeSent: String,
  val exchangeReceived: String
)

internal object WSJTXWireFormat {
  // Julian day number for 1970-01-01 UTC, which is Unix epoch day zero.
  private const val UNIX_EPOCH_JULIAN_DAY = 2_440_588L
  private const val MILLIS_PER_DAY = 86_400_000L
  private const val UTC_TIME_SPEC = 1

  private fun writeHeader(
    writer: DataOutputStream,
    magicNumber: Int,
    schemaNumber: Int,
    messageType: Int,
    senderId: String
  ) {
    writer.writeInt(magicNumber)
    writer.writeInt(schemaNumber)
    writer.writeInt(messageType)
    writeUTF8(writer, senderId)
  }

  fun writeUTF8(writer: DataOutputStream, value: String?) {
    if (value == null) {
      writer.writeInt(-1)
      return
    }

    val bytes = value.toByteArray(Charsets.UTF_8)
    writer.writeInt(bytes.size)
    writer.write(bytes)
  }

  fun qDateTimeParts(millis: Long): WSJTXQDateTimeParts {
    return WSJTXQDateTimeParts(
      julianDay = UNIX_EPOCH_JULIAN_DAY + Math.floorDiv(millis, MILLIS_PER_DAY),
      millisSinceUtcMidnight = Math.floorMod(millis, MILLIS_PER_DAY).toInt(),
      timeSpec = UTC_TIME_SPEC
    )
  }

  fun writeQDateTime(writer: DataOutputStream, millis: Long) {
    // WSJT-X type 5 uses Qt's QDateTime stream layout, not a raw Unix timestamp.
    val parts = qDateTimeParts(millis)
    writer.writeLong(parts.julianDay)
    writer.writeInt(parts.millisSinceUtcMidnight)
    writer.writeByte(parts.timeSpec)
  }

  fun buildLoggedADIFPacket(packetData: WSJTXLoggedADIFPacketData): ByteArray {
    val packet = ByteArrayOutputStream()
    val writer = DataOutputStream(packet)

    writeHeader(
      writer = writer,
      magicNumber = packetData.magicNumber,
      schemaNumber = packetData.schemaNumber,
      messageType = packetData.messageType,
      senderId = packetData.senderId
    )
    writeUTF8(writer, packetData.adifText)
    writer.flush()

    return packet.toByteArray()
  }

  fun buildQSOLoggedPacket(packetData: WSJTXQSOLoggedPacketData): ByteArray {
    val packet = ByteArrayOutputStream()
    val writer = DataOutputStream(packet)

    writeHeader(
      writer = writer,
      magicNumber = packetData.magicNumber,
      schemaNumber = packetData.schemaNumber,
      messageType = packetData.messageType,
      senderId = packetData.senderId
    )
    writeQDateTime(writer, packetData.dateTimeOffMillis)
    writeUTF8(writer, packetData.dxCall)
    writeUTF8(writer, packetData.dxGrid)
    writer.writeLong(packetData.txFrequencyHz)
    writeUTF8(writer, packetData.mode)
    writeUTF8(writer, packetData.reportSent)
    writeUTF8(writer, packetData.reportReceived)
    writeUTF8(writer, packetData.txPower)
    writeUTF8(writer, packetData.comments)
    writeUTF8(writer, packetData.name)
    writeQDateTime(writer, packetData.dateTimeOnMillis)
    writeUTF8(writer, packetData.operatorCall)
    writeUTF8(writer, packetData.myCall)
    writeUTF8(writer, packetData.myGrid)
    writeUTF8(writer, packetData.exchangeSent)
    writeUTF8(writer, packetData.exchangeReceived)
    writer.flush()

    return packet.toByteArray()
  }
}

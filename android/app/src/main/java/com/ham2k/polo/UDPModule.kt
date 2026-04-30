package com.ham2k.polo

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class UDPModule(reactContext: ReactApplicationContext) : ReactContextBaseJavaModule(reactContext) {
  companion object {
    const val NAME = "UDPModule"
  }

  override fun getName(): String = NAME

  @ReactMethod
  fun send(host: String, port: Int, payload: String, options: ReadableMap?, promise: Promise) {
    val broadcast = options?.let {
      it.hasKey("broadcast") && !it.isNull("broadcast") && it.getBoolean("broadcast")
    } ?: false

    sendDatagram(
      host = host,
      port = port,
      bytes = payload.toByteArray(Charsets.UTF_8),
      broadcast = broadcast,
      promise = promise
    )
  }

  @ReactMethod
  fun sendWSJTXLoggedADIF(
    host: String,
    port: Int,
    magicNumber: Double,
    schemaNumber: Double,
    messageType: Double,
    senderId: String,
    adifText: String,
    options: ReadableMap?,
    promise: Promise
  ) {
    val broadcast = options?.let {
      it.hasKey("broadcast") && !it.isNull("broadcast") && it.getBoolean("broadcast")
    } ?: false

    try {
      val packet = WSJTXWireFormat.buildLoggedADIFPacket(WSJTXLoggedADIFPacketData(
        magicNumber = magicNumber.toLong().toInt(),
        schemaNumber = schemaNumber.toLong().toInt(),
        messageType = messageType.toLong().toInt(),
        senderId = senderId,
        adifText = adifText
      ))

      sendDatagram(
        host = host,
        port = port,
        bytes = packet,
        broadcast = broadcast,
        promise = promise
      )
    } catch (error: Exception) {
      promise.reject("ERR_UDP_WSJTX", error.message, error)
    }
  }

  @ReactMethod
  fun sendWSJTXQSOLogged(
    host: String,
    port: Int,
    magicNumber: Double,
    schemaNumber: Double,
    messageType: Double,
    senderId: String,
    dateTimeOffMillis: Double,
    dxCall: String,
    dxGrid: String,
    txFrequencyHz: Double,
    mode: String,
    reportSent: String,
    reportReceived: String,
    txPower: String,
    comments: String,
    name: String,
    dateTimeOnMillis: Double,
    operatorCall: String,
    myCall: String,
    myGrid: String,
    exchangeSent: String,
    exchangeReceived: String,
    options: ReadableMap?,
    promise: Promise
  ) {
    val broadcast = options?.let {
      it.hasKey("broadcast") && !it.isNull("broadcast") && it.getBoolean("broadcast")
    } ?: false

    try {
      val packet = WSJTXWireFormat.buildQSOLoggedPacket(WSJTXQSOLoggedPacketData(
        magicNumber = magicNumber.toLong().toInt(),
        schemaNumber = schemaNumber.toLong().toInt(),
        messageType = messageType.toLong().toInt(),
        senderId = senderId,
        dateTimeOffMillis = dateTimeOffMillis.toLong(),
        dxCall = dxCall,
        dxGrid = dxGrid,
        txFrequencyHz = txFrequencyHz.toLong(),
        mode = mode,
        reportSent = reportSent,
        reportReceived = reportReceived,
        txPower = txPower,
        comments = comments,
        name = name,
        dateTimeOnMillis = dateTimeOnMillis.toLong(),
        operatorCall = operatorCall,
        myCall = myCall,
        myGrid = myGrid,
        exchangeSent = exchangeSent,
        exchangeReceived = exchangeReceived
      ))

      sendDatagram(
        host = host,
        port = port,
        bytes = packet,
        broadcast = broadcast,
        promise = promise
      )
    } catch (error: Exception) {
      promise.reject("ERR_UDP_WSJTX", error.message, error)
    }
  }

  private fun sendDatagram(
    host: String,
    port: Int,
    bytes: ByteArray,
    broadcast: Boolean,
    promise: Promise
  ) {
    if (host.isBlank()) {
      promise.reject("ERR_UDP_HOST", "UDP host is required")
      return
    }

    if (port !in 1..65535) {
      promise.reject("ERR_UDP_PORT", "UDP port must be between 1 and 65535")
      return
    }

    Thread {
      var socket: DatagramSocket? = null

      try {
        val address = InetAddress.getByName(host)
        val packet = DatagramPacket(bytes, bytes.size, address, port)

        socket = DatagramSocket()
        socket.broadcast = true
        socket.send(packet)

        val result = Arguments.createMap().apply {
          putBoolean("broadcast", true)
          putString("host", host)
          putInt("port", port)
          putInt("bytesSent", bytes.size)
        }

        promise.resolve(result)
      } catch (error: Exception) {
        promise.reject("ERR_UDP_SEND", error.message, error)
      } finally {
        socket?.close()
      }
    }.start()
  }
}

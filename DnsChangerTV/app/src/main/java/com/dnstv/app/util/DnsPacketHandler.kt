package com.dnstv.app.util

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.nio.ByteBuffer

class DnsPacketHandler(
    private val primaryDns: String,
    private val secondaryDns: String,
    private val isDoH: Boolean,
    private val socketProtector: ((DatagramSocket) -> Boolean)? = null
) {

    private val primaryInet: InetAddress? = if (!isDoH && primaryDns.isNotBlank()) {
        try { InetAddress.getByName(primaryDns) } catch (_: Exception) { null }
    } else null

    private val secondaryInet: InetAddress? = if (!isDoH && secondaryDns.isNotBlank()) {
        try { InetAddress.getByName(secondaryDns) } catch (_: Exception) { null }
    } else null

    fun parseDnsQuery(packet: ByteArray, length: Int): DnsQuery? {
        if (length < 28) return null

        val versionAndIhl = packet[0].toInt() and 0xFF
        val version = versionAndIhl shr 4
        val ihl = (versionAndIhl and 0x0F) * 4
        if (version != 4 || ihl != 20) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null

        val destPort = ((packet[22].toInt() and 0xFF) shl 8) or (packet[23].toInt() and 0xFF)
        if (destPort != 53) return null

        val srcPort = ((packet[20].toInt() and 0xFF) shl 8) or (packet[21].toInt() and 0xFF)
        val udpLength = ((packet[24].toInt() and 0xFF) shl 8) or (packet[25].toInt() and 0xFF)
        val payloadLength = udpLength - 8
        if (payloadLength <= 0 || (ihl + udpLength) > length) return null

        val srcIp = ByteArray(4) { packet[12 + it] }
        val dstIp = ByteArray(4) { packet[16 + it] }
        val identification = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)

        val dnsPayload = ByteArray(payloadLength)
        System.arraycopy(packet, ihl + 8, dnsPayload, 0, payloadLength)

        val domainName = extractDomainName(dnsPayload)

        return DnsQuery(
            clientIp = srcIp,
            dnsServerIp = dstIp,
            clientPort = srcPort,
            serverPort = destPort,
            identification = identification,
            payload = dnsPayload,
            domainName = domainName
        )
    }

    /**
     * Resolves the query. If ThreatFilter blocks the domain, immediately returns
     * an NXDOMAIN / 0.0.0.0 synthetic reply.
     */
    fun resolve(query: DnsQuery): ByteArray? {
        val domain = query.domainName
        if (ThreatFilter.isDomainBlocked(domain)) {
            DnsActivityLog.add(domain, 0, true, "BLOCKED (ThreatShield)", "Local Filter")
            return buildBlockedDnsReply(query.payload)
        }

        val start = System.currentTimeMillis()
        val reply = if (isDoH) {
            resolveViaDoH(query.payload)
        } else {
            resolveViaUdp(query.payload)
        }
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1)

        if (reply != null) {
            DnsActivityLog.add(domain, elapsed, false, "RESOLVED", primaryDns)
        } else {
            DnsActivityLog.add(domain, elapsed, false, "LOOKUP TIMEOUT", primaryDns)
        }
        return reply
    }

    private fun resolveViaUdp(queryPayload: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            socketProtector?.invoke(socket)
            socket.soTimeout = 2500

            val target = primaryInet ?: return null
            val sendPacket = DatagramPacket(queryPayload, queryPayload.size, target, 53)
            socket.send(sendPacket)

            val buffer = ByteArray(1500)
            val receivePacket = DatagramPacket(buffer, buffer.size)
            socket.receive(receivePacket)

            val reply = ByteArray(receivePacket.length)
            System.arraycopy(buffer, 0, reply, 0, receivePacket.length)
            return reply
        } catch (_: Exception) {
            if (secondaryInet != null) {
                try {
                    val fallbackSocket = DatagramSocket()
                    socketProtector?.invoke(fallbackSocket)
                    fallbackSocket.soTimeout = 2500

                    val sendPacket = DatagramPacket(queryPayload, queryPayload.size, secondaryInet, 53)
                    fallbackSocket.send(sendPacket)

                    val buffer = ByteArray(1500)
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    fallbackSocket.receive(receivePacket)
                    fallbackSocket.close()

                    val reply = ByteArray(receivePacket.length)
                    System.arraycopy(buffer, 0, reply, 0, receivePacket.length)
                    return reply
                } catch (_: Exception) {
                }
            }
        } finally {
            socket?.close()
        }
        return null
    }

    private fun resolveViaDoH(queryPayload: ByteArray): ByteArray? {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(primaryDns)
            conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.doOutput = true
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/dns-message")
            conn.setRequestProperty("Accept", "application/dns-message")

            conn.outputStream.use { os ->
                os.write(queryPayload)
                os.flush()
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val input: InputStream = conn.inputStream
                val baos = ByteArrayOutputStream()
                val buffer = ByteArray(1024)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    baos.write(buffer, 0, bytesRead)
                }
                return baos.toByteArray()
            }
        } catch (_: Exception) {
        } finally {
            conn?.disconnect()
        }
        return null
    }

    fun buildResponsePacket(query: DnsQuery, dnsReplyPayload: ByteArray): ByteArray {
        val totalLength = 20 + 8 + dnsReplyPayload.size
        val packet = ByteArray(totalLength)
        val buffer = ByteBuffer.wrap(packet)

        // 1. IPv4 Header (20 bytes)
        buffer.put(0x45.toByte())
        buffer.put(0x00.toByte())
        buffer.putShort(totalLength.toShort())
        buffer.putShort(query.identification.toShort())
        buffer.putShort(0x4000.toShort())
        buffer.put(64.toByte())
        buffer.put(17.toByte())
        buffer.putShort(0.toShort())
        buffer.put(query.dnsServerIp)
        buffer.put(query.clientIp)

        val ipChecksum = computeIpChecksum(packet, 0, 20)
        packet[10] = (ipChecksum shr 8).toByte()
        packet[11] = (ipChecksum and 0xFF).toByte()

        // 2. UDP Header (8 bytes)
        buffer.position(20)
        buffer.putShort(query.serverPort.toShort())
        buffer.putShort(query.clientPort.toShort())
        buffer.putShort((8 + dnsReplyPayload.size).toShort())
        buffer.putShort(0.toShort())

        // 3. DNS Reply Payload
        buffer.put(dnsReplyPayload)

        return packet
    }

    private fun extractDomainName(dnsPayload: ByteArray): String {
        try {
            if (dnsPayload.size < 12) return ""
            var pos = 12
            val sb = java.lang.StringBuilder()
            while (pos < dnsPayload.size) {
                val len = dnsPayload[pos].toInt() and 0xFF
                if (len == 0) break
                if (pos + 1 + len > dnsPayload.size) break
                if (sb.isNotEmpty()) sb.append(".")
                val label = String(dnsPayload, pos + 1, len, Charsets.US_ASCII)
                sb.append(label)
                pos += len + 1
            }
            return sb.toString()
        } catch (_: Exception) {
            return ""
        }
    }

    private fun buildBlockedDnsReply(queryPayload: ByteArray): ByteArray {
        if (queryPayload.size < 12) return queryPayload
        val reply = queryPayload.clone()
        // Flags: Standard response, recursion available, NXDOMAIN (0x8183) or No error with 0.0.0.0
        reply[2] = 0x81.toByte()
        reply[3] = 0x83.toByte() // NXDOMAIN (Domain Not Found)
        return reply
    }

    private fun computeIpChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0
        var i = offset
        while (i < offset + length) {
            val high = data[i].toInt() and 0xFF
            val low = data[i + 1].toInt() and 0xFF
            sum += (high shl 8) or low
            i += 2
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return sum.inv() and 0xFFFF
    }

    data class DnsQuery(
        val clientIp: ByteArray,
        val dnsServerIp: ByteArray,
        val clientPort: Int,
        val serverPort: Int,
        val identification: Int,
        val payload: ByteArray,
        val domainName: String
    )
}

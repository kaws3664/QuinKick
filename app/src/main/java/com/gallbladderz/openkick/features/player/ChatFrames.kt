/*
 * SPDX-FileCopyrightText: 2026 Gallbladderz
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.gallbladderz.openkick.features.player

import com.gallbladderz.openkick.R
import com.gallbladderz.openkick.core.network.chat.CentrifugoErrors
import com.gallbladderz.openkick.core.network.chat.CentrifugoFrameParser
import com.gallbladderz.openkick.core.ui.UiText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okio.Buffer
import okio.ByteString

/** 从 ChatRepository 拆出的纯函数：Centrifugo protobuf 帧构造与错误解析 */
internal fun buildConnectFrame(token: String): ByteString {
    val tokenBytes = token.encodeToByteArray()

    val connectReqBuffer = Buffer()
    connectReqBuffer.writeByte(0x0A)
    writeVarint(connectReqBuffer, tokenBytes.size)
    connectReqBuffer.write(tokenBytes)
    val connectReqBytes = connectReqBuffer.readByteArray()

    val cmdBuffer = Buffer()
    cmdBuffer.writeByte(0x08)
    cmdBuffer.writeByte(0x01)
    cmdBuffer.writeByte(0x22)
    writeVarint(cmdBuffer, connectReqBytes.size)
    cmdBuffer.write(connectReqBytes)
    val cmdBytes = cmdBuffer.readByteArray()

    val frameBuffer = Buffer()
    writeVarint(frameBuffer, cmdBytes.size)
    frameBuffer.write(cmdBytes)
    return frameBuffer.readByteString()
}

internal fun buildSubscribeFrame(channel: String): ByteString {
    val channelBytes = channel.encodeToByteArray()

    val subReqBuffer = Buffer()
    subReqBuffer.writeByte(0x0A)
    writeVarint(subReqBuffer, channelBytes.size)
    subReqBuffer.write(channelBytes)
    val subReqBytes = subReqBuffer.readByteArray()

    val cmdBuffer = Buffer()
    cmdBuffer.writeByte(0x08)
    cmdBuffer.writeByte(0x02)
    cmdBuffer.writeByte(0x2A)
    writeVarint(cmdBuffer, subReqBytes.size)
    cmdBuffer.write(subReqBytes)
    val cmdBytes = cmdBuffer.readByteArray()

    val frameBuffer = Buffer()
    writeVarint(frameBuffer, cmdBytes.size)
    frameBuffer.write(cmdBytes)
    return frameBuffer.readByteString()
}

internal fun writeVarint(buffer: Buffer, value: Int) {
    var v = value
    while ((v and 0x7F.inv()) != 0) {
        buffer.writeByte((v and 0x7F) or 0x80)
        v = v ushr 7
    }
    buffer.writeByte(v and 0x7F)
}

internal fun describeCentrifugoError(code: Int?, fallback: String?): UiText =
    when (code) {
        CentrifugoErrors.INTERNAL_SERVER_ERROR -> UiText.StringResource(R.string.chat_server_error)
        CentrifugoErrors.UNAUTHORIZED -> UiText.StringResource(R.string.chat_token_expired)
        CentrifugoErrors.UNKNOWN_CHANNEL -> UiText.StringResource(R.string.chat_channel_not_found)
        CentrifugoErrors.PERMISSION_DENIED -> UiText.StringResource(R.string.chat_permission_denied)
        CentrifugoErrors.METHOD_NOT_FOUND -> UiText.StringResource(R.string.chat_method_not_supported)
        CentrifugoErrors.ALREADY_SUBSCRIBED -> UiText.StringResource(R.string.chat_already_subscribed)
        CentrifugoErrors.LIMIT_EXCEEDED -> UiText.StringResource(R.string.chat_connection_limit)
        CentrifugoErrors.BAD_REQUEST -> UiText.StringResource(R.string.chat_bad_request)
        CentrifugoErrors.NOT_AVAILABLE -> UiText.StringResource(R.string.chat_unavailable)
        else -> UiText.DynamicString(fallback?.takeIf { it.isNotBlank() } ?: "")
    }

internal fun parseChatError(json: Json, error: String?): String? = runCatching {
    val body = json.parseToJsonElement(error.orEmpty()) as? JsonObject
    val validationErrors = (body?.get("errors") as? JsonObject)
        ?.values
        ?.flatMap { fieldErrors ->
            (fieldErrors as? JsonArray)?.mapNotNull {
                (it as? JsonPrimitive)?.content
            }.orEmpty()
        }
        ?.joinToString("; ")
        ?.takeIf { it.isNotBlank() }
    validationErrors ?: (body?.get("message") as? JsonPrimitive)?.content
}.getOrNull()

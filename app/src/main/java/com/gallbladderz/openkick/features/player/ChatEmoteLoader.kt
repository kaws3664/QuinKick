/*
 * SPDX-FileCopyrightText: 2026 Gallbladderz
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.gallbladderz.openkick.features.player

import android.util.Log
import com.gallbladderz.openkick.core.auth.SessionManager
import com.gallbladderz.openkick.core.domain.chat.ChatEmoteSet
import com.gallbladderz.openkick.core.network.api.ChatEmotesApi
import com.gallbladderz.openkick.core.network.chat.ChatEmotePayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** 从 ChatRepository 拆出的表情集加载器：频道表情（含 V2 回退） */
internal class ChatEmoteLoader(
    private val sessionManager: SessionManager,
    private val chatEmotesApi: ChatEmotesApi,
    private val coroutineScope: CoroutineScope
) {
    private val _emoteSets = MutableStateFlow<List<ChatEmoteSet>>(emptyList())
    val emoteSets: StateFlow<List<ChatEmoteSet>> = _emoteSets

    private var loadJob: Job? = null

    fun load(channelSlug: String) {
        loadJob?.cancel()
        if (sessionManager.tokens() == null || channelSlug.isBlank()) {
            _emoteSets.value = emptyList()
            return
        }

        val requestedChannel = channelSlug.trim()
        loadJob = coroutineScope.launch {
            _emoteSets.value = emptyList()
            var firstError: Throwable? = null
            suspend fun tryLoad(request: suspend () -> kotlinx.serialization.json.JsonElement): Boolean {
                try {
                    val sets = ChatEmotePayload.parse(request())
                    if (sets.isNotEmpty()) {
                        _emoteSets.value = sets
                        Log.d(
                            TAG,
                            "Loaded ${sets.sumOf { it.emotes.size }} emotes in ${sets.size} sets"
                        )
                        return true
                    }
                } catch (error: Throwable) {
                    if (firstError == null) firstError = error
                }
                return false
            }

            if (!tryLoad { chatEmotesApi.getChannelEmotes(requestedChannel) }) {
                tryLoad { chatEmotesApi.getChannelEmotesV2(requestedChannel) }
            }
            if (_emoteSets.value.isEmpty()) {
                firstError?.let {
                    Log.w(
                        TAG,
                        "Could not load Kick emotes for $requestedChannel",
                        it
                    )
                }
            }
        }
    }

    fun clear() {
        loadJob?.cancel()
        _emoteSets.value = emptyList()
    }

    companion object {
        private const val TAG = "ChatEmotes"
    }
}

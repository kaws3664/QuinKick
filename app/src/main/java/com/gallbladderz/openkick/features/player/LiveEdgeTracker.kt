/*
 * SPDX-FileCopyrightText: 2026 Gallbladderz
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.gallbladderz.openkick.features.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Player

/** 直播边缘跟踪：从 PlayerScreen 拆出，暂停不等于掉队，短暂暂停后恢复能自动复位 */
internal class LiveEdgeTracker {
    var baselineOffset by mutableStateOf(-1L)
        private set
    var hasFallenBehind by mutableStateOf(false)
        private set
    var isAtLiveEdge by mutableStateOf(true)
        private set

    fun reset() {
        baselineOffset = -1L
        hasFallenBehind = false
        isAtLiveEdge = true
    }

    /** 每 500ms 调一次 */
    fun tick(player: Player?, playWhenReady: Boolean, playbackState: Int) {
        val currentPlayer = player ?: return
        if (currentPlayer.isCurrentMediaItemLive) {
            val liveOffset = currentPlayer.currentLiveOffset
            if (liveOffset != androidx.media3.common.C.TIME_UNSET) {
                if (baselineOffset == -1L || liveOffset < baselineOffset) {
                    baselineOffset = liveOffset
                }
                if (playbackState == Player.STATE_READY && !playWhenReady) {
                    // 暂停不等于落后：只有暂停期间偏移超出基线才算掉队
                    hasFallenBehind = liveOffset > baselineOffset + 4000L
                } else if (playWhenReady && liveOffset <= baselineOffset + 4000L) {
                    hasFallenBehind = false
                }
                isAtLiveEdge =
                    playWhenReady && !hasFallenBehind && (liveOffset <= baselineOffset + 4000L)
            }
        } else {
            isAtLiveEdge = true
        }
    }
}

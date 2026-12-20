/*
 * SPDX-FileCopyrightText: 2026 Gallbladderz
 * SPDX-License-Identifier: GPL-3.0-or-later
 */



package com.gallbladderz.openkick.core.network.dto.home

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClipDto(
    // 全部给默认值：Kick 风控会返回 200 但 JSON 缺字段，严格解析会让整个 clip 列表挂掉
    val id: String = "",
    val title: String = "",
    @SerialName("clip_url") val clipUrl: String = "",
    @SerialName("thumbnail_url") val thumbnailUrl: String = "",
    val views: Int = 0,
    val duration: Int = 0,
    @SerialName("created_at") val createdAt: String = "",
    val channel: ClipChannelDto? = null,
    val creator: ClipChannelDto? = null,
    val user: ClipUserDto? = null
)

@Serializable
data class ClipChannelDto(
    val slug: String? = null,
    val username: String? = null,
    @SerialName("profile_pic") val profilePic: String? = null,
    @SerialName("profilepic") val profilePicLegacy: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val user: ClipUserDto? = null
) {
    val displayName: String get() = slug ?: username ?: user?.displayName ?: ""
    val avatar: String get() = profilePic ?: profilePicLegacy ?: avatarUrl ?: user?.avatar ?: ""
}

@Serializable
data class ClipUserDto(
    val username: String? = null,
    val slug: String? = null,
    @SerialName("profile_pic") val profilePic: String? = null,
    @SerialName("profilepic") val profilePicLegacy: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
) {
    val displayName: String get() = slug ?: username ?: ""
    val avatar: String get() = profilePic ?: profilePicLegacy ?: avatarUrl ?: ""
}

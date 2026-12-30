package com.liskovsoft.mediaserviceinterfaces.data

import io.reactivex.Observable
import java.io.InputStream

interface MediaItem {
    val id: Int get() = 0
    val title: String? get() = null
    val secondTitle: String? get() = null
    val cardImageUrl: String? get() = null
    val backgroundImageUrl: String? get() = null
    val channelId: String? get() = null
    val channelUrl: String? get() = null
    val videoId: String? get() = null
    val playlistId: String? get() = null
    val playlistIndex: Int get() = 0
    val playlistParams: String? get() = null
    val reloadPageKey: String? get() = null
    val isLive: Boolean get() = false
    val isUpcoming: Boolean get() = false
    val isShorts: Boolean get() = false
    val isPlaylist: Boolean get() = false
    val isChannel: Boolean get() = false
    val isMovie: Boolean get() = false
    val isSubscribed: Boolean get() = false
    val durationMs: Long get() = 0L
    val percentWatched: Int get() = 0
    val startTimeSeconds: Int get() = 0
    val badgeText: String? get() = null
    val productionDate: String? get() = null
    val description: String? get() = null
    val author: String? get() = null
    val type: Int get() = 0
    val feedbackToken: String? get() = null
    val feedbackToken2: String? get() = null
    val clickTrackingParams: String? get() = null
    val isChannelUploads: Boolean get() = false
    fun hasUploads(): Boolean = false
    fun hasNewContent(): Boolean = false

    companion object {
        const val TYPE_UNDEFINED = -1
        const val TYPE_VIDEO = 0
        const val TYPE_MUSIC = 1
        const val TYPE_CHANNEL = 2
        const val TYPE_PLAYLIST = 3
        const val TYPE_CHANNEL_UPLOADS = 4
    }
}

interface MediaGroup {
    val title: String? get() = null
    val mediaItems: List<MediaItem>? get() = null
    val nextPageKey: String? get() = null
    val type: Int get() = 0
    val isEmpty: Boolean get() = true
    val channelId: String? get() = null
    val channelUrl: String? get() = null
    val params: String? get() = null
    val reloadPageKey: String? get() = null

    companion object {
        const val TYPE_UNDEFINED = -1
        const val TYPE_HOME = 0
        const val TYPE_SEARCH = 1
        const val TYPE_RECOMMENDED = 2
        const val TYPE_HISTORY = 3
        const val TYPE_SUBSCRIPTIONS = 4
        const val TYPE_MUSIC = 5
        const val TYPE_NEWS = 6
        const val TYPE_GAMING = 7
        const val TYPE_USER_PLAYLISTS = 8
        const val TYPE_SUGGESTIONS = 9
        const val TYPE_CHANNEL = 10
        const val TYPE_SETTINGS = 11
        const val TYPE_CHANNEL_UPLOADS = 12
        const val TYPE_KIDS_HOME = 13
        const val TYPE_SPORTS = 14
        const val TYPE_SHORTS = 15
        const val TYPE_MOVIES = 16
        const val TYPE_TRENDING = 17
        const val TYPE_NOTIFICATIONS = 18
        const val TYPE_PLAYBACK_QUEUE = 19
        const val TYPE_WATCH_LATER = 20
        const val TYPE_LIKED_MUSIC = 21
    }
}

interface MediaFormat {
    val itag: String? get() = null
    val url: String? get() = null
    val mimeType: String? get() = null
    val quality: String? get() = null
    val qualityLabel: String? get() = null
    val width: Int get() = 0
    val height: Int get() = 0
    val bitrate: String? get() = null
    val averageBitrate: Int get() = 0
    val fps: Int get() = 0
    val contentLength: String? get() = null
    val clen: String? get() = null
    val audioTrackId: String? get() = null
    val language: String? get() = null
    val index: String? get() = null
    val init: String? get() = null
    val approxDurationMs: String? get() = null
    val isDrc: Boolean get() = false
    val isOtf: Boolean get() = false
    val isDamaged: Boolean get() = false
    val formatType: Int get() = 0
    val lastModified: String? get() = null
    val targetDurationSec: Int get() = 0
    val audioQuality: String? get() = null
    val audioSampleRate: String? get() = null
    val audioChannels: Int get() = 0
    val projectionType: String? get() = null
    val colorInfo: String? get() = null
    val loudnessDb: Float get() = 0f
    val sourceUrl: String? get() = null
    val globalSegmentList: List<String>? get() = null
    val format: String? get() = null

    companion object {
        const val FORMAT_TYPE_DASH = 0
        const val FORMAT_TYPE_REGULAR = 1
        const val FORMAT_TYPE_SABR = 2
    }
}

interface ClientInfo {
    val clientName: String? get() = null
    val userAgent: String? get() = null
}

interface MediaItemFormatInfo {
    val adaptiveFormats: List<MediaFormat>? get() = null
    val regularFormats: List<MediaFormat>? get() = null
    val urlFormats: List<MediaFormat>? get() = null
    val subtitles: List<MediaSubtitle>? get() = null
    val hlsManifestUrl: String? get() = null
    val dashManifestUrl: String? get() = null
    val lengthSeconds: String? get() = null
    val title: String? get() = null
    val author: String? get() = null
    val viewCount: String? get() = null
    val timestamp: String? get() = null
    val description: String? get() = null
    val videoId: String? get() = null
    val channelId: String? get() = null
    val isLive: Boolean get() = false
    val isLiveContent: Boolean get() = false
    val isLowLatencyStream: Boolean get() = false
    val isStreamSeekable: Boolean get() = false
    val isUnplayable: Boolean get() = false
    val playabilityStatus: String? get() = null
    val playabilityReason: String? get() = null
    val isAuth: Boolean get() = false
    val isSynced: Boolean get() = false
    val startTimestamp: String? get() = null
    val uploadDate: String? get() = null
    val startTimeSeconds: Long get() = 0L
    val startSegmentNum: Int get() = 0
    val segmentDurationUs: Long get() = 0L
    val volumeLevel: Float get() = 1f
    val paidContentText: String? get() = null
    val visitorCookie: String? get() = null
    val isLiveEnd: Boolean get() = false
    val serverAbrStreamingUrl: String? get() = null
    val sabrFormats: List<MediaFormat>? get() = null
    val videoPlaybackUstreamerConfig: String? get() = null
    val poToken: String? get() = null
    val clientPlaybackNonce: String? get() = null
    val eventId: String? get() = null
    val targetDurationSec: Int get() = 0
    val storyboardSpec: String? get() = null
    val isTrailer: Boolean get() = false
    val isHfr: Boolean get() = false
    val clientInfo: ClientInfo? get() = null
    val client: Any? get() = null
    fun containsDashFormats(): Boolean = false
    fun containsRegularFormats(): Boolean = false
    fun containsUrlFormats(): Boolean = false
    fun containsSabrFormats(): Boolean = false
    fun containsHlsUrl(): Boolean = false
    fun containsDashUrl(): Boolean = false
    fun containsMedia(): Boolean = false
    fun createMpdStream(): InputStream? = null
    fun createMpdStream(syncOnly: Boolean): InputStream? = null
    fun createDashPssh(): String? = null
    fun createMpdStreamObservable(): Observable<InputStream> = Observable.empty()
    fun createStoryboard(): MediaItemStoryboard? = null
    fun toDashInfo(): Any? = null
}

interface MediaSubtitle {
    val name: String? get() = null
    val baseUrl: String? get() = null
    val isTranslatable: Boolean get() = false
    val languageCode: String? get() = null
    val vssId: String? get() = null
    val isAutoGenerated: Boolean get() = false
    val mimeType: String? get() = null
    val codecs: String? get() = null
}

interface MediaItemMetadata {
    val durationMs: Long get() = 0L
    val title: String? get() = null
    val secondTitle: String? get() = null
    val description: String? get() = null
    val author: String? get() = null
    val authorImageUrl: String? get() = null
    val viewCount: String? get() = null
    val likeCount: String? get() = null
    val dislikeCount: String? get() = null
    val subscriberCount: String? get() = null
    val publishedDate: String? get() = null
    val publishedDateShort: String? get() = null
    val videoId: String? get() = null
    val channelId: String? get() = null
    val nextVideo: MediaItem? get() = null
    val nextVideos: List<MediaGroup>? get() = null
    val suggestions: List<MediaGroup>? get() = null
    val commentsKey: String? get() = null
    val newestCommentsKey: String? get() = null
    val commentsCount: String? get() = null
    val isSubscribed: Boolean get() = false
    val likeStatus: Int get() = 0
    val isLive: Boolean get() = false
    val isUpcoming: Boolean get() = false
    val isShorts: Boolean get() = false
    val isNotificationStateOn: Boolean get() = false
    val notificationStates: List<NotificationState>? get() = null
    val playlistInfo: PlaylistInfo? get() = null
    val percentWatched: Int get() = 0
    val badgeInfo: String? get() = null
    val liveChatKey: String? get() = null
    val paidContentText: String? get() = null
    val chapters: List<ChapterItem>? get() = null
    val rating: Float get() = 0f

    companion object {
        const val LIKE_STATUS_UNKNOWN = 0
        const val LIKE_STATUS_LIKE = 1
        const val LIKE_STATUS_DISLIKE = 2
        const val LIKE_STATUS_INDIFFERENT = 3
    }
}

interface ChapterItem {
    val title: String? get() = null
    val startTimeMs: Long get() = 0L
    val cardImageUrl: String? get() = null
}

interface NotificationState {
    val index: Int get() = 0
    val title: String? get() = null
    val isSelected: Boolean get() = false
}

interface MediaItemStoryboard {
    val groupDurationMS: Int get() = 0
    val groupSize: Size? get() = null
    fun getGroupUrl(imgNum: Int): String? = null

    interface Size {
        val startNum: Int get() = 0
        val width: Int get() = 0
        val height: Int get() = 0
        val rowCount: Int get() = 0
        val colCount: Int get() = 0
        val durationEachMS: Int get() = 0
    }
}

interface PlaylistInfo {
    val playlistId: String? get() = null
    val title: String? get() = null
    val isSelected: Boolean get() = false
    val size: Int get() = 0
    val currentIndex: Int get() = 0
}

interface CommentGroup {
    val comments: List<CommentItem>? get() = null
    val nextCommentsKey: String? get() = null
    val isEmpty: Boolean get() = true
}

interface CommentItem {
    val isEmpty: Boolean get() = true
    val id: String? get() = null
    val authorName: String? get() = null
    val authorPhoto: String? get() = null
    val authorChannelId: String? get() = null
    val message: String? get() = null
    val publishedDate: String? get() = null
    val likeCount: String? get() = null
    val isLiked: Boolean get() = false
    val isDisliked: Boolean get() = false
    val replyCount: String? get() = null
    val nestedCommentsKey: String? get() = null
    val isReply: Boolean get() = false
    val isAuthorVerified: Boolean get() = false
    val isPinned: Boolean get() = false
    val isLikedByCreator: Boolean get() = false
}

interface DeArrowData {
    val videoId: String? get() = null
    val title: String? get() = null
    val thumbnailUrl: String? get() = null
}

interface SponsorSegment {
    val startMs: Long get() = 0L
    val endMs: Long get() = 0L
    val category: String? get() = null
    val action: String? get() = null
    val uuid: String? get() = null

    companion object {
        const val ACTION_SKIP = "skip"
    }
}

object SearchOptions {
    const val TYPE_ANY = 0
    const val TYPE_VIDEO = 1
    const val TYPE_CHANNEL = 2
    const val TYPE_PLAYLIST = 3
    const val TYPE_MOVIE = 4
    const val FEATURE_LIVE = 8
    const val FEATURE_4K = 16
    const val FEATURE_HDR = 32
    const val UPLOAD_DATE_TODAY = 64
    const val UPLOAD_DATE_THIS_WEEK = 128
    const val UPLOAD_DATE_THIS_MONTH = 256
    const val SORT_BY_RATING = 512
    const val SORT_BY_UPLOAD_DATE = 1024
    const val SORT_BY_VIEW_COUNT = 2048
}

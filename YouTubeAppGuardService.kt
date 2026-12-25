package com.readingguard.oppo

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class YouTubeAppGuardService : AccessibilityService() {

    private var lastScanMs = 0L
    private var lastActionMs = 0L
    private val mainHandler = Handler(Looper.getMainLooper())

    private val shortsViewIds = listOf(
        "com.google.android.youtube:id/reel_player_page_container",
        "com.google.android.youtube:id/reel_recycler",
        "com.google.android.youtube:id/reel_watch_fragment_root",
        "com.google.android.youtube:id/shorts_player_view",
        "com.google.android.youtube:id/reel_vod_link_container"
    )

    @Suppress("DEPRECATION")
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!GuardConfig.isOfficialGuardEnabled(this)) return
        val protectionOn = GuardConfig.isEnabled(this)
        val shortsLocked = GuardConfig.isShortsLocked(this)
        if (!protectionOn && !shortsLocked) return

        val now = SystemClock.uptimeMillis()
        if (now - lastScanMs < 350L) return
        lastScanMs = now

        val root = rootInActiveWindow ?: return
        try {
            if (shortsLocked || protectionOn) {
                if (isShortsScreen(root)) {
                    triggerBack("Shorts Blocked by ReadingGuard!", isShorts = true)
                    return
                }
            }

            if (protectionOn) {
                val videoInfo = extractWatchVideoMeta(root)
                if (videoInfo != null) {
                    val (channel, title) = videoInfo
                    if (title.length > 4 && !GuardConfig.isStudyAllowed(this, channel, title)) {
                        triggerBack("Non-Study Video Blocked: " + channel, isShorts = false)
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { root.recycle() } catch (_: Exception) {}
        }
    }

    private fun isShortsScreen(root: AccessibilityNodeInfo): Boolean {
        for (id in shortsViewIds) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (!nodes.isNullOrEmpty()) return true
        }
        val remixNodes = root.findAccessibilityNodeInfosByText("Remix")
        val likeShortNodes = root.findAccessibilityNodeInfosByText("Dislike this video")
        if (!remixNodes.isNullOrEmpty() && !likeShortNodes.isNullOrEmpty()) {
            return true
        }
        return false
    }

    private fun extractWatchVideoMeta(root: AccessibilityNodeInfo): Pair<String, String>? {
        val playerNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/player_view")
        if (playerNodes.isNullOrEmpty()) return null

        val titleNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/title")
        val title = titleNodes?.firstOrNull()?.text?.toString()?.trim().orEmpty()

        val ownerNodes = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/channel_name")
        val channel = ownerNodes?.firstOrNull()?.text?.toString()?.trim().orEmpty()

        if (title.isEmpty() && channel.isEmpty()) return null
        return Pair(channel, title)
    }

    private fun triggerBack(message: String, isShorts: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (now - lastActionMs < 1100L) return
        lastActionMs = now

        if (isShorts) {
            GuardConfig.incrementShortsBlocked(this)
        } else {
            GuardConfig.incrementVideosBlocked(this)
        }

        performGlobalAction(GLOBAL_ACTION_BACK)
        mainHandler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {
        // Lightweight no-op
    }
}
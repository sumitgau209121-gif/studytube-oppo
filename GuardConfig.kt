package com.readingguard.oppo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

object GuardConfig {
    private const val PREF_NAME = "readingguard_oppo_prefs_v31"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_OFFICIAL_GUARD = "official_guard"
    private const val KEY_STUDY_AI = "study_ai"
    private const val KEY_SHORTS_LOCK = "shorts_lock"
    private const val KEY_PASS_HASH = "pass_hash"
    private const val KEY_CHANNELS = "channels_json"
    private const val KEY_SHORTS_BLOCKED = "stat_shorts"
    private const val KEY_VIDEOS_BLOCKED = "stat_videos"

    private const val DEFAULT_PASS_HASH = "c5b013f3e529d9c882bc7f60b6a7e213f366f95a69f9053d24adff30875e3687"

    private val DEFAULT_CHANNELS = listOf("Reader's Books Club", "NCERT Official", "@KhanAcademy", "Quick Tricks By Sahil Sir", "Science Magnet", "KD Live", "Abhinay Maths", "StudyIQ IAS", "Vidyagram", "SACHIN ACADEMY")
    private val STUDY_STRONG = listOf("rrb", "ntpc", "group d", "railway exam", "railway maths", "station master", "ssc", "cgl", "chsl", "mts", "upsc", "ias", "ips", "pcs", "bpsc", "uppsc", "ibps", "sbi po", "banking exam", "neet", "jee", "cuet", "gate", "nda", "cds", "ctet", "tet", "ncert", "cbse", "pyq", "previous year", "mock test", "practice set", "marathon class", "one shot", "sure shot questions", "most repeated", "important questions", "syllabus", "revision", "crash course", "foundation batch", "comprehension", "trigonometry", "mensuration", "percentage", "number system", "static gk", "current affairs", "general science", "indian polity", "modern history", "english grammar", "reasoning tricks", "maths tricks", "reading", "audiobook", "book summary", "book review", "books club", "booktube", "library", "literature", "editorial analysis", "newspaper reading", "study with me", "python tutorial", "javascript tutorial", "dsa", "algorithm")
    private val STUDY_CHANNELS = listOf("academy", "classes", "institute", "coaching", "maths", "math", "science", "study", "exam", "exams", "wallah", "pathshala", "gurukul", "vidyagram", "magnet", "tricks", "wizard", "sphere", "kd live", "abhinay", "sahil sir", "aditya ranjan", "neetu", "rakesh yadav", "gagan pratap", "khan sir", "khan academy", "drishti", "utkarsh", "exampur", "rojgar with ankit", "adda247", "testbook", "unacademy", "wifistudy", "parcham", "vedantu", "allen", "aakash", "ncert", "book", "books", "reader", "library", "editorial", "education", "learning", "tutorial", "school", "college", "university", "sir")
    private val DISTRACTIONS = listOf("vlog", "vlogs", "daily vlog", "prank", "pranks", "roast", "comedy", "funny", "meme", "memes", "gaming", "gamer", "gameplay", "bgmi", "pubg", "free fire", "minecraft", "gta 5", "gta v", "esports", "reaction", "24 hours challenge", "unboxing", "gossip", "official trailer", "official music video", "full song", "lyrical video", "dj remix", "party song", "whatsapp status", "tiktok", "reels", "shorts", "bigg boss", "cricket highlights", "ipl highlights", "bollywood masala", "standup comedy", "dance video", "bhojpuri song")

    private val STUDY_REGEX = Regex(
        "\\b(rrb|ssc|upsc|bpsc|uppsc|ibps|sbi|neet|jee|ctet|nda|cds|gate|pyq|mcq|ncert|gk|gs|ntpc|cgl|chsl|mts|class\\s*[-:#]?\\s*\\d+|chapter\\s*[-:#]?\\s*\\d+|day\\s*[-:#]?\\s*\\d+)\\b",
        RegexOption.IGNORE_CASE
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ENABLED, true)
    fun setEnabled(ctx: Context, value: Boolean) { prefs(ctx).edit().putBoolean(KEY_ENABLED, value).apply() }

    fun isOfficialGuardEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_OFFICIAL_GUARD, true)
    fun setOfficialGuardEnabled(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_OFFICIAL_GUARD, value).apply()
    }

    fun isStudyAiEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_STUDY_AI, true)
    fun setStudyAiEnabled(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_STUDY_AI, value).apply()
    }

    fun isShortsLocked(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_SHORTS_LOCK, true)
    fun setShortsLocked(ctx: Context, value: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_SHORTS_LOCK, value).apply()
    }

    fun verifyPassword(ctx: Context, plain: String): Boolean {
        val savedHash = prefs(ctx).getString(KEY_PASS_HASH, DEFAULT_PASS_HASH) ?: DEFAULT_PASS_HASH
        return sha256(plain) == savedHash
    }

    fun updatePassword(ctx: Context, newPlain: String) {
        prefs(ctx).edit().putString(KEY_PASS_HASH, sha256(newPlain)).apply()
    }

    fun getAllowedChannels(ctx: Context): MutableList<String> {
        val raw = prefs(ctx).getString(KEY_CHANNELS, null)
        if (raw.isNullOrBlank()) return DEFAULT_CHANNELS.toMutableList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) list.add(item)
            }
            list
        } catch (e: Exception) {
            DEFAULT_CHANNELS.toMutableList()
        }
    }

    fun setAllowedChannels(ctx: Context, channels: List<String>) {
        val arr = JSONArray()
        channels.distinctBy { it.lowercase() }.forEach { arr.put(it) }
        prefs(ctx).edit().putString(KEY_CHANNELS, arr.toString()).apply()
    }

    fun addAllowedChannel(ctx: Context, channel: String) {
        val clean = channel.trim()
        if (clean.isEmpty()) return
        val list = getAllowedChannels(ctx)
        if (list.none { it.equals(clean, ignoreCase = true) }) {
            list.add(clean)
            setAllowedChannels(ctx, list)
        }
    }

    fun getShortsBlockedCount(ctx: Context): Int = prefs(ctx).getInt(KEY_SHORTS_BLOCKED, 0)
    fun incrementShortsBlocked(ctx: Context) {
        prefs(ctx).edit().putInt(KEY_SHORTS_BLOCKED, getShortsBlockedCount(ctx) + 1).apply()
    }

    fun getVideosBlockedCount(ctx: Context): Int = prefs(ctx).getInt(KEY_VIDEOS_BLOCKED, 0)
    fun incrementVideosBlocked(ctx: Context) {
        prefs(ctx).edit().putInt(KEY_VIDEOS_BLOCKED, getVideosBlockedCount(ctx) + 1).apply()
    }

    fun isStudyAllowed(ctx: Context, channelName: String, videoTitle: String): Boolean {
        if (!isEnabled(ctx)) return true
        val cn = channelName.lowercase().trim()
        val ct = videoTitle.lowercase().trim()
        if (cn.isEmpty() && ct.isEmpty()) return true

        val whitelist = getAllowedChannels(ctx)
        for (ch in whitelist) {
            val target = ch.lowercase().removePrefix("@").trim()
            if (target.isNotEmpty() && (cn.contains(target) || (cn.length > 2 && target.contains(cn)))) {
                return true
            }
        }

        if (!isStudyAiEnabled(ctx)) return false

        val combined = cn + " " + ct
        for (bad in DISTRACTIONS) {
            if (combined.contains(bad)) return false
        }

        var score = 0
        for (kw in STUDY_CHANNELS) {
            if (cn.contains(kw)) score += 3
        }
        for (kw in STUDY_STRONG) {
            if (combined.contains(kw)) score += 3
        }
        if (STUDY_REGEX.containsMatchIn(combined)) score += 3

        return score >= 3
    }

    fun toWebExtensionJson(ctx: Context): String {
        val obj = JSONObject()
        obj.put("configVersion", 3)
        obj.put("enabled", isEnabled(ctx))
        obj.put("permanentShortsBlock", isShortsLocked(ctx))
        obj.put("filterMode", if (isStudyAiEnabled(ctx)) "ai" else "strict")
        obj.put("hideNonReadingOnHome", true)
        obj.put("passwordHash", prefs(ctx).getString(KEY_PASS_HASH, DEFAULT_PASS_HASH))
        obj.put("allowedChannels", JSONArray(getAllowedChannels(ctx)))
        obj.put("studyStrongSignals", JSONArray(STUDY_STRONG))
        obj.put("studyChannelSignals", JSONArray(STUDY_CHANNELS))
        obj.put("distractionSignals", JSONArray(DISTRACTIONS))
        return obj.toString()
    }

    fun applyFromWebExtensionJson(ctx: Context, jsonStr: String) {
        try {
            val obj = JSONObject(jsonStr)
            if (obj.has("allowedChannels")) {
                val arr = obj.getJSONArray("allowedChannels")
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) list.add(v)
                }
                setAllowedChannels(ctx, list)
            }
        } catch (_: Exception) { }
    }
}
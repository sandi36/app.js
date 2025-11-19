package com.warisanblast.manager.ai

import java.util.*
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * AI Smart Timing Engine
 * Mengatur timing optimal untuk menghindari spam detection
 */
class SmartTimingEngine {
    
    companion object {
        // Zona waktu aman untuk blast (jam dalam 24h format)
        private val SAFE_MORNING_START = 9
        private val SAFE_MORNING_END = 11
        private val SAFE_AFTERNOON_START = 14
        private val SAFE_AFTERNOON_END = 16
        private val SAFE_EVENING_START = 19
        private val SAFE_EVENING_END = 21
        
        // Zona waktu RAWAN (hindari)
        private val DANGER_EARLY_MORNING = 0..6
        private val DANGER_LUNCH = 12..13
        private val DANGER_LATE_NIGHT = 22..23
        
        // Delay configuration (dalam detik)
        private const val MIN_DELAY = 5
        private const val MAX_DELAY = 15
        private const val SAFE_DELAY = 8
        
        // Batch limits untuk keamanan
        private const val MAX_MESSAGES_PER_HOUR = 30
        private const val MAX_MESSAGES_PER_DAY = 200
        private const val COOLDOWN_AFTER_BATCH = 300 // 5 menit
    }
    
    private var messagesSentThisHour = 0
    private var messagesSentToday = 0
    private var lastResetHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    private var lastResetDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    private var consecutiveMessages = 0
    private val sendingPattern = mutableListOf<Long>()
    
    /**
     * Cek apakah waktu saat ini aman untuk mengirim pesan
     */
    fun isCurrentTimeSafe(): TimingSafetyResult {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        
        // Reset counters jika sudah ganti jam/hari
        resetCountersIfNeeded(calendar)
        
        // Cek limit harian
        if (messagesSentToday >= MAX_MESSAGES_PER_DAY) {
            return TimingSafetyResult(
                isSafe = false,
                reason = "Limit harian tercapai ($MAX_MESSAGES_PER_DAY pesan)",
                recommendedWaitTime = getTimeUntilNextDay()
            )
        }
        
        // Cek limit per jam
        if (messagesSentThisHour >= MAX_MESSAGES_PER_HOUR) {
            return TimingSafetyResult(
                isSafe = false,
                reason = "Limit per jam tercapai ($MAX_MESSAGES_PER_HOUR pesan)",
                recommendedWaitTime = getTimeUntilNextHour()
            )
        }
        
        // Cek zona waktu rawan
        when {
            hour in DANGER_EARLY_MORNING -> {
                return TimingSafetyResult(
                    isSafe = false,
                    reason = "Waktu terlalu pagi (${hour}:00). Tunggu hingga 09:00",
                    recommendedWaitTime = getTimeUntilHour(SAFE_MORNING_START)
                )
            }
            hour in DANGER_LUNCH -> {
                return TimingSafetyResult(
                    isSafe = false,
                    reason = "Jam makan siang (${hour}:00). Tunggu hingga 14:00",
                    recommendedWaitTime = getTimeUntilHour(SAFE_AFTERNOON_START)
                )
            }
            hour in DANGER_LATE_NIGHT -> {
                return TimingSafetyResult(
                    isSafe = false,
                    reason = "Waktu terlalu malam (${hour}:00). Tunggu hingga besok 09:00",
                    recommendedWaitTime = getTimeUntilHour(SAFE_MORNING_START)
                )
            }
        }
        
        // Cek akhir pekan (lebih hati-hati)
        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            if (hour < 10 || hour > 20) {
                return TimingSafetyResult(
                    isSafe = false,
                    reason = "Akhir pekan: waktu terbatas (10:00-20:00)",
                    recommendedWaitTime = if (hour < 10) getTimeUntilHour(10) else getTimeUntilHour(10)
                )
            }
        }
        
        // Analisis pattern spam
        val spamRisk = analyzeSpamRisk()
        if (spamRisk > 0.7) {
            return TimingSafetyResult(
                isSafe = false,
                reason = "Risiko spam tinggi terdeteksi. Cooldown diperlukan",
                recommendedWaitTime = COOLDOWN_AFTER_BATCH * 1000L
            )
        }
        
        return TimingSafetyResult(
            isSafe = true,
            reason = "Waktu aman untuk mengirim",
            recommendedWaitTime = 0
        )
    }
    
    /**
     * Hitung delay optimal untuk pesan berikutnya
     */
    fun calculateOptimalDelay(messageCount: Int, totalMessages: Int): Long {
        // Base delay dengan randomisasi
        val baseDelay = Random.nextInt(MIN_DELAY, MAX_DELAY + 1)
        
        // Tambah delay jika sudah banyak pesan berturut-turut
        val consecutiveBonus = when {
            consecutiveMessages > 20 -> 5
            consecutiveMessages > 10 -> 3
            else -> 0
        }
        
        // Tambah delay di akhir batch
        val endBatchBonus = if (messageCount > totalMessages * 0.8) 3 else 0
        
        // Tambah delay jika mendekati limit
        val limitBonus = when {
            messagesSentThisHour > MAX_MESSAGES_PER_HOUR * 0.8 -> 5
            messagesSentThisHour > MAX_MESSAGES_PER_HOUR * 0.6 -> 2
            else -> 0
        }
        
        val totalDelay = baseDelay + consecutiveBonus + endBatchBonus + limitBonus
        
        // Convert to milliseconds
        return totalDelay * 1000L
    }
    
    /**
     * Rekomendasikan waktu terbaik untuk memulai blast
     */
    fun recommendBestStartTime(): RecommendedTime {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        
        return when {
            currentHour < SAFE_MORNING_START -> {
                RecommendedTime(
                    hour = SAFE_MORNING_START,
                    minute = 0,
                    reason = "Pagi hari (09:00-11:00) - Waktu optimal untuk blast",
                    safetyScore = 0.95
                )
            }
            currentHour in SAFE_MORNING_START..SAFE_MORNING_END -> {
                RecommendedTime(
                    hour = currentHour,
                    minute = calendar.get(Calendar.MINUTE),
                    reason = "Sekarang adalah waktu yang baik",
                    safetyScore = 0.9
                )
            }
            currentHour < SAFE_AFTERNOON_START -> {
                RecommendedTime(
                    hour = SAFE_AFTERNOON_START,
                    minute = 0,
                    reason = "Sore hari (14:00-16:00) - Waktu aman",
                    safetyScore = 0.85
                )
            }
            currentHour in SAFE_AFTERNOON_START..SAFE_AFTERNOON_END -> {
                RecommendedTime(
                    hour = currentHour,
                    minute = calendar.get(Calendar.MINUTE),
                    reason = "Sekarang adalah waktu yang baik",
                    safetyScore = 0.85
                )
            }
            currentHour < SAFE_EVENING_START -> {
                RecommendedTime(
                    hour = SAFE_EVENING_START,
                    minute = 0,
                    reason = "Malam hari (19:00-21:00) - Waktu aman",
                    safetyScore = 0.8
                )
            }
            currentHour in SAFE_EVENING_START..SAFE_EVENING_END -> {
                RecommendedTime(
                    hour = currentHour,
                    minute = calendar.get(Calendar.MINUTE),
                    reason = "Sekarang adalah waktu yang baik",
                    safetyScore = 0.8
                )
            }
            else -> {
                RecommendedTime(
                    hour = SAFE_MORNING_START,
                    minute = 0,
                    reason = "Besok pagi (09:00) - Waktu terbaik",
                    safetyScore = 0.95
                )
            }
        }
    }
    
    /**
     * Record pengiriman pesan untuk learning
     */
    fun recordMessageSent() {
        messagesSentThisHour++
        messagesSentToday++
        consecutiveMessages++
        sendingPattern.add(System.currentTimeMillis())
        
        // Keep only last 50 timestamps
        if (sendingPattern.size > 50) {
            sendingPattern.removeAt(0)
        }
    }
    
    /**
     * Reset consecutive counter (dipanggil saat pause/stop)
     */
    fun resetConsecutiveCounter() {
        consecutiveMessages = 0
    }
    
    /**
     * Analisis risiko spam berdasarkan pattern
     */
    private fun analyzeSpamRisk(): Double {
        if (sendingPattern.size < 5) return 0.0
        
        val now = System.currentTimeMillis()
        val recentMessages = sendingPattern.filter { now - it < 60000 } // Last 1 minute
        
        // Jika terlalu banyak pesan dalam 1 menit
        if (recentMessages.size > 10) return 0.9
        
        // Hitung variance dari interval
        val intervals = mutableListOf<Long>()
        for (i in 1 until sendingPattern.size) {
            intervals.add(sendingPattern[i] - sendingPattern[i - 1])
        }
        
        if (intervals.isEmpty()) return 0.0
        
        val avgInterval = intervals.average()
        val variance = intervals.map { (it - avgInterval) * (it - avgInterval) }.average()
        
        // Jika interval terlalu seragam (bot-like), risiko tinggi
        return if (variance < 1000000) 0.6 else 0.2
    }
    
    private fun resetCountersIfNeeded(calendar: Calendar) {
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentDay = calendar.get(Calendar.DAY_OF_YEAR)
        
        if (currentHour != lastResetHour) {
            messagesSentThisHour = 0
            lastResetHour = currentHour
        }
        
        if (currentDay != lastResetDay) {
            messagesSentToday = 0
            lastResetDay = currentDay
        }
    }
    
    private fun getTimeUntilNextHour(): Long {
        val calendar = Calendar.getInstance()
        val nextHour = calendar.clone() as Calendar
        nextHour.add(Calendar.HOUR_OF_DAY, 1)
        nextHour.set(Calendar.MINUTE, 0)
        nextHour.set(Calendar.SECOND, 0)
        return nextHour.timeInMillis - calendar.timeInMillis
    }
    
    private fun getTimeUntilNextDay(): Long {
        val calendar = Calendar.getInstance()
        val nextDay = calendar.clone() as Calendar
        nextDay.add(Calendar.DAY_OF_YEAR, 1)
        nextDay.set(Calendar.HOUR_OF_DAY, SAFE_MORNING_START)
        nextDay.set(Calendar.MINUTE, 0)
        nextDay.set(Calendar.SECOND, 0)
        return nextDay.timeInMillis - calendar.timeInMillis
    }
    
    private fun getTimeUntilHour(targetHour: Int): Long {
        val calendar = Calendar.getInstance()
        val target = calendar.clone() as Calendar
        
        if (calendar.get(Calendar.HOUR_OF_DAY) >= targetHour) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        
        target.set(Calendar.HOUR_OF_DAY, targetHour)
        target.set(Calendar.MINUTE, 0)
        target.set(Calendar.SECOND, 0)
        
        return target.timeInMillis - calendar.timeInMillis
    }
}

data class TimingSafetyResult(
    val isSafe: Boolean,
    val reason: String,
    val recommendedWaitTime: Long
)

data class RecommendedTime(
    val hour: Int,
    val minute: Int,
    val reason: String,
    val safetyScore: Double
)

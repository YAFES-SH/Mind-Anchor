package com.example.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

data class BackupCard(
    val front: String,
    val back: String,
    val chapter: String = "",
    val colorKey: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val reminderRepeatDaily: Boolean = true,
    val reminderDateMillis: Long = 0L,
    val createdAt: Long,
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val dueDate: Long,
    val lastReviewedAt: Long = 0L
)

data class BackupDeck(
    val name: String,
    val description: String,
    val subject: String = "",
    val category: String = "",
    val colorKey: String = "mint",
    val lastRevisedAt: Long = 0L,
    val createdAt: Long,
    val cards: List<BackupCard>
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val decks: List<BackupDeck>
)

data class ImportSummary(
    val decksAdded: Int,
    val cardsAdded: Int
)

object Transfer {
    const val CURRENT_SCHEMA_VERSION = 6

    fun serialize(decks: List<DeckEntity>, cards: List<CardEntity>, nowMs: Long = System.currentTimeMillis()): String {
        val cardsByDeck = cards.groupBy { it.deckId }
        val root = JSONObject()
        root.put("app", "Mind Anchor")
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAt", nowMs)

        val decksArray = JSONArray()
        for (deck in decks) {
            val deckObj = JSONObject()
            deckObj.put("name", deck.name)
            deckObj.put("description", deck.description)
            deckObj.put("subject", deck.subject)
            deckObj.put("category", deck.category)
            deckObj.put("colorKey", deck.colorKey)
            deckObj.put("lastRevisedAt", deck.lastRevisedAt)
            deckObj.put("createdAt", deck.createdAt)

            val cardsArray = JSONArray()
            for (card in cardsByDeck[deck.id].orEmpty()) {
                val cardObj = JSONObject()
                cardObj.put("front", card.front)
                cardObj.put("back", card.back)
                cardObj.put("chapter", card.chapter)
                cardObj.put("colorKey", card.colorKey)
                cardObj.put("reminderEnabled", card.reminderEnabled)
                cardObj.put("reminderHour", card.reminderHour)
                cardObj.put("reminderMinute", card.reminderMinute)
                cardObj.put("reminderRepeatDaily", card.reminderRepeatDaily)
                cardObj.put("reminderDateMillis", card.reminderDateMillis)
                cardObj.put("createdAt", card.createdAt)
                cardObj.put("easeFactor", card.easeFactor)
                cardObj.put("intervalDays", card.intervalDays)
                cardObj.put("repetitions", card.repetitions)
                cardObj.put("dueDate", card.dueDate)
                cardObj.put("lastReviewedAt", card.lastReviewedAt)
                cardsArray.put(cardObj)
            }
            deckObj.put("cards", cardsArray)
            decksArray.put(deckObj)
        }
        root.put("decks", decksArray)
        return root.toString(2)
    }

    fun parse(jsonText: String): BackupPayload {
        val root = JSONObject(jsonText)
        val version = root.optInt("schemaVersion", 1)
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
        val decksArray = root.getJSONArray("decks")
        val decks = mutableListOf<BackupDeck>()
        val now = System.currentTimeMillis()

        for (i in 0 until decksArray.length()) {
            val deckObj = decksArray.getJSONObject(i)
            val cardsArray = deckObj.optJSONArray("cards") ?: JSONArray()
            val cards = mutableListOf<BackupCard>()
            for (j in 0 until cardsArray.length()) {
                val cardObj = cardsArray.getJSONObject(j)
                cards.add(
                    BackupCard(
                        front = cardObj.optString("front"),
                        back = cardObj.optString("back"),
                        chapter = cardObj.optString("chapter", ""),
                        colorKey = cardObj.optString("colorKey", ""),
                        reminderEnabled = cardObj.optBoolean("reminderEnabled", false),
                        reminderHour = cardObj.optInt("reminderHour", 20),
                        reminderMinute = cardObj.optInt("reminderMinute", 0),
                        reminderRepeatDaily = cardObj.optBoolean("reminderRepeatDaily", true),
                        reminderDateMillis = cardObj.optLong("reminderDateMillis", 0L),
                        createdAt = cardObj.optLong("createdAt", now),
                        easeFactor = cardObj.optDouble("easeFactor", Sm2.DEFAULT_EASE_FACTOR),
                        intervalDays = cardObj.optInt("intervalDays", 0),
                        repetitions = cardObj.optInt("repetitions", 0),
                        dueDate = cardObj.optLong("dueDate", now),
                        lastReviewedAt = cardObj.optLong("lastReviewedAt", 0L)
                    )
                )
            }
            decks.add(
                BackupDeck(
                    name = deckObj.optString("name"),
                    description = deckObj.optString("description", ""),
                    subject = deckObj.optString("subject", ""),
                    category = deckObj.optString("category", ""),
                    colorKey = deckObj.optString("colorKey", "mint"),
                    lastRevisedAt = deckObj.optLong("lastRevisedAt", 0L),
                    createdAt = deckObj.optLong("createdAt", now),
                    cards = cards
                )
            )
        }
        return BackupPayload(schemaVersion = version, exportedAt = exportedAt, decks = decks)
    }

    fun writeToUri(context: Context, uri: Uri, content: String) {
        val resolver = context.contentResolver
        val output = try {
            resolver.openOutputStream(uri, "wt")
        } catch (_: Exception) {
            null
        } ?: try {
            resolver.openOutputStream(uri, "w")
        } catch (_: Exception) {
            null
        } ?: resolver.openOutputStream(uri)
            ?: error("Could not open backup destination.")
        output.bufferedWriter(Charsets.UTF_8).use {
            it.write(content)
            it.flush()
        }
    }

    fun readFromUri(context: Context, uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open selected backup file.")
        return input.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}

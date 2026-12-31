package com.example.data

import java.util.Locale

/**
 * Default academic & course categories with keyword-based auto-categorization.
 * Used when the user doesn't manually pick a category while adding/editing a deck.
 */
object DeckCategories {
    val DEFAULT_CATEGORIES = listOf(
        "Science",
        "Commerce",
        "Arts",
        "Medical",
        "Engineering",
        "Tech / CS",
        "Law",
        "Languages",
        "Online Course",
        "Other"
    )

    private val SCIENCE_KEYWORDS = listOf(
        "science", "physics", "chemistry", "chem", "biology", "bio", "math", "mathematics",
        "calculus", "algebra", "geometry", "trigonometry", "statistics", "stat", "botany",
        "zoology", "genetics", "astronomy", "geology", "environmental", "ict science"
    )

    private val COMMERCE_KEYWORDS = listOf(
        "commerce", "accounting", "account", "finance", "financial", "economics", "econ",
        "business", "management", "marketing", "banking", "insurance", "tax", "audit",
        "entrepreneur", "statistics for business", "supply chain"
    )

    private val ARTS_KEYWORDS = listOf(
        "arts", "humanities", "history", "historical", "geography", "civics", "sociology",
        "psychology", "philosophy", "literature", "poetry", "politics", "political",
        "islamic", "religion", "ethics", "culture", "social"
    )

    private val MEDICAL_KEYWORDS = listOf(
        "medical", "medicine", "anatomy", "physiology", "pathology", "pharmacology",
        "pharma", "mbbs", "nursing", "dental", "clinical", "surgery", "biochemistry",
        "microbiology", "health"
    )

    private val ENGINEERING_KEYWORDS = listOf(
        "engineering", "mechanical", "civil", "electrical", "electronics", "circuit",
        "thermodynamics", "fluid", "structural", "robotics", "mechatronics", "eee", "me "
    )

    private val TECH_KEYWORDS = listOf(
        "tech", "computer", "coding", "code", "programming", "software", "python", "java",
        "kotlin", "javascript", "typescript", "web", "android", "flutter", "database",
        "sql", "algorithm", "data structure", "machine learning", "ai ", "cyber", "network",
        "cse", "ict", "git", "linux"
    )

    private val LAW_KEYWORDS = listOf(
        "law", "legal", "constitution", "llb", "contract", "criminal", "jurisprudence",
        "court", "tort", "rights", "bar exam"
    )

    private val LANGUAGE_KEYWORDS = listOf(
        "language", "english", "bangla", "bengali", "arabic", "hindi", "urdu", "french",
        "spanish", "german", "japanese", "korean", "chinese", "grammar", "vocabulary",
        "vocab", "ielts", "toefl", "gre", "speaking", "writing"
    )

    private val COURSE_KEYWORDS = listOf(
        "course", "youtube", "udemy", "coursera", "edx", "bootcamp", "lecture",
        "tutorial", "workshop", "masterclass", "playlist", "video", "mooc", "seminar",
        "certification", "certificate", "online"
    )

    /**
     * Infers the best-fit category from a user's typed subject, book title, and chapter.
     */
    fun inferCategory(subject: String = "", deckName: String = "", description: String = ""): String {
        val combined = " $subject $deckName $description ".lowercase(Locale.ROOT)
        fun hasAny(keywords: List<String>) = keywords.any { combined.contains(it) }

        return when {
            hasAny(MEDICAL_KEYWORDS) -> "Medical"
            hasAny(ENGINEERING_KEYWORDS) -> "Engineering"
            hasAny(TECH_KEYWORDS) -> "Tech / CS"
            hasAny(SCIENCE_KEYWORDS) -> "Science"
            hasAny(COMMERCE_KEYWORDS) -> "Commerce"
            hasAny(LAW_KEYWORDS) -> "Law"
            hasAny(LANGUAGE_KEYWORDS) -> "Languages"
            hasAny(ARTS_KEYWORDS) -> "Arts"
            hasAny(COURSE_KEYWORDS) -> "Online Course"
            else -> "Other"
        }
    }

    /**
     * Returns explicit category if selected/valid, otherwise auto-infers from subject/title/chapter.
     */
    fun resolveCategory(
        explicitCategory: String,
        subject: String,
        deckName: String,
        description: String
    ): String {
        val clean = explicitCategory.trim()
        return if (clean.isNotBlank() && !clean.equals("General", ignoreCase = true)) {
            clean
        } else {
            inferCategory(subject, deckName, description)
        }
    }

    /**
     * Formats the uppercase eyebrow displayed on deck cards.
     * Ensures "Other" is shown cleanly as "OTHER" instead of "OTHER • GENERAL".
     */
    fun formatEyebrow(
        category: String,
        subject: String,
        deckName: String,
        description: String
    ): String {
        val resolvedCategory = resolveCategory(category, subject, deckName, description)
        val cleanSubject = subject.trim().takeUnless { it.equals("General", ignoreCase = true) }.orEmpty()
        return if (
            cleanSubject.isNotBlank() &&
            !resolvedCategory.equals("Other", ignoreCase = true) &&
            !cleanSubject.equals(resolvedCategory, ignoreCase = true)
        ) {
            "${resolvedCategory.uppercase(Locale.ROOT)} • ${cleanSubject.uppercase(Locale.ROOT)}"
        } else {
            resolvedCategory.uppercase(Locale.ROOT)
        }
    }
}

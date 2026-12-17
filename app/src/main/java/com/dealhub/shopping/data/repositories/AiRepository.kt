package com.dealhub.shopping.data.repositories

import android.util.Log
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Store
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class CatalogOfferContext(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val categoryId: String,
    val storeId: String,
    val storeNameEn: String,
    val brandName: String,
    val featured: Boolean = false,
    val trending: Boolean = false
)

data class AiSearchResult(
    val keywords: List<String>,
    val suggestedCategoryId: String,
    val suggestedStoreId: String = "",
    val maxPrice: Double? = null,
    val minDiscount: Int? = null,
    val recommendedOfferIds: List<String> = emptyList(),
    val recommendationSummary: String
)

data class AiRecommendationResult(
    val recommendedOfferIds: List<String>,
    val focusTags: List<String>,
    val summary: String
)

data class AiCategorySuggestion(
    val categoryId: String,
    val subcategory: String,
    val reason: String
)

data class AiOfferDraft(
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String
)

object AiGroundingGuard {
    private val PRICE_CURRENCY_REGEX = Regex(
        """(?i)(?:(?<![\p{L}\p{N}])(?:QAR|SAR|AED|KWD|BHD|OMR|EGP|USD|EUR|QR|SR|KD|BD|RO|LE)\s*\d+(?:[.,]\d+)?|\d+(?:[.,]\d+)?\s*(?:QAR|SAR|AED|KWD|BHD|OMR|EGP|USD|EUR|QR|SR|KD|BD|RO|LE|ر\.ق|ر\.س|د\.إ|د\.ك|د\.ب|ر\.ع|ج\.م|ريال|درهم|دينار|جنيه)(?![\p{L}\p{N}])|\$\s*\d+(?:[.,]\d+)?)"""
    )
    private val DISCOUNT_PERCENT_REGEX = Regex(
        """(?i)(?:-?\d+(?:[.,]\d+)?\s*[%٪](?:\s*(?:off|discount|خصم|تخفيض))?|(?:خصم|تخفيض|save|up to)\s*\d+(?:[.,]\d+)?\s*[%٪]?)"""
    )
    private val QUERY_NUMBER_REGEX = Regex("""\d+(?:[.,]\d+)?""")

    fun filterVerifiedOfferIds(
        candidateIds: List<String>,
        validOfferIds: Set<String>
    ): List<String> = candidateIds
        .map { it.trim() }
        .filter { it.isNotBlank() && validOfferIds.contains(it) }
        .distinct()

    fun queryContainsNumericCue(query: String): Boolean =
        QUERY_NUMBER_REGEX.containsMatchIn(query)

    fun sanitizeNoInventedPricesOrDiscounts(text: String, isArabic: Boolean = false): String {
        if (text.isBlank()) return ""
        val cleanedPrices = PRICE_CURRENCY_REGEX.replace(
            text,
            if (isArabic) "الأسعار الموثقة" else "verified store prices"
        )
        val cleanedAll = DISCOUNT_PERCENT_REGEX.replace(
            cleanedPrices,
            if (isArabic) "خصومات موثقة" else "verified savings"
        )
        return cleanedAll.replace(Regex("""\s{2,}"""), " ").trim()
    }

    fun buildCatalogOfferPromptLines(offers: List<Offer>, limit: Int = 24): List<String> =
        offers.take(limit).map { offer ->
            "id=${offer.id} | titleEn=${offer.titleEn} | titleAr=${offer.titleAr} | cat=${offer.categoryId} | storeId=${offer.storeId} | store=${offer.storeNameEn} | brand=${offer.brandName}"
        }
}

class AiRepository {
    companion object {
        private const val TAG = "ClikDealzAI"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private const val GROUNDING_SYSTEM_INSTRUCTION = """
You are ClikDealz's bilingual (English & Arabic) retail shopping assistant.
STRICT GROUNDING RULES:
1. NEVER invent, guess, estimate, or quote real product prices, original prices, currency amounts, or discount percentages in text or JSON.
2. Only recommend offers using exact catalog 'id' values provided in the prompt. Never fabricate offer IDs or store IDs.
3. Keep recommendation summaries qualitative (product fit, category, brand, store, or shopping usefulness). The ClikDealz UI always renders verified prices and discounts directly from Firestore.
4. For natural-language search filters (maxPrice, minDiscount), ONLY set them when the user explicitly states a numeric budget cap or minimum discount percentage in their search query; otherwise leave them null.
"""
    }

    private val searchSchema = Schema.obj(
        properties = mapOf(
            "keywords" to Schema.array(
                items = Schema.string(),
                description = "2 to 5 concise search keywords matching products, brands, or stores"
            ),
            "suggestedCategoryId" to Schema.string(
                description = "Closest category ID from the provided categories list, or empty string if broad"
            ),
            "suggestedStoreId" to Schema.string(
                description = "Exact store ID if the user mentions a specific store, or empty string",
                nullable = true
            ),
            "maxPrice" to Schema.double(
                description = "Optional numeric maximum price ONLY if explicitly requested by the user query, else null",
                nullable = true
            ),
            "minDiscount" to Schema.integer(
                description = "Optional minimum discount integer 0-99 ONLY if explicitly requested by the user query, else null",
                nullable = true
            ),
            "recommendedOfferIds" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 exact catalog offer IDs from the provided live offers list matching the query"
            ),
            "recommendationSummary" to Schema.string(
                description = "1-2 sentence qualitative shopping insight in the requested language WITHOUT quoting or inventing any prices or % discounts"
            )
        ),
        optionalProperties = listOf("suggestedStoreId", "maxPrice", "minDiscount")
    )

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "recommendedOfferIds" to Schema.array(
                items = Schema.string(),
                description = "Up to 6 exact catalog offer IDs from the live catalog that best fit the shopper profile and goal"
            ),
            "focusTags" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 short qualitative tags (e.g. 'Home Tech', 'Weekly Pantry', 'Followed Stores') with zero prices or percentages"
            ),
            "summary" to Schema.string(
                description = "1-2 sentence helpful qualitative recommendation note WITHOUT any prices, currency numbers, or discount percentages"
            )
        )
    )

    private val categorySchema = Schema.obj(
        properties = mapOf(
            "categoryId" to Schema.string(
                description = "Best matching category ID from: electronics, grocery, food_beverages, fashion, home_living, beauty, health, sports, baby_kids, toys_gifts, automotive, other"
            ),
            "subcategory" to Schema.string(description = "Recommended subcategory label"),
            "reason" to Schema.string(description = "Brief qualitative explanation without prices or discounts")
        )
    )

    private val offerDraftSchema = Schema.obj(
        properties = mapOf(
            "titleEn" to Schema.string(description = "Compelling English offer title without inventing prices or discounts"),
            "titleAr" to Schema.string(description = "Compelling Arabic offer title without inventing prices or discounts"),
            "descriptionEn" to Schema.string(description = "Concise English promotional product description"),
            "descriptionAr" to Schema.string(description = "Concise Arabic promotional product description")
        )
    )

    private val smartListSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 practical shopping list item names without prices"
            )
        )
    )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(GROUNDING_SYSTEM_INSTRUCTION.trim()) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primarySearchModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, searchSchema) }
    private val fallbackSearchModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, searchSchema) }

    private val primaryRecommendationModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, recommendationSchema) }
    private val fallbackRecommendationModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, recommendationSchema) }

    private val primaryCategoryModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, categorySchema) }
    private val fallbackCategoryModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, categorySchema) }

    private val primaryOfferModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, offerDraftSchema) }
    private val fallbackOfferModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, offerDraftSchema) }

    private val primaryListModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, smartListSchema) }
    private val fallbackListModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, smartListSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf(
                    "unavailable", "overloaded", "high demand", "resource exhausted",
                    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
                ).any { it in msg }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun runStream(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallback) }
    }

    internal fun parseGroundedSearchJson(
        rawJson: String,
        originalQuery: String,
        validOfferIds: Set<String>,
        validStoreIds: Set<String>,
        validCategoryIds: Set<String>,
        isArabic: Boolean
    ): AiSearchResult {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("keywords")
        val keywords = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
        }.filter { it.isNotBlank() }

        val recArr = obj.optJSONArray("recommendedOfferIds")
        val rawRecommendedIds = buildList {
            if (recArr != null) {
                for (i in 0 until recArr.length()) add(recArr.optString(i))
            }
        }
        val verifiedIds = AiGroundingGuard.filterVerifiedOfferIds(rawRecommendedIds, validOfferIds)

        val rawCategoryId = obj.optString("suggestedCategoryId", "").trim()
        val verifiedCategoryId = if (validCategoryIds.isEmpty() || rawCategoryId in validCategoryIds) {
            rawCategoryId
        } else ""

        val rawStoreId = obj.optString("suggestedStoreId", "").trim()
        val verifiedStoreId = if (rawStoreId in validStoreIds) rawStoreId else ""

        val hasNumericCue = AiGroundingGuard.queryContainsNumericCue(originalQuery)
        val parsedMaxPrice = if (hasNumericCue && !obj.isNull("maxPrice")) {
            obj.optDouble("maxPrice", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
        } else null
        val parsedMinDiscount = if (hasNumericCue && !obj.isNull("minDiscount")) {
            obj.optInt("minDiscount", 0).takeIf { it in 1..99 }
        } else null

        val safeSummary = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(
            text = obj.optString("recommendationSummary", ""),
            isArabic = isArabic
        )

        return AiSearchResult(
            keywords = keywords,
            suggestedCategoryId = verifiedCategoryId,
            suggestedStoreId = verifiedStoreId,
            maxPrice = parsedMaxPrice,
            minDiscount = parsedMinDiscount,
            recommendedOfferIds = verifiedIds,
            recommendationSummary = safeSummary
        )
    }

    internal fun parseGroundedRecommendationsJson(
        rawJson: String,
        validOfferIds: Set<String>,
        isArabic: Boolean
    ): AiRecommendationResult {
        val obj = JSONObject(rawJson)
        val idArr = obj.optJSONArray("recommendedOfferIds")
        val rawIds = buildList {
            if (idArr != null) {
                for (i in 0 until idArr.length()) add(idArr.optString(i))
            }
        }
        val verifiedIds = AiGroundingGuard.filterVerifiedOfferIds(rawIds, validOfferIds)

        val tagArr = obj.optJSONArray("focusTags")
        val safeTags = buildList {
            if (tagArr != null) {
                for (i in 0 until tagArr.length()) {
                    val sanitized = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(
                        tagArr.optString(i),
                        isArabic
                    )
                    if (sanitized.isNotBlank()) add(sanitized)
                }
            }
        }.take(4)

        val safeSummary = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(
            text = obj.optString("summary", ""),
            isArabic = isArabic
        )

        return AiRecommendationResult(
            recommendedOfferIds = verifiedIds,
            focusTags = safeTags,
            summary = safeSummary
        )
    }

    suspend fun parseNaturalLanguageSearch(
        query: String,
        countryName: String,
        isArabic: Boolean,
        liveOffers: List<Offer> = emptyList(),
        categories: List<Category> = emptyList(),
        stores: List<Store> = emptyList()
    ): Result<AiSearchResult> =
        try {
            val langHint = if (isArabic) "Arabic" else "English"
            val categoryLines = categories.joinToString(", ") { "${it.id}(${it.nameEn})" }
                .ifBlank { "electronics, grocery, food_beverages, fashion, home_living, beauty, health, sports, baby_kids, toys_gifts, automotive, other" }
            val storeLines = stores.joinToString(", ") { "${it.id}(${it.nameEn})" }
                .ifBlank { "none" }
            val catalogLines = AiGroundingGuard.buildCatalogOfferPromptLines(liveOffers)
                .joinToString("\n")
                .ifBlank { "none" }

            val prompt = """
                Country: $countryName
                Output language for recommendationSummary: $langHint
                Available categories: $categoryLines
                Available stores: $storeLines
                Verified live catalog offers (IDs & attributes only; do NOT invent prices or discounts):
                $catalogLines

                User natural-language search query: "$query"
            """.trimIndent()

            val raw = streamJsonWithFallback(primarySearchModel, fallbackSearchModel, prompt)
            if (raw.isBlank()) throw IllegalStateException("Empty AI response")
            Result.success(
                parseGroundedSearchJson(
                    rawJson = raw,
                    originalQuery = query,
                    validOfferIds = liveOffers.map { it.id }.toSet(),
                    validStoreIds = stores.map { it.id }.toSet(),
                    validCategoryIds = categories.map { it.id }.toSet(),
                    isArabic = isArabic
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Natural language search failed", e)
            Result.failure(e)
        }

    suspend fun generateGroundedRecommendations(
        goalPrompt: String,
        countryName: String,
        isArabic: Boolean,
        liveOffers: List<Offer>,
        favouriteStoreNames: List<String>,
        recentlyViewedTitles: List<String>
    ): Result<AiRecommendationResult> =
        try {
            if (liveOffers.isEmpty()) {
                return Result.failure(IllegalStateException("No published offers available to recommend."))
            }
            val langHint = if (isArabic) "Arabic" else "English"
            val catalogLines = AiGroundingGuard.buildCatalogOfferPromptLines(liveOffers, limit = 30)
                .joinToString("\n")

            val prompt = """
                Country: $countryName
                Response language: $langHint
                Shopper goal: "$goalPrompt"
                Followed/favourite stores: ${favouriteStoreNames.joinToString(", ").ifBlank { "none" }}
                Recently viewed items: ${recentlyViewedTitles.joinToString(", ").ifBlank { "none" }}

                Verified live offers (pick up to 6 matching IDs strictly from this list; NEVER invent or state any prices or % discounts):
                $catalogLines
            """.trimIndent()

            val raw = streamJsonWithFallback(primaryRecommendationModel, fallbackRecommendationModel, prompt)
            if (raw.isBlank()) throw IllegalStateException("Empty AI recommendation response")
            Result.success(
                parseGroundedRecommendationsJson(
                    rawJson = raw,
                    validOfferIds = liveOffers.map { it.id }.toSet(),
                    isArabic = isArabic
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Grounded recommendations failed", e)
            Result.failure(e)
        }

    suspend fun suggestCategory(productTitle: String, productNotes: String): Result<AiCategorySuggestion> =
        try {
            val prompt = """
                Suggest the best ClikDealz product category ID and subcategory for:
                Title: "$productTitle"
                Details: "$productNotes"
            """.trimIndent()
            val raw = streamJsonWithFallback(primaryCategoryModel, fallbackCategoryModel, prompt)
            if (raw.isBlank()) throw IllegalStateException("Empty AI response")
            val obj = JSONObject(raw)
            Result.success(
                AiCategorySuggestion(
                    categoryId = obj.optString("categoryId", "other"),
                    subcategory = obj.optString("subcategory", ""),
                    reason = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(obj.optString("reason", ""))
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Category suggestion failed", e)
            Result.failure(e)
        }

    suspend fun generateAdminOfferDraft(
        productName: String,
        storeName: String,
        originalPrice: Double,
        discountedPrice: Double,
        currency: String
    ): Result<AiOfferDraft> =
        try {
            val prompt = """
                Write bilingual (English & Arabic) retail offer titles and descriptions for admin review.
                Do NOT invent extra discounts, prices, or store names outside these verified facts:
                Product: $productName
                Store: $storeName
                Note: Verified pricing ($currency $discountedPrice from $currency $originalPrice) is displayed separately by the ClikDealz catalog card; keep copy focused on product benefits and store value.
            """.trimIndent()
            val raw = streamJsonWithFallback(primaryOfferModel, fallbackOfferModel, prompt)
            if (raw.isBlank()) throw IllegalStateException("Empty AI response")
            val obj = JSONObject(raw)
            Result.success(
                AiOfferDraft(
                    titleEn = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(obj.optString("titleEn", productName), false),
                    titleAr = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(obj.optString("titleAr", productName), true),
                    descriptionEn = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(obj.optString("descriptionEn", ""), false),
                    descriptionAr = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(obj.optString("descriptionAr", ""), true)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Admin offer draft failed", e)
            Result.failure(e)
        }

    suspend fun suggestShoppingListItems(listTitle: String, existingItems: List<String>, isArabic: Boolean): Result<List<String>> =
        try {
            val langHint = if (isArabic) "Arabic" else "English"
            val prompt = """
                Suggest 6 practical retail shopping items in $langHint for a shopping list titled "$listTitle".
                Already in list: ${existingItems.joinToString(", ").ifBlank { "none" }}.
                Avoid duplicates and keep each item concise (2-5 words). Do not invent prices or discounts.
            """.trimIndent()
            val raw = streamJsonWithFallback(primaryListModel, fallbackListModel, prompt)
            if (raw.isBlank()) throw IllegalStateException("Empty AI response")
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("items")
            val items = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val cleaned = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(arr.optString(i), isArabic)
                        if (cleaned.isNotBlank()) add(cleaned)
                    }
                }
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart list suggestion failed", e)
            Result.failure(e)
        }
}

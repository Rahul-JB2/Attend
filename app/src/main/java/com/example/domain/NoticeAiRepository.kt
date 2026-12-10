package com.example.domain

import com.example.data.NoticeLanguageMode
import kotlinx.coroutines.delay

data class AiDraftNoticeResult(
    val titleEnglish: String,
    val titleHindi: String,
    val bodyEnglish: String,
    val bodyHindi: String,
    val isSamplePlaceholder: Boolean = true
)

data class AiTranslationResult(
    val translatedTitle: String,
    val translatedBody: String,
    val isSamplePlaceholder: Boolean = true
)

/**
 * Single AI boundary for Notice drafting and English <-> Hindi translation.
 * Currently backed by PlaceholderNoticeAiRepository because Firebase AI Logic
 * was not enabled; swap in a Firebase.ai implementation when Firebase is enabled.
 */
interface NoticeAiRepository {
    val isPlaceholderMode: Boolean

    suspend fun draftNotice(
        prompt: String,
        languageMode: NoticeLanguageMode
    ): Result<AiDraftNoticeResult>

    suspend fun translateNotice(
        title: String,
        body: String,
        toHindi: Boolean
    ): Result<AiTranslationResult>
}

class PlaceholderNoticeAiRepository : NoticeAiRepository {
    override val isPlaceholderMode: Boolean = true

    override suspend fun draftNotice(
        prompt: String,
        languageMode: NoticeLanguageMode
    ): Result<AiDraftNoticeResult> {
        delay(300)
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a short instruction for the notice."))
        }
        val lower = cleanPrompt.lowercase()

        val result = when {
            "rain" in lower || "weather" in lower || "holiday" in lower || "closed" in lower || "छुट्टी" in lower || "अवकाश" in lower -> {
                AiDraftNoticeResult(
                    titleEnglish = "[Sample Draft] SCHOOL CLOSURE & HOLIDAY NOTICE",
                    titleHindi = "[नमूना प्रारूप] विद्यालय अवकाश सूचना",
                    bodyEnglish = "Dear Parents & Students,\n\nWith reference to your note (\"$cleanPrompt\"), please be informed that the school will remain closed as announced to ensure student safety and convenience.\n\nRegular classes will resume on the next scheduled working day. Any scheduled tests will be rescheduled and notified separately.",
                    bodyHindi = "प्रिय अभिभावकगण एवं विद्यार्थियों,\n\nआपके निर्देश (\"$cleanPrompt\") के संदर्भ में सूचित किया जाता है कि विद्यार्थियों की सुविधा एवं सुरक्षा को ध्यान में रखते हुए विद्यालय घोषित तिथि को बंद रहेगा।\n\nनियमित कक्षाएँ अगले कार्यदिवस से पूर्ववत संचालित होंगी। निर्धारित परीक्षाओं की नई तिथि पृथक से सूचित की जाएगी।"
                )
            }
            "exam" in lower || "test" in lower || "admit" in lower || "परीक्षा" in lower -> {
                AiDraftNoticeResult(
                    titleEnglish = "[Sample Draft] EXAMINATION SCHEDULE & REPORTING NOTICE",
                    titleHindi = "[नमूना प्रारूप] परीक्षा कार्यक्रम एवं उपस्थिति सूचना",
                    bodyEnglish = "All students and parents are hereby informed regarding \"$cleanPrompt\".\n\n1. Students must report to their allotted examination rooms 15 minutes before the scheduled start time.\n2. Carrying School ID Card and Admit Card is compulsory.\n3. Seating arrangements are posted outside each examination hall.",
                    bodyHindi = "समस्त विद्यार्थियों एवं अभिभावकों को \"$cleanPrompt\" के संबंध में सूचित किया जाता है।\n\n1. सभी विद्यार्थियों को निर्धारित समय से 15 मिनट पूर्व अपने परीक्षा कक्ष में उपस्थित होना अनिवार्य है।\n2. विद्यालय पहचान पत्र एवं प्रवेश पत्र साथ लाना आवश्यक है।\n3. बैठक व्यवस्था प्रत्येक परीक्षा कक्ष के बाहर प्रदर्शित की गई है।"
                )
            }
            "ptm" in lower || "parent" in lower || "meeting" in lower || "बैठक" in lower -> {
                AiDraftNoticeResult(
                    titleEnglish = "[Sample Draft] PARENT-TEACHER MEETING (PTM) NOTICE",
                    titleHindi = "[नमूना प्रारूप] अभिभावक-शिक्षक बैठक (PTM) सूचना",
                    bodyEnglish = "Dear Parents & Guardians,\n\nThis circular invites you to attend the upcoming Parent-Teacher Meeting regarding \"$cleanPrompt\".\n\nYour presence is valuable to discuss your ward's academic performance, attendance, and upcoming assessment roadmap.",
                    bodyHindi = "प्रिय अभिभावकगण,\n\n\"$cleanPrompt\" के संबंध में आयोजित आगामी अभिभावक-शिक्षक बैठक (PTM) में आपकी उपस्थिति सादर अपेक्षित है।\n\nविद्यार्थियों की शैक्षणिक प्रगति, उपस्थिति एवं आगामी मूल्यांकन पर चर्चा हेतु समय पर पधारें।"
                )
            }
            "fee" in lower || "document" in lower || "form" in lower || "शुल्क" in lower -> {
                AiDraftNoticeResult(
                    titleEnglish = "[Sample Draft] FEE DEPOSIT & DOCUMENT VERIFICATION REMINDER",
                    titleHindi = "[नमूना प्रारूप] शुल्क जमा एवं दस्तावेज़ सत्यापन स्मरण पत्र",
                    bodyEnglish = "Dear Parents & Guardians,\n\nThis is a polite reminder regarding \"$cleanPrompt\". Kindly complete any pending school fee submission or exam form verification at the school office within the stipulated deadline.\n\nPlease ignore this message if already completed.",
                    bodyHindi = "प्रिय अभिभावकगण,\n\n\"$cleanPrompt\" के संबंध में आपको विनम्र स्मरण कराया जाता है कि कृपया लंबित विद्यालय शुल्क अथवा परीक्षा दस्तावेज़ सत्यापन निर्धारित तिथि से पूर्व कार्यालय में पूर्ण करा लें।\n\nयदि आपने यह प्रक्रिया पहले ही पूर्ण कर ली है, तो कृपया इस सूचना को अनदेखा करें।"
                )
            }
            else -> {
                AiDraftNoticeResult(
                    titleEnglish = "[Sample Draft] IMPORTANT SCHOOL CIRCULAR",
                    titleHindi = "[नमूना प्रारूप] आवश्यक विद्यालय परिपत्र",
                    bodyEnglish = "Dear Parents, Students & Staff,\n\nPlease take note of the following announcement: \"$cleanPrompt\".\n\nAll concerned students and parents are requested to follow the instructions carefully and contact the school office for any clarification.",
                    bodyHindi = "प्रिय अभिभावकगण, विद्यार्थियों एवं शिक्षकगण,\n\nकृपया निम्नलिखित आवश्यक सूचना पर ध्यान दें: \"$cleanPrompt\"।\n\nसमस्त संबंधित विद्यार्थियों एवं अभिभावकों से अनुरोध है कि दिए गए निर्देशों का पालन करें तथा किसी भी जानकारी हेतु विद्यालय कार्यालय से संपर्क करें।"
                )
            }
        }
        return Result.success(result)
    }

    override suspend fun translateNotice(
        title: String,
        body: String,
        toHindi: Boolean
    ): Result<AiTranslationResult> {
        delay(280)
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter notice text first before translating."))
        }

        return if (toHindi) {
            val sampleTitle = "[नमूना अनुवाद] ${cleanTitle.ifEmpty { "विद्यालय सूचना" }}"
            val sampleBody = buildString {
                append("[नमूना हिंदी अनुवाद — लाइव Gemini अनुवाद हेतु Firebase सक्षम करें]\n\n")
                append("समस्त विद्यार्थियों एवं अभिभावकों को सूचित किया जाता है कि नीचे दिए गए निर्देशों का पालन किया जाए:\n\n")
                append(cleanBody)
            }
            Result.success(AiTranslationResult(sampleTitle, sampleBody, isSamplePlaceholder = true))
        } else {
            val sampleTitle = "[Sample Translation] ${cleanTitle.ifEmpty { "SCHOOL NOTICE" }}"
            val sampleBody = buildString {
                append("[Sample English Translation — Enable Firebase for live Gemini translation]\n\n")
                append("All students and parents are hereby informed of the following notice details:\n\n")
                append(cleanBody)
            }
            Result.success(AiTranslationResult(sampleTitle, sampleBody, isSamplePlaceholder = true))
        }
    }
}

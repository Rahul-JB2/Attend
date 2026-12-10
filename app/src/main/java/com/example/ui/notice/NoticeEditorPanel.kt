package com.example.ui.notice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.BilingualLayoutStyle
import com.example.data.NoticeBilingualLabels
import com.example.data.NoticeCardStyle
import com.example.data.NoticeDraft
import com.example.data.NoticeFontStyle
import com.example.data.NoticeLanguageMode
import com.example.data.NoticeTemplateType
import com.example.data.NoticeTextAlignment
import com.example.data.SavedNoticeSummary
import com.example.ui.seating.cleanTextFieldColors
import com.example.ui.theme.BannerColorSwatches
import com.example.ui.theme.BodyColorSwatches
import com.example.ui.theme.EmeraldTeal
import com.example.ui.theme.EmeraldTealContainer
import com.example.ui.theme.HeadingColorSwatches
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.OnEmeraldTealContainer
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoContainer
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SurfaceWhite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoticeEditorPanel(
    draft: NoticeDraft,
    savedNotices: List<SavedNoticeSummary>,
    isAiBusy: Boolean,
    isAiPlaceholderMode: Boolean,
    lastAiNoticeStatus: String?,
    onDraftWithAi: (String) -> Unit,
    onTranslateWithAi: (toHindi: Boolean) -> Unit,
    onApplyTemplate: (NoticeTemplateType) -> Unit,
    onUpdateDraft: (NoticeDraft) -> Unit,
    onPickLogoClick: () -> Unit,
    onRemoveLogoClick: () -> Unit,
    onPickStampClick: () -> Unit,
    onRemoveStampClick: () -> Unit,
    onPickSignatureClick: () -> Unit,
    onRemoveSignatureClick: () -> Unit,
    onSaveCopyClick: () -> Unit,
    onLoadSavedNotice: (NoticeDraft) -> Unit,
    onDuplicateSavedNotice: (NoticeDraft) -> Unit,
    onDeleteSavedNotice: (String) -> Unit,
    onOpenPreviewMobile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val showEnglish = draft.languageMode != NoticeLanguageMode.HINDI_ONLY
    val showHindi = draft.languageMode != NoticeLanguageMode.ENGLISH_ONLY
    var aiPrompt by remember { mutableStateOf("") }
    var archiveSearchQuery by remember { mutableStateOf("") }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Language Mode Selector (Top of Notice Editor)
        NoticeSectionCard(
            title = "Notice Language / भाषा चुनें",
            subtitle = "Switch with one click — labels, signatory titles, and Devanagari fonts update automatically.",
            icon = Icons.Outlined.Translate
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NoticeLanguageMode.entries.forEach { mode ->
                            val selected = draft.languageMode == mode
                            Surface(
                                onClick = { onUpdateDraft(draft.copy(languageMode = mode)) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) RoyalIndigo else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("notice_lang_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = NotoSansDevanagariFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (selected) Color.White else InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Active labels preview hint
                Text(
                    text = "Active labels: ${NoticeBilingualLabels.noticeBadge(draft.languageMode)}  •  ${NoticeBilingualLabels.refPrefix(draft.languageMode)}  •  ${NoticeBilingualLabels.datePrefix(draft.languageMode)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NotoSansDevanagariFontFamily),
                    color = InkMuted
                )

                // Bilingual Layout Toggle (Stacked vs Side-by-Side)
                AnimatedVisibility(visible = draft.languageMode == NoticeLanguageMode.BILINGUAL) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Bilingual Page Layout",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BilingualLayoutStyle.entries.forEach { layout ->
                                val selected = draft.bilingualLayout == layout
                                val icon = if (layout == BilingualLayoutStyle.STACKED) {
                                    Icons.Outlined.ViewAgenda
                                } else {
                                    Icons.Outlined.ViewColumn
                                }
                                Surface(
                                    onClick = { onUpdateDraft(draft.copy(bilingualLayout = layout)) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) EmeraldTealContainer.copy(alpha = 0.75f) else SlateSurfaceVariant,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) EmeraldTeal else SlateBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("bilingual_layout_${layout.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) EmeraldTeal else InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = layout.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) OnEmeraldTealContainer else InkPrimary
                                            )
                                            Text(
                                                text = if (layout == BilingualLayoutStyle.STACKED) "Paragraph pairs" else "Two columns",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 0B. AI Notice Writer & Bilingual Translator Card
        NoticeSectionCard(
            title = if (showHindi) "Smart Notice Writer & Translator / स्मार्ट लेखक" else "AI Notice Writer & Bilingual Translator",
            subtitle = "Type a short note to draft a formal school notice, or translate between English and Hindi.",
            icon = Icons.Outlined.AutoAwesome
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isAiPlaceholderMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarmAmberContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = OnWarmAmberContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sample AI mode active — drafts and translations return clearly labeled placeholders. Enable Firebase AI Logic for live Gemini AI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnWarmAmberContainer
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = aiPrompt,
                    onValueChange = { aiPrompt = it },
                    label = { Text("What should this notice announce?") },
                    placeholder = { Text("e.g., Rain holiday tomorrow for classes 1 to 10") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = cleanTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_notice_prompt_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onDraftWithAi(aiPrompt) },
                        enabled = !isAiBusy && aiPrompt.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_draft_notice_button")
                    ) {
                        if (isAiBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Draft Notice", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = { onTranslateWithAi(true) },
                        enabled = !isAiBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldTeal.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_translate_en_to_hi_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = EmeraldTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "EN → हिंदी",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
                            color = EmeraldTeal
                        )
                    }

                    OutlinedButton(
                        onClick = { onTranslateWithAi(false) },
                        enabled = !isAiBusy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_translate_hi_to_en_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "हिंदी → EN",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
                            color = RoyalIndigo
                        )
                    }
                }

                if (!lastAiNoticeStatus.isNullOrBlank()) {
                    Text(
                        text = lastAiNoticeStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalIndigo
                    )
                }
            }
        }

        // 1. Official Pre-Built Templates Card
        NoticeSectionCard(
            title = if (showHindi) "Quick Templates / तैयार प्रारूप" else "Quick Starter Templates",
            subtitle = "Load authentic Indian school notices in English, formal Hindi, or both in one tap.",
            icon = Icons.Outlined.Style
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoticeTemplateType.entries.forEach { template ->
                    val selected = draft.templateType == template
                    val chipText = when (draft.languageMode) {
                        NoticeLanguageMode.ENGLISH_ONLY -> template.label
                        NoticeLanguageMode.HINDI_ONLY -> template.hindiLabel
                        NoticeLanguageMode.BILINGUAL -> "${template.shortLabel} / ${template.hindiLabel}"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onApplyTemplate(template) },
                        label = {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = NotoSansDevanagariFontFamily
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalIndigo,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("template_${template.name.lowercase()}")
                    )
                }
            }
        }

        // 2. School Header & Logo Card
        NoticeSectionCard(
            title = if (showHindi) "School Header / विद्यालय शीर्षक" else "School Header & Branding",
            subtitle = "Enter institution details and optionally upload your school crest logo.",
            icon = Icons.Outlined.School
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Logo Picker Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceWhite)
                                .border(1.dp, SlateBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val logoFile = draft.logoPath?.let { File(it) }?.takeIf { it.exists() }
                            if (logoFile != null) {
                                AsyncImage(
                                    model = logoFile,
                                    contentDescription = "School logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(52.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = InkMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "School Logo (Optional)",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = if (draft.logoPath != null) "Logo attached to notice header." else "Pick an emblem from your device gallery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = onPickLogoClick,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("upload_logo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (draft.logoPath != null) "Change" else "Upload")
                            }
                            if (draft.logoPath != null) {
                                IconButton(
                                    onClick = onRemoveLogoClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_logo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove logo",
                                        tint = InkMuted
                                    )
                                }
                            }
                        }
                    }
                }

                if (showEnglish) {
                    OutlinedTextField(
                        value = draft.schoolName,
                        onValueChange = { onUpdateDraft(draft.copy(schoolName = it)) },
                        label = { Text(if (showHindi) "School Name (English)" else "School / Institution Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_school_name_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = draft.schoolTagline,
                        onValueChange = { onUpdateDraft(draft.copy(schoolTagline = it)) },
                        label = { Text(if (showHindi) "Tagline / Address (English)" else "Tagline / Address / Affiliation") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_tagline_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }

                if (showHindi) {
                    OutlinedTextField(
                        value = draft.schoolNameHindi,
                        onValueChange = { onUpdateDraft(draft.copy(schoolNameHindi = it)) },
                        label = { Text("विद्यालय का नाम (हिंदी)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_school_name_hindi_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = draft.schoolTaglineHindi,
                        onValueChange = { onUpdateDraft(draft.copy(schoolTaglineHindi = it)) },
                        label = { Text("पता / संबद्धता (हिंदी)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansDevanagariFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_tagline_hindi_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.dateText,
                        onValueChange = { onUpdateDraft(draft.copy(dateText = it)) },
                        label = { Text(NoticeBilingualLabels.datePrefix(draft.languageMode)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notice_date_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = draft.referenceNumber,
                        onValueChange = { onUpdateDraft(draft.copy(referenceNumber = it)) },
                        label = { Text(NoticeBilingualLabels.refPrefix(draft.languageMode)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notice_ref_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }
            }
        }

        // 3. Notice Content & Signatory Card
        NoticeSectionCard(
            title = if (showHindi) "Notice Content / सूचना विवरण" else "Notice Content & Signatory",
            subtitle = "Edit the heading, body paragraphs, and issuing authority.",
            icon = Icons.Outlined.Description
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (showEnglish) {
                    if (showHindi) {
                        LanguageBadgeHeader(badge = "EN", label = "English Content")
                    }
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { onUpdateDraft(draft.copy(title = it)) },
                        label = { Text("Notice Heading / Subject") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_title_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = draft.body,
                        onValueChange = { onUpdateDraft(draft.copy(body = it)) },
                        label = { Text("Main Notice Body (English)") },
                        supportingText = { Text("Separate paragraphs with a blank line for clean bilingual pairing.") },
                        minLines = 4,
                        maxLines = 9,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_body_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }

                if (showHindi) {
                    if (showEnglish) {
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))
                        LanguageBadgeHeader(badge = "हिंदी", label = "Hindi Content (देवनागरी)")
                    }
                    OutlinedTextField(
                        value = draft.titleHindi,
                        onValueChange = { onUpdateDraft(draft.copy(titleHindi = it)) },
                        label = { Text("सूचना का विषय / शीर्षक (हिंदी)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_title_hindi_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                    OutlinedTextField(
                        value = draft.bodyHindi,
                        onValueChange = { onUpdateDraft(draft.copy(bodyHindi = it)) },
                        label = { Text("मुख्य सूचना विवरण (हिंदी)") },
                        supportingText = { Text("प्रत्येक अनुच्छेद के बीच खाली पंक्ति छोड़ें।") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansDevanagariFontFamily),
                        minLines = 4,
                        maxLines = 9,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_body_hindi_input"),
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors()
                    )
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

                // Quick Signatory Designation Presets
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (showHindi) "Quick Signatory Role / पदनाम चुनें" else "Quick Signatory Designation",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NoticeBilingualLabels.designationPresets.forEach { (enRole, hiRole) ->
                            val selected = draft.signatoryDesignation.equals(enRole, ignoreCase = true) ||
                                draft.signatoryDesignationHindi == hiRole
                            val chipLabel = when (draft.languageMode) {
                                NoticeLanguageMode.ENGLISH_ONLY -> enRole
                                NoticeLanguageMode.HINDI_ONLY -> hiRole
                                NoticeLanguageMode.BILINGUAL -> "$enRole / $hiRole"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateDraft(
                                        draft.copy(
                                            signatoryDesignation = enRole,
                                            signatoryDesignationHindi = hiRole
                                        )
                                    )
                                },
                                label = {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = NotoSansDevanagariFontFamily
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldTealContainer,
                                    selectedLabelColor = OnEmeraldTealContainer
                                )
                            )
                        }
                    }
                }

                if (showEnglish) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.signatoryName,
                            onValueChange = { onUpdateDraft(draft.copy(signatoryName = it)) },
                            label = { Text(if (showHindi) "Signatory (EN)" else "Signatory Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notice_signatory_name_input"),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors()
                        )
                        OutlinedTextField(
                            value = draft.signatoryDesignation,
                            onValueChange = { onUpdateDraft(draft.copy(signatoryDesignation = it)) },
                            label = { Text(if (showHindi) "Role (EN)" else "Designation") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notice_signatory_designation_input"),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors()
                        )
                    }
                }

                if (showHindi) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.signatoryNameHindi,
                            onValueChange = { onUpdateDraft(draft.copy(signatoryNameHindi = it)) },
                            label = { Text("हस्ताक्षरकर्ता (हिंदी)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansDevanagariFontFamily),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notice_signatory_name_hindi_input"),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors()
                        )
                        OutlinedTextField(
                            value = draft.signatoryDesignationHindi,
                            onValueChange = { onUpdateDraft(draft.copy(signatoryDesignationHindi = it)) },
                            label = { Text("पदनाम (हिंदी)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansDevanagariFontFamily),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("notice_signatory_designation_hindi_input"),
                            shape = RoundedCornerShape(10.dp),
                            colors = cleanTextFieldColors()
                        )
                    }
                }

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))

                // Digital School Stamp & Principal Signature Uploads
                Text(
                    text = if (showHindi) "Digital Stamp & Signature / मुहर एवं हस्ताक्षर" else "Digital School Stamp & Signature (Optional)",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
                    color = InkPrimary
                )

                ImageAssetUploadRow(
                    title = "School Stamp / Seal",
                    subtitle = if (draft.stampPath != null) "Appears beside the signatory block." else "Upload circular or rectangular school seal.",
                    imagePath = draft.stampPath,
                    placeholderIcon = Icons.Outlined.Verified,
                    onPickClick = onPickStampClick,
                    onRemoveClick = onRemoveStampClick,
                    uploadTestTag = "upload_stamp_button",
                    removeTestTag = "remove_stamp_button"
                )

                ImageAssetUploadRow(
                    title = "Principal / Exam Controller Signature",
                    subtitle = if (draft.signaturePath != null) "Printed above the signatory rule line." else "Upload a cropped signature image (PNG/JPG).",
                    imagePath = draft.signaturePath,
                    placeholderIcon = Icons.Outlined.Draw,
                    onPickClick = onPickSignatureClick,
                    onRemoveClick = onRemoveSignatureClick,
                    uploadTestTag = "upload_signature_button",
                    removeTestTag = "remove_signature_button"
                )
            }
        }

        // 4. Design & Color Customization Card
        NoticeSectionCard(
            title = "Design, Border & Typography",
            subtitle = "Choose card style, ink & banner colors, paired English + Devanagari fonts, and alignment.",
            icon = Icons.Outlined.Palette
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Theme & Border Style",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoticeCardStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = draft.cardStyle == style
                                Surface(
                                    onClick = { onUpdateDraft(draft.copy(cardStyle = style)) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) RoyalIndigoContainer.copy(alpha = 0.75f) else SlateSurfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) RoyalIndigo else SlateBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("notice_style_${style.name.lowercase()}")
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = style.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) RoyalIndigo else InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = style.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ColorSwatchRow(
                    label = "Header Banner / Accent Color",
                    swatches = BannerColorSwatches,
                    selectedHex = draft.bannerColorHex,
                    onSelect = { onUpdateDraft(draft.copy(bannerColorHex = it)) }
                )

                ColorSwatchRow(
                    label = "Notice Heading Color",
                    swatches = HeadingColorSwatches,
                    selectedHex = draft.headingColorHex,
                    onSelect = { onUpdateDraft(draft.copy(headingColorHex = it)) }
                )

                ColorSwatchRow(
                    label = "Body Text Color",
                    swatches = BodyColorSwatches,
                    selectedHex = draft.bodyColorHex,
                    onSelect = { onUpdateDraft(draft.copy(bodyColorHex = it)) }
                )

                // Font Style Selector (with automatic Devanagari pairing info)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Font Style (Auto-Paired for English & हिंदी)",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoticeFontStyle.entries.forEach { font ->
                            val selected = draft.fontStyle == font
                            Surface(
                                onClick = { onUpdateDraft(draft.copy(fontStyle = font)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) RoyalIndigo else SlateSurfaceVariant,
                                border = BorderStroke(1.dp, if (selected) RoyalIndigo else SlateBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("notice_font_${font.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = font.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = if (font == NoticeFontStyle.FORMAL_SERIF) {
                                                PlayfairDisplayFontFamily
                                            } else {
                                                PlusJakartaSansFontFamily
                                            }
                                        ),
                                        color = if (selected) Color.White else InkPrimary
                                    )
                                    Text(
                                        text = if (font == NoticeFontStyle.FORMAL_SERIF) "Noto Serif हिंदी" else "Noto Sans हिंदी",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = NotoSansDevanagariFontFamily
                                        ),
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else InkMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Text Alignment Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Body Text Alignment",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoticeTextAlignment.entries.forEach { align ->
                            val selected = draft.textAlignment == align
                            val icon = when (align) {
                                NoticeTextAlignment.START -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                                NoticeTextAlignment.CENTER -> Icons.Outlined.FormatAlignCenter
                                NoticeTextAlignment.JUSTIFY -> Icons.Outlined.FormatAlignJustify
                            }
                            Surface(
                                onClick = { onUpdateDraft(draft.copy(textAlignment = align)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) RoyalIndigoContainer else SlateSurfaceVariant,
                                border = BorderStroke(1.dp, if (selected) RoyalIndigo else SlateBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("notice_align_${align.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = align.label,
                                        tint = if (selected) RoyalIndigo else InkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = align.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) RoyalIndigo else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Save Copy & Mobile Preview CTA Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSaveCopyClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldTeal),
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("save_notice_copy_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdded,
                    contentDescription = null,
                    tint = EmeraldTeal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save to Archive", color = EmeraldTeal)
            }

            if (onOpenPreviewMobile != null) {
                Button(
                    onClick = onOpenPreviewMobile,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_notice_preview_button")
                ) {
                    Text("View A4 & Export", color = Color.White)
                }
            }
        }

        // Searchable Saved Notices Archive with Duplicate & Re-Edit
        if (savedNotices.isNotEmpty()) {
            val filteredNotices = remember(savedNotices, archiveSearchQuery) {
                val q = archiveSearchQuery.trim().lowercase()
                if (q.isEmpty()) savedNotices
                else savedNotices.filter { item ->
                    item.title.lowercase().contains(q) ||
                        item.draft.title.lowercase().contains(q) ||
                        item.draft.titleHindi.lowercase().contains(q) ||
                        item.dateText.lowercase().contains(q) ||
                        item.templateType.label.lowercase().contains(q)
                }
            }

            NoticeSectionCard(
                title = "Saved Notices Library (${savedNotices.size})",
                subtitle = "Search past circulars, reload for editing, or duplicate with today's date.",
                icon = Icons.Outlined.BookmarkAdded
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = archiveSearchQuery,
                        onValueChange = { archiveSearchQuery = it },
                        placeholder = { Text("Search by title, Hindi text, date, or type...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search saved notices",
                                tint = InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (archiveSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { archiveSearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear archive search",
                                        tint = InkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = cleanTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_notices_search_input")
                    )

                    if (filteredNotices.isEmpty()) {
                        Text(
                            text = "No saved notices match \"$archiveSearchQuery\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    } else {
                        filteredNotices.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SlateSurfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLoadSavedNotice(item.draft) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = NotoSansDevanagariFontFamily
                                            ),
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.draft.languageMode.shortLabel} • ${item.templateType.shortLabel} • ${item.dateText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                    }
                                    TextButton(onClick = { onLoadSavedNotice(item.draft) }) {
                                        Text("Load", color = RoyalIndigo)
                                    }
                                    IconButton(
                                        onClick = { onDuplicateSavedNotice(item.draft) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("duplicate_notice_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Duplicate notice with today's date",
                                            tint = EmeraldTeal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSavedNotice(item.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete saved notice",
                                            tint = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageAssetUploadRow(
    title: String,
    subtitle: String,
    imagePath: String?,
    placeholderIcon: ImageVector,
    onPickClick: () -> Unit,
    onRemoveClick: () -> Unit,
    uploadTestTag: String,
    removeTestTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateSurfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceWhite)
                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                val assetFile = imagePath?.let { File(it) }?.takeIf { it.exists() }
                if (assetFile != null) {
                    AsyncImage(
                        model = assetFile,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(42.dp)
                    )
                } else {
                    Icon(
                        imageVector = placeholderIcon,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 2
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                OutlinedButton(
                    onClick = onPickClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(uploadTestTag)
                ) {
                    Text(if (imagePath != null) "Change" else "Upload")
                }
                if (imagePath != null) {
                    IconButton(
                        onClick = onRemoveClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(removeTestTag)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove $title",
                            tint = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageBadgeHeader(badge: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = RoyalIndigoContainer
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = NotoSansDevanagariFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = RoyalIndigo,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = NotoSansDevanagariFontFamily),
            color = InkPrimary
        )
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Pair<String, Long>>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = InkPrimary
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEach { (name, hex) ->
                val color = Color(hex)
                val selected = selectedHex == hex
                val checkTint = if (color.luminance() > 0.55f) InkPrimary else Color.White
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) RoyalIndigo else SlateBorder,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                        .testTag("swatch_${name.lowercase().replace(" ", "_")}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected $name",
                            tint = checkTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldTealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OnEmeraldTealContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NotoSansDevanagariFontFamily
                        ),
                        color = InkPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

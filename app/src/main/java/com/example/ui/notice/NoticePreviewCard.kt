package com.example.ui.notice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BilingualLayoutStyle
import com.example.data.NoticeBilingualLabels
import com.example.data.NoticeCardStyle
import com.example.data.NoticeDraft
import com.example.data.NoticeFontStyle
import com.example.data.NoticeLanguageMode
import com.example.data.NoticeTextAlignment
import com.example.ui.theme.EmeraldTeal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NotoSansDevanagariFontFamily
import com.example.ui.theme.NotoSerifDevanagariFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WarmAmber
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoticePreviewPanel(
    draft: NoticeDraft,
    onPrintNotice: () -> Unit,
    onShareImage: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Export Toolbar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real-Time A4 Live Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "${draft.languageMode.label}${if (draft.languageMode == NoticeLanguageMode.BILINGUAL) " • ${draft.bilingualLayout.label}" else ""}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = NotoSansDevanagariFontFamily
                            ),
                            color = InkMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFEEF2FF)
                    ) {
                        Text(
                            text = "A4 • 210×297mm",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalIndigo,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPrintNotice,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("print_notice_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print Notice", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = onShareImage,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldTeal),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("download_notice_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = EmeraldTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp / Share Image", color = EmeraldTeal)
                    }

                    OutlinedButton(
                        onClick = onSharePdf,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("download_notice_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = null,
                            tint = RoyalIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF", color = RoyalIndigo)
                    }
                }
            }
        }

        // A4 Proportioned Sheet Preview
        A4NoticeSheet(
            draft = draft,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("notice_a4_preview")
        )
    }
}

@Suppress("DEPRECATION")
private val devanagariPlatformStyle = PlatformTextStyle(includeFontPadding = true)

@Composable
fun A4NoticeSheet(
    draft: NoticeDraft,
    modifier: Modifier = Modifier
) {
    val headingColor = Color(draft.headingColorHex)
    val bodyColor = Color(draft.bodyColorHex)
    val bannerColor = Color(draft.bannerColorHex)
    val onBannerColor = if (bannerColor.luminance() > 0.55f) InkPrimary else Color.White

    val englishFont = when (draft.fontStyle) {
        NoticeFontStyle.FORMAL_SERIF -> PlayfairDisplayFontFamily
        NoticeFontStyle.MODERN_SANS -> PlusJakartaSansFontFamily
    }
    val hindiFont = when (draft.fontStyle) {
        NoticeFontStyle.FORMAL_SERIF -> NotoSerifDevanagariFontFamily
        NoticeFontStyle.MODERN_SANS -> NotoSansDevanagariFontFamily
    }

    val bodyAlign = when (draft.textAlignment) {
        NoticeTextAlignment.START -> TextAlign.Start
        NoticeTextAlignment.CENTER -> TextAlign.Center
        NoticeTextAlignment.JUSTIFY -> TextAlign.Justify
    }

    val isBilingual = draft.languageMode == NoticeLanguageMode.BILINGUAL
    val isHindiOnly = draft.languageMode == NoticeLanguageMode.HINDI_ONLY

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier.aspectRatio(210f / 297f)
    ) {
        val outerBorderModifier = when (draft.cardStyle) {
            NoticeCardStyle.CLASSIC_FORMAL -> Modifier
                .fillMaxSize()
                .padding(10.dp)
                .border(2.dp, bannerColor)
                .padding(3.dp)
                .border(0.75.dp, bannerColor.copy(alpha = 0.6f))
            NoticeCardStyle.FESTIVE_EVENT -> Modifier
                .fillMaxSize()
                .padding(9.dp)
                .border(2.dp, WarmAmber.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            NoticeCardStyle.MODERN_INDIGO -> Modifier.fillMaxSize()
            NoticeCardStyle.MINIMALIST_CLEAN -> Modifier
                .fillMaxSize()
                .padding(12.dp)
        }

        Box(modifier = outerBorderModifier) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Section depending on style
                when (draft.cardStyle) {
                    NoticeCardStyle.MODERN_INDIGO -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bannerColor)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            NoticeHeaderBlock(
                                draft = draft,
                                titleColor = onBannerColor,
                                subtitleColor = onBannerColor.copy(alpha = 0.88f),
                                badgeBg = onBannerColor.copy(alpha = 0.16f),
                                englishFont = englishFont,
                                hindiFont = hindiFont
                            )
                        }
                    }

                    NoticeCardStyle.FESTIVE_EVENT -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(bannerColor)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bannerColor.copy(alpha = 0.08f))
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                NoticeHeaderBlock(
                                    draft = draft,
                                    titleColor = headingColor,
                                    subtitleColor = InkMuted,
                                    badgeBg = bannerColor.copy(alpha = 0.15f),
                                    englishFont = englishFont,
                                    hindiFont = hindiFont
                                )
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = WarmAmber.copy(alpha = 0.6f))
                        }
                    }

                    NoticeCardStyle.CLASSIC_FORMAL -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NoticeHeaderBlock(
                                draft = draft,
                                titleColor = headingColor,
                                subtitleColor = InkMuted,
                                badgeBg = bannerColor.copy(alpha = 0.12f),
                                englishFont = englishFont,
                                hindiFont = hindiFont,
                                centered = true
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            HorizontalDivider(thickness = 1.5.dp, color = bannerColor)
                            Spacer(modifier = Modifier.height(2.dp))
                            HorizontalDivider(thickness = 0.75.dp, color = bannerColor.copy(alpha = 0.5f))
                        }
                    }

                    NoticeCardStyle.MINIMALIST_CLEAN -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(bannerColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            NoticeHeaderBlock(
                                draft = draft,
                                titleColor = headingColor,
                                subtitleColor = InkMuted,
                                badgeBg = bannerColor.copy(alpha = 0.10f),
                                englishFont = englishFont,
                                hindiFont = hindiFont
                            )
                        }
                        HorizontalDivider(color = SlateBorder)
                    }
                }

                // Body Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (draft.cardStyle == NoticeCardStyle.MINIMALIST_CLEAN) 4.dp else 16.dp,
                            vertical = 10.dp
                        )
                ) {
                    // Metadata Row: Ref. No. / पत्रांक & Date / दिनांक
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val refText = if (draft.referenceNumber.isNotBlank()) {
                            "${NoticeBilingualLabels.refPrefix(draft.languageMode)}: ${draft.referenceNumber}"
                        } else ""
                        val dateText = if (draft.dateText.isNotBlank()) {
                            "${NoticeBilingualLabels.datePrefix(draft.languageMode)}: ${draft.dateText}"
                        } else ""

                        Text(
                            text = refText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (draft.languageMode == NoticeLanguageMode.ENGLISH_ONLY) {
                                    JetBrainsMonoFontFamily
                                } else {
                                    NotoSansDevanagariFontFamily
                                },
                                fontSize = 8.5.sp,
                                lineHeight = 13.5.sp,
                                platformStyle = devanagariPlatformStyle
                            ),
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (draft.languageMode == NoticeLanguageMode.ENGLISH_ONLY) {
                                    JetBrainsMonoFontFamily
                                } else {
                                    NotoSansDevanagariFontFamily
                                },
                                fontSize = 8.5.sp,
                                lineHeight = 13.5.sp,
                                platformStyle = devanagariPlatformStyle
                            ),
                            color = InkMuted,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    // NOTICE / सूचना Tag Pill
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = bannerColor.copy(alpha = if (bannerColor.luminance() > 0.7f) 0.55f else 0.12f),
                            border = BorderStroke(0.75.dp, bannerColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = NoticeBilingualLabels.noticeBadge(draft.languageMode),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = NotoSansDevanagariFontFamily,
                                    letterSpacing = if (isHindiOnly) 0.4.sp else 1.2.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.8.sp,
                                    lineHeight = 14.sp,
                                    platformStyle = devanagariPlatformStyle
                                ),
                                color = if (bannerColor.luminance() > 0.7f) InkPrimary else bannerColor,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    // Scrollable Content Region inside A4 body so long bilingual notices stay completely legible
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (draft.languageMode) {
                            NoticeLanguageMode.ENGLISH_ONLY -> {
                                Text(
                                    text = draft.title.ifBlank { "UNTITLED SCHOOL NOTICE" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = englishFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = headingColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = draft.body.ifBlank { "Enter your announcement details in the editor panel..." },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = englishFont,
                                        fontSize = 10.sp,
                                        lineHeight = 15.5.sp
                                    ),
                                    color = bodyColor,
                                    textAlign = bodyAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            NoticeLanguageMode.HINDI_ONLY -> {
                                Text(
                                    text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = hindiFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        lineHeight = 20.sp, // 1.6x line-height for Devanagari matras
                                        letterSpacing = 0.2.sp,
                                        platformStyle = devanagariPlatformStyle
                                    ),
                                    color = headingColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = draft.bodyHindi.ifBlank { "यहाँ मुख्य सूचना लिखें..." },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = hindiFont,
                                        fontSize = 10.sp,
                                        lineHeight = 16.sp, // 1.6x line-height for crisp Hindi matras & conjuncts
                                        letterSpacing = 0.15.sp,
                                        platformStyle = devanagariPlatformStyle
                                    ),
                                    color = bodyColor,
                                    textAlign = bodyAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            NoticeLanguageMode.BILINGUAL -> {
                                if (draft.bilingualLayout == BilingualLayoutStyle.SIDE_BY_SIDE) {
                                    // Two-Column Side-by-Side Bilingual Layout
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // English Column
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "ENGLISH",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.sp
                                                ),
                                                color = bannerColor
                                            )
                                            Text(
                                                text = draft.title.ifBlank { "SCHOOL NOTICE" },
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = englishFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.8.sp,
                                                    lineHeight = 13.5.sp
                                                ),
                                                color = headingColor,
                                                textAlign = TextAlign.Start
                                            )
                                            Text(
                                                text = draft.body,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = englishFont,
                                                    fontSize = 8.4.sp,
                                                    lineHeight = 13.2.sp
                                                ),
                                                color = bodyColor,
                                                textAlign = bodyAlign
                                            )
                                        }

                                        // Vertical hairline divider
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(220.dp)
                                                .background(SlateBorder)
                                        )

                                        // Hindi Column
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "हिंदी",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = NotoSansDevanagariFontFamily,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 12.8.sp,
                                                    platformStyle = devanagariPlatformStyle
                                                ),
                                                color = bannerColor
                                            )
                                            Text(
                                                text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = hindiFont,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 15.2.sp, // 1.6x
                                                    letterSpacing = 0.15.sp,
                                                    platformStyle = devanagariPlatformStyle
                                                ),
                                                color = headingColor,
                                                textAlign = TextAlign.Start
                                            )
                                            Text(
                                                text = draft.bodyHindi,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = hindiFont,
                                                    fontSize = 8.4.sp,
                                                    lineHeight = 13.5.sp, // ~1.6x
                                                    letterSpacing = 0.15.sp,
                                                    platformStyle = devanagariPlatformStyle
                                                ),
                                                color = bodyColor,
                                                textAlign = bodyAlign
                                            )
                                        }
                                    }
                                } else {
                                    // Stacked Paragraph-by-Paragraph Bilingual Layout
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = draft.title.ifBlank { "SCHOOL NOTICE" },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = englishFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.8.sp,
                                                lineHeight = 14.5.sp
                                            ),
                                            color = headingColor,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = draft.titleHindi.ifBlank { "विद्यालय सूचना" },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = hindiFont,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.2.sp,
                                                lineHeight = 16.4.sp, // 1.6x
                                                letterSpacing = 0.15.sp,
                                                platformStyle = devanagariPlatformStyle
                                            ),
                                            color = headingColor.copy(alpha = 0.9f),
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    val enParagraphs = splitParagraphs(draft.body)
                                    val hiParagraphs = splitParagraphs(draft.bodyHindi)
                                    val totalPairs = maxOf(enParagraphs.size, hiParagraphs.size)

                                    for (i in 0 until totalPairs) {
                                        val enPara = enParagraphs.getOrNull(i)
                                        val hiPara = hiParagraphs.getOrNull(i)
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (!enPara.isNullOrBlank()) {
                                                Text(
                                                    text = enPara,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = englishFont,
                                                        fontSize = 8.6.sp,
                                                        lineHeight = 13.2.sp
                                                    ),
                                                    color = bodyColor,
                                                    textAlign = bodyAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            if (!hiPara.isNullOrBlank()) {
                                                Text(
                                                    text = hiPara,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = hindiFont,
                                                        fontSize = 8.6.sp,
                                                        lineHeight = 13.8.sp, // 1.6x
                                                        letterSpacing = 0.15.sp,
                                                        platformStyle = devanagariPlatformStyle
                                                    ),
                                                    color = bodyColor.copy(alpha = 0.92f),
                                                    textAlign = bodyAlign,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                        if (i < totalPairs - 1) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = SlateBorder.copy(alpha = 0.55f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Smart Bilingual Signatory Footer Block
                    val sigNameText = when (draft.languageMode) {
                        NoticeLanguageMode.ENGLISH_ONLY -> draft.signatoryName.ifBlank { "Authorized Signatory" }
                        NoticeLanguageMode.HINDI_ONLY -> draft.signatoryNameHindi.ifBlank { "अधिकृत हस्ताक्षरकर्ता" }
                        NoticeLanguageMode.BILINGUAL -> listOf(
                            draft.signatoryName.trim(),
                            draft.signatoryNameHindi.trim()
                        ).filter { it.isNotEmpty() }.joinToString(" / ").ifEmpty { "Authorized Signatory" }
                    }
                    val sigRoleText = when (draft.languageMode) {
                        NoticeLanguageMode.ENGLISH_ONLY -> draft.signatoryDesignation
                        NoticeLanguageMode.HINDI_ONLY -> draft.signatoryDesignationHindi
                        NoticeLanguageMode.BILINGUAL -> listOf(
                            draft.signatoryDesignation.trim(),
                            draft.signatoryDesignationHindi.trim()
                        ).filter { it.isNotEmpty() }.joinToString(" / ")
                    }

                    val stampFile = draft.stampPath?.let { File(it) }?.takeIf { it.exists() }
                    val signatureFile = draft.signaturePath?.let { File(it) }?.takeIf { it.exists() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (stampFile != null) {
                            AsyncImage(
                                model = stampFile,
                                contentDescription = "Digital school stamp",
                                contentScale = ContentScale.Fit,
                                alpha = 0.85f,
                                modifier = Modifier
                                    .size(44.dp)
                                    .padding(end = 8.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (signatureFile != null) {
                                AsyncImage(
                                    model = signatureFile,
                                    contentDescription = "Principal signature",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(26.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (isBilingual) 142.dp else 108.dp)
                                    .height(1.dp)
                                    .background(InkMuted.copy(alpha = 0.5f))
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = sigNameText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (draft.languageMode == NoticeLanguageMode.ENGLISH_ONLY) englishFont else hindiFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    lineHeight = 15.2.sp,
                                    platformStyle = devanagariPlatformStyle
                                ),
                                color = headingColor,
                                textAlign = TextAlign.Center
                            )
                            if (sigRoleText.isNotBlank()) {
                                Text(
                                    text = sigRoleText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = NotoSansDevanagariFontFamily,
                                        fontSize = 8.4.sp,
                                        lineHeight = 13.4.sp,
                                        platformStyle = devanagariPlatformStyle
                                    ),
                                    color = InkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun splitParagraphs(text: String): List<String> {
    return text.trim()
        .split(Regex("\\n\\s*\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@Composable
private fun NoticeHeaderBlock(
    draft: NoticeDraft,
    titleColor: Color,
    subtitleColor: Color,
    badgeBg: Color,
    englishFont: FontFamily,
    hindiFont: FontFamily,
    centered: Boolean = false
) {
    val logoFile = draft.logoPath?.let { File(it) }?.takeIf { it.exists() }
    val showEn = draft.languageMode != NoticeLanguageMode.HINDI_ONLY
    val showHi = draft.languageMode != NoticeLanguageMode.ENGLISH_ONLY

    val primarySchoolText = when (draft.languageMode) {
        NoticeLanguageMode.ENGLISH_ONLY -> draft.schoolName.ifBlank { "SCHOOL NAME" }.uppercase()
        NoticeLanguageMode.HINDI_ONLY -> draft.schoolNameHindi.ifBlank { "विद्यालय का नाम" }
        NoticeLanguageMode.BILINGUAL -> draft.schoolName.ifBlank { "SCHOOL NAME" }.uppercase()
    }
    val secondarySchoolHindi = if (draft.languageMode == NoticeLanguageMode.BILINGUAL) {
        draft.schoolNameHindi.trim()
    } else ""

    val taglineText = when (draft.languageMode) {
        NoticeLanguageMode.ENGLISH_ONLY -> draft.schoolTagline
        NoticeLanguageMode.HINDI_ONLY -> draft.schoolTaglineHindi
        NoticeLanguageMode.BILINGUAL -> draft.schoolTagline.ifBlank { draft.schoolTaglineHindi }
    }

    if (centered) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (logoFile != null) {
                AsyncImage(
                    model = logoFile,
                    contentDescription = "School logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = primarySchoolText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (showEn) englishFont else hindiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = if (showEn) 15.sp else 18.4.sp,
                    letterSpacing = if (showEn) 0.5.sp else 0.2.sp,
                    platformStyle = devanagariPlatformStyle
                ),
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (secondarySchoolHindi.isNotBlank()) {
                Text(
                    text = secondarySchoolHindi,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = hindiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        lineHeight = 16.sp,
                        platformStyle = devanagariPlatformStyle
                    ),
                    color = titleColor.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (taglineText.isNotBlank()) {
                Text(
                    text = taglineText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (showHi && !showEn) NotoSansDevanagariFontFamily else PlusJakartaSansFontFamily,
                        fontSize = 8.2.sp,
                        lineHeight = 13.sp,
                        platformStyle = devanagariPlatformStyle
                    ),
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (logoFile != null) {
                AsyncImage(
                    model = logoFile,
                    contentDescription = "School logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = primarySchoolText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (showEn) englishFont else hindiFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        lineHeight = if (showEn) 15.sp else 18.4.sp,
                        letterSpacing = if (showEn) 0.4.sp else 0.2.sp,
                        platformStyle = devanagariPlatformStyle
                    ),
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (secondarySchoolHindi.isNotBlank()) {
                    Text(
                        text = secondarySchoolHindi,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = hindiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            lineHeight = 16.sp,
                            platformStyle = devanagariPlatformStyle
                        ),
                        color = titleColor.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (taglineText.isNotBlank()) {
                    Text(
                        text = taglineText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (showHi && !showEn) NotoSansDevanagariFontFamily else PlusJakartaSansFontFamily,
                            fontSize = 8.2.sp,
                            lineHeight = 13.sp,
                            platformStyle = devanagariPlatformStyle
                        ),
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

package com.example.ui.notice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NoticeDraft
import com.example.data.NoticeTemplateType
import com.example.data.SavedNoticeSummary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun NoticeScreen(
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
    onPrintNotice: () -> Unit,
    onShareImage: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitLayout = maxWidth >= 860.dp

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(420.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    NoticeEditorPanel(
                        draft = draft,
                        savedNotices = savedNotices,
                        isAiBusy = isAiBusy,
                        isAiPlaceholderMode = isAiPlaceholderMode,
                        lastAiNoticeStatus = lastAiNoticeStatus,
                        onDraftWithAi = onDraftWithAi,
                        onTranslateWithAi = onTranslateWithAi,
                        onApplyTemplate = onApplyTemplate,
                        onUpdateDraft = onUpdateDraft,
                        onPickLogoClick = onPickLogoClick,
                        onRemoveLogoClick = onRemoveLogoClick,
                        onPickStampClick = onPickStampClick,
                        onRemoveStampClick = onRemoveStampClick,
                        onPickSignatureClick = onPickSignatureClick,
                        onRemoveSignatureClick = onRemoveSignatureClick,
                        onSaveCopyClick = onSaveCopyClick,
                        onLoadSavedNotice = onLoadSavedNotice,
                        onDuplicateSavedNotice = onDuplicateSavedNotice,
                        onDeleteSavedNotice = onDeleteSavedNotice
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    NoticePreviewPanel(
                        draft = draft,
                        onPrintNotice = onPrintNotice,
                        onShareImage = onShareImage,
                        onSharePdf = onSharePdf
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateSurfaceVariant,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Editor & Style", "A4 Live Preview").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                onClick = { activeTab = idx },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) RoyalIndigo else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("notice_subtab_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    if (activeTab == 0) {
                        NoticeEditorPanel(
                            draft = draft,
                            savedNotices = savedNotices,
                            isAiBusy = isAiBusy,
                            isAiPlaceholderMode = isAiPlaceholderMode,
                            lastAiNoticeStatus = lastAiNoticeStatus,
                            onDraftWithAi = onDraftWithAi,
                            onTranslateWithAi = onTranslateWithAi,
                            onApplyTemplate = onApplyTemplate,
                            onUpdateDraft = onUpdateDraft,
                            onPickLogoClick = onPickLogoClick,
                            onRemoveLogoClick = onRemoveLogoClick,
                            onPickStampClick = onPickStampClick,
                            onRemoveStampClick = onRemoveStampClick,
                            onPickSignatureClick = onPickSignatureClick,
                            onRemoveSignatureClick = onRemoveSignatureClick,
                            onSaveCopyClick = onSaveCopyClick,
                            onLoadSavedNotice = onLoadSavedNotice,
                            onDuplicateSavedNotice = onDuplicateSavedNotice,
                            onDeleteSavedNotice = onDeleteSavedNotice,
                            onOpenPreviewMobile = { activeTab = 1 }
                        )
                    } else {
                        NoticePreviewPanel(
                            draft = draft,
                            onPrintNotice = onPrintNotice,
                            onShareImage = onShareImage,
                            onSharePdf = onSharePdf
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

package com.mamxanh.app.feature.tasks.presentation.ui.list

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.*
import com.mamxanh.core.ui.R
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey

@Composable
fun TaskListScreen(
    state: TaskListState,
    onAction: (TaskListAction) -> Unit,
    reward: @Composable () -> Unit,
) {
    val filter = state.filter
    val compact = LocalConfiguration.current.screenWidthDp < AppThemeEffects.COMPACT_WIDTH
    BioIntro(
        stringResource(R.string.copy_viec_hom_nay_22a0a4),
        stringResource(R.string.copy_tung_chut_mot_238966),
        action = {
            BioIconButton(
                "plus",
                { onAction(TaskListAction.Add) },
                label = stringResource(R.string.copy_them_viec_c371c2),
            )
        },
    )
    BioCard(Modifier.fillMaxWidth(), bp.soft, padding = AppSpacing.VALUE_18) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp12),
        ) {
            val progressLabel =
                pluralStringResource(
                    R.plurals.copy_0_1_viec_da_xong_cf7a5d,
                    state.required,
                    state.completed,
                    state.required,
                )
            Bt(progressLabel, Modifier.weight(1f), size = AppTypography.SIZE_14, semi = true)
            BioTag(AppText.text(TextKey.Copy0Xu7c2391, state.earned), "spark")
        }
        Spacer(Modifier.height(AppDimensions.Dp12))
        BioProgress(if (state.required > 0) (state.completed.toFloat() / state.required).coerceIn(0f, 1f) else 0f)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
        BioButton(stringResource(R.string.copy_tap_trung_964002), { onAction(TaskListAction.Focus) }, Modifier.weight(1f), "clock", true)
        BioButton(stringResource(R.string.copy_viec_mau_535dc1), { onAction(TaskListAction.Templates) }, Modifier.weight(1f), "plus", true)
    }
    BioChips(
        listOf(
            "today" to stringResource(R.string.copy_hom_nay_e6747a),
            "paused" to AppText.text(TextKey.TabPaused),
            "archived" to stringResource(R.string.copy_luu_tru_7e7c5f),
        ),
        filter,
        labelSize = AppTypography.SIZE_12,
        bottomInset = if (compact) AppDimensions.Dp0 else AppDimensions.Dp4,
    ) { onAction(TaskListAction.Filter(it)) }
    val list = state.items
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
        if (list.isEmpty() && !state.loading) {
            BioEmpty(
                when (filter) {
                    "paused" -> stringResource(R.string.copy_khong_co_viec_tam_dung_074795)
                    "archived" -> stringResource(R.string.copy_chua_co_viec_luu_tru_3a7d32)
                    else -> stringResource(R.string.copy_chua_co_viec_e6f37e)
                },
                if (filter ==
                    "today"
                ) {
                    stringResource(R.string.copy_bat_dau_bang_mot_viec_vua_suc_a10a5a)
                } else {
                    stringResource(R.string.copy_cac_viec_cua_ban_van_o_hom_nay_b04085)
                },
                "tasks",
                if (filter ==
                    "today"
                ) {
                    stringResource(R.string.copy_them_viec_c371c2)
                } else {
                    stringResource(R.string.copy_ve_hom_nay_08154e)
                },
                {
                    if (filter ==
                        "today"
                    ) {
                        onAction(TaskListAction.Add)
                    } else {
                        onAction(TaskListAction.Filter("today"))
                    }
                },
            )
        } else {
            list.forEach {
                TaskListRow(
                    it,
                    state.busy,
                    { onAction(TaskListAction.Open(it.id)) },
                    { onAction(TaskListAction.Complete(it.id, it.timer)) },
                )
            }
        }
    }
    if (list.isNotEmpty() &&
        filter == "today"
    ) {
        reward()
        BioButton(stringResource(R.string.copy_them_viec_c371c2), { onAction(TaskListAction.Add) }, Modifier.fillMaxWidth(), "plus")
    }
    BioLink(stringResource(R.string.copy_nhip_thoi_quen_1b8324), "chart", { onAction(TaskListAction.Insights) })
}

@Composable
fun TaskListRow(
    task: TaskListItem,
    busy: Boolean,
    onOpen: () -> Unit,
    onComplete: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val language = AppLanguage.fromTag(configuration.locales[0].toLanguageTag())
    val compact = configuration.screenWidthDp < AppThemeEffects.COMPACT_WIDTH
    val done = task.done
    val timer = task.timer
    val completionLabel =
        when {
            done -> stringResource(R.string.copy_da_hoan_thanh_1911fc, task.title)
            timer -> stringResource(R.string.copy_tap_trung_71ae4b, task.title)
            else -> stringResource(R.string.copy_hoan_thanh_f183ae, task.title)
        }
    BioCard(
        Modifier.fillMaxWidth(),
        padding = AppSpacing.VALUE_14,
        radius = AppRadii.VALUE_22,
        tint = if (done)lerp(AppColors.White, bp.soft, .7f)else bp.surface,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) AppDimensions.Dp8 else AppDimensions.Dp12),
        ) {
            Box(
                Modifier
                    .padding(end = if (compact) AppDimensions.Dp4 else AppDimensions.Dp0)
                    .size(AppDimensions.Dp38)
                    .background(bp.soft, bioShape(AppRadii.VALUE_12)),
                contentAlignment = Alignment.Center,
            ) {
                Bi(
                    when {
                        timer -> "clock"
                        task.category == AppText.canonical(TextKey.CopySucKhoe071df7) -> "health"
                        task.category == AppText.canonical(TextKey.CopyHocTapA51516) -> "book"
                        task.category == AppText.canonical(TextKey.CopyNepSong8d1a98) -> "lifestyle"
                        task.category == AppText.canonical(TextKey.CopyViecNha126ef3) -> "housework"
                        task.category == AppText.canonical(TextKey.CopyCaNhan983dcc) -> "personal"
                        else -> "book"
                    },
                )
            }
            Column(
                Modifier.weight(1f).heightIn(min = AppDimensions.Dp48).clickable(onClick = onOpen),
                verticalArrangement = Arrangement.Center,
            ) {
                if (done) {
                    Text(
                        task.title,
                        color = bp.muted,
                        fontFamily = com.mamxanh.app.core.components.GardenFontFamily,
                        fontSize = AppTypography.Sp13,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
                    )
                } else {
                    Bt(task.title, size = AppTypography.SIZE_14, line = AppTypography.LINE_HEIGHT_21, semi = true)
                }
                Bt(
                    if (done) {
                        stringResource(R.string.copy_da_xong_565e93)
                    } else {
                        AppText.category(task.category, language) +
                            (if (timer)stringResource(R.string.copy_0_phut_c0bcb0, task.minutes)else "")
                    },
                    size = AppTypography.SIZE_11,
                    tint = bp.muted,
                )
            }
            Bt("+${task.reward}", size = AppTypography.SIZE_10, tint = AppColors.SwatchFF946A0E)
            Box(
                Modifier
                    .size(AppDimensions.Dp48)
                    .semantics { contentDescription = completionLabel }
                    .clickable(enabled = !done && task.active && !busy, role = Role.Button, onClick = onComplete),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val shape = RoundedCornerShape(percent = 50)
                Box(
                    Modifier
                        .size(if (compact) AppDimensions.Dp44 else AppDimensions.Dp48)
                        .background(if (done) bp.deep else bp.soft.copy(alpha = AppOpacity.VALUE_35), shape)
                        .border(AppDimensions.Dp1, if (done) bp.deep else bp.control, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Bi("check", tint = AppColors.White)
                    } else if (timer) {
                        Bi("play", tint = bp.deep)
                    } else if (task.active) {
                        Bi("check", tint = bp.deep)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 375)
@Composable
private fun TaskListScreenPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp18)) {
        TaskListScreen(TaskListState("today", emptyList(), 0, 4, 0, false), {}, {})
    }
}

@Preview(name = "Next task", widthDp = 335, showBackground = true)
@Composable
private fun TaskListRowPreview() {
    TaskListRow(
        TaskListItem("1", "Read ten pages", AppText.canonical(TextKey.CopyHocTapA51516), 0, 8, false, false, true),
        busy = false,
        onOpen = {},
        onComplete = {},
    )
}

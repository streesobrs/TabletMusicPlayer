package com.streesobrs.tabletmusicplayer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.streesobrs.tabletmusicplayer.ui.components.ScreenHeader

private enum class FeedbackType(val label: String, val hint: String) {
    BUG("问题反馈", "例如：某些歌曲无法播放、歌词不显示、界面显示异常"),
    IDEA("功能建议", "例如：希望新增的功能、想改进的操作流程"),
    UI("界面体验", "例如：配色、布局、字体大小或交互不顺手"),
    OTHER("其他", "其他想告诉我们的事情"),
}

private const val MAX_FEEDBACK_LENGTH = 1000
private const val REPOSITORY = "streesobrs/TabletMusicPlayer"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    versionName: String,
    buildTypeLabel: String,
    songsCount: Int,
    albumsCount: Int,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(FeedbackType.BUG) }
    var content by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    val deviceInfo = remember {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val device = when {
            manufacturer.isEmpty() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        "设备：$device\n系统：Android ${Build.VERSION.RELEASE}（API ${Build.VERSION.SDK_INT}）\n" +
            "应用版本：v$versionName（$buildTypeLabel）\n曲库：$songsCount 首歌曲 · $albumsCount 张专辑"
    }

    val feedbackBody = remember(type, content, includeDeviceInfo, deviceInfo) {
        buildFeedbackText(
            type = type.label,
            content = content.trim(),
            includeDeviceInfo = includeDeviceInfo,
            deviceInfo = deviceInfo,
        )
    }
    val canSubmit = content.trim().isNotEmpty()

    fun copyToClipboard() {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val copied = runCatching {
            manager?.setPrimaryClip(ClipData.newPlainText("反馈内容", feedbackBody))
        }.isSuccess
        onMessage(if (copied) "已复制反馈内容，可粘贴到任意渠道发送" else "复制失败，请检查剪贴板权限")
    }

    fun openGitHubIssue() {
        val title = "[${type.label}] v$versionName 反馈"
        val uri = Uri.parse("https://github.com/$REPOSITORY/issues/new")
            .buildUpon()
            .appendQueryParameter("title", title)
            .appendQueryParameter("body", feedbackBody)
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) {
            copyToClipboard()
            onMessage("未找到可用的浏览器，已复制反馈内容")
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(top = 12.dp, bottom = 32.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                ScreenHeader(
                    title = "意见反馈",
                    subtitle = "问题反馈、功能建议与使用体验都欢迎告诉我们",
                    onBack = onBack,
                )
                Spacer(Modifier.height(16.dp))

                FeedbackCard {
                    Text("反馈类型", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FeedbackType.entries.forEach { item ->
                            FilterChip(
                                selected = type == item,
                                onClick = { type = item },
                                label = { Text(item.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = type.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))

                FeedbackCard {
                    Text("反馈内容", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(MAX_FEEDBACK_LENGTH) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp),
                        placeholder = {
                            Text("请描述你遇到的问题或建议…\n如果是播放问题，可以写上歌曲格式与操作步骤")
                        },
                        supportingText = {
                            Text(
                                text = "${content.length} / $MAX_FEEDBACK_LENGTH",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End,
                            )
                        },
                        maxLines = 12,
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("附带设备与版本信息", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "仅用于定位问题，不会收集或上传任何文件",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = includeDeviceInfo,
                            onCheckedChange = { includeDeviceInfo = it },
                        )
                    }
                    if (includeDeviceInfo) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = deviceInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = { openGitHubIssue() },
                    enabled = canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("在 GitHub Issues 提交")
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { copyToClipboard() },
                    enabled = canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("复制反馈内容")
                }
                if (!canSubmit) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "填写反馈内容后即可提交或复制",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "提交需要联网并打开浏览器；也可以先复制，再发送到任意聊天或邮箱",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))

                FeedbackCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("提交前可以先自查", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(10.dp))
                    FaqItem("歌曲或封面不显示", "确认已授予音频权限，并在「设置 → 重新扫描音乐库」重扫一次。")
                    FaqItem("歌词没有显示", "支持音频内嵌歌词与同目录同名 .lrc，也可在歌词页右上角手动选择 .lrc 文件。")
                    FaqItem("更新下载失败", "关闭加速器或代理后重试；下载期间请保持通知权限开启，息屏也会继续下载。")
                }
            }
        }
    }
}

@Composable
private fun FeedbackCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun FaqItem(title: String, answer: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                text = answer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun buildFeedbackText(
    type: String,
    content: String,
    includeDeviceInfo: Boolean,
    deviceInfo: String,
): String = buildString {
    appendLine("【反馈类型】$type")
    appendLine("【反馈内容】")
    appendLine(content.ifBlank { "（未填写）" })
    if (includeDeviceInfo) {
        appendLine()
        appendLine("【环境信息】")
        appendLine(deviceInfo)
    }
}

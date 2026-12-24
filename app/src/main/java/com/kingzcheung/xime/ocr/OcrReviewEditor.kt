package com.kingzcheung.xime.ocr

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kingzcheung.xime.clipboard.ClipboardDraftSaveResult
import com.kingzcheung.xime.clipboard.ClipboardManager
import com.kingzcheung.xime.ui.keyboard.QuickSendFormArea

internal fun saveOcrDraft(context: Context, text: String): ClipboardDraftSaveResult {
    if (text.isBlank()) return ClipboardDraftSaveResult.EMPTY_TEXT
    val manager = ClipboardManager.getInstance(context)
    manager.copyToSystemClipboard(text)
    manager.addItem(text)
    return ClipboardDraftSaveResult.ACCEPTED
}

/**
 * 拍照识字临时草稿（B08 / O01-O04）：
 * - 仅存内存，不落盘、不自动进剪贴板、不触发同步；
 * - 限时 5 分钟，仅允许在同一个安全宿主（packageName + fieldId）恢复；
 * - 取消、复制全文、插入、重拍、切换应用、密码框或无痕模式一律清空。
 */
internal object OcrTemporaryDraft {
    const val TTL_MS: Long = 5 * 60_000L

    data class Entry(
        val text: String,
        val packageName: String,
        val fieldId: Int,
        val savedAtMs: Long,
    )

    @Volatile
    private var current: Entry? = null

    @Synchronized
    fun stash(
        text: String,
        packageName: String?,
        fieldId: Int,
        secret: Boolean,
        incognito: Boolean,
        nowMs: Long = SystemClock.elapsedRealtime(),
    ) {
        if (text.isBlank() || secret || incognito || packageName.isNullOrEmpty()) {
            current = null
            return
        }
        current = Entry(text, packageName, fieldId, nowMs)
    }

    @Synchronized
    fun peek(
        packageName: String?,
        fieldId: Int,
        secret: Boolean,
        incognito: Boolean,
        nowMs: Long = SystemClock.elapsedRealtime(),
    ): String? {
        val entry = current ?: return null
        if (secret || incognito || packageName.isNullOrEmpty() ||
            entry.packageName != packageName || entry.fieldId != fieldId ||
            nowMs - entry.savedAtMs > TTL_MS || nowMs < entry.savedAtMs) {
            current = null
            return null
        }
        return entry.text
    }

    @Synchronized
    fun peekCurrent(
        incognito: Boolean,
        nowMs: Long = SystemClock.elapsedRealtime(),
    ): String? {
        val entry = current ?: return null
        if (incognito || nowMs - entry.savedAtMs > TTL_MS || nowMs < entry.savedAtMs) {
            current = null
            return null
        }
        return entry.text
    }

    @Synchronized
    fun onEditorBoundary(packageName: String?, fieldId: Int, secret: Boolean, incognito: Boolean) {
        val entry = current ?: return
        if (secret || incognito ||
            (!packageName.isNullOrEmpty() && (entry.packageName != packageName || entry.fieldId != fieldId))) {
            current = null
        }
    }

    @Synchronized
    fun clear() {
        current = null
    }
}

/**
 * 拍照识字确认与编辑表单（B08 / O01-O04）：
 * 明确标注「复制全文」，在有效宿主输入框内提供独立「插入」（单次直接提交到正文，不碰剪贴板），
 * 选中文字时仍保留选区「全选 / 复制 / 剪切 / 粘贴」以及「重拍 / 取消」。
 */
@Composable
internal fun OcrReviewEditor(
    text: String,
    textColor: Color,
    background: Color,
    accent: Color,
    onFocus: (Boolean) -> Unit,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    onRetake: () -> Unit,
    onInsert: ((String) -> Unit)? = null,
) {
    QuickSendFormArea(
        backgroundColor = Color.Transparent,
        textColor = textColor,
        accentColor = accent,
        isFocused = true,
        initialText = text,
        cardBgColor = background,
        onClose = { edited, _ -> onSave(edited) },
        onCancel = onCancel,
        onFocusChange = onFocus,
        onCodeFocusChange = {},
        title = null,
        showCode = false,
        onRetake = onRetake,
        saveText = "复制全文",
        onInsert = onInsert,
        insertText = "插入",
    )
}

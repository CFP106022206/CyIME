package com.kingzcheung.xime.service

import com.kingzcheung.xime.handwriting.HanziPinyin
import com.kingzcheung.xime.rime.AuxCodeTables
import com.kingzcheung.xime.rime.PinyinTones
import com.kingzcheung.xime.rime.RimeCandidate
import com.kingzcheung.xime.ui.keyboard.isT9Schema
import com.kingzcheung.xime.util.FileLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * 只留在 fork：九键「依序标调」（用户 12-09）。
 *
 * 原版「辅」把声调记在「按下那刻输入结尾的那个字」上，打完一串再按只能管最后一个字，而且引擎一有条件就关掉
 * 联合解码和 CyLM，候选顺序跟平常不一样。这里九键改成：打完任意几个字按「声」，第 1 次点声调标第 1 个字、
 * 第 2 次标第 2 个字……只在 Kotlin 端把引擎原本给的候选按声调过滤，不碰引擎，剩下的候选顺序和平常完全一样。
 *
 * - 候选第 i 个字对第 i 个声调（长度 k 的候选只比前 k 个）。读音按候选注释的拼音取：同拼法的读音里有这个调就算
 *   （好 hǎo/hào、欢 huān/huan）；注释对不上字数时用这个字所有读音。「一」「不」另认变调。非汉字的候选（OK 这类短语）不算符合。
 * - 分段选了前面的词以后，剩下的声调自动往后挪给后面的字（[base] 记开始标调时已选了几个字）。
 * - 候选是引擎边取边算的：先筛第一页马上显示，后台再一批 [BATCH] 个往后读，筛够 [ENOUGH] 个或读到 [RAW_LIMIT]、
 *   读完就停；读到上限一个都没有就留空（用户 12-09：「沒有符合的就留空」）。点声调不改引擎输入，已读的候选留着重筛。
 * - 点选、空格走的是候选文字 + 拼音注释（九键选词不按引擎序号），过滤后照样选得对。
 *   标点、回车上屏的仍是引擎的首选（[ImeTextCommit.commitCompositionAndLiteral]）。
 * - 「声」键（[TOGGLE]，代替「!@#」那一格）。整串上屏或清空后自动收起、声调作废（[watchEnd]）。
 * - 开着时再按「声」关掉声调筛选（全清、收起）；「完成」只收起，声调留着照样筛；收起后再按「声」接着标。
 * - 只管九键；26 键、14 键照原版。1.16.10 起和上游「辅」分开（用户 12-11）：上游「辅」在九键上照它的设置出、
 *   只给笔画（声调那排不画），两个小键盘开一个就收起另一个；声调只走这里。
 */
internal class ForkT9ToneFilter(private val service: XimeInputMethodService) {
    companion object {
        const val PREFIX = "fork_tone_"
        /** 「声」键：开、关声调小键盘（1.16.10 起和上游「辅」的 aux_code 分开）。 */
        const val TOGGLE = "fork_tone_toggle"
        const val BACK = "fork_tone_back"
        const val CLEAR = "fork_tone_clear"
        const val DONE = "fork_tone_done"
        const val BATCH = 64
        /** 和展开页「单字」筛选往后找的上限一样。 */
        const val RAW_LIMIT = 6000
        /** 筛出这么多就先停（展开页够翻好几屏），免得每点一次声调都读几千个。 */
        const val ENOUGH = 120
        private const val MAX_TONES = 32
        private const val TAG = "ForkT9Tone"

        /** 注释里的拼音逐个音节（空格或 ' 隔开）；夹了别的东西（纠错标记、汉字）时为 null。ü 记作 v。 */
        internal fun syllables(comment: String): List<String>? {
            val parts = comment.trim().split(' ', '\'').filter { it.isNotEmpty() }
            if (parts.isEmpty() || parts.any { p -> p.any { it !in 'a'..'z' && it != 'ü' && it != 'v' } }) return null
            return parts.map { it.replace('ü', 'v') }
        }

        /** 字在这个拼法下可能的声调位（1 声 = bit 1 … 轻声 = bit 5）；拼法为 null 或对不上时算所有读音。查不到为 0。 */
        internal fun toneBits(codePoint: Int, spelled: String?, lookup: (Int) -> String?): Int {
            val readings = lookup(codePoint)?.split('/')?.filter { it.isNotBlank() }.orEmpty()
            if (readings.isEmpty()) return 0
            val same = if (spelled == null) readings
                else readings.filter { PinyinTones.spelling(it) == spelled }.ifEmpty { readings }
            var bits = same.fold(0) { acc, r -> acc or (1 shl AuxCodeTables.toneOf(r)) }
            // 读音表只有本调：一 yī 在四声前读 yí、在别的字前读 yì；不 bù 在四声前读 bú。
            when (codePoint) {
                '一'.code -> bits = bits or (1 shl 2) or (1 shl 4)
                '不'.code -> bits = bits or (1 shl 2)
            }
            return bits
        }

        /** 候选前 min(字数, 声调数) 个字都对得上声调（[tones] 是 1–5）。 */
        internal fun matches(text: String, comment: String, tones: List<Int>, lookup: (Int) -> String?): Boolean {
            if (tones.isEmpty()) return true
            val codePoints = text.codePoints().toArray()
            if (codePoints.isEmpty()) return false
            val spelled = syllables(comment)?.takeIf { it.size == codePoints.size }
            for (i in 0 until minOf(codePoints.size, tones.size)) {
                if (Character.UnicodeScript.of(codePoints[i]) != Character.UnicodeScript.HAN) return false
                if (toneBits(codePoints[i], spelled?.get(i), lookup) and (1 shl tones[i]) == 0) return false
            }
            return true
        }

        /** 拼音后面显示的：声 ˋˊ_（开着时加 _）。 */
        internal fun label(tones: List<Int>, open: Boolean): String {
            if (tones.isEmpty() && !open) return ""
            val marks = tones.joinToString("") { when (it) { 1 -> "ˉ"; 2 -> "ˊ"; 3 -> "ˇ"; 4 -> "ˋ"; else -> "·" } }
            return "声 " + marks + if (open) "_" else ""
        }
    }

    /** [tones] 从开始标调时还没选的第一个字算起；[base] 是那时已分段选了几个字。 */
    private data class State(val tones: List<Int> = emptyList(), val base: Int = 0, val open: Boolean = false)

    @Volatile private var state = State()

    @Volatile private var table: HanziPinyin.Table? = null
    private val loading = AtomicBoolean(false)

    // 以下只在主线程用。
    private var job: Job? = null
    private val raw = ArrayList<RimeCandidate>()
    private var rawRevision = 0L
    private var rawEnded = false

    private fun isT9(): Boolean = isT9Schema(service.uiState.value.currentSchemaId)

    /** 设置「九键与 14 键 › 九键标声调」（默认开）。只在按「声」、小键盘的键和上游「辅」时读。 */
    private fun enabled(): Boolean = com.kingzcheung.xime.settings.SettingsPreferences.getPrefsPublic(service)
        .getBoolean(com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.FORK_T9_TONES_KEY, true)

    private fun partialChars(): Int = runCatching {
        service.t9PartialSegments.toList().sumOf { it.text.codePointCount(0, it.text.length) }
    }.getOrDefault(0)

    /** 现在的候选对应的声调：分段选掉的字已经用掉前面几个。 */
    private fun effectiveTones(s: State = state): List<Int> {
        if (s.tones.isEmpty()) return emptyList()
        val shift = partialChars() - s.base
        return if (shift < 0) emptyList() else s.tones.drop(shift)
    }

    /** 按键队列里先问这里：「声」键和标调小键盘的键；上游「辅」只看一眼（收起声调小键盘）就放行。别的键返回 false，照原版处理。 */
    fun handle(key: String): Boolean {
        val mine = key.startsWith(PREFIX)
        if (key == AuxCodeController.KEY) {
            // 上游「辅」（九键上只剩笔画）：声调小键盘开着就先收起，声调留着照样筛；键照常交给上游。
            if (state.open && isT9() && enabled()) update(state.copy(open = false), state)
            return false
        }
        if (!mine) return false
        // 「九键标声调」关着或不在九键：fork 自己的键只清状态。
        if (!isT9() || !enabled()) { reset(); return true }
        val s = state
        val composing = service.candidateState.value.isComposing
        val next = when {
            key == TOGGLE -> when {
                // 开着时再按「声」= 不筛了：声调全清、收起（用户 12-09）。只收起、留着筛用「完成」。
                s.open -> State()
                !composing -> s
                s.tones.isEmpty() -> State(base = partialChars(), open = true)
                else -> s.copy(open = true)
            }
            key == DONE -> s.copy(open = false)
            key == CLEAR -> State()
            key == BACK -> if (effectiveTones(s).isEmpty()) s.copy(tones = emptyList(), open = false)
                else s.copy(tones = s.tones.dropLast(1))
            else -> {
                val tone = key.removePrefix(PREFIX).singleOrNull()?.takeIf { it in '1'..'5' }?.let { it - '0' }
                if (tone == null || !composing || s.tones.size >= MAX_TONES) s
                else s.copy(tones = s.tones + tone, open = true)
            }
        }
        if (next.open) warmTable()
        update(next, s)
        return true
    }

    private fun reset() = update(State(), state)

    private fun update(next: State, previous: State) {
        state = next
        if (next == State()) { watcher?.cancel(); watcher = null } else watchEnd()
        syncUi()
        // 声调变了：重读一次候选（引擎输入没变，第一页重筛，后台续读用已读的候选）。
        if (effectiveTones(next) != effectiveTones(previous)) service.updateUI()
    }

    @Volatile private var watcher: Job? = null

    /**
     * 整串上屏、清空后自动收起、声调作废（用户 12-09）。上屏那条路直接把候选状态清空（ImeKeyRouter 上屏之后），
     * 不经 [filterPage]、[onCandidatesRefreshed]，所以在标着调时看着候选状态：不在打字、没有拼音、没有分段选的字就重置。
     */
    private fun watchEnd() {
        service.mainHandler.post {
            if (watcher?.isActive == true || state == State()) return@post
            watcher = service.serviceScope.launch {
                androidx.compose.runtime.snapshotFlow { service.candidateState.value.let { it.isComposing || it.inputText.isNotEmpty() } }
                    .collect { composing -> if (!composing && partialChars() == 0 && state != State()) reset() }
            }
        }
    }

    private fun syncUi() {
        val s = state
        val shown = label(effectiveTones(s), s.open)
        val open = s.open
        service.mainHandler.post {
            val current = service.candidateState.value
            if (current.forkToneLabel != shown || current.forkToneOpen != open)
                service.candidateState.value = current.copy(forkToneLabel = shown, forkToneOpen = open)
        }
    }

    private fun warmTable() {
        if (table != null || !loading.compareAndSet(false, true)) return
        thread(name = "fork-t9-tones", isDaemon = true) {
            try {
                table = HanziPinyin.readTable(service)
                if (effectiveTones().isNotEmpty()) service.updateUI()
            } catch (error: Exception) {
                FileLogger.w(TAG, "读音表加载失败：${error.message}")
                loading.set(false)
            }
        }
    }

    /**
     * 九键候选第一页先筛（ImeSessionController 发布候选前）。没在标调时原样返回。
     * 读音表还没读完时先给空，读完会再刷一次。
     */
    fun filterPage(texts: List<String>, comments: List<String>, input: String): Pair<List<String>, List<String>> {
        if (input.isEmpty() && partialChars() == 0) {
            if (state != State()) reset()
            return texts to comments
        }
        val tones = effectiveTones()
        if (state != State()) syncUi()  // 分段选词后标签只显示剩下的声调
        if (tones.isEmpty()) return texts to comments
        val lookup = table ?: return Pair(emptyList(), emptyList())
        val keep = texts.indices.filter { matches(texts[it], comments.getOrElse(it) { "" }, tones, lookup::lookup) }
        return keep.map { texts[it] } to keep.map { comments.getOrElse(it) { "" } }
    }

    /**
     * 候选刷新后（XimeInputMethodService.refreshExpandedCandidates，主线程）：标着调时由这里在后台往后读、
     * 把筛出的候选交给候选栏和展开页，返回 true（原版的展开页续读不跑）。
     */
    fun onCandidatesRefreshed(): Boolean {
        val current = service.candidateState.value
        if (!isT9()) {
            job?.cancel()
            if (state != State()) reset()
            return false
        }
        if (!current.isComposing) {
            // 上屏或清空了：这一串的声调作废，下一串从头标。
            job?.cancel()
            if (state != State()) reset()
            return false
        }
        if (effectiveTones().isEmpty()) {
            job?.cancel()
            return false
        }
        read(current.engineRevision)
        return true
    }

    /** 标着调时展开页、候选栏续读都交给 [read]。 */
    val filtering: Boolean get() = isT9() && effectiveTones().isNotEmpty()

    /** 声调小键盘开着（ImeKeyRouter 用来收起上游「辅」，两个小键盘不同时开）。 */
    val isOpen: Boolean get() = state.open

    /** 九键上声调归 fork（开着「九键标声调」）：上游不把九键手势出的数字当声调（AuxCodeController.acceptsCommittedText）。 */
    fun ownsTones(): Boolean = isT9() && enabled()

    private fun read(revision: Long) {
        job?.cancel()
        if (revision == 0L) return
        if (rawRevision != revision) { raw.clear(); rawEnded = false; rawRevision = revision }
        job = service.serviceScope.launch {
            // 一次读取里声调不变（点声调会重新开一次）；每批只筛新读到的，筛在按键线程上做。
            val tones = effectiveTones()
            val lookup = table
            if (tones.isEmpty() || lookup == null) return@launch
            val pass = { c: RimeCandidate -> matches(c.text, c.comment, tones, lookup::lookup) }
            val cached = raw.toList()
            val matched = ArrayList(withContext(service.keyProcessingDispatcher) { cached.filter(pass) })
            var shown = -1
            while (true) {
                val done = rawEnded || raw.size >= RAW_LIMIT || matched.size >= ENOUGH
                // 第一页已经筛好显示着：读到更多（或读完）才换，不先清空。
                if (done || matched.size > shown && matched.isNotEmpty()) {
                    if (!publish(revision, matched.toList(), done)) return@launch
                    shown = matched.size
                }
                if (done) return@launch
                val offset = raw.size
                val (batch, hits) = withContext(service.keyProcessingDispatcher) {
                    val read = service.rimeEngine.readCandidateBatch(revision, offset, BATCH)
                    read to read?.filter(pass)
                }
                if (batch == null || hits == null || rawRevision != revision) return@launch
                raw.addAll(batch)
                matched.addAll(hits)
                if (batch.size < BATCH) rawEnded = true
            }
        }
    }

    private fun publish(revision: Long, matched: List<RimeCandidate>, done: Boolean): Boolean {
        val current = service.candidateState.value
        if (current.engineRevision != revision || !current.isComposing) return false
        // 引擎一个候选都没有（分段选完只剩已选的字）时不动，让原版显示。
        if (raw.isEmpty()) return true
        service.candidateState.value = current.copy(
            candidates = matched.map { it.text },
            candidateComments = matched.map { it.comment },
            candidateActions = emptyList(),
            hasNextPage = false,
            expandedCandidates = matched,
            expandedCandidatesLoaded = done,
        )
        return true
    }
}

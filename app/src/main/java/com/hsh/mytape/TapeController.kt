package com.hsh.mytape

import android.content.Context
import android.content.MutableContextWrapper
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 재생기(웹뷰)와 재생 상태를 화면(액티비티)이 아니라 앱 전체에 둔다.
 *
 * 폴드를 열고 닫으면 삼성이 화면을 새로 만들 수 있다. 예전에는 그때 재생기가 같이 지워져
 * 노래가 끊겼다. 이제 화면은 붙었다 떨어질 뿐이고, 재생기·테이프·재생 목록·'듣는 중'은 여기 남는다.
 */
class TapeController private constructor(private val app: Context) {

    /** 화면이 할 일 (마이크·알림 권한, 음성 인식은 화면이 있어야 한다) */
    interface Host {
        fun askMic()
        fun askNotificationPermission()
    }

    companion object {
        @Volatile
        private var instance: TapeController? = null

        fun get(context: Context): TapeController =
            instance ?: synchronized(this) {
                instance ?: TapeController(context.applicationContext).also { instance = it }
            }
    }

    /** 웹뷰가 쓰는 Context — 붙은 화면으로 갈아 끼우고, 화면이 없을 때는 앱으로 둔다 */
    private val webContext = MutableContextWrapper(app)
    val engine = PlayerEngine(webContext)
    private val store = TapeStore(app)
    private val main = Handler(Looper.getMainLooper())

    var state by mutableStateOf(UiState())
    var query by mutableStateOf("")

    private var playQueue: List<Tape> = emptyList()
    private var autoPlayFirst = false
    private var rawPosition = 0L
    private var lastQuery = ""
    private var counterBase = 0L
    private var servicePlaying = false

    /** 사용자가 듣고 싶어 하는지 — 잠깐 멈칫(곡 바뀜·광고·버퍼링·화면 바뀜)해도 true 로 남는다 */
    var wantPlay = false
        private set

    private var host: Host? = null

    init {
        val saved = store.load()
        val last = saved.firstOrNull { it.id == store.lastTapeId() } ?: saved.firstOrNull()
        state = UiState(rack = saved, tape = last)

        engine.onUpdate = { u -> onPlayerUpdate(u) }
        engine.onResults = { list -> onSearchResults(list) }
        engine.onEnded = { playNext() }
        engine.onError = { msg -> state = state.copy(message = msg, searching = false, loading = false) }
        MediaControls.onCommand = { cmd -> main.post { mediaCommand(cmd) } }
    }

    // ------------------------------------------------------------------ 화면 붙이기·떼기

    fun attach(activity: MainActivity) {
        host = activity
        webContext.baseContext = activity
        MediaControls.onCommand = { cmd -> main.post { mediaCommand(cmd) } }
        if (engine.currentTapeId != null) engine.startPolling()
    }

    /** 화면이 사라질 때 — 재생기는 그대로 두고 화면만 뗀다 */
    fun detach(activity: MainActivity, finishing: Boolean) {
        if (host === activity) {
            host = null
            webContext.baseContext = app
        }
        // 정말로 앱을 닫는데 듣고 있지도 않을 때만 재생기를 정리한다
        if (finishing && !wantPlay && !state.playing) {
            engine.release()
        }
    }

    fun onScreenHidden() {
        // 화면을 떠나도 소리는 계속 — 듣는 중이면 상태 확인도 계속해야 다음 곡으로 넘어간다
        if (!wantPlay && !state.playing) engine.stopPolling()
    }

    fun onScreenShown() {
        if (engine.currentTapeId != null) engine.startPolling()
    }

    // ------------------------------------------------------------------ 화면 버튼

    val actions = TapeActions(
        onQuery = { query = it },
        onSearch = { if (query.isNotBlank()) startSearch(query, autoPlayFirst = false) },
        onMic = { host?.askMic() },
        onPick = { tape ->
            val queue = when {
                state.results.any { it.id == tape.id } -> state.results
                state.rack.any { it.id == tape.id } -> state.rack
                else -> listOf(tape)
            }
            playTape(tape, queue)
        },
        onRemove = { tape ->
            val rack = Tapes.remove(state.rack, tape.id)
            store.save(rack)
            state = state.copy(rack = rack)
        },
        onToggle = {
            val tape = state.tape
            when {
                tape == null -> host?.askMic()
                // 아직 아무것도 틀지 않았으면(랙에서 고른 테이프) 여기서 장착한다
                engine.currentTapeId == null -> playTape(tape, state.rack)
                else -> {
                    setWantPlay(!state.playing)
                    engine.toggle()
                }
            }
        },
        onRew = { engine.seekBy(-10) },
        onFf = { engine.seekBy(10) },
        onStop = {
            setWantPlay(false)
            engine.stop()
            counterBase = rawPosition
            state = state.copy(playing = false, positionMs = 0)
        },
        onReset = {
            counterBase = rawPosition
            state = state.copy(positionMs = 0)
        },
        onToggleList = { state = state.copy(listOpen = !state.listOpen) },
    )

    // ------------------------------------------------------------------ 검색

    fun voiceText(text: String) {
        query = text
        startSearch(text, autoPlayFirst = true)
    }

    fun setListening(listening: Boolean) {
        state = state.copy(listening = listening)
    }

    fun showMessage(msg: String) {
        state = state.copy(message = msg, listening = false)
    }

    private fun startSearch(text: String, autoPlayFirst: Boolean) {
        if (text.isBlank()) return
        this.autoPlayFirst = autoPlayFirst
        // Rust 판단 엔진이 시키는 말("틀어줘·재생해줘")을 떼고 검색어만 남긴다
        val refined = Smart.refine(text)
        lastQuery = refined
        state = state.copy(searching = true, message = null, results = emptyList(), listOpen = !autoPlayFirst)
        engine.search(refined)
    }

    private fun onSearchResults(list: List<Tape>) {
        // 후보를 Rust 엔진이 점수 매겨 가장 알맞은 원곡을 맨 앞에 둔다
        val ordered = Smart.reorder(list, lastQuery)
        state = state.copy(searching = false, results = ordered)
        if (autoPlayFirst && ordered.isNotEmpty()) {
            playTape(ordered.first(), ordered)
        } else if (ordered.isEmpty()) {
            state = state.copy(message = "검색 결과가 없어요. 다른 말로 해 보세요", listOpen = true)
        }
    }

    // ------------------------------------------------------------------ 재생

    private fun playTape(tape: Tape, queue: List<Tape>) {
        playQueue = if (queue.isEmpty()) listOf(tape) else queue
        counterBase = 0
        rawPosition = 0
        val rack = Tapes.put(state.rack, tape)
        store.save(rack)
        store.rememberLast(tape.id)
        state = state.copy(
            tape = tape,
            rack = rack,
            playing = true,
            loading = true,
            positionMs = 0,
            durationMs = 0,
            listOpen = false,
            message = null,
        )
        engine.play(tape)
        host?.askNotificationPermission()
        wantPlay = true
        PlaybackService.send(app, tape.title, tape.channel, true)
        servicePlaying = true
    }

    private fun mediaCommand(cmd: String) {
        when (cmd) {
            "play" -> {
                val tape = state.tape
                if (tape != null) {
                    setWantPlay(true)
                    if (engine.currentTapeId == null) playTape(tape, state.rack) else engine.resume()
                } else {
                    host?.askMic()
                }
            }
            "pause" -> {
                setWantPlay(false)
                engine.pause()
            }
        }
    }

    private fun setWantPlay(v: Boolean) {
        wantPlay = v
        syncService()
    }

    /** 알림·잠금은 실제 영상 상태가 아니라 '듣고 싶은지'를 따른다 */
    private fun syncService() {
        if (servicePlaying == wantPlay) return
        servicePlaying = wantPlay
        state.tape?.let { PlaybackService.send(app, it.title, it.channel, wantPlay) }
    }

    private fun playNext() {
        val current = state.tape ?: return
        val next = Tapes.next(playQueue, current.id) ?: return
        if (next.id == current.id) {
            engine.restart()
            return
        }
        playTape(next, playQueue)
    }

    private fun onPlayerUpdate(u: PlayUpdate) {
        rawPosition = u.positionMs
        state = state.copy(
            playing = u.playing,
            loading = !u.hasVideo && state.tape != null,
            positionMs = (u.positionMs - counterBase).coerceAtLeast(0L),
            durationMs = u.durationMs,
        )
        // 유튜브가 스스로 다시 틀었으면(예: 계속 시청 '예') 듣는 중으로 본다
        if (u.playing && !wantPlay) wantPlay = true
        syncService()
    }
}

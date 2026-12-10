package com.hsh.mytape

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * MyTape — 카세트 테이프 모양의 유튜브 오디오 플레이어.
 *
 * 흐름은 하나뿐이다: 검색(마이크/글자) → 테이프 장착 → 재생·제어.
 */
class MainActivity : ComponentActivity() {

    private lateinit var engine: PlayerEngine
    private lateinit var store: TapeStore
    private lateinit var voice: VoiceSearch

    private var state by mutableStateOf(UiState())
    private var query by mutableStateOf("")
    private var playQueue: List<Tape> = emptyList()
    private var autoPlayFirst = false
    private var rawPosition = 0L
    private var lastQuery = ""
    private var counterBase by mutableLongStateOf(0L)
    private var servicePlaying = false
    /** 사용자가 듣고 싶어 하는지 — 잠깐 멈칫(곡 바뀜·광고·버퍼링)해도 true 로 남아 폰·와이파이를 깨워 둔다 */
    private var wantPlay = false
    private var permissionAsked = false

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voice.start() else state = state.copy(listening = false, message = "마이크 권한을 허용해야 말로 검색할 수 있어요")
    }

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val voiceUi = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        if (!text.isNullOrBlank()) {
            query = text
            startSearch(text, autoPlayFirst = true)
        } else {
            state = state.copy(listening = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = TapeStore(this)
        val saved = store.load()
        val last = saved.firstOrNull { it.id == store.lastTapeId() } ?: saved.firstOrNull()
        state = UiState(rack = saved, tape = last)

        engine = PlayerEngine(this)
        engine.onUpdate = { u -> onPlayerUpdate(u) }
        engine.onResults = { list -> onSearchResults(list) }
        engine.onEnded = { playNext() }
        engine.onError = { msg -> state = state.copy(message = msg, searching = false, loading = false) }

        voice = VoiceSearch(
            activity = this,
            onText = { text ->
                query = text
                startSearch(text, autoPlayFirst = true)
            },
            onState = { listening -> state = state.copy(listening = listening) },
            onError = { msg -> state = state.copy(message = msg, listening = false) },
        )

        MediaControls.onCommand = { cmd -> runOnUiThread { mediaCommand(cmd) } }

        setContent {
            MyTapeTheme {
                Box(Modifier.fillMaxSize()) {
                    // 화면 뒤에 숨은 재생기 — 사용자 눈에는 보이지 않지만 페이지는 살아 있다
                    Box(Modifier.size(240.dp, 135.dp).alpha(0.01f).align(Alignment.BottomStart)) {
                        AndroidView(factory = { engine.createPlayerWeb() }, modifier = Modifier.size(240.dp, 135.dp))
                        AndroidView(factory = { engine.createSearchWeb() }, modifier = Modifier.size(240.dp, 135.dp))
                    }
                    MyTapeScreen(state, actions, query)
                }
            }
        }
    }

    private val actions = TapeActions(
        onQuery = { query = it },
        onSearch = { if (query.isNotBlank()) startSearch(query, autoPlayFirst = false) },
        onMic = { askMic() },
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
                tape == null -> askMic()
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
        onReset = { counterBase = rawPosition },
        onToggleList = { state = state.copy(listOpen = !state.listOpen) },
    )

    // ------------------------------------------------------------------ 검색

    private fun askMic() {
        val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (voice.available) {
            voice.start()
        } else {
            try {
                voiceUi.launch(voice.fallbackIntent())
            } catch (e: Exception) {
                state = state.copy(message = "이 폰에는 음성 인식기가 없어요. 글로 검색해 주세요")
            }
        }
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
            results = state.results,
            playing = true,
            loading = true,
            positionMs = 0,
            durationMs = 0,
            listOpen = false,
            message = null,
        )
        engine.play(tape)
        askNotificationPermission()
        wantPlay = true
        PlaybackService.send(this, tape.title, tape.channel, true)
        servicePlaying = true
    }

    private fun mediaCommand(cmd: String) {
        when (cmd) {
            "play" -> if (state.tape != null) {
                setWantPlay(true)
                if (engine.currentTapeId == null) playTape(state.tape!!, state.rack) else engine.resume()
            } else {
                voice.start()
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
        state.tape?.let { PlaybackService.send(this, it.title, it.channel, wantPlay) }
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

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33 || permissionAsked) return
        permissionAsked = true
        if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch("android.permission.POST_NOTIFICATIONS")
        }
    }

    // ------------------------------------------------------------------ 생명주기

    override fun onResume() {
        super.onResume()
        if (engine.currentTapeId != null) engine.startPolling()
        MediaControls.onCommand = { cmd -> runOnUiThread { mediaCommand(cmd) } }
    }

    override fun onPause() {
        super.onPause()
        // 화면을 떠나도 소리는 계속 — 재생 중이면 상태 확인도 계속해야
        // 곡이 끝났을 때 다음 테이프로 넘어가고 알림창 재생/일시정지가 맞는다
        if (!wantPlay && !state.playing) engine.stopPolling()
        voice.stop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) engine.startPolling()
    }

    override fun onDestroy() {
        MediaControls.onCommand = null
        voice.destroy()
        engine.release()
        super.onDestroy()
    }
}

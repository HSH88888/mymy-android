package com.hsh.mytape

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * 사진 데크 — 사용자가 고른 카세트 플레이어 사진(res/drawable-nodpi/deck_base.jpg, 941×1672)을
 * 그대로 화면으로 쓰고, 그 위에 움직이는 것만 얹는다:
 *   라벨의 곡 제목(손글씨) · 도는 두 릴 · 카운터 숫자 · 버튼(눌림·주황 불빛) · 검색창 · 마이크.
 *
 * 좌표는 모두 사진 픽셀(가로 941) 기준이다. 사진에서 미리 지운 것:
 *   "MIDNIGHT DRIVE" 제목, 카운터 숫자, "Search music…" 글자, PLAY 의 주황 불빛(회색으로),
 *   PLAY 위 주황 줄. 오른쪽 아래 글자는 "MADE IN HSH".
 */

private const val PHOTO_W = 941f
private const val PHOTO_H = 1672f

/** 사진의 가로 띠 — 펼친 세로 화면에서는 띠별로 나눠 쌓는다 */
private class Band(val top: Float, val bottom: Float) {
    val height get() = bottom - top
}

private val FULL = Band(0f, PHOTO_H)
private val SEARCH = Band(24f, 268f)   // 맨 위 BACKGROUND·FULL SCREEN 건반 포함
private val DECK = Band(290f, 1142f)
private val KEYS = Band(1168f, 1482f)

/** 사진 속 물건들의 자리 (x, y, 폭, 높이) */
private class Spot(val x: Float, val y: Float, val w: Float, val h: Float)

private val TITLE = Spot(318f, 452f, 336f, 50f)
private val SEARCH_PILL = Spot(56f, 146f, 724f, 98f)   // 돋보기~마이크 앞까지 — 어디를 눌러도 자판이 열린다
private val SEARCH_TEXT = Spot(168f, 150f, 562f, 90f)
private val SEARCH_ICON = Spot(78f, 150f, 82f, 90f)
private val CLEAR_X = Spot(732f, 168f, 50f, 56f)
private val MIC = Spot(782f, 146f, 76f, 98f)
// RESET 자리 → REPEAT · SHUFFLE 버튼 (글자까지 누르는 자리), 버튼 가운데 LED
// 카운터 줄: 원래 RESET 자리에 REPEAT 하나 (버튼+글자를 누르는 자리), 버튼 가운데 LED
private val REPEAT_BTN = Spot(672f, 1036f, 140f, 60f)
private val REPEAT_LED = Offset(701f, 1062f)
private val COUNTER_LABEL = Spot(100f, 1036f, 170f, 60f)
// 맨 위 건반 3개 — 같은 크기, 양쪽 여백 같게
private val KEY_BG = Spot(55f, 38f, 262f, 76f)
private val KEY_FS = Spot(339f, 38f, 262f, 76f)
private val KEY_SH = Spot(623f, 38f, 262f, 76f)
private val MADE_IN = Spot(736f, 1566f, 170f, 56f)
private val COUNTER_WINDOW = Spot(340f, 1032f, 262f, 72f)
private val LED = Offset(135f, 1066f)
private val COUNTER_CELLS = listOf(349f to 397f, 404f to 452f, 483f to 532f, 537f to 586f)
private const val COUNTER_TOP = 1040f
private const val COUNTER_BOTTOM = 1097f
private val REELS = listOf(Offset(312.5f, 660f) to 0.42f, Offset(627.5f, 660f) to 0.55f) // 중심, 초당 바퀴
private const val REEL_R = 58f

private enum class KeyId { REW, PLAY, PAUSE, STOP, FF }

private class KeySpot(val id: KeyId, val key: Spot, val lit: Spot)

private val KEY_SPOTS = listOf(
    KeySpot(KeyId.REW, Spot(55f, 1232f, 160f, 210f), Spot(75f, 1299f, 104f, 71f)),     // PREV ⏮
    KeySpot(KeyId.PLAY, Spot(228f, 1232f, 162f, 210f), Spot(278f, 1296f, 73f, 75f)),
    KeySpot(KeyId.PAUSE, Spot(400f, 1232f, 160f, 210f), Spot(448f, 1297f, 70f, 73f)),
    KeySpot(KeyId.STOP, Spot(572f, 1232f, 156f, 210f), Spot(616f, 1299f, 69f, 70f)),
    KeySpot(KeyId.FF, Spot(740f, 1232f, 148f, 210f), Spot(772f, 1299f, 101f, 71f)),    // NEXT ⏭
)

/** 사진 그림들 — 한 번만 읽는다 */
private class DeckImages(
    val base: ImageBitmap,
    val metal: ImageBitmap,
    val reels: List<ImageBitmap>,
    val lit: Map<KeyId, ImageBitmap>,
)

@Composable
private fun rememberDeckImages(): DeckImages {
    val base = ImageBitmap.imageResource(R.drawable.deck_base)
    val metal = ImageBitmap.imageResource(R.drawable.metal_tile)
    val reelL = ImageBitmap.imageResource(R.drawable.reel_l)
    val reelR = ImageBitmap.imageResource(R.drawable.reel_r)
    val rew = ImageBitmap.imageResource(R.drawable.lit_rew)
    val play = ImageBitmap.imageResource(R.drawable.lit_play)
    val pause = ImageBitmap.imageResource(R.drawable.lit_pause)
    val stop = ImageBitmap.imageResource(R.drawable.lit_stop)
    val ff = ImageBitmap.imageResource(R.drawable.lit_ff)
    return remember(base) {
        DeckImages(
            base, metal, listOf(reelL, reelR),
            mapOf(KeyId.REW to rew, KeyId.PLAY to play, KeyId.PAUSE to pause, KeyId.STOP to stop, KeyId.FF to ff),
        )
    }
}

/** 사진과 같은 브러시드 메탈로 빈 곳을 채운다 — 사진 맨 위 결을 화면 폭에 맞춰 늘이고, 위아래로 뒤집어 가며 잇는다 */
private fun Modifier.photoMetal(images: DeckImages): Modifier = this
    .background(Color(0xFF151619))
    .drawBehind {
        val img = images.metal
        val w = size.width
        val h = img.height * w / img.width
        var y = 0f
        var flip = false
        while (y < size.height) {
            withTransform({ if (flip) scale(1f, -1f, pivot = Offset(w / 2, y + h / 2)) }) {
                drawImage(
                    img,
                    dstOffset = IntOffset(0, y.roundToInt()),
                    dstSize = IntSize(w.roundToInt(), h.roundToInt() + 1),
                    filterQuality = FilterQuality.High,
                )
            }
            y += h
            flip = !flip
        }
    }

// ------------------------------------------------------------------ 화면 배치

/**
 * 세 가지 배치:
 *  · 접은 화면(폭 < 560dp) — 사진 한 장 + 아래에서 끌어 올리는 랙
 *  · 펼친 세로 — 위는 테이프(검색+데크), 아래는 버튼, 폭을 크게 + 아래에서 끌어 올리는 랙
 *  · 펼친 가로 — 왼쪽 사진, 오른쪽 랙
 */
@Composable
fun PhotoTapeScreen(state: UiState, actions: TapeActions, query: String, live: Boolean) {
    val images = rememberDeckImages()
    val spin = rememberSpin(state.playing && live)
    BoxWithConstraints(Modifier.fillMaxSize().photoMetal(images)) {
        // 화면 비율에 맞는 배치는 Rust 판단 엔진이 고른다 (사진 한 장 / 띠 쌓기 / 오른쪽 랙 …)
        val plan = remember(maxWidth, maxHeight) { Brain.layout(maxWidth.value, maxHeight.value) }
        val bands = plan.bands.map { Band(it.first, it.second) }
        val units = bands.sumOf { it.height.toDouble() }.toFloat()
        if (plan.side) {
            Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxHeight().width(plan.photoW.dp), contentAlignment = Alignment.Center) {
                    val w = min(maxWidth.value, maxHeight.value * PHOTO_W / units).dp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        bands.forEach { PhotoBand(it, w, images, state, actions, query, spin) }
                    }
                }
                Column(Modifier.fillMaxHeight().weight(1f)) {
                    RackPanel(state, actions, Modifier.weight(1f))
                    MessageLine(state, actions)
                }
            }
        } else {
            val peek = 54.dp
            Column(Modifier.fillMaxSize()) {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp, vertical = 0.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val w = min(min(maxWidth.value, plan.photoW + 1f), maxHeight.value * PHOTO_W / units).dp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        bands.forEach { PhotoBand(it, w, images, state, actions, query, spin) }
                    }
                }
                MessageLine(state, actions)
                Spacer(Modifier.height(peek))
            }
            BottomRack(state, actions, peek, images)
        }
        LogOverlay(state, actions)
    }
}

@Composable
private fun MessageLine(state: UiState, actions: TapeActions) {
    val msg = state.message ?: return
    // 안내 글은 4초 뒤 저절로 사라진다
    LaunchedEffect(msg) {
        kotlinx.coroutines.delay(4000)
        actions.onClearMessage()
    }
    Text(
        msg,
        color = Palette.amber,
        fontSize = 12.sp,
        maxLines = 2,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

/** 재생 중 릴 각도 (초 단위 시간) */
private class Spin { var seconds by mutableFloatStateOf(0f) }

@Composable
private fun rememberSpin(running: Boolean): Spin {
    val spin = remember { Spin() }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) spin.seconds += ((now - last) / 1_000_000_000.0).toFloat()
                last = now
            }
        }
    }
    return spin
}

// ------------------------------------------------------------------ 사진 띠 하나

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoBand(
    band: Band,
    width: Dp,
    images: DeckImages,
    state: UiState,
    actions: TapeActions,
    query: String,
    spin: Spin,
) {
    val density = LocalDensity.current
    val pxPerUnit = with(density) { width.toPx() } / PHOTO_W
    val height = with(density) { (band.height * pxPerUnit).toDp() }

    fun inBand(s: Spot) = s.y >= band.top && s.y + s.h <= band.bottom
    fun Modifier.at(s: Spot): Modifier = this
        .offset { IntOffset((s.x * pxPerUnit).roundToInt(), ((s.y - band.top) * pxPerUnit).roundToInt()) }
        .size(with(density) { (s.w * pxPerUnit).toDp() }, with(density) { (s.h * pxPerUnit).toDp() })
    fun units(u: Float) = with(density) { (u * pxPerUnit).toSp() }

    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun openKeyboard() {
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    fun submit() {
        actions.onSearch()
        // 자판을 닫아야 아래에서 올라오는 검색 결과가 가려지지 않는다
        keyboard?.hide()
        focusManager.clearFocus()
    }

    Box(Modifier.width(width).height(height)) {
        // 바탕 사진 + 릴 + LED
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / PHOTO_W
            drawImage(
                images.base,
                srcOffset = IntOffset(0, band.top.roundToInt()),
                srcSize = IntSize(PHOTO_W.toInt(), band.height.roundToInt()),
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High,
            )
            if (REELS[0].first.y in band.top..band.bottom) {
                REELS.forEachIndexed { i, (c, rps) ->
                    val img = images.reels[i]
                    val center = Offset(c.x * s, (c.y - band.top) * s)
                    val r = REEL_R * s
                    rotate(spin.seconds * rps * 360f, pivot = center) {
                        drawImage(
                            img,
                            dstOffset = IntOffset((center.x - r).roundToInt(), (center.y - r).roundToInt()),
                            dstSize = IntSize((2 * r).roundToInt(), (2 * r).roundToInt()),
                            filterQuality = FilterQuality.High,
                        )
                    }
                }
            }
            if (LED.y in band.top..band.bottom && !state.playing) {
                // 멈춰 있으면 카운터 옆 불을 끈다
                drawCircle(Color(0xFF1A1714).copy(alpha = 0.78f), radius = 11f * s, center = Offset(LED.x * s, (LED.y - band.top) * s))
            }
        }

        // 라벨 제목 (손글씨)
        if (inBand(TITLE)) {
            val title = when {
                state.tape != null -> state.tape.title
                state.searching -> "찾는 중…"
                else -> "MY TAPE"
            }
            val size = when {
                title.length <= 14 -> 48f
                title.length <= 22 -> 42f
                else -> 36f
            }
            Box(Modifier.at(TITLE), contentAlignment = Alignment.BottomCenter) {
                Text(
                    shortTitle(title, 60),
                    color = Color(0xFF2A241D),
                    fontFamily = Palette.hand,
                    fontSize = units(size),
                    lineHeight = units(size),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = with(density) { (4 * pxPerUnit).toDp() }),
                )
            }
        }

        // 검색창
        if (inBand(SEARCH_TEXT)) {
            // 검색창 전체(글자 줄 바깥 여백 포함)를 누르면 자판이 열린다
            Box(Modifier.at(SEARCH_PILL).tap { openKeyboard() })
            Box(Modifier.at(SEARCH_TEXT), contentAlignment = Alignment.CenterStart) {
                BasicTextField(
                    value = query,
                    onValueChange = actions.onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Palette.text, fontSize = units(30f)),
                    cursorBrush = SolidColor(Palette.amber),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxSize().focusRequester(focus),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    when {
                                        state.listening -> "듣고 있어요…"
                                        state.searching -> "찾는 중…"
                                        else -> "Search music…"
                                    },
                                    color = if (state.listening) Palette.amber else Color(0xFF77736D),
                                    fontSize = units(30f),
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            // 돋보기: 비어 있으면 자판 열기, 글자가 있으면 검색
            Box(Modifier.at(SEARCH_ICON).tap { if (query.isBlank()) openKeyboard() else submit() })
            if (query.isNotEmpty()) {
                Box(Modifier.at(CLEAR_X).tap { actions.onQuery("") }, contentAlignment = Alignment.Center) {
                    Text("✕", color = Color(0xFF8A857D), fontSize = units(24f))
                }
            }
            Box(
                Modifier.at(MIC).drawBehind {
                    // 듣는 중 — 마이크에 주황 불 (다시 누르면 멈춤)
                    if (state.listening) {
                        val r = size.minDimension * 0.62f
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Palette.amber.copy(alpha = 0.75f), Palette.amber.copy(alpha = 0.25f), Color.Transparent),
                                center = center, radius = r,
                            ),
                            radius = r,
                        )
                        drawCircle(Palette.amberHot, radius = r * 0.62f, style = Stroke(2.2f * pxPerUnit))
                    }
                }.tap { actions.onMic() },
            )
        }

        // 카운터 숫자 + RESET
        if (COUNTER_TOP >= band.top && COUNTER_BOTTOM <= band.bottom) {
            val text = Tapes.counter(state.positionMs).replace(":", "")
            COUNTER_CELLS.forEachIndexed { i, (x0, x1) ->
                val cell = Spot(x0, COUNTER_TOP, x1 - x0, COUNTER_BOTTOM - COUNTER_TOP)
                Box(Modifier.at(cell), contentAlignment = Alignment.Center) {
                    Text(
                        text.getOrNull(i)?.toString() ?: "0",
                        color = Color(0xFFDAD8D2),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = units(52f),
                        lineHeight = units(52f),
                        modifier = Modifier.graphicsLayer(scaleX = 0.86f),
                    )
                    // 숫자 드럼의 가운데 이음매
                    Canvas(Modifier.fillMaxSize()) {
                        val y = size.height * 0.48f
                        drawLine(Color.Black.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 1.6f * pxPerUnit)
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.35f), 0.25f to Color.Transparent,
                                0.75f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.40f),
                            ),
                        )
                    }
                }
            }
            LedButton(Modifier.at(REPEAT_BTN), REPEAT_LED, REPEAT_BTN, state.repeatOne, pxPerUnit) { actions.onRepeat() }
        }

        // 맨 위 건반 2개 — [LED] [기호] [글자]
        TopKey(Modifier.at(KEY_BG), inBand(KEY_BG), 0, "BACKGROUND", state.bgPlay, pxPerUnit, { units(it) }) { actions.onBackground() }
        TopKey(Modifier.at(KEY_FS), inBand(KEY_FS), 1, "FULL SCREEN", state.fullScreen, pxPerUnit, { units(it) }) { actions.onFullScreen() }
        TopKey(Modifier.at(KEY_SH), inBand(KEY_SH), 2, "SHUFFLE", state.shuffle, pxPerUnit, { units(it) }) { actions.onShuffle() }

        // 카운터 숫자 창을 길게 누르면 카운터 0 (예전 RESET)
        if (inBand(COUNTER_WINDOW)) {
            Box(Modifier.at(COUNTER_WINDOW).pointerInput(Unit) { detectTapGestures(onLongPress = { actions.onReset() }) })
        }
        // MADE IN HSH · COUNTER 글자를 길게 누르면 끊김 기록
        listOf(MADE_IN, COUNTER_LABEL).filter { inBand(it) }.forEach { spot ->
            Box(Modifier.at(spot).pointerInput(Unit) { detectTapGestures(onLongPress = { actions.onShowLog() }) })
        }

        // 버튼 5개
        KEY_SPOTS.filter { inBand(it.key) }.forEach { k ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val on = when (k.id) {
                KeyId.PLAY -> state.playing
                KeyId.PAUSE -> state.tape != null && !state.playing && state.positionMs > 0
                else -> false
            }
            val lit = on || pressed
            // 주황 불빛 (글자 위 줄 + 버튼 기호)
            Box(
                Modifier.at(Spot(k.key.x, k.key.y - 8f, k.key.w, 10f)).drawBehind {
                    if (lit) {
                        val cx = size.width / 2
                        val half = 26f * pxPerUnit
                        drawLine(
                            Palette.amberDeep.copy(alpha = 0.55f), Offset(cx - half, size.height * 0.4f),
                            Offset(cx + half, size.height * 0.4f), 9f * pxPerUnit, StrokeCap.Round,
                        )
                        drawLine(
                            Palette.amberHot, Offset(cx - half, size.height * 0.4f),
                            Offset(cx + half, size.height * 0.4f), 4f * pxPerUnit, StrokeCap.Round,
                        )
                    }
                },
            )
            Box(
                Modifier
                    .at(k.key)
                    .graphicsLayer {
                        // 누르면 살짝 들어간다
                        translationY = if (pressed) 4f * pxPerUnit else 0f
                    }
                    .drawBehind {
                        if (pressed) {
                            drawRoundRect(Color.Black.copy(alpha = 0.30f), cornerRadius = CornerRadius(12f * pxPerUnit))
                        }
                        if (lit) {
                            val g = images.lit.getValue(k.id)
                            drawImage(
                                g,
                                dstOffset = IntOffset(
                                    ((k.lit.x - k.key.x) * pxPerUnit).roundToInt(),
                                    ((k.lit.y - k.key.y) * pxPerUnit).roundToInt(),
                                ),
                                dstSize = IntSize((k.lit.w * pxPerUnit).roundToInt(), (k.lit.h * pxPerUnit).roundToInt()),
                                filterQuality = FilterQuality.High,
                            )
                        }
                    }
                    .combinedClickable(
                        interactionSource = source,
                        indication = null,
                        // 길게 누르면 10초 되감기·빨리감기
                        onLongClick = when (k.id) {
                            KeyId.REW -> actions.onRew
                            KeyId.FF -> actions.onFf
                            else -> null
                        },
                    ) {
                        when (k.id) {
                            KeyId.REW -> actions.onPrev()
                            KeyId.PLAY -> if (!state.playing) actions.onToggle()
                            KeyId.PAUSE -> if (state.playing) actions.onToggle()
                            KeyId.STOP -> actions.onStop()
                            KeyId.FF -> actions.onNext()
                        }
                    },
            )
        }
    }
}

/**
 * 맨 위 작은 건반 — [LED] [기호] [글자]. 세 건반 모두 LED·기호는 같은 자리,
 * 글자는 같은 폭에 고르게 펼친다(짧은 SHUFFLE 는 글자 사이가 넓어진다). 켜지면 셋 다 주황.
 */
@Composable
private fun TopKey(
    modifier: Modifier,
    show: Boolean,
    kind: Int,
    label: String,
    lit: Boolean,
    pxPerUnit: Float,
    @Suppress("UNUSED_PARAMETER") units: (Float) -> androidx.compose.ui.unit.TextUnit,
    onTap: () -> Unit,
) {
    if (!show) return
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL)
        }
    }
    Box(
        modifier
            .graphicsLayer { translationY = if (pressed) 3f * pxPerUnit else 0f }
            .drawBehind {
                if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.30f), cornerRadius = CornerRadius(10f * pxPerUnit))
            }
            .clickable(interactionSource = source, indication = null) { onTap() },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = pxPerUnit
            val cy = size.height / 2f
            // LED — 왼쪽 같은 자리
            val led = Offset(26f * s, cy)
            if (lit) {
                drawCircle(
                    Brush.radialGradient(listOf(Palette.amber.copy(alpha = 0.55f), Color.Transparent), center = led, radius = 20f * s),
                    radius = 20f * s, center = led,
                )
            }
            drawRoundRect(Color(0xFF0A0A0A), topLeft = Offset(led.x - 8f * s, led.y - 8f * s), size = Size(16f * s, 16f * s), cornerRadius = CornerRadius(3f * s))
            drawRoundRect(
                if (lit) Color(0xFFFFAA46) else Color(0xFF46281A),
                topLeft = Offset(led.x - 6f * s, led.y - 6f * s), size = Size(12f * s, 12f * s), cornerRadius = CornerRadius(2f * s),
            )
            if (lit) {
                drawRoundRect(Color(0xFFFFE1AA), topLeft = Offset(led.x - 3f * s, led.y - 4f * s), size = Size(5f * s, 3f * s), cornerRadius = CornerRadius(1f * s))
            }
            // 기호 — 같은 자리
            val col = if (lit) Palette.amber else Color(0xFFCDC8BE)
            val cx = 64f * s
            val w = 3f * s
            when (kind) {
                0 -> {
                    val p = Path().apply {
                        moveTo(cx - 11f * s, cy - 10f * s); lineTo(cx + 11f * s, cy - 10f * s); lineTo(cx, cy + 3.5f * s); close()
                    }
                    drawPath(p, col)
                    drawRect(col, topLeft = Offset(cx - 12f * s, cy + 7f * s), size = Size(24f * s, 3.5f * s))
                }
                1 -> {
                    val a = 12f * s
                    val b = 9.5f * s
                    val l = 7f * s
                    for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
                        val x = cx + sx * a
                        val y = cy + sy * b
                        drawLine(col, Offset(x, y), Offset(x - sx * l, y), w)
                        drawLine(col, Offset(x, y), Offset(x, y - sy * l), w)
                    }
                }
                else -> {
                    // 섞기(⤨) — 엇갈린 두 줄과 화살촉
                    fun seg(x1: Float, y1: Float, x2: Float, y2: Float) =
                        drawLine(col, Offset(cx + x1 * s, cy + y1 * s), Offset(cx + x2 * s, cy + y2 * s), w)
                    seg(-13f, -8f, -4f, -8f); seg(-4f, -8f, 6f, 8f); seg(6f, 8f, 10f, 8f)
                    seg(-13f, 8f, -4f, 8f); seg(-4f, 8f, 6f, -8f); seg(6f, -8f, 10f, -8f)
                    fun head(y: Float) = drawPath(
                        Path().apply {
                            moveTo(cx + 9f * s, cy + (y - 5f) * s); lineTo(cx + 15f * s, cy + y * s); lineTo(cx + 9f * s, cy + (y + 5f) * s); close()
                        },
                        col,
                    )
                    head(-8f); head(8f)
                }
            }
            // 글자 — 92 ~ (폭-20) 칸에 고르게 펼친다
            paint.textSize = 16f * s
            paint.color = (if (lit) Color(0xFFE1AA5F) else Color(0xFFBEB8AE)).toArgb()
            val left = 92f * s
            val right = size.width - 20f * s
            val widths = label.map { paint.measureText(it.toString()) }
            val gap = if (label.length > 1) ((right - left) - widths.sum()) / (label.length - 1) else 0f
            val fm = paint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) / 2f
            var x = left
            label.forEachIndexed { i, ch ->
                drawContext.canvas.nativeCanvas.drawText(ch.toString(), x, baseline, paint)
                x += widths[i] + gap
            }
        }
    }
}

/** 끊김 기록 창 — 최근 기록을 그대로 보여 준다 (화면을 찍어 보내면 원인을 찾을 수 있다) */
@Composable
private fun LogOverlay(state: UiState, actions: TapeActions) {
    if (!state.logOpen) return
    BackHandler { actions.onHideLog() }
    val scroll = rememberScrollState()
    LaunchedEffect(state.logLines.size) { scroll.scrollTo(scroll.maxValue) }
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xF00B0B0C))
            .padding(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("끊김 기록 · 최근 ${state.logLines.size}줄", color = Palette.amber, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(
                "닫기",
                color = Palette.text,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF2A2B2F))
                    .clickable { actions.onHideLog() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text("끊겼을 때 이 화면을 찍어 보내 주세요", color = Palette.textFaint, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
            if (state.logLines.isEmpty()) {
                Text("아직 기록이 없어요", color = Palette.textDim, fontSize = 12.sp)
            }
            state.logLines.forEach { line ->
                Text(
                    line,
                    color = if (line.contains("멈춤") || line.contains("무시") || line.contains("새로") || line.contains("렌더러") || line.contains("못"))
                        Color(0xFFFFB866) else Color(0xFFD6D2C8),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun Modifier.tap(onTap: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTap() }

/** 카운터 줄의 작은 버튼(REPEAT·SHUFFLE) — 가운데 LED, 누르면 살짝 어둡게 */
@Composable
private fun LedButton(modifier: Modifier, led: Offset, spot: Spot, lit: Boolean, pxPerUnit: Float, onTap: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .drawBehind {
                val s = pxPerUnit
                val c = Offset((led.x - spot.x) * s, (led.y - spot.y) * s)
                if (pressed) {
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(c.x - 22f * s, c.y - 19f * s), size = Size(44f * s, 40f * s),
                        cornerRadius = CornerRadius(6f * s),
                    )
                }
                if (lit) {
                    drawCircle(
                        Brush.radialGradient(listOf(Palette.amber.copy(alpha = 0.6f), Color.Transparent), center = c, radius = 18f * s),
                        radius = 18f * s, center = c,
                    )
                }
                drawRoundRect(Color(0xFF0A0A0A), topLeft = Offset(c.x - 7f * s, c.y - 7f * s), size = Size(14f * s, 14f * s), cornerRadius = CornerRadius(3f * s))
                drawRoundRect(
                    if (lit) Color(0xFFFFAA46) else Color(0xFF46281A),
                    topLeft = Offset(c.x - 5f * s, c.y - 5f * s), size = Size(10f * s, 10f * s), cornerRadius = CornerRadius(2f * s),
                )
                if (lit) {
                    drawRoundRect(Color(0xFFFFE1AA), topLeft = Offset(c.x - 2.5f * s, c.y - 3.5f * s), size = Size(4f * s, 2.5f * s), cornerRadius = CornerRadius(1f * s))
                }
            }
            .clickable(interactionSource = source, indication = null) { onTap() },
    )
}

/** 사진 속 작은 버튼(RESET) — 누르면 어둡게 */
@Composable
private fun PressKey(modifier: Modifier, radiusUnits: Float, pxPerUnit: Float, onTap: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .drawBehind {
                if (pressed) drawRoundRect(Color.Black.copy(alpha = 0.4f), cornerRadius = CornerRadius(radiusUnits * pxPerUnit))
            }
            .clickable(interactionSource = source, indication = null) { onTap() },
    )
}

/** 랙 머리의 금속 판 — 카세트 바탕과 같은 브러시드 금속 + 안쪽 홈 테두리 + 양쪽 나사 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.metalPlate(images: DeckImages) {
    val img = images.metal
    val w = size.width
    val th = img.height * w / img.width
    var y = 0f
    var flip = false
    while (y < size.height) {
        withTransform({ if (flip) scale(1f, -1f, pivot = Offset(w / 2, y + th / 2)) }) {
            drawImage(img, dstOffset = IntOffset(0, y.roundToInt()), dstSize = IntSize(w.roundToInt(), th.roundToInt() + 1), filterQuality = FilterQuality.High)
        }
        y += th
        flip = !flip
    }
    drawRect(Color.Black.copy(alpha = 0.15f))
    // 윗모서리 빛
    drawLine(Color(0xFF78736C), Offset(0f, 0.5f), Offset(w, 0.5f), 1.dp.toPx())
    // 안쪽 홈 테두리 (위아래 여백 같게)
    val inset = 6.dp.toPx()
    val side = 4.dp.toPx()
    drawRoundRect(
        Color(0xFF0A0A0A), topLeft = Offset(side, inset), size = Size(w - 2 * side, size.height - 2 * inset),
        cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()),
    )
    drawRoundRect(
        Color(0xFF5F5C56), topLeft = Offset(side + 1.5.dp.toPx(), inset + 1.5.dp.toPx()),
        size = Size(w - 2 * side - 3.dp.toPx(), size.height - 2 * inset - 3.dp.toPx()),
        cornerRadius = CornerRadius(7.dp.toPx()), style = Stroke(1.dp.toPx()),
    )
    // 양쪽 나사
    val cy = size.height / 2
    val r = 6.dp.toPx()
    for (sx in listOf(16.dp.toPx(), w - 16.dp.toPx())) {
        val c = Offset(sx, cy)
        drawCircle(Color(0xFF28282A), radius = r, center = c)
        drawCircle(Color(0xFF6E6C68), radius = r, center = c, style = Stroke(1.dp.toPx()))
        val k = r * 0.66f
        drawLine(Color(0xFF0F0F0F), Offset(c.x - k, c.y), Offset(c.x + k, c.y), 2.dp.toPx())
        drawLine(Color(0xFF0F0F0F), Offset(c.x, c.y - k), Offset(c.x, c.y + k), 2.dp.toPx())
    }
}

// ------------------------------------------------------------------ 아래에서 올리는 랙

/**
 * 접은 화면·펼친 세로 화면의 랙. 닫혀 있을 때는 손잡이(46dp)만 아래에 보이고,
 * 위로 밀거나 누르면 올라오고, 아래로 내리거나 바깥·뒤로가기를 누르면 들어간다.
 */
@Composable
private fun BottomRack(state: UiState, actions: TapeActions, peek: Dp, images: DeckImages) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val sheetH = maxHeight * 0.8f
        val travel = with(density) { (sheetH - peek).toPx() }
        val offset = remember { Animatable(if (state.listOpen) 0f else travel) }
        val scope = rememberCoroutineScope()

        LaunchedEffect(state.listOpen, travel) {
            offset.animateTo(if (state.listOpen) 0f else travel, tween(280))
        }
        BackHandler(enabled = state.listOpen) { actions.onToggleList() }

        val open = 1f - (offset.value / travel).coerceIn(0f, 1f)
        if (open > 0.01f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f * open))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        if (state.listOpen) actions.onToggleList()
                    },
            )
        }

        val drag = rememberDraggableState { d ->
            scope.launch { offset.snapTo((offset.value + d).coerceIn(0f, travel)) }
        }
        fun settle(velocity: Float) {
            val wantOpen = if (abs(velocity) > 900f) velocity < 0f else offset.value < travel / 2f
            if (wantOpen != state.listOpen) {
                actions.onToggleList()
            } else {
                scope.launch { offset.animateTo(if (wantOpen) 0f else travel, tween(220)) }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetH)
                .offset { IntOffset(0, offset.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF26231F), Color(0xFF15120E)))),
        ) {
            // 금속 판 (손잡이 대신) — 판 전체를 밀어 올리고 내리거나 눌러서 열고 닫는다
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(peek)
                    .drawBehind { metalPlate(images) }
                    .draggable(drag, Orientation.Vertical, onDragStopped = { v -> settle(v) })
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        actions.onToggleList()
                    },
                contentAlignment = Alignment.Center,
            ) {
                // "▼ 내 테이프 · 44 [전체] [A] [B]…" — 판 가운데 (위아래 여백 같게)
                RackTabs(state, actions, arrow = if (state.listOpen) "▼" else "▲", onTitle = { actions.onToggleList() })
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Palette.amberDeep.copy(alpha = 0.5f), Color.Transparent))),
            )
            RackPanel(state, actions, Modifier.weight(1f).padding(8.dp), showTabs = false)
        }
    }
}

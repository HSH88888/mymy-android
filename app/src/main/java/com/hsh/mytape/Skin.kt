package com.hsh.mytape

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 스킨 — 데크 그림 한 벌 + 앱이 그리는 불빛·글자 색.
 * BACKGROUND 건반을 3초 넘게 누르면 고르는 창이 뜬다 (숨은 기능).
 * 그림은 고른 스킨 것만 읽는다 (다른 스킨 그림은 메모리에 올리지 않는다).
 */
class Skin(
    val id: String,
    val name: String,
    val sub: String,
    val thumb: Int,
    // 그림
    val deck: Int,
    val topTall: Int,
    val metal: Int,
    val metalEven: Int,
    val hubL: Int,
    val hubR: Int,
    val lit: List<Int>,          // REW, PLAY, PAUSE, STOP, FF
    // 불빛 (LED · 건반 아이콘 · 눌린 버튼 줄)
    val ledOn: Color,
    val ledOff: Color,
    val ledShine: Color,
    val glow: Color,
    val glowDeep: Color,
    val iconOn: Color,
    val iconOff: Color,
    /** 카운터 옆 불을 끌 때 덮는 색 (불 둘레 데크 색) */
    val ledCover: Color,
    // 글자
    val titleInk: Color,
    val searchText: Color,
    val searchHint: Color,
    /** 아래 랙 판 위 글자 (내 테이프 · 9) */
    val rackLabel: Color,
)

object Skins {
    private val classicLit = listOf(R.drawable.lit_rew, R.drawable.lit_play, R.drawable.lit_pause, R.drawable.lit_stop, R.drawable.lit_ff)
    private fun lit(s: String) = when (s) {
        "core" -> listOf(R.drawable.lit_rew_core, R.drawable.lit_play_core, R.drawable.lit_pause_core, R.drawable.lit_stop_core, R.drawable.lit_ff_core)
        "sunset" -> listOf(R.drawable.lit_rew_sunset, R.drawable.lit_play_sunset, R.drawable.lit_pause_sunset, R.drawable.lit_stop_sunset, R.drawable.lit_ff_sunset)
        else -> listOf(R.drawable.lit_rew_manga, R.drawable.lit_play_manga, R.drawable.lit_pause_manga, R.drawable.lit_stop_manga, R.drawable.lit_ff_manga)
    }

    private val AMBER = Color(0xFFFFAA46)
    private val PINK = Color(0xFFFF28AA)
    private val CYAN = Color(0xFF00F0FF)
    private val RED = Color(0xFFF01E28)
    private val YELLOW = Color(0xFFFCEE0A)

    val CLASSIC = Skin(
        "classic", "CLASSIC", "기본", R.drawable.skin_thumb_classic,
        R.drawable.deck_base, R.drawable.top_tall, R.drawable.metal_tile, R.drawable.metal_even,
        R.drawable.hub_l, R.drawable.hub_r, classicLit,
        ledOn = AMBER, ledOff = Color(0xFF46281A), ledShine = Color(0xFFFFE1AA),
        glow = Color(0xFFF0A23C), glowDeep = Color(0xFFB8641E),
        iconOn = Color(0xFFF0AA46), iconOff = Color(0xFFCDC8BE),
        ledCover = Color(0xC71A1714),
        titleInk = Color(0xFF2A241D), searchText = Color(0xFFE8E2D6), searchHint = Color(0xFF77736D),
        rackLabel = Color(0xE6F0A23C),
    )

    val STEEL = Skin(
        "steel", "STEEL WHITE", "흰 스테인리스", R.drawable.skin_thumb_steel,
        R.drawable.deck_base_steel, R.drawable.top_tall_steel, R.drawable.metal_tile_steel, R.drawable.metal_even_steel,
        R.drawable.hub_l, R.drawable.hub_r, classicLit,
        ledOn = AMBER, ledOff = Color(0xFF8A7F76), ledShine = Color(0xFFFFE1AA),
        glow = Color(0xFFF0A23C), glowDeep = Color(0xFFB8641E),
        iconOn = Color(0xFFE8962E), iconOff = Color(0xFF3A3D42),
        ledCover = Color(0xE6BFC3C9),
        titleInk = Color(0xFF2A241D), searchText = Color(0xFF202226), searchHint = Color(0xFF6E7178),
        rackLabel = Color(0xFF34373C),
    )

    val CORE = Skin(
        "core", "YELLOW CORE", "사이버 ①", R.drawable.skin_thumb_core,
        R.drawable.deck_base_core, R.drawable.top_tall_core, R.drawable.metal_tile_night, R.drawable.metal_even_night,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("core"),
        ledOn = PINK, ledOff = Color(0xFF3A1030), ledShine = Color(0xFFFFC0E8),
        glow = PINK, glowDeep = Color(0xFFA0106A),
        iconOn = PINK, iconOff = YELLOW,
        ledCover = Color(0xE65A4200),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF140A12), searchHint = Color(0xFF3A2A00),
        rackLabel = YELLOW,
    )

    val SUNSET = Skin(
        "sunset", "SUNSET DRIVE", "사이버 ②", R.drawable.skin_thumb_sunset,
        R.drawable.deck_base_sunset, R.drawable.top_tall_sunset, R.drawable.metal_tile_night, R.drawable.metal_even_night,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("sunset"),
        ledOn = CYAN, ledOff = Color(0xFF0A3A40), ledShine = Color(0xFFC8FFFF),
        glow = CYAN, glowDeep = Color(0xFF007C88),
        iconOn = CYAN, iconOff = Color(0xFFC8A8F0),
        ledCover = Color(0xE6703000),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF2D0837), searchHint = Color(0xFF5A2A60),
        rackLabel = CYAN,
    )

    val MANGA = Skin(
        "manga", "MANGA DECK", "사이버 ③", R.drawable.skin_thumb_manga,
        R.drawable.deck_base_manga, R.drawable.top_tall_manga, R.drawable.metal_tile_night, R.drawable.metal_even_night,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("manga"),
        ledOn = RED, ledOff = Color(0xFF4A1010), ledShine = Color(0xFFFFC0C0),
        glow = RED, glowDeep = Color(0xFF8A0A10),
        iconOn = RED, iconOff = Color(0xFF101012),
        ledCover = Color(0xE6C89000),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF101012), searchHint = Color(0xFF3A3000),
        rackLabel = YELLOW,
    )

    val all = listOf(CLASSIC, STEEL, CORE, SUNSET, MANGA)

    fun byId(id: String?): Skin = all.firstOrNull { it.id == id } ?: CLASSIC
}

/** 지금 스킨 — 데크·랙이 불빛과 글자 색을 여기서 읽는다 */
val LocalSkin = staticCompositionLocalOf { Skins.CLASSIC }

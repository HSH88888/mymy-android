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
    /** 랙 — 테이프를 꽂는 판·머리 판·선반 (테이프 자체는 모든 스킨에서 그대로) */
    val rack: RackColors = RackColors(),
)

/** 랙 색 — 기본값이 CLASSIC(나무 결 갈색 랙) */
class RackColors(
    val panel: List<Color> = listOf(Color(0xFF2A2117), Color(0xFF171209), Color(0xFF201810)),
    val edge: Color = Color(0xFF3B3126),
    val edgeWidth: Float = 1f,
    /** 네온 — 판 안쪽 테두리 빛 (없으면 null) */
    val glow: Color? = null,
    /** 판 결 줄 (나무 결·스캔 줄) 색과 진하기 */
    val grain: Color = Color(0xFF6B5334),
    val grainAlpha: Float = 0.085f,
    val grainLines: Int = 9,
    /** 모서리 망점 (없으면 null) */
    val dots: Color? = null,
    val head: Color = Color(0xCCF0A03C),
    val headLine: Color = Color(0x4DD87A1E),
    val shelf: Color = Color(0xFF6B5334),
    val shelfLine: Color = Color(0xFF9C7B4C),
    /** 접은 화면에서 끌어 올리는 랙의 바탕 */
    val sheet: List<Color> = listOf(Color(0xFF26231F), Color(0xFF15120E)),
    // 머리 금속 판 — 홈 테두리 두 줄, 나사, 판 전체 그늘
    val plateLine: Color = Color(0xFF0A0A0A),
    val plateLine2: Color = Color(0xFF5F5C56),
    val plateTop: Color = Color(0xFF78736C),
    val screw: Color = Color(0xFF28282A),
    val screwRim: Color = Color(0xFF6E6C68),
    val screwCross: Color = Color(0xFF0F0F0F),
    val plateShade: Color = Color(0x26000000),
    // 탭 칩 (꺼진 것)
    val chipBg: Color = Color(0xFF221E1A),
    val chipBorder: Color = Color(0xFF50422F),
    val chipText: Color = Color(0xFFDCCCAC),
)

object Skins {
    private val classicLit = listOf(R.drawable.lit_rew, R.drawable.lit_play, R.drawable.lit_pause, R.drawable.lit_stop, R.drawable.lit_ff)
    private fun lit(s: String) = when (s) {
        "core" -> listOf(R.drawable.lit_rew_core, R.drawable.lit_play_core, R.drawable.lit_pause_core, R.drawable.lit_stop_core, R.drawable.lit_ff_core)
        "duo" -> listOf(R.drawable.lit_rew_duo, R.drawable.lit_play_duo, R.drawable.lit_pause_duo, R.drawable.lit_stop_duo, R.drawable.lit_ff_duo)
        "sunset" -> listOf(R.drawable.lit_rew_sunset, R.drawable.lit_play_sunset, R.drawable.lit_pause_sunset, R.drawable.lit_stop_sunset, R.drawable.lit_ff_sunset)
        else -> listOf(R.drawable.lit_rew_manga, R.drawable.lit_play_manga, R.drawable.lit_pause_manga, R.drawable.lit_stop_manga, R.drawable.lit_ff_manga)
    }

    private val AMBER = Color(0xFFFFAA46)
    private val PINK = Color(0xFFFF28AA)
    private val CYAN = Color(0xFF00F0FF)
    private val RED = Color(0xFFF01E28)
    private val YELLOW = Color(0xFFFCEE0A)
    private val LIME = Color(0xFFBEFF00)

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
        rack = RackColors(
            panel = listOf(Color(0xFFDCDFE3), Color(0xFFC8CCD2), Color(0xFFD6D9DE)), edge = Color(0xFF9EA4AC),
            grain = Color(0xFF8A9099), grainAlpha = 0.10f, head = Color(0xFF4A4F57), headLine = Color(0x997A808A),
            shelf = Color(0xFF8A9099), shelfLine = Color(0xFFF2F4F6), sheet = listOf(Color(0xFFCDD1D6), Color(0xFFB8BDC4)),
            plateLine = Color(0xFF8E949C), plateLine2 = Color(0xFFF2F4F6), plateTop = Color(0xFFF2F4F6),
            screw = Color(0xFFB4B9C0), screwRim = Color(0xFF6E747C), screwCross = Color(0xFF6E747C), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFC2C6CC), chipBorder = Color(0xFF9EA4AC), chipText = Color(0xFF34373C),
        ),
    )

    val CORE = Skin(
        "core", "YELLOW CORE", "사이버 ①", R.drawable.skin_thumb_core,
        R.drawable.deck_base_core, R.drawable.top_tall_core, R.drawable.metal_tile_core, R.drawable.metal_even_core,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("core"),
        ledOn = PINK, ledOff = Color(0xFF3A1030), ledShine = Color(0xFFFFC0E8),
        glow = PINK, glowDeep = Color(0xFFA0106A),
        iconOn = PINK, iconOff = YELLOW,
        ledCover = Color(0xE65A4200),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF140A12), searchHint = Color(0xFF3A2A00),
        rackLabel = Color(0xFF3C1268),
        rack = RackColors(
            panel = listOf(Color(0xFFFFE64A), Color(0xFFF4CC00), Color(0xFFFFDE30)), edge = Color(0xFF00C8E0), edgeWidth = 1.5f,
            glow = Color(0xFF00F0FF), grain = Color(0xFFB08A00), grainAlpha = 0.18f, grainLines = 14,
            head = Color(0xFF3C1268), headLine = Color(0xB300B8D0), shelf = Color(0xFFB08A00), shelfLine = Color(0xFFFFF2A0),
            sheet = listOf(Color(0xFFF8D820), Color(0xFFE8BC00)),
            plateLine = Color(0xFFA87E00), plateLine2 = Color(0xFFFFF2A0), plateTop = Color(0xFFFFF2A0),
            screw = Color(0xFFE0B400), screwRim = Color(0xFF7A5A00), screwCross = Color(0xFF7A5A00), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFE0B400), chipBorder = Color(0xFFA87E00), chipText = Color(0xFF3C1268),
        ),
    )

    val SUNSET = Skin(
        "sunset", "SUNSET DRIVE", "사이버 ②", R.drawable.skin_thumb_sunset,
        R.drawable.deck_base_sunset, R.drawable.top_tall_sunset, R.drawable.metal_tile_sunset, R.drawable.metal_even_sunset,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("sunset"),
        ledOn = CYAN, ledOff = Color(0xFF0A3A40), ledShine = Color(0xFFC8FFFF),
        glow = CYAN, glowDeep = Color(0xFF007C88),
        iconOn = CYAN, iconOff = Color(0xFFC8A8F0),
        ledCover = Color(0xE6703000),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF2D0837), searchHint = Color(0xFF5A2A60),
        rackLabel = Color(0xFF3A0A48),
        rack = RackColors(
            panel = listOf(Color(0xFFFFB020), Color(0xFFFF7838), Color(0xFFF4466A)), edge = Color(0xFFFF28AA), edgeWidth = 1.5f,
            glow = Color(0xFFFF28AA), grain = Color(0xFFFFE080), grainAlpha = 0.12f, grainLines = 14, dots = Color(0xFF7A1060),
            head = Color(0xFF3A0A48), headLine = Color(0xB37A1060), shelf = Color(0xFF7A1060), shelfLine = Color(0xFFFFD890),
            sheet = listOf(Color(0xFFFF8C30), Color(0xFFF05A50)),
            plateLine = Color(0xFFB0401E), plateLine2 = Color(0xFFFFD890), plateTop = Color(0xFFFFD890),
            screw = Color(0xFFF09030), screwRim = Color(0xFF8A2A10), screwCross = Color(0xFF8A2A10), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFF09030), chipBorder = Color(0xFFB0401E), chipText = Color(0xFF3A0A48),
        ),
    )

    val MANGA = Skin(
        "manga", "MANGA DECK", "사이버 ③", R.drawable.skin_thumb_manga,
        R.drawable.deck_base_manga, R.drawable.top_tall_manga, R.drawable.metal_tile_manga, R.drawable.metal_even_manga,
        R.drawable.hub_l_yellow, R.drawable.hub_r_yellow, lit("manga"),
        ledOn = RED, ledOff = Color(0xFF4A1010), ledShine = Color(0xFFFFC0C0),
        glow = RED, glowDeep = Color(0xFF8A0A10),
        iconOn = RED, iconOff = Color(0xFF101012),
        ledCover = Color(0xE6C89000),
        titleInk = Color(0xFFFFE828), searchText = Color(0xFF101012), searchHint = Color(0xFF3A3000),
        rackLabel = Color(0xFFC0141E),
        rack = RackColors(
            panel = listOf(Color(0xFFFFDA10), Color(0xFFFFCE00), Color(0xFFFFDA10)), edge = Color(0xFFF01E28), edgeWidth = 3f,
            grainAlpha = 0f, grainLines = 0, dots = Color(0xFFF01E28),
            head = Color(0xFFC0141E), headLine = Color(0xFFF01E28), shelf = Color(0xFFF01E28), shelfLine = Color(0xFFFFF0A0),
            sheet = listOf(Color(0xFFFFD400), Color(0xFFFFC800)),
            plateLine = Color(0xFFF01E28), plateLine2 = Color(0xFFFFF0A0), plateTop = Color(0xFFFFF0A0),
            screw = Color(0xFFFFB400), screwRim = Color(0xFFC0141E), screwCross = Color(0xFFC0141E), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFFFE680), chipBorder = Color(0xFFF01E28), chipText = Color(0xFFC0141E),
        ),
    )

    val STAINLESS = Skin(
        "stainless", "SILVER STAINLESS", "은색 스테인리스", R.drawable.skin_thumb_stainless,
        R.drawable.deck_base_stainless, R.drawable.top_tall_stainless, R.drawable.metal_tile_stainless, R.drawable.metal_even_stainless,
        R.drawable.hub_l_silver, R.drawable.hub_r_silver, classicLit,
        ledOn = AMBER, ledOff = Color(0xFF5A4A40), ledShine = Color(0xFFFFE1AA),
        glow = Color(0xFFF0A23C), glowDeep = Color(0xFFB8641E),
        iconOn = Color(0xFFE8962E), iconOff = Color(0xFF1E2126),
        ledCover = Color(0xE6888C92),
        titleInk = Color(0xFFE1E4EB), searchText = Color(0xFF1A1C20), searchHint = Color(0xFF4A4E55),
        rackLabel = Color(0xFF2A2E34),
        rack = RackColors(
            panel = listOf(Color(0xFFA6ABB2), Color(0xFF8C9199), Color(0xFFA0A5AC)), edge = Color(0xFF6E747C),
            grain = Color(0xFF5E636B), grainAlpha = 0.14f, head = Color(0xFF2E3238), headLine = Color(0x995E636B),
            shelf = Color(0xFF5E636B), shelfLine = Color(0xFFC8CCD2), sheet = listOf(Color(0xFF9EA3AA), Color(0xFF868B93)),
            plateLine = Color(0xFF6A7078), plateLine2 = Color(0xFFC8CCD2), plateTop = Color(0xFFC8CCD2),
            screw = Color(0xFF9CA1A8), screwRim = Color(0xFF4A4F56), screwCross = Color(0xFF4A4F56), plateShade = Color(0x0A000000),
            chipBg = Color(0xFF8C9199), chipBorder = Color(0xFF6E747C), chipText = Color(0xFF1E2126),
        ),
    )

    val NEON = Skin(
        "neon", "NEON PINK", "사이버 ④", R.drawable.skin_thumb_neon,
        R.drawable.deck_base_neon, R.drawable.top_tall_neon, R.drawable.metal_tile_neon, R.drawable.metal_even_neon,
        R.drawable.hub_l_silver, R.drawable.hub_r_silver, lit("core"),
        ledOn = LIME, ledOff = Color(0xFF3A4A00), ledShine = Color(0xFFF0FFC0),
        glow = LIME, glowDeep = Color(0xFF6A9000),
        iconOn = Color(0xFFFF1E9A), iconOff = Color(0xFF3A0040),
        ledCover = Color(0xE6C80A78),
        titleInk = Color(0xFFFF3CB4), searchText = Color(0xFF28002A), searchHint = Color(0xFF6A0040),
        rackLabel = Color(0xFF28002A),
        rack = RackColors(
            panel = listOf(Color(0xFFFF4AB4), Color(0xFFF01E96), Color(0xFFFF3CAA)), edge = LIME, edgeWidth = 1.5f,
            glow = LIME, grain = Color(0xFFFFB0E0), grainAlpha = 0.10f, grainLines = 14, dots = Color(0xFF7A0050),
            head = Color(0xFF28002A), headLine = Color(0xCCBEFF00), shelf = LIME, shelfLine = Color(0xFFFFB0E0),
            sheet = listOf(Color(0xFFFF3CAA), Color(0xFFE0148C)),
            plateLine = Color(0xFFB0006A), plateLine2 = Color(0xFFFFB0E0), plateTop = Color(0xFFFFB0E0),
            screw = Color(0xFFFF70C8), screwRim = Color(0xFF7A0050), screwCross = Color(0xFF7A0050), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFFF70C8), chipBorder = Color(0xFFB0006A), chipText = Color(0xFF28002A),
        ),
    )

    val DUO = Skin(
        "duo", "DUO LIGHT", "핑크·블루 빛", R.drawable.skin_thumb_duo,
        R.drawable.deck_base_duo, R.drawable.top_tall_duo, R.drawable.metal_tile_duo, R.drawable.metal_even_duo,
        R.drawable.hub_l, R.drawable.hub_r, lit("duo"),
        ledOn = Color(0xFFFF5CC0), ledOff = Color(0xFF4A2050), ledShine = Color(0xFFFFD0F0),
        glow = Color(0xFFFF5CC0), glowDeep = Color(0xFFA02070),
        iconOn = Color(0xFFFF3CAF), iconOff = Color(0xFF3C1468),
        ledCover = Color(0xE6A08CC0),
        titleInk = Color(0xFFE0A8FF), searchText = Color(0xFFF4ECFF), searchHint = Color(0xFFD0BCF0),
        rackLabel = Color(0xFFF4E8FF),
        rack = RackColors(
            panel = listOf(Color(0xFFE8C8EE), Color(0xFFC0B8EC), Color(0xFFA8C4F8)), edge = Color(0xFFFF3CAF), edgeWidth = 1.5f,
            glow = Color(0xFF5A8CFF), grain = Color(0xFFFFFFFF), grainAlpha = 0.18f, grainLines = 12,
            head = Color(0xFF3C1468), headLine = Color(0xCC5A82FF), shelf = Color(0xFF7A5AD0), shelfLine = Color(0xFFF4E8FF),
            sheet = listOf(Color(0xFF4A1A86), Color(0xFF2E0C5C)),
            plateLine = Color(0xFFFF3CAF), plateLine2 = Color(0xFFB490F0), plateTop = Color(0xFFB490F0),
            screw = Color(0xFFC8BCE8), screwRim = Color(0xFF6A3CA0), screwCross = Color(0xFF6A3CA0), plateShade = Color(0x0A000000),
            chipBg = Color(0xFFB490F0), chipBorder = Color(0xFFFF3CAF), chipText = Color(0xFF2A0A58),
        ),
    )

    val VIOLET = Skin(
        "violet", "VIOLET HAZE", "보라 안개", R.drawable.skin_thumb_violet,
        R.drawable.deck_base_violet, R.drawable.top_tall_violet, R.drawable.metal_tile_violet, R.drawable.metal_even_violet,
        R.drawable.hub_l, R.drawable.hub_r, lit("core"),
        ledOn = Color(0xFF78BEFF), ledOff = Color(0xFF1A2A50), ledShine = Color(0xFFD0E8FF),
        glow = Color(0xFF78A0FF), glowDeep = Color(0xFF3050B0),
        iconOn = Color(0xFFFF3CAF), iconOff = Color(0xFF1E1446),
        ledCover = Color(0xE6401A70),
        titleInk = Color(0xFFF0EBFF), searchText = Color(0xFFEDE0FF), searchHint = Color(0xFFB49CDC),
        rackLabel = Color(0xFFF0E0FF),
        rack = RackColors(
            panel = listOf(Color(0xFF6E30B8), Color(0xFF4A1A88), Color(0xFF5C26A4)), edge = Color(0xFF78A0FF), edgeWidth = 1.5f,
            glow = Color(0xFF6E96FF), grain = Color(0xFFC8A8FF), grainAlpha = 0.12f, grainLines = 14, dots = Color(0xFFFF3CAF),
            head = Color(0xFFF0E0FF), headLine = Color(0xCCFF3CAF), shelf = Color(0xFFFF3CAF), shelfLine = Color(0xFFC8A8FF),
            sheet = listOf(Color(0xFF4A1A88), Color(0xFF2E0C5C)),
            plateLine = Color(0xFF78A0FF), plateLine2 = Color(0xFFB490F0), plateTop = Color(0xFFB490F0),
            screw = Color(0xFF8A60D0), screwRim = Color(0xFF2A0A58), screwCross = Color(0xFF2A0A58), plateShade = Color(0x0A000000),
            chipBg = Color(0xFF5C26A4), chipBorder = Color(0xFF78A0FF), chipText = Color(0xFFF0E0FF),
        ),
    )

    val LIME_RUSH = Skin(
        "lime", "LIME RUSH", "라임 · 만화", R.drawable.skin_thumb_lime,
        R.drawable.deck_base_lime, R.drawable.top_tall_lime, R.drawable.metal_tile_lime, R.drawable.metal_even_lime,
        R.drawable.hub_l, R.drawable.hub_r, lit("manga"),
        ledOn = Color(0xFFF02828), ledOff = Color(0xFF4A1010), ledShine = Color(0xFFFFC0C0),
        glow = Color(0xFFF02828), glowDeep = Color(0xFF8A0A10),
        iconOn = Color(0xFFF02828), iconOff = Color(0xFF10162F),
        ledCover = Color(0xE67896B4),
        titleInk = Color(0xFFB4F014), searchText = Color(0xFF10162F), searchHint = Color(0xFF3A4A68),
        rackLabel = Color(0xFF10162F),
        rack = RackColors(
            panel = listOf(Color(0xFF9CBCDC), Color(0xFF7A9CC0), Color(0xFF90B2D4)), edge = Color(0xFF10162F), edgeWidth = 3f,
            grainAlpha = 0f, grainLines = 0, dots = Color(0xFFDC1E28),
            head = Color(0xFF10162F), headLine = Color(0xFF10162F), shelf = Color(0xFF10162F), shelfLine = Color(0xFFD8F0FF),
            sheet = listOf(Color(0xFF7A9CC0), Color(0xFF5A7CA0)),
            plateLine = Color(0xFF10162F), plateLine2 = Color(0xFFD8F0FF), plateTop = Color(0xFFD8F0FF),
            screw = Color(0xFFB4F014), screwRim = Color(0xFF10162F), screwCross = Color(0xFF10162F), plateShade = Color(0x0A000000),
            chipBg = Color(0xFF7A9CC0), chipBorder = Color(0xFF10162F), chipText = Color(0xFF10162F),
        ),
    )

    val MOON = Skin(
        "moon", "MOON ORBIT", "우주 · 달", R.drawable.skin_thumb_moon,
        R.drawable.deck_base_moon, R.drawable.top_tall_moon, R.drawable.metal_tile_moon, R.drawable.metal_even_moon,
        R.drawable.hub_l, R.drawable.hub_r, lit("sunset"),
        ledOn = Color(0xFF5AE6FF), ledOff = Color(0xFF0A3040), ledShine = Color(0xFFD0F8FF),
        glow = Color(0xFF50DCFF), glowDeep = Color(0xFF1A7A90),
        iconOn = Color(0xFF0090C0), iconOff = Color(0xFF14182A),
        ledCover = Color(0xE60E1220),
        titleInk = Color(0xFF1E3C6E), searchText = Color(0xFFE8F4FF), searchHint = Color(0xFF8C9AB4),
        rackLabel = Color(0xFFE8F4FF),
        rack = RackColors(
            panel = listOf(Color(0xFF141A2A), Color(0xFF0A0E18), Color(0xFF121828)), edge = Color(0xFF50DCFF), edgeWidth = 1.5f,
            glow = Color(0xFF50DCFF), grain = Color(0xFFE6ECFF), grainAlpha = 0.05f, grainLines = 6,
            head = Color(0xFFFFE014), headLine = Color(0xCC50DCFF), shelf = Color(0xFF50DCFF), shelfLine = Color(0xFF3A4460),
            sheet = listOf(Color(0xFF141A2A), Color(0xFF0A0E18)),
            plateLine = Color(0xFF50DCFF), plateLine2 = Color(0xFF3A4460), plateTop = Color(0xFF3A4460),
            screw = Color(0xFF8C8C84), screwRim = Color(0xFF2A2E3A), screwCross = Color(0xFF2A2E3A), plateShade = Color(0x0A000000),
            chipBg = Color(0xFF1E2638), chipBorder = Color(0xFF50DCFF), chipText = Color(0xFFE8F4FF),
        ),
    )

    val SKY = Skin(
        "sky", "NEON SKYLINE", "네온 도시", R.drawable.skin_thumb_sky,
        R.drawable.deck_base_sky, R.drawable.top_tall_sky, R.drawable.metal_tile_sky, R.drawable.metal_even_sky,
        R.drawable.hub_l, R.drawable.hub_r, lit("core"),
        ledOn = Color(0xFF00E6FF), ledOff = Color(0xFF0A3040), ledShine = Color(0xFFC8FFFF),
        glow = Color(0xFF00DCFF), glowDeep = Color(0xFF0080A0),
        iconOn = Color(0xFFFF28AA), iconOff = Color(0xFF3C1E6E),
        ledCover = Color(0xE62A1A64),
        titleInk = Color(0xFF46207A), searchText = Color(0xFFF0DCFF), searchHint = Color(0xFFA890D0),
        rackLabel = Color(0xFFF0DCFF),
        rack = RackColors(
            panel = listOf(Color(0xFF2A1A64), Color(0xFF1E1050), Color(0xFF3A1470)), edge = Color(0xFFFF32B4), edgeWidth = 1.5f,
            glow = Color(0xFF00DCFF), grain = Color(0xFF7A5AFF), grainAlpha = 0.10f, grainLines = 14, dots = Color(0xFFFF32B4),
            head = Color(0xFFF0DCFF), headLine = Color(0xCC00DCFF), shelf = Color(0xFFFF32B4), shelfLine = Color(0xFF8A6AE0),
            sheet = listOf(Color(0xFF2A1A64), Color(0xFF1E1050)),
            plateLine = Color(0xFFFF32B4), plateLine2 = Color(0xFF8A6AE0), plateTop = Color(0xFF8A6AE0),
            screw = Color(0xFF7A5AD0), screwRim = Color(0xFF1E1050), screwCross = Color(0xFF1E1050), plateShade = Color(0x0A000000),
            chipBg = Color(0xFF3A1470), chipBorder = Color(0xFFFF32B4), chipText = Color(0xFFF0DCFF),
        ),
    )

    val all = listOf(CLASSIC, STEEL, STAINLESS, CORE, SUNSET, MANGA, NEON, DUO, VIOLET, LIME_RUSH, MOON, SKY)

    fun byId(id: String?): Skin = all.firstOrNull { it.id == id } ?: CLASSIC
}

/** 지금 스킨 — 데크·랙이 불빛과 글자 색을 여기서 읽는다 */
val LocalSkin = staticCompositionLocalOf { Skins.CLASSIC }

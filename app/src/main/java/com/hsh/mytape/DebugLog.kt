package com.hsh.mytape

/**
 * 끊김 기록 — 실제 기록은 Rust 데크 두뇌가 들고 있다(최근 120줄, 한국 시각).
 * MADE IN HSH 나 카운터 창을 길게 누르면 화면에 보인다.
 */
object DebugLog {
    fun add(text: String) {
        Brain.send("log", text.replace('\t', ' ').replace('\n', ' '))
    }

    fun snapshot(): List<String> =
        Brain.send("logdump").filter { it.first == "LOG" }.map { it.second }
}

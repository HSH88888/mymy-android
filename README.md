# MyTape 📼

카세트 테이프 모양의 **유튜브 오디오 플레이어** (안드로이드, 패키지 `com.hsh.mytape`).
갤럭시 Z 폴드8의 **접은 화면 / 펼친 화면**에 맞춰 화면이 바뀐다.

```
검색(마이크/글자) → 테이프 장착 → 재생·제어
```

이 세 가지만 한다. 메뉴도, 설정 화면도, 로그인도 없다.

## 화면

| 접은 화면 (< 560dp) | 펼친 화면 (≥ 560dp) |
|---|---|
| 검색 알약 · 카세트 데크 · 기계식 카운터 · 물리 버튼 5개 | 왼쪽: 데크+카운터+버튼 / 오른쪽: 검색 + 테이프 랙 |
| 아래 `RACK ▸` 로 내 테이프 목록 | 랙에서 테이프를 누르면 왼쪽 데크에 장착되고 바로 재생 |

- 데크: 브러시드 메탈 패널, 나사, 투명 아크릴 창, 따뜻한 오렌지 백라이트, 재생 중 실제로 도는 두 릴,
  진행률에 따라 굵어지고 얇아지는 테이프 감김(면적 √ 비율), 크림색 라벨에 곡 제목(손글씨).
- 카운터: 빨간/주황 LED + 기계식 숫자 `MM:SS` + `RESET`(카운터만 0으로, 재생은 그대로).
- 버튼: `REW ◀◀`(−10초) · `PLAY ▶` · `PAUSE ❚❚` · `STOP ■`(멈추고 처음으로) · `FF ▶▶`(+10초).
- 상표권: SONY·WALKMAN·SAMSUNG·유튜브 로고를 쓰지 않는다. 라벨의 테이프 종류도 `MT-90` 처럼 우리 것.

## 판단 엔진 (Rust, `rust/`)

폰 안에서 두 가지를 판단한다 — 서버 없음, 외부 크레이트 없음, `.so` 335KB.

1. **검색어 다듬기** — `"아이유 좋은날 틀어줘"` → `"아이유 좋은날"`.
   시키는 말(틀어줘·재생해줘·플레이·들려줘·유튜브…)과 껍데기 명사(노래·음악·영상)를 떼고,
   내용어가 남지 않으면 원래 말을 그대로 쓴다.
2. **한 곡 고르기** — 검색 후보(제목·채널·길이·쇼츠 여부)를 점수로 매겨 가장 알맞은 **원곡/공식 음원**을 고른다.
   - 올림: 공식·음원 채널(`- Topic`) +26, `공식/뮤직비디오/audio` +14~20, 1분 40초~8분 +22, 곡명이 제목에 +12
   - 내림: 리액션 −80, 쇼츠 −70, 1/10시간 반복 −58, 커버 −52, 노래방·반주 −48, 튜토리얼·안무 −45,
     플레이리스트·모음 −38, 8D·slowed −30, 가사 영상 −12, 30초 이하 −48, 30분 이상 −44

`.so` 가 없는 곳(다른 CPU·컴퓨터 시험)에서는 Kotlin 쪽 단순 대신(`Smart.fallbackRefine`)이 검색만 되게 한다.

### 빌드

```sh
sh rust/build.sh          # arm64-v8a → app/src/main/jniLibs/arm64-v8a/libmytape.so
sh rust/build.sh --host   # 컴퓨터 시험용 → build/host-lib/libmytape.so
sh rust/build.sh --test   # cargo test (11개)
```

JNI 다리는 `rust/engine/jni_shim.c` (jni.h) 이고, Rust 는 `staticlib` 으로 만들어 NDK clang 으로 직접 잇는다.
문자열은 전부 UTF-16 으로 넘겨 한글·이모지가 깨지지 않는다.

## 빌드 · 시험

```sh
export JAVA_HOME=/workspace/toolchain/jdk-17.0.21+9
export GRADLE_USER_HOME=/workspace/toolchain/gradle-home
./gradlew :app:assembleRelease        # → app/build/outputs/apk/release/app-release.apk
./gradlew :app:testDebugUnitTest      # 15개 (계산 10 · JNI 4 · 화면 사진 2 중 일부)
```

화면 사진은 `app/src/test/java/com/hsh/mytape/PreviewTest.kt` 가 Robolectric 가상 폰(Skia)에서 실제로 그려
`/workspace/downloads/mytape-cover-preview.png`(1233×2745) ·
`/workspace/downloads/mytape-unfolded-preview.png`(2100×2331) 로 남긴다.

## 폰에서의 재생

- 화면에는 보이지 않는 WebView(240×135dp)가 데크 뒤에서 `m.youtube.com/watch?v=…` 를 튼다.
- `assets/js/player.js`
  - 광고: `#movie_player.ad-showing` 등이 1초 넘게 보이면 **음소거 + 끝으로 + 16배속**으로 그 자리에서 넘긴다
    (10초 넘게 붙으면 한 번 새로고침).
  - 화면이 가려져도(`document.hidden`) 유튜브가 스스로 멈추지 않게 해 **잠금화면·화면 꺼짐 재생**이 된다.
  - 유튜브가 음소거로 틀면 소리를 되살린다(사용자가 직접 소리를 건드리면 그대로 둔다).
  - `__mtState()` / `__mt('play'|'pause'|'seek'|'seekTo')` 로 앱이 제어·확인한다.
- `assets/js/search.js` — 검색 결과 페이지에서 제목·채널·길이·쇼츠 여부를 뽑아 앱에 넘긴다
  (DOM 실패 시 `ytInitialData` 로 대신).
- 백그라운드: `PlaybackService`(포그라운드 서비스 + MediaSession + wake/wifi lock)로 알림창·잠금화면에서
  재생/일시정지. 곡이 끝나면 목록의 다음 테이프로 넘어간다.

## 권한

`INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `FOREGROUND_SERVICE(_MEDIA_PLAYBACK)`,
`POST_NOTIFICATIONS`, `RECORD_AUDIO`(음성 검색), `MODIFY_AUDIO_SETTINGS`.

## 서명

`app/mytape.keystore` (alias `mytape`, store/key `mytape2026`) — 개인용 고정 키라 업데이트 설치가 된다.

## 라이선스

- 코드: 이 저장소의 소유자용.
- 손글씨 글꼴: **나눔손글씨 펜** (OFL) — `app/src/main/res/font/nanum_pen.ttf`, 라이선스 전문 `app/src/main/assets/licenses/`.

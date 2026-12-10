#!/bin/sh
# MyTape 판단 엔진(.so) 빌드 — 폰(arm64-v8a)용.
#
#   sh rust/build.sh          # 빌드 + app/src/main/jniLibs/arm64-v8a/libmytape.so 로 복사
#   sh rust/build.sh --test   # 컴퓨터에서 단위 시험만
#
# 외부 크레이트를 쓰지 않는다. JNI 다리는 C(jni.h)로 쓰고, Rust 는 staticlib 으로 만들어
# 두 조각을 NDK clang 으로 직접 이어 붙인다 — Gradle·NDK 빌드 설정 없이 cargo + clang 만 쓴다.
set -eu
cd "$(dirname "$0")"
ROOT=$(cd .. && pwd)

SDK=${ANDROID_SDK_ROOT:-/workspace/toolchain/android-sdk}
NDK=${ANDROID_NDK_HOME:-$SDK/ndk/27.2.12479018}
NDK_BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
SYSROOT="$NDK_BIN/sysroot"
API=26
OUT="$ROOT/app/src/main/jniLibs/arm64-v8a"
HOST_LINKER=${HOST_LINKER:-/workspace/toolchain/cc-gnu.sh}
WORK="$ROOT/build-tmp/ndk"

export CARGO_HOME=${CARGO_HOME:-/workspace/.cargo}
export RUSTUP_HOME=${RUSTUP_HOME:-/workspace/.rustup}
export PATH="$CARGO_HOME/bin:$PATH"

if [ "${1:-}" = "--host" ]; then
    # 컴퓨터(x86_64)용 .so — Robolectric 시험이 C 다리를 그대로 확인한다
    mkdir -p "$ROOT/build/host-lib"
    HOST_WRAP="$WORK/host-clang.sh"
    mkdir -p "$WORK"
    cat > "$HOST_WRAP" <<EOS
#!/bin/sh
exec $HOST_LINKER "\$@"
EOS
    chmod +x "$HOST_WRAP"
    JDK_INC=${JAVA_HOME:-/workspace/toolchain/jdk-17.0.21+9}/include
    "$HOST_WRAP" -O2 -fPIC -c engine/jni_shim.c -o "$WORK/jni_shim_host.o" \
        -I engine/include -I "$JDK_INC" -I "$JDK_INC/linux"
    CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER="$HOST_LINKER" cargo build --offline -p mytape-engine --release
    "$HOST_WRAP" -shared -o "$ROOT/build/host-lib/libmytape.so" \
        "$WORK/jni_shim_host.o" target/release/libmytape_engine.a \
        -Wl,--gc-sections -Wl,--version-script=engine/exports.map -s
    echo "==> 컴퓨터용: $ROOT/build/host-lib/libmytape.so"
    exit 0
fi

if [ "${1:-}" = "--test" ]; then
    CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER="$HOST_LINKER" cargo test --offline
    exit 0
fi

mkdir -p "$WORK" "$OUT"
CC_WRAP="$WORK/aarch64-clang.sh"
cat > "$CC_WRAP" <<EOS
#!/bin/sh
exec "$NDK_BIN/bin/clang" --target=aarch64-linux-android$API --sysroot="$SYSROOT" "\$@"
EOS
chmod +x "$CC_WRAP"

echo "==> 1/3 C 다리 (jni_shim.c)"
"$CC_WRAP" -O2 -fPIC -c engine/jni_shim.c -o "$WORK/jni_shim.o" -I engine/include

echo "==> 2/3 Rust 엔진 (staticlib, aarch64-linux-android)"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$CC_WRAP"
export CARGO_TARGET_X86_64_UNKNOWN_LINUX_GNU_LINKER="$HOST_LINKER"
cargo build --offline -p mytape-engine --release --target aarch64-linux-android
AR=target/aarch64-linux-android/release/libmytape_engine.a
[ -f "$AR" ] || { echo "!! $AR 가 없습니다"; exit 1; }

echo "==> 3/3 .so 로 잇기"
"$CC_WRAP" -shared -o "$OUT/libmytape.so" "$WORK/jni_shim.o" "$AR" \
    -Wl,--no-undefined -Wl,-z,max-page-size=16384 \
    -Wl,--gc-sections -Wl,--version-script=engine/exports.map \
    -llog -ldl -lm -s

SZ=$(wc -c < "$OUT/libmytape.so")
echo "==> 완료: $OUT/libmytape.so (${SZ} bytes = $(awk "BEGIN{printf \"%.1f\", $SZ/1024}") KB)"

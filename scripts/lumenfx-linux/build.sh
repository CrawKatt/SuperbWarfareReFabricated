#!/usr/bin/env bash
# Rebuild the bundled Linux libraries with JDK 17, Zig 0.14.1 and SIMDe v0.8.2.
# Set JAVA_HOME and ZIG_HOME, then run build.sh <kltyton/LumenFX checkout> <simd-everywhere/simde checkout>.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
# LumenFX v0.4.7, matching the JNI methods in the Fabric dependency.
revision=eb8fd834ba87f474e9dca503116d965908b32000
git -C "$1" archive "$revision:common/native" | tar -x -C "$work"
patch -s -d "$work" -p1 < "$here/linux.patch"

mkdir -p "$work/jar/META-INF/licenses"
git -C "$1" show "$revision:LICENSE" > "$work/jar/META-INF/licenses/LumenFX"
cp -R "$2/simde" "$work/"
cp "$2/COPYING" "$work/jar/META-INF/licenses/SIMDe"
cd "$work"
cp "$ZIG_HOME/LICENSE" jar/META-INF/licenses/Zig
for lib in libcxx libcxxabi libunwind; do
    cp "$ZIG_HOME/lib/$lib/LICENSE.TXT" "jar/META-INF/licenses/$lib"
done

cat > jar/fabric.mod.json <<'EOF'
{
  "schemaVersion": 1,
  "id": "lumenfx_linux_natives",
  "version": "0.4.7",
  "name": "LumenFX Linux Natives",
  "environment": "client",
  "license": "MIT",
  "contact": {
    "sources": "https://github.com/kltyton/LumenFX/tree/v0.4.7/common/native"
  }
}
EOF

echo '{ global: Java_*; local: *; };' > jni.map
flags=(-std=c++20 -O2 -DNDEBUG -ffp-contract=off -fno-strict-aliasing -fPIC -fvisibility=hidden
       -fno-rtti -fno-exceptions -I. -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux")
link=(-shared -s -Wl,--version-script=jni.map -Wl,--gc-sections -Wl,-z,defs,-z,relro,-z,now)

for arch in x86_64 aarch64; do
    compiler=("$ZIG_HOME/zig" c++ -target "$arch-linux-gnu.2.17" -mcpu=baseline "${flags[@]}")
    extra=()
    if [[ $arch == x86_64 ]]; then
        platform=x64
        # Keep AVX2 instructions out of the baseline path until the CPU and OS checks pass.
        "${compiler[@]}" -mavx2 -c math/vector_vm_avx2.cpp -o avx2.o
        extra=(avx2.o)
    else
        platform=arm64
    fi
    out="$work/jar/linux/$platform/lumenfx"
    mkdir -p "$out"
    "${compiler[@]}" "${link[@]}" math/vector_math.cpp math/vector_vm_sse2.cpp "${extra[@]}" \
        math/curves/*.cpp math/parameters/*.cpp math/stateless/*.cpp -o "$out/liblumenfx_math.so"
    # LumenFX only uses process_loopback.cpp for Windows audio capture.
    "${compiler[@]}" "${link[@]}" -D__cdecl= audio/cue/*.cpp audio/source/*.cpp -o "$out/liblumenfx_audio.so"
done

"$JAVA_HOME/bin/jar" --create --file "$here/../../libs/lumenfx-natives-linux-0.4.7.jar" \
    --no-manifest --date=2026-12-13T00:00:00Z -C "$work/jar" .

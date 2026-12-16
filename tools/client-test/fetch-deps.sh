#!/usr/bin/env bash
# Download and verify the optional Fabric controller mods for run-client.sh.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MODS="$ROOT/tools/client-test/mods"
FORCE=0
[[ "${1:-}" == "--force" ]] && FORCE=1

# Reuse the same proxy autodetection as run-client.sh so the two scripts behave
# identically on this machine.
if [[ -z "${https_proxy:-}${HTTPS_PROXY:-}" ]] && command -v ss >/dev/null 2>&1 \
    && ss -ltn 2>/dev/null | grep -q '127.0.0.1:7897'; then
  export http_proxy=http://127.0.0.1:7897
  export https_proxy=http://127.0.0.1:7897
  export HTTP_PROXY="$http_proxy"
  export HTTPS_PROXY="$https_proxy"
  no_proxy="localhost,127.0.0.1"
  export no_proxy NO_PROXY="$no_proxy"
fi

mkdir -p "$MODS"

CONTROLLABLE="controllable-fabric-1.20.1-0.21.9.jar"
FRAMEWORK="framework-fabric-1.20.1-0.8.0.jar"

# name|url|sha256
DEPS=(
  "$CONTROLLABLE|https://mediafilez.forgecdn.net/files/7943/204/controllable-fabric-1.20.1-0.21.9.jar|2224f22bc6e1372f9fd8f7ba813eb7fd5b0506a0ce404784fe1216873b0a24d6"
  "$FRAMEWORK|https://mediafilez.forgecdn.net/files/7573/737/framework-fabric-1.20.1-0.8.0.jar|fb35570ec10ad863a391c3da969d2555f72bb75aa02fc0d12c504f7362a00f7a"
)

sha_of() { sha256sum "$1" | cut -d' ' -f1; }

failed=0
for entry in "${DEPS[@]}"; do
  IFS='|' read -r name url raw_sha <<<"$entry"
  target="$MODS/$name"

  if [[ -s "$target" && $FORCE -eq 0 ]]; then
    current="$(sha_of "$target")"
    if [[ "$current" == "$raw_sha" ]]; then
      echo "已存在且校验通过: $name"
      continue
    fi
    echo "已有文件校验不符，重新下载: $name" >&2
  fi

  if [[ "${1:-}" == "--offline" ]]; then
    echo "离线缓存缺少有效的 $name。请先运行 tools/client-test/fetch-deps.sh" >&2
    exit 1
  fi

  echo "下载 $name"
  if ! curl -fL --retry 3 --connect-timeout 20 -A "SuperbWarfare-fetch-deps" \
      -o "$target.partial" "$url"; then
    echo "下载失败: $name ($url)" >&2
    rm -f "$target.partial"
    failed=1
    continue
  fi

  if [[ "$(sha_of "$target.partial")" != "$raw_sha" ]]; then
    echo "下载内容校验失败（源文件已变化？）: $name" >&2
    echo "  期望 $raw_sha" >&2
    echo "  实际 $(sha_of "$target.partial")" >&2
    rm -f "$target.partial"
    failed=1
    continue
  fi
  mv -f "$target.partial" "$target"

  echo "完成: $name"
done

exit "$failed"

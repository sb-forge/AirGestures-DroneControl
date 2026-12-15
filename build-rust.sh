#!/usr/bin/env bash
# Fetch the revision-matched band-core sources and build the Android JNI bridge.
set -euo pipefail
repo=$(cd -- "$(dirname -- "$0")" && pwd)
core="$repo/rust/band-core"
patch="$repo/rust/patches/band-core.patch"
rev=c94a5d48146f01b4bd619139ad6eb0fd7156ae95
ndk_version=28.2.13676358

case "$#:${1:-}" in
  0:|1:--prepare-only) ;;
  *) printf "Usage: %s [--prepare-only]\n" "$0" >&2; exit 2 ;;
esac

if [[ ! -e "$core" ]]; then
    lock="$repo/rust/.band-core-setup"
    mkdir "$lock" || { echo "Another band-core setup is in progress (or left a stale lock)." >&2; exit 1; }
    trap 'rmdir "$lock" 2>/dev/null || true' EXIT
    if [[ ! -e "$core" ]]; then
        tmp=$(mktemp -d "$lock/checkout.XXXXXX")
        trap 'rm -rf -- "$tmp"; rmdir "$lock"' EXIT
        git -C "$tmp" init -q
        git -C "$tmp" fetch -q --depth=1 https://gitlab.com/896kb/band-core.git "$rev"
        [[ $(git -C "$tmp" rev-parse FETCH_HEAD) == "$rev" ]]
        git -C "$tmp" -c advice.detachedHead=false checkout -q --detach FETCH_HEAD
        git -C "$tmp" apply --check "$patch"
        git -C "$tmp" apply "$patch"
        mv "$tmp" "$core"
    fi
    rmdir "$lock"
    trap - EXIT
fi

if [[ ! -d "$core/.git" ]] || [[ $(git -C "$core" rev-parse HEAD) != "$rev" ]] ||
   ! git -C "$core" -c core.abbrev=40 diff --no-ext-diff --full-index --binary HEAD -- | cmp -s "$patch" - ||
   [[ -n $(git -C "$core" ls-files --others --exclude-standard) ]]; then
    echo "Existing band-core does not match the pinned, patched source. Move it aside and rerun." >&2
    exit 1
fi
[[ ${1:-} != --prepare-only ]] || exit 0

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
export ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-$sdk/ndk/$ndk_version}
if [[ ! -f "$ANDROID_NDK_HOME/source.properties" ]] ||
   ! grep -Eq "^Pkg[.]Revision[[:space:]]*=[[:space:]]*28[.]2[.]13676358[[:space:]]*$" "$ANDROID_NDK_HOME/source.properties"; then
    echo "Install Android NDK $ndk_version, or point ANDROID_NDK_HOME to that version." >&2
    exit 1
fi
cd "$repo/rust"
cargo ndk -t arm64-v8a -P 30 -o "$repo/app/src/main/jniLibs" build --locked --release -p bridge

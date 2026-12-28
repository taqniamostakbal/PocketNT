#!/usr/bin/env bash
# Runs the guest tests without a phone, on an ARM64 computer with Linux: the kernel is one static program that needs
# nothing of Android. GitHub does this for every pull request (.github/workflows/build.yml).
#
#   PNT_DIR=DIR scripts/test_local.sh [tests]     DIR holds pocketnt and rootfs/, which pntsetup makes
#
# It needs what a phone has: the time zones (scripts/local/tzdata.py), "sudo sysctl kernel.yama.ptrace_scope=0", without
# which no program starts another, and for the test of priorities "sudo prlimit --pid $$ --nice=40".
#
# Left out is what needs Android itself: its Vulkan driver, its sound, and a network that answers pings.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${PNT_DIR:?the directory with pocketnt and rootfs}"
names=("$@")
if [ ${#names[@]} -eq 0 ]; then
    for f in tests/guest/*.expected; do
        n=$(basename "$f" .expected)
        case $n in
            gpu | graphics | direct3d | video | sound | network | vk_smoke | vk_triangle | vk_objects) ;;
            *) names+=("$n") ;;
        esac
    done
fi
export PNT_DIR NO_BUILD=1 PATH="$PWD/scripts/local:$PATH"
exec ./scripts/test_device.sh "${names[@]}"

# Both Debian and native Termux use the same ANSI character-cell renderer.
robotix_render() (
    [ -t 1 ] || return 0
    [ -r "$ROBOTIX_DIR/workstation.awk" ] && [ -r "$ROBOTIX_DIR/rotor.frames" ] || return 0
    local robotix_size robotix_rows robotix_cols robotix_disk robotix_os robotix_release robotix_machine robotix_kernel robotix_cores
    robotix_size=$(stty size 2>/dev/null) || robotix_size=
    robotix_rows=${robotix_size%% *}
    robotix_cols=${robotix_size#* }
    [ "${robotix_rows:-0}" -gt 0 ] 2>/dev/null || robotix_rows=${LINES:-24}
    [ "${robotix_cols:-0}" -gt 0 ] 2>/dev/null || robotix_cols=${COLUMNS:-80}
    robotix_disk=$(LC_ALL=C df -Pk "$HOME" 2>/dev/null) || robotix_disk=
    robotix_os=Android
    if [ -r /etc/os-release ]; then
        robotix_os=$(. /etc/os-release; printf '%s' "${PRETTY_NAME:-Linux}")
    elif command -v getprop >/dev/null 2>&1; then
        robotix_release=$(getprop ro.build.version.release 2>/dev/null)
        robotix_os="Android${robotix_release:+ $robotix_release}"
    fi
    robotix_machine=$(uname -m 2>/dev/null) || robotix_machine=
    robotix_kernel=$(uname -r 2>/dev/null) || robotix_kernel=
    robotix_cores=$(getconf _NPROCESSORS_ONLN 2>/dev/null) || robotix_cores=
    # An interrupted animation must return the terminal to its primary screen.
    if [ "$1" = 1 ]; then
        trap 'printf "\033[?1049l"; exit 130' INT
        trap 'printf "\033[?1049l"; exit 143' TERM
    fi
    LC_ALL=C awk -v cols="$robotix_cols" -v lines="$robotix_rows" -v motion="$1" \
        -v os="$robotix_os" -v kernel="$robotix_kernel" -v arch="$robotix_machine" \
        -v cores="$robotix_cores" -v disk="$robotix_disk" -v simple="${NO_COLOR+x}" \
        -f "$ROBOTIX_DIR/workstation.awk" "$ROBOTIX_DIR/rotor.frames"
)

robotix_status() { robotix_render 0; }
robotix_spin() { robotix_render "${ROBOTIX_MOTION:-1}"; }

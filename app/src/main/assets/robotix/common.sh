# The original installation path is kept so upgrades preserve existing profiles.
raquaza() (
    local mode="${1:-dashboard}" size rows cols disk os host started=${RAQUAZA_STARTED:-0}
    case "$mode" in
        help|-h|--help)
            printf '%s\n' 'raquaza [specs|live|cpu|gpu|ram|help]' \
                '  raquaza       Show the startup dashboard' \
                '  specs         Show full host and development information' \
                '  live          Refresh CPU, memory and disk until Ctrl+C' \
                '  cpu|gpu|ram   Show diagnostics for one resource' \
                '  img <path>    Display an image in the terminal'
            return ;;
        dashboard|specs|live|cpu|gpu|ram) ;;
        *) printf 'Unknown command: %s. Run raquaza help.\n' "$mode" >&2; return 2 ;;
    esac
    host="${RAQUAZA_HOST_FILE:-$HOME/.termux/raquaza-host.tsv}"
    if [ ! -r "$host" ] && [ -r /mnt/termux/.termux/raquaza-host.tsv ]; then
        host=/mnt/termux/.termux/raquaza-host.tsv
    fi
    size=$(stty size 2>/dev/null) || size="24 80"
    rows=${size%% *}
    cols=${size#* }
    [ "${cols:-0}" -gt 0 ] 2>/dev/null || cols=80
    disk=$(df -Pk "$HOME" 2>/dev/null) || disk=
    os=Android
    [ ! -r /etc/os-release ] || os=$(. /etc/os-release; printf '%s' "${PRETTY_NAME:-Linux}")
    if [ "$mode" = live ] && [ ! -t 1 ]; then
        printf 'raquaza live requires an interactive terminal.\n' >&2
        return 2
    fi
    if [ "$mode" = live ]; then
        trap 'printf "\033[0m\n"; exit 130' INT
        trap 'printf "\033[0m\n"; exit 143' TERM
    fi
    LC_ALL=C awk -v mode="$mode" -v columns="$cols" -v rows="$rows" -v disk="$disk" \
        -v os="$os" -v host="$host" -v assets="$ROBOTIX_DIR" -v started="$started" \
        -v shell="${ZSH_VERSION:+Zsh $ZSH_VERSION}${BASH_VERSION:+Bash $BASH_VERSION}" \
        -v guest="${PROOT_TMP_DIR:-}${RAQUAZA_GUEST:-}" -v mono="${NO_COLOR+x}" \
        -f "$ROBOTIX_DIR/diagnostics.awk"
    [ "$mode" = specs ] || return
    printf '\nDEVELOPMENT\n'
    for tool in python3 node npm git rustc gcc clang ffmpeg convert; do
        if command -v "$tool" >/dev/null 2>&1; then
            printf '  %-12s %s\n' "$tool" "$("$tool" --version 2>/dev/null | head -n 1)"
        else
            printf '  %-12s N/A\n' "$tool"
        fi
    done
    if command -v dpkg-query >/dev/null 2>&1; then
        printf '  %-12s %s\n' 'Packages' "$(dpkg-query -W -f='${db:Status-Abbrev}\n' 2>/dev/null | awk '/^ii / {n++} END {print n+0}')"
    fi
    if [ -n "${RAQUAZA_GUEST:-}" ]; then
        printf '  %-12s %s\n' 'Guest usage' "$(du -shx --exclude=/mnt --exclude=/sdcard --exclude=/storage --exclude=/data --exclude=/dev --exclude=/proc --exclude=/sys / 2>/dev/null | awk 'NR==1{print $1}')"
    fi
)
: "${RAQUAZA_STARTED:=$(date +%s)}"
# Compatibility with existing shell shortcuts and documentation.
robotix_status() { raquaza "$@"; }

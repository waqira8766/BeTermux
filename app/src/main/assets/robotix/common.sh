robotix_status() {
    [ -t 1 ] || return 0
    local width cpu arch mem disk uptime os
    width=${COLUMNS:-}; if [ -z "$width" ]; then width=$(tput cols 2>/dev/null) || width=80; fi
    cpu=$(getconf _NPROCESSORS_ONLN 2>/dev/null) || cpu=unavailable
    arch=$(uname -m)
    mem=$(awk '/^MemTotal:/ { total=$2 } /^MemAvailable:/ { avail=$2 } END {
        if (total && avail) printf "%.1f / %.1f GiB used", (total-avail)/1048576, total/1048576
        else print "unavailable"
    }' /proc/meminfo 2>/dev/null)
    disk=$(df -Pk "$HOME" 2>/dev/null | awk 'NR==2 {printf "%.1f / %.1f GiB used", $3/1048576, $2/1048576}')
    uptime=$(awk '{printf "%dh %02dm", $1/3600, ($1%3600)/60}' /proc/uptime 2>/dev/null)
    os=Android
    if [ -r /etc/os-release ]; then
        os=$(. /etc/os-release; printf '%s' "${PRETTY_NAME:-Linux}")
    fi
    if [ "$width" -ge 56 ]; then
        printf '\033[36m%s\033[0m   %s\n' '    +-----+' 'R O B O T I X'
        printf '\033[36m%s\033[0m   %-9s %s\n' '   /     /|' 'OS' "$os"
        printf '\033[36m%s\033[0m   %-9s %s · %s online\n' '  +-----+ |' 'CPU' "$arch" "$cpu"
        printf '\033[36m%s\033[0m   %-9s %s\n' '  |  R  | +' 'RAM' "${mem:-unavailable}"
        printf '\033[36m%s\033[0m   %-9s %s\n' '  |     |/' 'Storage' "${disk:-unavailable}"
        printf '\033[36m%s\033[0m   %-9s %s\n' '  +-----+' 'Uptime' "${uptime:-unavailable}"
    else
        printf '\033[36mROBOTIX\033[0m\n%s\nCPU      %s · %s online\nRAM      %s\nStorage  %s\nUptime   %s\n' \
            "$os" "$arch" "$cpu" "${mem:-unavailable}" "${disk:-unavailable}" "${uptime:-unavailable}"
    fi
    printf '\n'
}

# Animate in a disposable alternate buffer on demand, with no startup or idle delay.
robotix_spin() (
    [ -t 1 ] || exit 0
    trap 'printf "\033[?1049l"' EXIT
    trap 'exit 130' INT
    trap 'exit 143' TERM HUP
    printf '\033[?1049h'
    local frame
    for frame in 0 1 2 3 2 1 0; do
        printf '\033[H\033[2J\033[36mROBOTIX\033[0m\n\n'
        case $frame in
            0) printf '%s\n' '    +-----+' '   /     /|' '  +-----+ |' '  |  R  | +' '  |     |/' '  +-----+' ;;
            1) printf '%s\n' '     +----+' '   /      |\' '  +-------+ |' '  |   R   | +' '  +-------+/' ;;
            2) printf '%s\n' '    +---+' '  /      /\' ' +------+  +' ' |  R   | /' ' +------+/' ;;
            3) printf '%s\n' '     +---+' '    /   /|' '   +---+ |' '   | R | +' '   |   |/' '   +---+' ;;
        esac
        sleep 0.06
    done
)

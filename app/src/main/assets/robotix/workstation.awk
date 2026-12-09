# ANSI workstation. All measurements come from this shell's Linux environment.
function tint(rgb) { return simple ? "" : esc "[38;2;" rgb "m" }
function pad(n, mark,    result,i) {
    for (i = 0; i < n; i++) result = result mark
    return result
}
function strip(str) { gsub(/[[:cntrl:]]/, "", str); return str }
function text(str, max) { return substr(strip(str), 1, max) }
function line(str) { printf "%s%s%s[K\r\n", str, reset, esc }
function rule(n) { return muted pad(n, "─") reset }
function fields(label, value, width,    gap) {
    gap = width - length(label) - length(value)
    return bright label pad(gap > 1 ? gap : 1, " ") accent value reset
}
function meter(value, total, width, color,    filled) {
    filled = total > 0 ? int(width * value / total + .5) : 0
    if (filled > width) filled = width
    if (filled < 0) filled = 0
    return color pad(filled, "▰") low pad(width - filled, "▰") reset
}
function gib(kib) { return sprintf("%.1f GiB", kib / 1048576) }
function pair(used, total) { return total > 0 ? gib(used) " / " gib(total) : "Unavailable" }
function fact(label, value, width) {
    return muted sprintf("%-13s", label) bright text(value != "" ? value : "Unavailable", width-13) reset
}
function sample_cpu(    first,cpu,n,column,total,idle,delta,busy) {
    if ((getline first < "/proc/stat") > 0) {
        n = split(first, cpu)
        if (cpu[1] == "cpu" && n >= 6) {
            for (column = 2; column <= 9 && column <= n; column++) total += cpu[column]
            idle = cpu[5] + cpu[6]
            delta = total - previous_total
            if (previous_total && delta > 0) {
                busy = 100 * (1 - (idle - previous_idle) / delta)
                if (busy >= 0 && busy <= 100) cpu_log[++samples] = busy
            }
            previous_total = total
            previous_idle = idle
        }
    }
    close("/proc/stat")
    if (!samples && (getline first < "/proc/loadavg") > 0) {
        split(first, cpu)
        if (cpu[1] ~ /^[0-9]+([.][0-9]+)?$/) load = cpu[1]
    }
    close("/proc/loadavg")
}
function cpu_label() { return !samples && load != "" ? "CPU load (1m)" : "CPU load" }
function cpu_reading() {
    if (samples) return sprintf("%.1f%%", cpu_log[samples])
    return load != "" ? load : "Unavailable"
}
function trace(    i,j,peak,out) {
    if (!samples) return muted "Unavailable" reset
    for (i = 1; i <= samples; i++) if (peak < cpu_log[i]) peak = cpu_log[i]
    peak = 10 * int((peak + 9.99) / 10)
    if (peak < 10) peak = 10
    for (i = 1; i <= samples; i++) {
        j = 1 + int(7 * cpu_log[i] / peak)
        out = out bars[j]
    }
    return accent out reset muted " / " peak "%" reset
}
function read_facts(    value,parts,i,n,rows,d) {
    while ((getline value < "/proc/meminfo") > 0) {
        split(value, parts)
        if (parts[1] == "MemTotal:") ram = parts[2]
        else if (parts[1] == "MemAvailable:") available = parts[2] + 0
    }
    close("/proc/meminfo")
    if (available == "" || available > ram) ram = 0
    used_ram = ram - available
    if ((getline value < "/proc/uptime") > 0) {
        split(value, parts)
        uptime = sprintf("%dh %02dm", int(parts[1]/3600), int(parts[1]/60)%60)
    }
    close("/proc/uptime")
    n = split(disk, rows, "\n")
    for (i = 2; i <= n; i++) {
        split(rows[i], d)
        if (d[2] ~ /^[0-9]+$/ && d[3] ~ /^[0-9]+$/ && d[4] ~ /^[0-9]+$/) {
            total_disk = d[2]; used_disk = d[3]; free_disk = d[4]
        }
    }
}
function art_row(frame, row,    data,i,level,prev,out) {
    data = atlas[frame, row]
    for (i = 1; i <= art_width; i++) {
        level = substr(data,i,1) + 0
        if (level != prev) out = out (level ? tones[level] : reset)
        out = out (level ? substr(shades,level,1) : " ")
        prev = level
    }
    return out reset
}
function plot_line(row, frame,    inside,spare) {
    if (row == 0) return rule(plot_width)
    spare = plot_width - art_width - 2
    inside = pad(int(spare/2), " ") art_row(frame, row-1) pad(spare-int(spare/2), " ")
    return muted "|" reset inside muted "|" reset
}
function graph_height() { return art_height + 2 }
function detail(i, width, abbreviated,    desc) {
    desc = cores ~ /^[0-9]+$/ ? cores " logical CPUs" : "CPU utilization"
    if (i == 1) return fields(cpu_label(),cpu_reading(),width)
    if (i == 2) return samples ? meter(cpu_log[samples],100,width,accent) : muted "Utilization unavailable" reset
    if (i == 3) return muted desc reset
    if (i == 4) return samples ? trace() : ""
    if (i == 5) return fields("Memory",pair(used_ram,ram),width)
    if (i == 6) return meter(used_ram,ram,width,accent)
    if (i == 7 && !abbreviated) return muted (ram ? gib(available) " available" : "Memory capacity unavailable") reset
    if (i == 8) return fields("Storage",pair(used_disk,total_disk),width)
    if (i == 9) return meter(used_disk,total_disk,width,warm)
    if (i == 10 && !abbreviated) return muted (total_disk ? gib(free_disk) " available on workspace" : "Storage capacity unavailable") reset
    if (i == 12) return bright "SYSTEM" reset
    if (i == 13) return fact("Distribution",os,width)
    if (i == 14) return fact("Kernel",kernel,width)
    if (i == 15) return fact("Architecture",arch,width)
    if (i == 16) return fact("Host uptime",uptime,width)
    return ""
}
function compact_details(width) {
    line(fields(cpu_label(),cpu_reading(),width))
    line(fields("Memory",pair(used_ram,ram),width))
    line(fields("Storage",pair(used_disk,total_disk),width))
    line(fact("Distribution",os,width))
    line(fact("Architecture",arch,width))
    line(fact("Host uptime",uptime,width))
}
function draw(frame, active,    i,last, caption) {
    if (columns < 38 || small) line(bright "ROBOTIX" reset accent " / SYSTEM WORKSTATION")
    else {
        for (i = 0; i < 3; i++) line(bright logo[i])
        line(accent "SYSTEM WORKSTATION" reset)
    }
    line(rule(columns))
    caption = art_width " x " art_height " cells"
    if (wide) {
        line(fields("ROTOR RENDER","ASCII / 3D",plot_width) "   " bright "RESOURCES" reset)
        for (i = 0; i <= art_height + 1 || i < 16; i++) {
            if (i == art_height + 1) last = rule(plot_width)
            else if (i <= art_height) last = plot_line(i, frame)
            else last = pad(plot_width," ")
            line(last "   " detail(i+1,metric_width,0))
        }
        line(muted caption reset pad(plot_width-length(caption)-13," ") accent (active ? "Spinning up" : "Rotor parked"))
    } else {
        line(fields("ROTOR RENDER","ASCII / 3D",columns))
        for (i = 0; i <= art_height; i++) line(plot_line(i,frame))
        line(rule(plot_width))
        if (small) compact_details(columns)
        else {
            line(fields(caption,active ? "Spinning up" : "Rotor parked", columns))
            line(bright "RESOURCES")
            for (i = 1; i <= 16; i++) if (detail(i,columns,1) != "") line(detail(i,columns,1))
        }
    }
    line(rule(columns))
}
BEGIN {
    esc = sprintf("%c",27)
    reset = simple ? "" : esc "[0m"
    bright = tint("228;238;234")
    accent = tint("163;233;195")
    muted = tint("150;173;166")
    low = tint("72;95;87")
    warm = tint("222;187;135")
    shades = ".,:;=+#%@"
    palette = "82;117;106 105;142;128 127;166;143 154;193;165 175;212;183 194;230;200 212;239;219 230;249;237 230;249;237"
    split(palette, rgb)
    for (i = 1; i <= 9; i++) tones[i] = tint(rgb[i])
    split("▁ ▂ ▃ ▄ ▅ ▆ ▇ █",bars," ")

    # Leave one column unused to avoid auto-wrap and reserve room for the next prompt.
    columns = cols-1
    wide = columns >= 80
    small = lines < 32 || columns < 37
    if (columns < 28 || lines < 14) {
        read_facts()
        sample_cpu()
        system("sleep 0.08")
        sample_cpu()
        line(bright "ROBOTIX")
        line(text(os,columns))
        line(text(cpu_label() "  " cpu_reading(),columns))
        line(text("RAM  " pair(used_ram,ram),columns))
        line(text("Disk " pair(used_disk,total_disk),columns))
        exit
    }
    plot_width = wide ? columns-35 : columns
    metric_width = columns-plot_width-3
    room = wide ? lines-10 : small ? lines-15 : lines-24
    if (room < 7) room = 7
    if (plot_width >= 72 && room >= 29) { art_width=68; art_height=29 }
    else if (plot_width >= 58 && room >= 23) { art_width=54; art_height=23 }
    else if (plot_width >= 50 && room >= 18) { art_width=46; art_height=18 }
    else if (plot_width >= 44 && room >= 15) { art_width=40; art_height=15 }
    else if (plot_width >= 38 && room >= 12) { art_width=34; art_height=12 }
    else if (plot_width >= 30 && room >= 9) { art_width=26; art_height=9 }
    else { art_width=22; art_height=7 }
    read_facts()
}
{
    sep = index($0,"|")
    split(substr($0,1,sep-1), key)
    if (key[1] == "word") logo[key[2]] = substr($0,sep+1)
    else if (key[1] == art_width) atlas[key[2],key[3]] = substr($0,sep+1)
}
END {
    if (columns < 28 || lines < 14) exit
    sample_cpu()
    # Use the alternate buffer only while animating. The parked result is emitted into scrollback.
    # On short terminals, use the maximum board height to decide whether an animated redraw can fit.
    board = graph_height() + (small ? 10 : 22)
    if (wide) board = (graph_height() > 16 ? graph_height() : 16) + (small ? 5 : 8)
    if (motion == "1" && board < lines) {
        printf "%s[?1049h",esc
        for (frame = 0; frame < 18; frame++) {
            if (frame) sample_cpu()
            printf "%s[H",esc
            draw(frame,1)
            fflush()
            system("sleep 0.08")
        }
        sample_cpu()
        printf "%s[?1049l",esc
    } else {
        system("sleep 0.08")
        sample_cpu()
    }
    draw(17,0)
}

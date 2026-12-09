function read_host(    line,at,key) {
    while ((getline line < host) > 0) {
        at=index(line,"\t")
        key=substr(line,1,at-1)
        if (at > 1) fields[key]=substr(line,at+1)
    }
    close(host)
}
function field(key) { return key in fields ? fields[key] : "N/A" }
function section(label) { return gold label reset }
function group(title, labels,   keys,n,i) {
    print ""
    print section(title)
    n=split(labels,keys,"|")
    for (i=1;i<=n;i++) print item(keys[i],field(keys[i]))
}
function item(label, value) { return dim sprintf("%-17s ",label) reset (value == "" ? "N/A" : value) }
function repeat(n,c,   s,i) { for (i=0;i<n;i++) s=s c; return s }
function meter(value,total,   n,width) {
    if (!(total>0)) return "N/A"
    width=columns>8 && columns<28 ? columns-7 : 20
    n=int(width*value/total+.5)
    return green repeat(n,"█") dim repeat(width-n,"░") reset sprintf(" %3.0f%%",100*value/total)
}
function gib(value) { return sprintf("%.1f GiB",value/1048576) }
function usage(used,total) { return total>0 ? gib(used) " / " gib(total) : "N/A" }
function facts(   line,a,i,n,raw) {
    while ((getline line < "/proc/meminfo") > 0) {
        split(line,a)
        memory[a[1]]=a[2]+0
    }
    close("/proc/meminfo")
    if (getline line < "/proc/uptime" > 0) {
        split(line,a); uptime=sprintf("%dh %02dm", int(a[1]/3600), int(a[1]/60)%60)
    }
    close("/proc/uptime")
    n=split(disk,raw,"\n")
    for(i=2;i<=n;i++) {
        split(raw[i],a)
        if (a[2] ~ /^[0-9]+$/ && a[3] ~ /^[0-9]+$/ && a[4] ~ /^[0-9]+$/) {
            storage=a[2]; storageUsed=a[3]; storageFree=a[4]
        }
    }
    ram=memory["MemTotal:"]
    if (!("MemAvailable:" in memory)) ram=0
    used=ram-memory["MemAvailable:"]
}
function cpu(   line,a,i,total,idle,delta) {
    if ((getline line < "/proc/stat")>0) {
        split(line,a)
        if (a[1]=="cpu") {
            for(i=2;i<=9;i++) total+=a[i]
            idle=a[5]+a[6]
            delta=total-prevTotal
            if(prevTotal>0 && delta>0 && idle>=prevIdle && idle-prevIdle<=delta)
                cpuValue=sprintf("%.1f%%",100*(1-(idle-prevIdle)/delta))
            prevTotal=total; prevIdle=idle
        }
    }
    close("/proc/stat")
}
# Under LC_ALL=C, count only leading UTF-8 bytes. Preserve complete glyphs.
function fit(value,width,   pos,ch,cells) {
    for (pos=1;pos<=length(value);pos++) {
        ch=substr(value,pos,1)
        if (ch !~ /[\200-\277]/ && ++cells > width) return substr(value,1,pos-1)
    }
    return value
}
function datum(label,value,width,   visible) {
    visible=label == "" ? 0 : 15
    return dim sprintf("%-*s",visible,label) reset fit(value,width-visible)
}
function dashboard(   file,wide,art,i,n,artWidth,rightSpace) {
    wide=columns>=76
    if (columns>=133 && rows>=56) { artWidth=72; file="/dragon-large.ansi" }
    else if (columns>=106 && rows>=46) { artWidth=58; file="/dragon-wide.ansi" }
    else if ((columns>=87 || (columns>=46 && columns<76)) && rows>=34) { artWidth=44; file="/dragon-medium.ansi" }
    else { artWidth=30; file="/dragon-small.ansi" }
    file=assets file
    rightSpace=wide ? columns-artWidth-5 : columns-1
    if (columns >= 55) {
        print green "█▀▀▀▄  ▄▀▀▀▄  ▄▀▀▀▄  █   █  ▄▀▀▀▄  ▀▀▀█▀  ▄▀▀▀▄" reset
        print green "█▀█▀   █▀▀▀█  █ ▄ █  █   █  █▀▀▀█   ▄▀    █▀▀▀█" reset
        print green "█  ▀▄  █   █  ▀▄▄▀▄  ▀▄▄▄▀  █   █  █▄▄▄▄  █   █" reset
        print gold "RAQUAZA" reset "  " dim "│  LINUX WORKSTATION" reset
    } else {
        print green "R A Q U A Z A" reset "  " dim fit("│  LINUX WORKSTATION",columns-16) reset
    }
    print dim repeat(columns-1,"─") reset
    d[++n]=section("IDENTITY")
    d[++n]=datum("Device",field("Device"),rightSpace)
    d[++n]=datum("Android",field("Android"),rightSpace)
    d[++n]=datum("Distribution",os,rightSpace)
    d[++n]=datum("Environment",guest!=""?"Debian / PRoot":"Native",rightSpace)
    d[++n]=datum("Host kernel",field("Host kernel"),rightSpace)
    d[++n]=datum("Uptime",uptime,rightSpace)
    d[++n]=datum("Display",field("Display"),rightSpace)
    d[++n]=""
    d[++n]=section("COMPUTE")
    d[++n]=datum("SoC",field("SoC"),rightSpace)
    d[++n]=datum("CPU load",cpuValue!=""?cpuValue:field("CPU load"),rightSpace)
    d[++n]=datum("GPU",field("GPU model") " · " field("GPU load"),rightSpace)
    d[++n]=""
    d[++n]=section("CAPACITY")
    d[++n]=datum("Memory",usage(used,ram),rightSpace)
    d[++n]=meter(used,ram)
    d[++n]=datum("Storage",usage(storageUsed,storage),rightSpace)
    d[++n]=meter(storageUsed,storage)
    d[++n]=""
    d[++n]=section("SESSION")
    d[++n]=datum("Battery",field("Battery"),rightSpace)
    d[++n]=datum("Network",field("Connection"),rightSpace)
    d[++n]=datum("Shell",shell,rightSpace)
    i=0
    if (columns>=32 && (mode!="live" || wide)) {
        while ((getline art < file)>0) {
            if (mono) gsub(/\033\[[0-9;]*m/,"",art)
            if (wide) {
                printf "%s%s    %s\033[K\n",art,reset,d[++i]
            } else print art reset
        }
    }
    close(file)
    while (i<n) print (wide?repeat(artWidth+4," "):"") d[++i] "\033[K"
    print dim fit("raquaza specs  ·  raquaza live  ·  raquaza help",columns-1) reset
}
BEGIN {
    e=sprintf("%c",27)
    if (!mono) {
        reset=e "[0m"; green=e "[38;2;117;226;164m"; gold=e "[38;2;231;205;133m"; dim=e "[38;2;139;166;157m"
    }
    read_host()
    facts()
    cpu()
    if (mode=="live") {
        for (;;) {
            system("sleep 1")
            facts(); cpu()
            printf "%s[H%s[2J",e,e
            print section("RAQUAZA  /  LIVE")
            print item("CPU load",cpuValue!=""?cpuValue:"N/A")
            print item("GPU / host sample",field("GPU load") " · " field("Host sample"))
            print item("Memory",usage(used,ram))
            print item("",meter(used,ram))
            print item("Storage",usage(storageUsed,storage))
            print item("",meter(storageUsed,storage))
            print "Ctrl+C to close"
            fflush()
        }
    }
    if (mode=="dashboard" || mode=="cpu" || mode=="specs") {
        system("sleep 0.08")
        cpu()
    }
    if (mode=="dashboard") { dashboard(); exit }
    print section("RAQUAZA  /  " toupper(mode))
    if (mode=="specs") {
        print item("Distribution",os)
        print item("Environment",guest!=""?"PRoot":"Native")
        print item("Shell",shell)
        print item("System uptime",uptime)
        print item("Session uptime",started>0 ? (systime()-started) " s" : "N/A")
        print item("Host sample",field("Host sample"))
        group("DEVICE", "Device|Android|Host kernel|Architecture|Display")
        group("PROCESSOR", "SoC|CPU model|CPU part IDs|CPU cores|CPU clusters|CPU load|CPU load source|App CPU|Per-core load|CPU MHz current / max|CPU temperature")
        group("GRAPHICS", "GPU model|GPU manufacturer|GPU architecture|GPU load|GPU load source|GPU MHz current / max|GPU temperature|OpenGL ES|Vulkan|Graphics driver")
        group("POWER", "Battery|Battery temperature|Battery voltage|Battery power|Thermal status")
        group("CONNECTIVITY", "Connection|Wi-Fi signal|Network rate")
        group("ANDROID CAPACITY", "RAM|Android storage")
        print ""
        print section("LINUX CAPACITY")
    }
    if (mode=="specs"||mode=="cpu") {
        print item("Linux CPU load",cpuValue!=""?cpuValue:"N/A")
        if (mode=="cpu")
            group("ANDROID HOST", "SoC|CPU model|CPU part IDs|Architecture|CPU cores|CPU clusters|CPU load source|App CPU|Per-core load|CPU MHz current / max|CPU temperature")
    }
    if (mode=="gpu") {
        group("ANDROID HOST", "GPU model|GPU manufacturer|GPU architecture|GPU load|GPU load source|GPU MHz current / max|GPU temperature|OpenGL ES|Vulkan|Graphics driver")
    }
    if (mode=="specs"||mode=="ram") {
        print item("RAM",usage(used,ram))
        print item("RAM available",ram?gib(memory["MemAvailable:"]):"N/A")
        print item("",meter(used,ram))
        print item("Swap",memory["SwapTotal:"]==0 && ("SwapTotal:" in memory)?"Disabled":usage(memory["SwapTotal:"]-memory["SwapFree:"],memory["SwapTotal:"]))
        while ((getline line < "/proc/swaps")>0) if (line ~ /zram/) {
            split(line, swap)
            print item("ZRAM swap", swap[1] " · " usage(swap[4],swap[3]))
            device=swap[1]
            sub(/^.*\//,"",device)
            if (device ~ /^zram[0-9]+$/) {
                stats="/sys/block/" device "/mm_stat"
                if ((getline compressed < stats)>0) {
                    split(compressed, mm)
                    if (mm[3] ~ /^[0-9]+$/) print item("ZRAM physical",gib(mm[3]/1024))
                }
                close(stats)
            }
            zram=1
        }
        close("/proc/swaps")
        if (!zram) print item("ZRAM swap","N/A")
        print item("Storage",usage(storageUsed,storage))
        print item("Storage free",storage?gib(storageFree):"N/A")
        print item("",meter(storageUsed,storage))
    }
}

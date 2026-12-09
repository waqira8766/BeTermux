function read_host(    line,at,key) {
    while ((getline line < host) > 0) {
        at=index(line,"\t")
        key=substr(line,1,at-1)
        if (at > 1 && !(key in fields)) order[++count]=key
        if (at > 1) fields[key]=substr(line,at+1)
    }
    close(host)
}
function field(key) { return key in fields ? fields[key] : "N/A" }
function section(label) { return gold label reset }
function item(label, value) { return dim sprintf("%-17s ",label) reset (value == "" ? "N/A" : value) }
function repeat(n,c,   s,i) { for (i=0;i<n;i++) s=s c; return s }
function meter(value,total,   n) {
    if (!(total>0)) return "N/A"
    n=int(20*value/total+.5)
    return green repeat(n,"▰") dim repeat(20-n,"▰") reset sprintf(" %3.0f%%",100*value/total)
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
function dashboard(   file,wide,pad,art,i,n,safe) {
    wide=columns>=91
    file=assets (wide ? "/dragon-wide.ansi" : "/dragon-small.ansi")
    if (columns >= 55) {
        print green "█▀▀▀▄  ▄▀▀▀▄  ▄▀▀▀▄  █   █  ▄▀▀▀▄  ▀▀▀█▀  ▄▀▀▀▄" reset
        print green "█▀█▀   █▀▀▀█  █ ▄ █  █   █  █▀▀▀█   ▄▀    █▀▀▀█" reset
        print green "█  ▀▄  █   █  ▀▄▄▀▄  ▀▄▄▄▀  █   █  █▄▄▄▄  █   █" reset
        print gold "RAQUAZA" reset "  " dim "│  LINUX WORKSTATION" reset
    } else {
        print green "R A Q U A Z A" reset "  " dim "│  LINUX WORKSTATION" reset
    }
    print dim repeat(columns>100?100:columns-1,"─") reset
    d[++n]=section("SYSTEM")
    d[++n]=item("Device",field("Device"))
    d[++n]=item("Android",field("Android"))
    d[++n]=item("Linux",os)
    d[++n]=item("Environment",guest!=""?"PRoot":"Native")
    d[++n]=item("Host kernel",field("Host kernel"))
    d[++n]=item("Uptime",uptime)
    d[++n]=item("Display",field("Display"))
    d[++n]=section("RESOURCES")
    d[++n]=item("CPU",cpuValue!=""?cpuValue:field("CPU load"))
    d[++n]=item("Memory",usage(used,ram))
    d[++n]=item("",meter(used,ram))
    d[++n]=item("Storage",usage(storageUsed,storage))
    d[++n]=item("",meter(storageUsed,storage))
    d[++n]=item("GPU",field("GPU model") " · " field("GPU load"))
    d[++n]=item("Battery",field("Battery"))
    d[++n]=item("Connection",field("Connection"))
    d[++n]=item("Shell",shell)
    i=0
    if (columns>=32 && (mode!="live" || wide)) {
        while ((getline art < file)>0) {
            if (mono) gsub(/\033\[[0-9;]*m/,"",art)
            if (wide) {
                safe=art; gsub(/\033\[[0-9;]*m/,"",safe)
                # Each cached row has exactly 44 screen cells.
                printf "%s%s  %s\033[K\n",art,reset,d[++i]
            } else print art reset
        }
    }
    close(file)
    while (i<n) print (wide?repeat(46," "):"") d[++i] "\033[K"
    print dim "raquaza specs  ·  raquaza live  ·  raquaza help" reset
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
        for(i=1;i<=count;i++) print item(order[i],fields[order[i]])
    }
    if (mode=="specs"||mode=="cpu") {
        print item("CPU load",cpuValue!=""?cpuValue:field("CPU load"))
        split("SoC|Architecture|CPU cores|CPU clusters|Per-core load|CPU MHz current / max|CPU temperature",keys,"|")
        if (mode=="cpu") for(i=1;i<=7;i++) print item(keys[i],field(keys[i]))
    }
    if (mode=="gpu") {
        split("GPU model|GPU manufacturer|GPU architecture|GPU load|GPU MHz current / max|GPU temperature|OpenGL ES|Vulkan|Graphics driver",keys,"|")
        for(i=1;i<=9;i++) print item(keys[i],field(keys[i]))
    }
    if (mode=="specs"||mode=="ram") {
        print item("RAM",usage(used,ram))
        print item("RAM available",ram?gib(memory["MemAvailable:"]):"N/A")
        print item("",meter(used,ram))
        print item("Swap",memory["SwapTotal:"]==0 && ("SwapTotal:" in memory)?"Disabled":usage(memory["SwapTotal:"]-memory["SwapFree:"],memory["SwapTotal:"]))
        while ((getline line < "/proc/swaps")>0) if (line ~ /zram/) print item("ZRAM",line)
        close("/proc/swaps")
        print item("Storage",usage(storageUsed,storage))
        print item("Storage free",storage?gib(storageFree):"N/A")
        print item("",meter(storageUsed,storage))
    }
}

#!/bin/bash
# sim.sh <file.prg> <device>: starts the display and the watch simulator if needed, and loads a watch app
cd ~/patreon-media; export DISPLAY=:9; SDK=~/.Garmin/ConnectIQ/Sdks/connectiq-sdk-lin-9.3.1-2026-12-07-7ab200325/bin
up(){ [ -f "$1" ] && kill -0 "$(cat "$1")" 2>/dev/null; }
up clips/xvnc.pid || { setsid nohup Xvnc :9 -geometry 1000x1200 -depth 24 -SecurityTypes None -localhost -interface 127.0.0.1 > clips/xvnc.log 2>&1 & echo $! > clips/xvnc.pid; sleep 2; }
up clips/monkeydo.pid && kill "$(cat clips/monkeydo.pid)"
if [ "$3" = fresh ] && up clips/sim.pid; then kill "$(cat clips/sim.pid)"; sleep 2; fi
up clips/sim.pid || { setsid nohup $SDK/simulator > clips/sim.log 2>&1 & echo $! > clips/sim.pid; sleep 5; }
setsid nohup $SDK/monkeydo "$1" "$2" > clips/monkeydo.log 2>&1 & echo $! > clips/monkeydo.pid
sleep 14; import -window root clips/raw/w.png; cat clips/monkeydo.log | tail -3

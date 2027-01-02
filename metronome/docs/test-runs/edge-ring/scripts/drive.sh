#!/bin/bash
# drive.sh <device>: run the normal build and take the screenshots (see drive.py)
d=$1
Xvnc :20 -geometry 1000x1200 -depth 24 -SecurityTypes None -localhost >/tmp/x.log 2>&1 &
for i in $(seq 20); do [ -S /tmp/.X11-unix/X20 ] && break; sleep .2; done
printf "BleState=0\nUseHttpsRequirements=0\n" > ~/.Garmin/ConnectIQ/simulator.ini
export GDK_BACKEND=x11
/sdk/bin/simulator >/tmp/sim.log 2>&1 &
for i in $(seq 40); do ss -ltn | grep -q ":1234 " && break; sleep .25; done
sleep 1
timeout 78 /sdk/bin/monkeydo /prg/app-$d.prg $d > /run-out/app-$d.log 2>&1 &
sleep 9; timeout 62 python3 /run-out/drive.py $d

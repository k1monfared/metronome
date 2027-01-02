#!/bin/bash
# tests.sh <device>: unit tests for one device
d=$1
Xvnc :20 -geometry 1000x1200 -depth 24 -SecurityTypes None -localhost >/tmp/x.log 2>&1 &
for i in $(seq 20); do [ -S /tmp/.X11-unix/X20 ] && break; sleep .2; done
printf "BleState=${BLE:-0}\nUseHttpsRequirements=0\n" > ~/.Garmin/ConnectIQ/simulator.ini
export GDK_BACKEND=x11
/sdk/bin/simulator >/tmp/sim.log 2>&1 &
for i in $(seq 40); do ss -ltn | grep -q ":1234 " && break; sleep .25; done
sleep 1
log=/run-out/tests-$d$2.log
timeout 60 /sdk/bin/monkeydo /prg/test-$d.prg $d -t > $log 2>&1 &
# monkeydo keeps running after the summary, so stop waiting once the summary line is there.
for i in $(seq 240); do grep -qE "^(PASSED|FAILED) \(" $log && break; jobs -r %3 >/dev/null 2>&1 || break; sleep .25; done
import -window root /run-out/after-tests-$d$2.png
grep -E "PASS|FAIL|ERROR|Ran|Error|Unable" /run-out/tests-$d$2.log | tail -120
echo "peak MB: $(( $(cat /sys/fs/cgroup/memory.peak) / 1048576 ))"

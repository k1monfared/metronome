#!/bin/bash
# box.sh <name> <script> [args]: run a script in a container with its own /tmp, display and network, no published ports
N=$1; shift
R=${RUN:-$HOME/public/metronome-edge-ring-run}; C=$HOME/.Garmin/ConnectIQ
SDK=${SDK:-$C/Sdks/connectiq-sdk-lin-9.3.1-2026-12-07-7ab200325}
exec docker run --rm --pull never --name "$N" --network ${NET:-none} --user 1000:1000 \
  --cap-drop ALL --memory 1400m --cpus 3 --shm-size 128m \
  -v /usr:/usr:ro -v /etc/ld.so.cache:/etc/ld.so.cache:ro -v /etc/fonts:/etc/fonts:ro \
  -v /etc/alternatives:/etc/alternatives:ro -v /etc/passwd:/etc/passwd:ro \
  $(for j in /etc/java-*; do [ -d $j ] && echo "-v $j:$j:ro"; done) \
  --tmpfs /tmp:exec,mode=1777 --tmpfs /home/k1:uid=1000,gid=1000,exec --tmpfs /home/k1/.Garmin/ConnectIQ:uid=1000,gid=1000 -v $C/Fonts:/home/k1/.Garmin/ConnectIQ/Fonts:ro \
  -v $SDK:/sdk:ro -v $C/Devices:/home/k1/.Garmin/ConnectIQ/Devices:ro \
  -v $R/prg:/prg:ro -v $R:/run-out \
  -v /etc/X11:/etc/X11:ro -e __EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/50_mesa.json -e __GLX_VENDOR_LIBRARY_NAME=mesa -e LIBGL_ALWAYS_SOFTWARE=1 -e BLE -e HOME=/home/k1 -e DISPLAY=:20 -e JAVA_TOOL_OPTIONS=-Xmx256m -w /tmp \
  python:3.12-slim /bin/bash "$@"

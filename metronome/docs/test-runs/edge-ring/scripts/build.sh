#!/bin/bash
# build.sh [parallel, default 3]: compile the test and the normal build for the four devices, each in its own folder.
# The .prg files go to $RUN/prg. Set REPO, RUN, SDK and KEY to override the defaults.
REPO=${REPO:-$HOME/public/metronome-edge-ring-test}
export RUN=${RUN:-$HOME/public/metronome-edge-ring-run}
export SDK=${SDK:-$HOME/.Garmin/ConnectIQ/Sdks/connectiq-sdk-lin-9.3.1-2026-12-07-7ab200325}
export KEY=${KEY:-$HOME/.Garmin/keys/developer_key.der}
cd "$REPO/metronome" || exit 1
mkdir -p "$RUN/prg"; rm -f "$RUN"/prg/{test,app}-*.prg   # so a failed build cannot leave an old file to test
one() {
  k=$1; d=$2; out=$RUN/build/$k-$d; mkdir -p "$out"; t=; [ "$k" = test ] && t=-t
  "$SDK/bin/monkeyc" -f monkey.jungle -o "$out/$k-$d.prg" -y "$KEY" -d "$d" $t > "$out/build.log" 2>&1
  r=$?; echo "== $k $d exit $r"; grep -E "ERROR|BUILD|rror occ" "$out/build.log" | head -20
  [ $r = 0 ] && cp "$out/$k-$d.prg" "$RUN/prg/"; return $r
}
export -f one
for k in test app; do for d in fr55 instinct2 fenix8solar51mm venusq2; do echo "$k $d"; done; done |
  xargs -P "${1:-3}" -I{} bash -c 'one {}'

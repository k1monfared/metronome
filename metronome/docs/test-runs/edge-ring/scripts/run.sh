#!/bin/bash
# run.sh: build, run the unit tests on four devices and take the screenshots on three, four simulators at a time.
# Exits with an error if a build fails or any device does not report all tests passed.
here=$(cd "$(dirname "$0")" && pwd)
export REPO=${REPO:-$(cd "$here" && git rev-parse --show-toplevel)}
export RUN=${RUN:-$HOME/public/metronome-edge-ring-run}
mkdir -p "$RUN"; cp "$here"/*.sh "$here"/*.py "$RUN/"; cd "$RUN" || exit 1
[ -d shots ] && mv shots "shots-before-$(date +%Y%m%d-%H%M%S)"
rm -f tests-*.log app-*.log
echo "commit $(git -C "$REPO" rev-parse HEAD), uncommitted changes to tracked files: $(git -C "$REPO" status --porcelain -uno | wc -l)" | tee run.txt
bash build.sh || exit 1
printf '%s\n' "drive instinct2" "drive fr55" "drive fenix8solar51mm" "tests fr55" "tests instinct2" "tests fenix8solar51mm" "tests venusq2" |
  xargs -P 4 -I{} bash -c 'set -- {}; bash box.sh er-$1-$2 /run-out/$1.sh $2 > out-$1-$2.txt 2>&1'
bad=0
for d in fr55 instinct2 fenix8solar51mm venusq2; do
  line=$(grep -E '^(PASSED|FAILED) \(' tests-$d.log); echo "$d: ${line:-no summary}"
  [[ $line == "PASSED (passed="*", failed=0, errors=0)" ]] || bad=1
done | tee -a run.txt
grep -qvE '^commit|PASSED \(passed=[0-9]+, failed=0, errors=0\)$' run.txt && bad=1
for d in fr55 instinct2 fenix8solar51mm; do echo "$d: $(ls shots/$d 2>/dev/null | wc -l) screenshots"; done
exit $bad

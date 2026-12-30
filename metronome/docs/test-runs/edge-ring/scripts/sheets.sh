#!/bin/bash
# sheets.sh: put the screenshots of the last run together into the pictures in ../screenshots, written to $RUN/sheets.
RUN=${RUN:-$HOME/public/metronome-edge-ring-run}; O=$RUN/sheets; mkdir -p "$O"; cd "$RUN/shots" || exit 1
sheet() {
  cd "$1" || exit 1
  montage -label "%t" $(ls 00-start.png dots4-run0[0-9].png 2>/dev/null | awk 'NR%2==1') 03-menu-edge.png \
    $(for n in 3 4 7; do ls beats$n-stopped.png; ls beats$n-run*.png | awk -v n=$n 'NR%(n==7?3:2)==1'; done) \
    $(ls beats16-stopped.png 2>/dev/null) -resize "$2" -tile 7x -geometry +5+5 -background "#446" "$O/$1.png"
}
(sheet instinct2 264x) & (sheet fr55 208x) & (sheet fenix8solar51mm 208x) &
(cd instinct2 && montage beats3-stopped.png beats16-stopped.png beats7-stopped.png dots4-run00.png \
  -filter point -resize 400% -tile 2x -geometry +8+8 -background "#446" "$O/instinct2-closeup.png") &
wait; ls -l "$O"

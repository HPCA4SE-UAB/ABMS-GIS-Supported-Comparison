#!/bin/bash
N_RUN=5
LAUNCHER="./NetLogo-6.4.0-64/netlogo-headless.sh"
MODEL="RoadTraffic.nlogo"
PARAM="parameters.xml"

times=()
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    (bash $LAUNCHER --model $MODEL --setup-file $PARAM --experiment benchmark \
    --min-pxcor 0 --max-pxcor 99 --min-pycor 0 --max-pycor 99 --threads 1)
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "NetLogo (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc
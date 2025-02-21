#!/bin/bash
N_RUN=5

times=()
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    java RoadTraffic
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "GeoMason (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc
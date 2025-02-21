#!/bin/bash
N_RUN=5

times=()
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    /home/moreno/mason/openmpi-4.0.5/install/bin/mpirun -np 4 java RoadTraffic
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "Distributed GeoMason (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc
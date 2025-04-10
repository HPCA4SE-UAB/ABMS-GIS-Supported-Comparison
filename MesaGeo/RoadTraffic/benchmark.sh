#!/bin/bash
N_RUN=2

rm output.txt output_.txt
times=()
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    python3 app2.py >> output.txt
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "MesaGeo total time (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc

# Initialization of variables
count=0
total_stepTime=0

grep nstep output.txt > output_.txt

# Loop to read each line from the file
while IFS= read -r line; do
  # Extraction of "System time" value using awk
  current_stepTime=$(echo "$line" | awk '{print $4}')
  total_stepTime=$(echo "$total_stepTime + $current_stepTime" | bc)
  count=$((count + 1))
done < output_.txt

# Calculate and display the average time
if [[ $count -gt 0 ]]; then
  average_diff=$(echo "scale=4; $total_stepTime / $count" | bc)
  echo "MesaGeo average step (ms):" $(echo "scale=4; $average_diff / 1000.0" | bc)
else
  echo "MesaGeo: not enough data to calculate the average step time."
fi

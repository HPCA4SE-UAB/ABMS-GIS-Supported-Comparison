#!/bin/bash
N_RUN=2
LAUNCHER="./NetLogo-6.4.0-64/netlogo-headless.sh"
MODEL="RoadTraffic.nlogo"
PARAM="parameters.xml"

times=()
rm output.txt
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    (bash $LAUNCHER --model $MODEL --setup-file $PARAM --experiment benchmark \
    --min-pxcor 0 --max-pxcor 99 --min-pycor 0 --max-pycor 99 --threads 1 >> output.txt)
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done

# Calculate the median
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "NetLogo median total time (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc

# Calculate the average (mean)
sum=0
for time in "${times[@]}"; do
  sum=$(echo "$sum + $time" | bc)
done
average=$(echo "scale=6; $sum / $N_RUN" | bc) # scale=6 for more precision

echo -n "NetLogo average total time (ms): "
echo "$average * 0.000001" | bc

# Initialization of variables
prev_time=0
total_diff=0
count=0

# Loop to read each line from the file
while IFS= read -r line; do
  # Extraction of "System time" value using awk
  current_time=$(echo "$line" | awk '{print $4}')
  # If it's not the first line, calculate the difference and add it
  if [[ $(echo "$prev_time != 0" | bc) -eq 1 ]]; then
    diff=$(echo "$current_time - $prev_time" | bc)
    if [[ $(echo "$diff >= 0" | bc) -eq 1 ]]; then
      total_diff=$(echo "$total_diff + $diff" | bc)
      count=$((count + 1))
    fi
  fi
  # Update the previous time
  prev_time=$current_time
done < output.txt

# Calculate and display the average time
if [[ $count -gt 0 ]]; then
  average_diff=$(echo "scale=2; ($total_diff * 1000) / $count" | bc)
  echo "NetLogo average step (ms): $average_diff"
else
  echo "NetLogo: not enough data to calculate the average step time."
fi

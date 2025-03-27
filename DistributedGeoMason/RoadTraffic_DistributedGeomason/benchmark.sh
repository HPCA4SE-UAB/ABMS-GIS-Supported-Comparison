#!/bin/bash

#Adapt the following lines to your own paths
masonpath=/home/moreno/mason

N_RUN=5
max_rang=4
rm output.txt

times=()
for i in $( seq 1 $N_RUN )
do
    rm outputfolder -rf
    startt=`date +%s%N`
    $masonpath/openmpi-4.0.5/install/bin/mpirun -np $max_rang -output-filename outputfolder java --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.math=ALL-UNNAMED  --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.util.concurrent=ALL-UNNAMED --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.text=ALL-UNNAMED --add-opens=java.desktop/java.awt.geom=ALL-UNNAMED RoadTraffic 
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)

    for i in $(seq 0 "$((max_rang - 1))"); do
      cat "outputfolder/1/rank.${i}/stdout" | grep RoadTraffic >> output.txt
    done
done

# Calculate the median
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "Distributed GeoMason median total time (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc

# Calculate the average (mean)
sum=0
for time in "${times[@]}"; do
  sum=$(echo "$sum + $time" | bc)
done
average=$(echo "scale=6; $sum / $N_RUN" | bc) # scale=6 for more precision

echo -n "Distributed GeoMason average total time (ms): "
echo "$average * 0.000001" | bc

# Calculate the standard deviation
sum_squares=0
for time in "${times[@]}"; do
  diff=$(echo "scale=6; $time - $average" | bc)
  sum_squares=$(echo "scale=6; $sum_squares + ($diff * $diff)" | bc)
done
variance=$(echo "scale=6; $sum_squares / ($N_RUN - 1)" | bc) # Using N-1 for sample standard deviation
std_dev=$(echo "scale=6; sqrt($variance)" | bc -l) # -l to load math library

echo -n "Distributed GeoMason standard deviation (ms): "
echo "$std_dev * 0.000001" | bc

# Initialization of variables
prev_time=0
total_diff=0
count=0

# Loop to read each line from the file
while IFS= read -r line; do
  # Extraction of "System time" value using awk
  current_time=$(echo "$line" | awk '{print $5}')
  minseg=$(echo "$line" | awk '{print $4}')
# If it's not the first line, calculate the difference and add it
    if [ "$minseg" != "0:0" ]; then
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
  average_diff=$(echo "scale=2; $total_diff / ($count*1000000)" | bc)
  echo "Distributed GeoMason average step (ms): $average_diff"
else
  echo "Distributed GeoMason: not enough data to calculate the average step time."
fi

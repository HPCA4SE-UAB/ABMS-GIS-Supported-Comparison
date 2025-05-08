#!/bin/bash
N_RUN=5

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
echo -n "MesaGeo median total time (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc

# Calculate the average (mean)
sum=0
for time in "${times[@]}"; do
  sum=$(echo "$sum + $time" | bc)
done
average=$(echo "scale=6; $sum / $N_RUN" | bc) # scale=6 for more precision

echo -n "MesaGeo average total time (ms): "
echo "$average * 0.000001" | bc

# Calculate the standard deviation
sum_squares=0
for time in "${times[@]}"; do
  diff=$(echo "scale=6; $time - $average" | bc)
  sum_squares=$(echo "scale=6; $sum_squares + ($diff * $diff)" | bc)
done
variance=$(echo "scale=6; $sum_squares / ($N_RUN - 1)" | bc) # Using N-1 for sample standard deviation
std_dev=$(echo "scale=6; sqrt($variance)" | bc -l) # -l to load math library

echo -n "MesaGeo standard deviation (ms): "
echo "$std_dev * 0.000001" | bc


# Initialization of variables
count=0
total_stepTime=0
prev_time=0
total_diff=0
declare -a diff_array

grep nstep output.txt > output_.txt

# Loop to read each line from the file
while IFS= read -r line; do
  # Extraction of "System time" value using awk
  current_time=$(echo "$line" | awk '{print $4}')
  total_diff=$(echo "$total_diff + $current_time" | bc)
  diff_array+=("$current_time")
  count=$((count + 1))
done < output_.txt

# Calculate and display the average and standard deviation time
if [[ $count -gt 0 ]]; then
  # Calculate the average
  average_diff=$(echo "scale=2; $total_diff / $count" | bc)
  echo "MesaGeo average step (ms):" $(echo "scale=4; $average_diff / 1000.0" | bc) 
  # Calculate the standard deviation
  sum_squares=0
  average_diff=$(echo "scale=4; $average_diff / 1000.0" | bc)

  for diff in "${diff_array[@]}"; do
    dev=$(echo "scale=6; $diff - $average_diff" | bc)
    sum_squares=$(echo "scale=6; $sum_squares + ($dev * $dev)" | bc)
  done
  variance=$(echo "scale=6; $sum_squares / ($count - 1)" | bc)
  std_dev=$(echo "scale=6; sqrt($variance)" | bc -l)
  echo "MesaGeo standard deviation (ms): $(echo "scale=2; $std_dev" / 1000.0| bc)"
else
  echo "MesaGeo: not enough data to calculate the average step time."
fi

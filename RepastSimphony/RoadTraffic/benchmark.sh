#!/bin/bash
#Follow the following steps to run the benchmark
#1. Configure in Repast Simphony the scenario to run in batch mode
#2. Run the Batch RoadTRaffic Model in Repast Simphony
#3. Run the batch (this will create a foleder like /tmp/simphony_model_1742464929126)
#4. Copy this script to the folder created in step 3 and give execution permissions
#5. Go there and run the script ./benchmark.sh
#6. The script will run the model N_RUN times and will output the total time and the average time per step

run_repast_simphony() {
  java -Xmx512m -XX:+IgnoreUnrecognizedVMOptions \
    --add-opens java.base/java.lang.reflect=ALL-UNNAMED \
    --add-modules=ALL-SYSTEM \
    --add-exports=java.base/jdk.internal.ref=ALL-UNNAMED \
    --add-exports=java.base/java.lang=ALL-UNNAMED \
    --add-opens java.base/java.util=ALL-UNNAMED \
    --add-exports=java.xml/com.sun.org.apache.xpath.internal.objects=ALL-UNNAMED \
    --add-exports=java.xml/com.sun.org.apache.xpath.internal=ALL-UNNAMED \
    --add-opens java.base/java.lang=ALL-UNNAMED \
    -cp "../lib/*" repast.simphony.batch.InstanceRunner \
    -pxml ../scenario.rs/batch_params.xml \
    -scenario ../scenario.rs \
    -id $instance \
    -pinput ../localParamFile.txt
}

N_RUN=5
instance=0
instanceDir="instance_"$instance
begin=1
end=1
paramFile="unrolledParamFile.txt"
sed -n "$begin","$end"p "$paramFile" > localParamFile.txt
rm -rf $instanceDir
mkdir $instanceDir
cd $instanceDir
ln -s "../data" data  

times=()
for i in $( seq 1 $N_RUN )
do
    startt=`date +%s%N`
    #./repastwrapper.sh 6 1 0 unrolledParamFile.txt >> output.txt  
    run_repast_simphony >> output.txt
    endt=`date +%s%N`
    times+=(`expr $endt - $startt`)
done

# Calculate the median
readarray -t sorted < <(printf '%s\n' "${times[@]}" | sort)
echo -n "Repast Simphony median total time (ms): "
echo "${sorted[(`expr $N_RUN / 2 + $N_RUN % 2`)]} * 0.000001" | bc

# Calculate the average (mean)
sum=0
for time in "${times[@]}"; do
  sum=$(echo "$sum + $time" | bc)
done
average=$(echo "scale=6; $sum / $N_RUN" | bc) # scale=6 for more precision

echo -n "Repast Simphony average total time (ms): "
echo "$average * 0.000001" | bc

# Calculate the standard deviation
sum_squares=0
for time in "${times[@]}"; do
  diff=$(echo "scale=6; $time - $average" | bc)
  sum_squares=$(echo "scale=6; $sum_squares + ($diff * $diff)" | bc)
done
variance=$(echo "scale=6; $sum_squares / ($N_RUN - 1)" | bc) # Using N-1 for sample standard deviation
std_dev=$(echo "scale=6; sqrt($variance)" | bc -l) # -l to load math library

echo -n "Repast Simphony standard deviation (ms): "
echo "$std_dev * 0.000001" | bc

# Initialization of variables
prev_time=0
total_diff=0
count=0
declare -a diff_array

grep Time: output.txt > output_.txt

# Loop to read each line from the file
while IFS= read -r line; do
  # Extraction of "System time" value using awk
  current_time=$(echo "$line" | awk '{print $3}')
  minseg=$(echo "$line" | awk '{print $2}')
# If it's not the first line, calculate the difference and add it
    if [ "$minseg" != "1.0" ]; then
      diff=$(echo "$current_time - $prev_time" | bc)
       if [[ $(echo "$diff >= 0" | bc) -eq 1 ]]; then
         total_diff=$(echo "$total_diff + $diff" | bc)
         diff_array+=("$diff")
         count=$((count + 1))
       fi
    fi
  # Update the previous time
  prev_time=$current_time
done < output_.txt

# Calculate and display the average and standard deviation time
if [[ $count -gt 0 ]]; then
  # Calculate the average
  average_diff=$(echo "scale=2; $total_diff / ($count * 1000000)" | bc)
  echo "Repast Simphony average step (ms): $average_diff"
  # Calculate the standard deviation
  sum_squares=0
  for diff in "${diff_array[@]}"; do
    dev=$(echo "scale=6; $diff - $(echo "$average_diff * 1000000" | bc)" | bc)
    sum_squares=$(echo "scale=6; $sum_squares + ($dev * $dev)" | bc)
  done
  variance=$(echo "scale=6; $sum_squares / ($count - 1)" | bc)
  std_dev=$(echo "scale=6; sqrt($variance)" | bc -l)
  echo "Repast Simphony standard deviation (ms): $(echo "scale=2; $std_dev / 1000000" | bc)"
else
  echo "Repast Simphony: not enough data to calculate the average step time."
fi

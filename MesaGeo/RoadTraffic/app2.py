import sys
from mesa.visualization import Slider
from src.model.model import AgentsAndNetworks

import random
from datetime import datetime
import time

if __name__ == "__main__":
    campus = "ub"

    campus_params = {
        "ub": {"data_crs": "epsg:4326", "commuter_speed": 0.5, "zoom": 14},
        "gmu": {"data_crs": "epsg:2283", "commuter_speed": 0.4, "zoom": 16},
    }
    model_params = {
        "campus": "ub",
        "data_crs": "epsg:4326",
        "buildings_file": f"data/building2.shp",
        "walkway_file": f"data/road2.shp",
        "show_walkway": True,
        "num_commuters": Slider(
            "Number of Commuters", value=50, min=10, max=150, step=10
        ),
        "commuter_speed": Slider(
            "Commuter Walking Speed (m/s)",
            value=0.5,
            min=0.1,
            max=1.5,
            step=0.1,
        ),
    }


# Run 1 model of 1440 steps
log=True
random.seed(datetime.now().timestamp())

model=AgentsAndNetworks()

start_time = time.time()
if log == False:
   for i in range(0,1440):
      model.step()
else:
   for i in range(0, 1440):
      start_time_step=time.perf_counter()	
      model.step()
      end_time_step=time.perf_counter()
      execution_time_step_ms = (end_time_step - start_time_step) * 1000000      	
      print(f"nstep {i} (us): {execution_time_step_ms:.4f} us")

end_time=time.time()

execution_time_ms = (end_time - start_time) * 1000
print(f"Mesa RoadTraffic 1440 step (ms): {execution_time_ms:.4f} ms")

   
   



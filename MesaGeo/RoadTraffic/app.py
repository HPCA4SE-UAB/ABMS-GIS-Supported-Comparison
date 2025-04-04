import sys

from mesa.visualization import Slider, SolaraViz, make_plot_component
from mesa_geo.visualization import make_geospace_component
from src.model.model import AgentsAndNetworks
from src.visualization.utils import agent_draw, make_plot_clock

import timeit
import gc

setup = """
gc.enable()
from src.model.model import AgentsAndNetworks

import random
random.seed(42)
def runthemodel():
    model=AgentsAndNetworks()
    for i in range(0, 100):
      model.step()
seed = random.randint(1, 10000)
"""

#def parse_args():
#    campus = "ub"
#    if "--campus" in sys.argv:
#        campus = sys.argv[sys.argv.index("--campus") + 1]
#    return campus


if __name__ == "__main__":
#    campus = parse_args()

#    if campus == "ub":
#        data_file_prefix = "UB"
#    elif campus == "gmu":
#        data_file_prefix = "Mason"
#    else:
#        raise ValueError("Invalid campus name. Choose from ub or gmu.")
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
 #       "lakes_file": f"data/{campus}/hydrop.zip",
 #       "rivers_file": f"data/{campus}/hydrol.zip",
 #       "driveway_file": f"data/{campus}/{data_file_prefix}_Rds.zip",
 #       "output_dir": "outputs",
        "show_walkway": True,
 #       "show_lakes_and_rivers": True,
 #       "show_driveway": True,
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
#    model = AgentsAndNetworks()

    n_run = 100
    tt = timeit.Timer('runthemodel()',setup) 
    a = tt.repeat(n_run, 1)
    median_time = sorted(a)[n_run // 2 + n_run % 2]
    print("Mesa RoadTraffic (ms):", median_time*1e3)

    tt = timeit.Timer('runthemodel()',setup)
    a = tt.repeat(n_run, 1)
    median_time = sorted(a)[n_run // 2 + n_run % 2]
    print("Mesa RoadTraffic (ms):", median_time*1e3)

    page = SolaraViz(
        model,
        [
            make_geospace_component(agent_draw, zoom=campus_params[campus]["zoom"]),
            make_plot_clock,
            make_plot_component(["status_home", "status_work", "status_traveling"]),
            #make_plot_component(["friendship_home", "friendship_work"]),
        ],
        name="Agents and Networks",
        model_params=model_params,
    )

    page  # noqa

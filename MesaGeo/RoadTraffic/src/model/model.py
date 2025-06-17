import uuid
from functools import partial
from pathlib import Path

import geopandas as gpd
import mesa
import mesa_geo as mg
import pandas as pd
import numpy as np
from shapely.geometry import Point

from src.agent.building import Building
from src.agent.commuter import Commuter
from src.agent.geo_agents import Driveway, Walkway
from src.space.campus import Campus
from src.space.road_network import CampusWalkway

script_directory = Path(__file__).resolve().parent

def get_time(model) -> pd.Timedelta:
    return pd.Timedelta(days=model.day, hours=model.hour, minutes=model.minute)

def get_num_commuters_by_status(model, status: str) -> int:
    commuters = [
        commuter
        for commuter in model.agents_by_type[Commuter]
        if commuter.status == status
    ]
    return len(commuters)

class AgentsAndNetworks(mesa.Model):
    running: bool
    #schedule: mesa.time.RandomActivation
    show_walkway: bool
    current_id: int
    space: Campus
    walkway: CampusWalkway
    world_size: gpd.geodataframe.GeoDataFrame
    got_to_destination: int  # count the total number of arrivals
    num_commuters: int
    day: int
    hour: int
    minute: int
    datacollector: mesa.DataCollector

    def __init__(
        self,
        campus="ub",
        # data_crs="epsg:4326",
        # buildings_file=script_directory / "../../data/building2.shp",
        # walkway_file=script_directory / "../../data/road2.shp",
        data_crs="epsg:25831",
        buildings_file=script_directory / "../../data/buildings_barcelona_d.shp",
        walkway_file=script_directory / "../../data/roads_barcelona_d.shp",
#        driveway_file: str,
        num_commuters=100,
        commuter_speed=5.0, # km/k
        commuter_speed_min=5.0,  # km/h
        commuter_speed_max=10.0,  # km/h

        #model_crs="epsg:3857",
        model_crs="epsg:25831",
        show_walkway=False,
#        show_driveway=False,
    ) -> None:
        super().__init__()
        self.agents.shuffle_do("step")
        self.show_walkway = show_walkway
        self.data_crs = data_crs
        self.space = Campus(crs=model_crs)
        self.num_commuters = num_commuters

        Commuter.SPEED = (1000.0 / 60.0) * (commuter_speed_min + np.random.rand() * (commuter_speed_max - commuter_speed_min))

        self._load_buildings_from_file(buildings_file, crs=model_crs, campus=campus)
        self._load_road_vertices_from_file(walkway_file, crs=model_crs, campus=campus)
        self._set_building_entrance()
        self.got_to_destination = 0
        self._create_commuters()
        self.day = 0
        self.hour = 0
        self.minute = 0

        self.datacollector = mesa.DataCollector(
            model_reporters={
                "time": get_time,
                "status_home": partial(get_num_commuters_by_status, status="home"),
                "status_work": partial(get_num_commuters_by_status, status="work"),
                "status_traveling": partial(
                    get_num_commuters_by_status, status="transport"
                ),
            }
        )
        self.datacollector.collect(self)

    def _create_commuters(self) -> None:
        for _ in range(self.num_commuters):
            random_home = self.space.get_random_home()
            random_work = self.space.get_random_work()
            commuter = Commuter(
                #unique_id=uuid.uuid4().int,
                model=self,
                geometry=Point(random_home.centroid),
                crs=self.space.crs,
            )
            commuter.set_home(random_home)
            commuter.set_work(random_work)
            commuter.status = "home"
            self.space.add_commuter(commuter)
            #self.schedule.add(commuter)

    def _load_buildings_from_file(
        self, buildings_file: str, crs: str, campus: str
    ) -> None:

        buildings_df = gpd.read_file(buildings_file)
        buildings_df.index.name = "unique_id"
        buildings_df = buildings_df.set_crs(self.data_crs, allow_override=True).to_crs(
            crs
        )
        buildings_df["centroid"] = list(
            zip(buildings_df.centroid.x, buildings_df.centroid.y)
        )
        building_creator = mg.AgentCreator(Building, model=self, agent_kwargs={"nature": buildings_df["NATURE"]})
        
        buildings = building_creator.from_GeoDataFrame(buildings_df)
        self.space.add_buildings(buildings)

    def _load_road_vertices_from_file(
        self, walkway_file: str, crs: str, campus: str
    ) -> None:
        walkway_df = (
            gpd.read_file(walkway_file)
            .set_crs(self.data_crs, allow_override=True)
            .to_crs(crs)
        )
        self.walkway = CampusWalkway(campus=campus, lines=walkway_df["geometry"])
        if self.show_walkway:
            walkway_creator = mg.AgentCreator(Walkway, model=self)
            walkway = walkway_creator.from_GeoDataFrame(walkway_df)
            self.space.add_agents(walkway)

    def _set_building_entrance(self) -> None:
        for building in (
            *self.space.homes,
            *self.space.works,
            *self.space.other_buildings,
        ):
            building.entrance_pos = self.walkway.get_nearest_node(building.centroid)

    def step(self) -> None:
        self.__update_clock()
        self.agents.shuffle_do("step")
        self.datacollector.collect(self)

    def __update_clock(self) -> None:
        self.minute += 1
        if self.minute == 60:
            if self.hour == 23:
                self.hour = 0
                self.day += 1
            else:
                self.hour += 1
            self.minute = 0

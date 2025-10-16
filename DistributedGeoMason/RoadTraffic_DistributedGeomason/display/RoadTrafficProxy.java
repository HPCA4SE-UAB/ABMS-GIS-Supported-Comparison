 /*Road Traffic model for Distributed GeoMason based on the DCampusWorld example.
 This file is part of the ABMS-GIS-Supported-Comparison (https://github.com/xxxx).
 Copyright (c) 2025 Universitat Autònoma de Barcelona, Escola Universitària Salesiana de Sarrià, Universitat Oberta de Catalunya
 
 This program is free software: you can redistribute it and/or modify  
 it under the terms of the GNU General Public License as published by  
 the Free Software Foundation, version 3.

 This program is distributed in the hope that it will be useful, but 
 WITHOUT ANY WARRANTY; without even the implied warranty of 
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU 
 General Public License for more details.
 
  You should have received a copy of the GNU General Public License 
  along with this program. If not, see <http://www.gnu.org/licenses/>.
*/

//import sim.display.geo.*;
import sim.display.*;
import sim.field.geo.GeomVectorField;
import sim.portrayal.geo.GeomVectorFieldPortrayal;

public class RoadTrafficProxy extends SimStateProxy {
	private static final long serialVersionUID = 1;

	public RoadTrafficProxy(long seed) {
		super(seed);
		setRegistryHost("localhost");
		// setRegistryPort(5000);
	}

	// TODO
	double discretization = 6;

	//Continuous2DProxy agents = new Continuous2DProxy(discretization, 100, 100);
	GeomVectorContinuousStorageProxy agents = new GeomVectorContinuousStorageProxy(100, 100);

	public void start() {
		super.start();
		sleep = 5;
		//stepSize = 100;

		// TODO indexing. Needs to match same index ordering as...
//		registerFieldProxy(walkwaysPortrayal, 0);
//		registerFieldProxy(buildingPortrayal, 1);
//		registerFieldProxy(roadsPortrayal, 2);
		registerFieldProxy(agents, 0);
	}
}

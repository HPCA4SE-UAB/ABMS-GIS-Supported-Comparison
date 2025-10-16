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

import java.awt.Color;

import java.io.*;
import java.net.URL;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JFrame;

import com.vividsolutions.jts.geom.Envelope;

import sim.app.geo.campusworld.BuildingLabelPortrayal;
import sim.app.geo.campusworld.data.CampusWorldData;
import sim.app.geo.dcampusworld.DCampusWorld;
//import sim.app.geo.dcampusworld.data.DCampusWorldData;
import sim.display.Controller;
import sim.display.Display2D;
import sim.display.GUIState;
import sim.engine.SimState;
import sim.field.geo.GeomVectorField;
import sim.io.geo.ShapeFileImporter;
import sim.portrayal.continuous.ContinuousPortrayal2D;
import sim.portrayal.geo.GeomPortrayal;
import sim.portrayal.geo.GeomVectorFieldPortrayal;
import sim.portrayal.simple.MovablePortrayal2D;
import sim.portrayal.simple.OvalPortrayal2D;
import sim.util.Bag;
import sim.util.geo.GeomPlanarGraph;

public class RoadTrafficProxyWithUI extends GUIState {
	public Display2D display;
	public JFrame displayFrame;


	public GeomVectorField walkways = new GeomVectorField(DCampusWorld.width, DCampusWorld.height);
	public GeomVectorField roads = new GeomVectorField(DCampusWorld.width, DCampusWorld.height);
	public GeomVectorField buildings = new GeomVectorField(DCampusWorld.width, DCampusWorld.height);
	
	public Envelope MBR;
    GeomVectorFieldPortrayal walkwaysPortrayal = new GeomVectorFieldPortrayal();
    GeomVectorFieldPortrayal buildingPortrayal = new GeomVectorFieldPortrayal();
    GeomVectorFieldPortrayal roadsPortrayal = new GeomVectorFieldPortrayal();
    

	public GeomPlanarGraph network = new GeomPlanarGraph();
	public GeomVectorField junctions = new GeomVectorField(DCampusWorld.width, DCampusWorld.height); // nodes for intersections

	//ContinuousPortrayal2D agentPortrayal = new ContinuousPortrayal2D();
    private GeomVectorFieldPortrayal agentPortrayal = new GeomVectorFieldPortrayal();


	public static void main(String[] args) { new RoadTrafficProxyWithUI().createController(); }

	public RoadTrafficProxyWithUI() { 
		super(new RoadTrafficProxy(System.currentTimeMillis())); 
		loadStatic();
		}

	public RoadTrafficProxyWithUI(SimState state) { super(state); 
	loadStatic();
	}

	public static String getName() { return "RoadTraffic Proxy"; }

	// TODO What is this?
	public Object getSimulationInspectedObject() { return state; } // non-volatile

	// TODO?
	// public Controller createController() {//...}

	public void start() {
		super.start();
		setupPortrayals();
		// TODO: How to update display bounds
		// What happens when balancing changes the bounds?

//		try {
//			bounds = ((RoadTrafficProxy) state).bounds();
//			display.setSize(bounds.getWidth(), bounds.getHeight());
//		} catch (RemoteException | NotBoundException e) {
//			throw new RuntimeException(e);
//		}

	}

	public void load(SimState state) {
		super.load(state);
		setupPortrayals();
	}

	public void setupPortrayals() {
		
		
        walkwaysPortrayal.setField(walkways);
        walkwaysPortrayal.setPortrayalForAll(new GeomPortrayal(Color.CYAN,true));

        buildingPortrayal.setField(buildings);
        BuildingLabelPortrayal b = new BuildingLabelPortrayal(new GeomPortrayal(Color.DARK_GRAY,true), Color.BLUE);
        buildingPortrayal.setPortrayalForAll(b);
        
        roadsPortrayal.setField(roads);
        roadsPortrayal.setPortrayalForAll(new GeomPortrayal(Color.GRAY,true));

		agentPortrayal.setField(((RoadTrafficProxy) state).agents);
//        agentPortrayal.setPortrayalForAll(new GeomPortrayal(Color.RED,10.0,true));
//        agentPortrayal.setPortrayalForAll(new AdjustablePortrayal2D(new MovablePortrayal2D(basic)));

//        agentPortrayal.setPortrayalForAll(new OvalPortrayal2D(Color.RED,6.0));
		agentPortrayal.setPortrayalForAll(new MovablePortrayal2D(new OvalPortrayal2D(Color.RED, 6.0)));

		// reschedule the displayer
		display.reset();
		display.setBackdrop(Color.WHITE);

		// redraw the display
		display.repaint();
	}

	public void init(final Controller c) {
		super.init(c);

		// Make the Display2D
		display = new Display2D(DCampusWorld.width, DCampusWorld.height, this);

		// attach the portrayals
        display.attach(walkwaysPortrayal, "Walkways", true);
        display.attach(buildingPortrayal, "Buildings", true);
        display.attach(roadsPortrayal, "Roads", true);
		display.attach(agentPortrayal, "Agents", true);

		displayFrame = display.createFrame();
		displayFrame.setTitle(displayFrame.getTitle());
		c.registerFrame(displayFrame); // register the frame so it appears in the "Display" list
		displayFrame.setVisible(true);

		// specify the backdrop color -- what gets painted behind the displays
		display.setBackdrop(Color.WHITE);
	}

	public void quit() {
		super.quit();

		if (displayFrame != null)
			displayFrame.dispose();
		displayFrame = null; // let gc
		display = null; // let gc
	}
	
	void loadStatic()
	{
		try
		{
			System.out.println("reading buildings layer ...");

			// this Bag lets us only display certain fields in the Inspector, the non-masked
			// fields
			// are not associated with the object at all
			final Bag maskedBuildings = new Bag();
			maskedBuildings.add("NATURE");

			// read in the buildings GIS file
			
			File localShpFile = new File("../data/building.shp");
			File localDbfFile = new File("../data/building.dbf"); 
			final URL bldgGeometry = localShpFile.toURI().toURL();
			final URL bldgDB = localDbfFile.toURI().toURL();
			
			ShapeFileImporter.read(bldgGeometry, bldgDB, buildings, maskedBuildings);

			// We want to save the MBR so that we can ensure that all GeomFields
			// cover identical area.
			MBR = buildings.getMBR();

			System.out.println("reading roads layer");

			final Bag maskedRoad = new Bag();
			maskedRoad.add("FID");
			
			localShpFile = new File("../data/road.shp");
			localDbfFile = new File("../data/road.dbf");
			final URL roadGeometry = localShpFile.toURI().toURL();
			final URL roadDB = localDbfFile.toURI().toURL();
			ShapeFileImporter.read(roadGeometry, roadDB, roads);

			MBR.expandToInclude(roads.getMBR());

			// System.out.println("reading walkways layer");

			// final URL walkWayGeometry = CampusWorldData.class.getResource("data/bounds.shp");
			//final URL walkWayDB = CampusWorldData.class.getResource("data/bounds.dbf");
			// ShapeFileImporter.read(walkWayGeometry, walkWayDB, walkways);

			// MBR.expandToInclude(walkways.getMBR());

			System.out.println("Done reading data");

			// Now synchronize the MBR for all GeomFields to ensure they cover the same area
			buildings.setMBR(MBR);
			roads.setMBR(MBR);
			//walkways.setMBR(MBR);

			network.createFromGeomField(walkways);

			//addIntersectionNodes(network.nodeIterator(), junctions);

		}
		catch (final Exception ex)
		{
			Logger.getLogger(DCampusWorld.class.getName()).log(Level.SEVERE, null, ex);
		}
	}
}

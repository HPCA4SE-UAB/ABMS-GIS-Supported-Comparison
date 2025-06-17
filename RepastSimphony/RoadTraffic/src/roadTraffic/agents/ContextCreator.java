package roadTraffic.agents;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;
import java.lang.Math;

import org.geotools.coverage.Category;
import org.geotools.data.shapefile.ShapefileDataStore;
import org.geotools.data.simple.SimpleFeatureIterator;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.geotools.referencing.crs.DefaultGeographicCRS;
import org.geotools.util.NumberRange;
import org.opengis.feature.simple.SimpleFeature;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.MultiLineString;
import org.locationtech.jts.geom.MultiPolygon;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import repast.simphony.context.Context;
import repast.simphony.context.space.gis.GeographyFactoryFinder;
import repast.simphony.context.space.graph.NetworkBuilder;
import repast.simphony.dataLoader.ContextBuilder;
import repast.simphony.engine.environment.RunEnvironment;
import repast.simphony.engine.schedule.ISchedule;
import repast.simphony.engine.schedule.ScheduleParameters;
import repast.simphony.engine.schedule.ScheduledMethod;
import repast.simphony.gis.util.GeometryUtil;
import repast.simphony.parameter.Parameters;
import repast.simphony.space.gis.Geography;
import repast.simphony.space.gis.GeographyParameters;
import repast.simphony.space.gis.RepastCoverageFactory;
import repast.simphony.space.gis.WritableGridCoverage2D;
import repast.simphony.space.graph.Network;
import repast.simphony.space.graph.RepastEdge;

/**
 * ContextBuilder for the RoasTraffic model.
 */
public class ContextCreator implements ContextBuilder {

	int numAgents;
	Network net = null;
	
	public Context build(Context context) {
		
		Parameters parm = RunEnvironment.getInstance().getParameters();
		numAgents = (Integer)parm.getValue("numAgents");

		GeographyParameters geoParams = new GeographyParameters();
		Geography geography = GeographyFactoryFinder.createGeographyFactory(null)
				.createGeography("RoadTraffic", context, geoParams);

		GeometryFactory fac = new GeometryFactory();

		NetworkBuilder<?> netBuilder = new NetworkBuilder<Object>("Network", context, false); //Not directed
		net = netBuilder.buildNetwork();
				
		// Create an area in which to create agents.  This border is loaded from a shapefile.
		//String boundaryFilename = "./data/bounds2.shp";
		String boundaryFilename = "./data/bounds_barcelona_d.shp"; 
		List<SimpleFeature> features = loadFeaturesFromShapefile(boundaryFilename);
		Geometry boundary = (MultiPolygon)features.iterator().next().getDefaultGeometry();
		
		//loadFeatures( "data/road2.shp", context, geography);		
		//loadFeatures( "data/building2.shp", context, geography);
		loadFeatures( "data/roads_barcelona_d.shp", context, geography);			
		loadFeatures( "data/buildings_barcelona_d.shp", context, geography);

		
		List<RoadAgent> startlist=new ArrayList<RoadAgent>();
		List<RoadAgent> endlist=new ArrayList<RoadAgent>();
		List<ResidentialAgent> homelist=new ArrayList<ResidentialAgent>();
		List<IndustrialAgent> worklist=new ArrayList<IndustrialAgent>();
		int numAgentsCount = 0;
		// Search for residences randomly
		do {
			for (Object resi : context.getRandomObjects(ResidentialAgent.class,	numAgents)){
				ResidentialAgent resia = (ResidentialAgent)resi;
				//homelist.add(resia);
				Coordinate coord = geography.getGeometry(resia).getCoordinate();
				
				//System.out.print(coord + ";");
				
				numAgentsCount++;
				
				//TODO: Can this be done in a better way?
				// repast.simphony.query.space.graph.NetPathWithin<T> ??????
				//Envelope envelope = new Envelope(coord.x - 0.001, coord.x + 0.001, coord.y - 0.001, coord.y + 0.001);
				Envelope envelope = new Envelope(coord.x - 50, coord.x + 50, coord.y - 50, coord.y + 50);
				Iterable<RoadAgent> nearObjects = geography.getObjectsWithin(envelope, RoadAgent.class);
				// Search for the closest one
				RoadAgent a = null;
				float dist = Float.MAX_VALUE;
				for (RoadAgent r : nearObjects) {
					Coordinate coordr = geography.getGeometry(r).getCoordinate();
					if (coord.distance(coordr) < dist){
						a = r;
						dist = (float)coord.distance(coordr);
					}
				}
				if (a!= null) {
					startlist.add(a);
					homelist.add(resia);
				}
				
			}
		}while (numAgentsCount < numAgents);	

		//System.out.println("]");
		
		// Search for industries randomly
		numAgentsCount = 0;
		do {
			for (Object resi : context.getRandomObjects(IndustrialAgent.class,	numAgents)){ 
				IndustrialAgent resia = (IndustrialAgent)resi;
				//worklist.add(resia);
				Coordinate coord = geography.getGeometry(resia).getCoordinate();
				
				numAgentsCount++;

				//TODO: Can this be done in a better way?
				// repast.simphony.query.space.graph.NetPathWithin<T> ??????
				//Envelope envelope = new Envelope(coord.x - 0.001, coord.x + 0.001, coord.y - 0.001, coord.y + 0.001);
				Envelope envelope = new Envelope(coord.x - 50, coord.x + 50, coord.y - 50, coord.y + 50);
				Iterable<RoadAgent> nearObjects = geography.getObjectsWithin(envelope, RoadAgent.class);
				// Search for the closest one
				RoadAgent a = null;
				float dist = Float.MAX_VALUE;
				for (RoadAgent r : nearObjects) {
					Coordinate coordr = geography.getGeometry(r).getCoordinate();
					if (coord.distance(coordr) < dist){
						a = r;
						dist = (float)coord.distance(coordr);
					}
				}
				if (a!= null) {
					endlist.add(a);
					worklist.add(resia);
				}

			}
		}while (numAgentsCount < numAgents);
		
		numAgents = Math.min(startlist.size(), endlist.size());

		for (int i=0; i<numAgents; i++) {
			PersonAgent person = new PersonAgent(startlist.get(i), endlist.get(i), homelist.get(i), worklist.get(i), net, i);		
			context.add(person);
			Point geom = geography.getGeometry(homelist.get(i)).getCentroid();
			geography.move(person, geom);
		}
		
		ISchedule schedule = RunEnvironment.getInstance().getCurrentSchedule();
		ScheduleParameters params = ScheduleParameters.createAtEnd(ScheduleParameters.LAST_PRIORITY);
		
		ScheduleParameters params2 = ScheduleParameters.createRepeating(1,1);
		schedule.schedule(params2, this, "step");
		
		RunEnvironment.getInstance().endAt(1440); //1440=60*24*1
		
		return context;
	}
	

	public void step() {
	    // my " global " behavior
		ISchedule schedule = RunEnvironment.getInstance().getCurrentSchedule();
		double minuteTot = schedule.getTickCount();
		System.out.println("Time: " + minuteTot + " " + System.nanoTime());
	}
	
	

	private List<SimpleFeature> loadFeaturesFromShapefile(String filename){
		URL url = null;
		try {
			url = new File(filename).toURL();
		} catch (MalformedURLException e1) {
			e1.printStackTrace();
		}

		
		List<SimpleFeature> features = new ArrayList<SimpleFeature>();
		
		// Try to load the shapefile
		SimpleFeatureIterator fiter = null;
		ShapefileDataStore store = null;
		store = new ShapefileDataStore(url);

		try {
			fiter = store.getFeatureSource().getFeatures().features();
			
			while(fiter.hasNext()){
				features.add(fiter.next());
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		finally{
			fiter.close();
			store.dispose();
		}
		
		return features;
	}
	
	/**
	 * Loads features from the specified shapefile.  The appropriate type of agents
	 * will be created depending on the geometry type in the shapefile (point, 
	 * line, polygon).
	 * 
	 * @param filename the name of the shapefile from which to load agents
	 * @param context the context
	 * @param geography the geography
	 */
	private void loadFeatures (String filename, Context context, Geography geography){

		List<SimpleFeature> features = loadFeaturesFromShapefile(filename);
		
		// For each feature in the file
		for (SimpleFeature feature : features){
			Geometry geom = (Geometry)feature.getDefaultGeometry();
			Object agent = null;

			if (!geom.isValid()){
				System.out.println("Invalid geometry: " + feature.getID());
			}
			
			// For Polygons, create ZoneAgents
			if (geom instanceof MultiPolygon){
				MultiPolygon mp = (MultiPolygon)feature.getDefaultGeometry();
				geom = (Polygon)mp.getGeometryN(0);

				// Read the feature attributes
				String natureBuilding = (String)feature.getAttribute("NATURE");

				if (natureBuilding.equals("Residential")) {
					agent = new ResidentialAgent(natureBuilding);				
				} else if (natureBuilding.equals("Industrial")) {
					agent = new IndustrialAgent(natureBuilding);	 			
				}

				if (agent != null){
					context.add(agent);
					geography.move(agent, geom);
				}
				// else{
				// 	System.out.println("Error creating agent for  " + geom);
				// }				
				
			}

			// For Lines, create network
			// TODO: Can be done better with repast.simphony.space.gis.ShapefileLoader<T> ?
			else if (geom instanceof MultiLineString){
				MultiLineString line = (MultiLineString)feature.getDefaultGeometry();
				geom = (LineString)line.getGeometryN(0);
				
				// Read the feature attributes and ....
				//long id = (long)feature.getAttribute("FID");
				long id = ((Integer) feature.getAttribute("FID")).longValue();
				double weight = 1+Math.random();
				
				Coordinate[] coords = geom.getCoordinates();
				
				Object previousagent = null;
				GeometryFactory fac = new GeometryFactory();
				
				for (Coordinate coord : coords){
					//Look for already existing coord
					//TODO: Can be done in a better way?
					Envelope envelope = new Envelope(coord.x - 0.00001, coord.x + 0.00001, coord.y - 0.00001, coord.y + 0.00001);
					Iterable<RoadAgent> nearObjects = geography.getObjectsWithin(envelope, RoadAgent.class);
					List nearObjectList = new ArrayList();
					for (Object o : nearObjects){
						nearObjectList.add(o);
					}
					
					if (nearObjectList.size() > 1) {
					System.out.println("1.nearObjectList size  " + nearObjectList.size());
					}
					
					if (nearObjectList.size() == 0) {
						agent = new RoadAgent(id, weight);
						if (agent != null){
							context.add(agent); 
							Point geom2 = fac.createPoint(coord);
							geography.move(agent, geom2);
							if (previousagent != null) {
								net.addEdge(previousagent, agent, weight);
							}
							previousagent = agent;
						}
						else{
							System.out.println("Error creating agent for  " + geom);
						}				
					}
					else {
						if (previousagent != null) {
							net.addEdge(previousagent, nearObjectList.get(0), weight);
						}
						previousagent = nearObjectList.get(0);				
					}
				}	
			}
		}				
	}
}
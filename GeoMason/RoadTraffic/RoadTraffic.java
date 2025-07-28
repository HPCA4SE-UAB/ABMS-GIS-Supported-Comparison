/**
 ** Gridlock.java * * Copyright 2011 by Sarah Wise, Mark Coletti, Andrew
 * Crooks, and * George Mason University. * * Licensed under the Academic Free
 * License version 3.0 * * See the file "LICENSE" for more information * $Id:
 * Gridlock.java 878 2013-03-28 18:35:54Z joey.f.harrison $
 * <p/>
 *
 */
//package sim.app.geo.gridlock;

import sim.app.geo.gridlock.data.GridlockData;

import com.vividsolutions.jts.geom.Coordinate;
import com.vividsolutions.jts.geom.Envelope;
import com.vividsolutions.jts.geom.GeometryFactory;
import com.vividsolutions.jts.geom.Point;
import com.vividsolutions.jts.geom.LineString;
import com.vividsolutions.jts.planargraph.Node;
import java.io.*;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.logging.Level;
import java.util.logging.Logger;
import sim.engine.SimState;
import sim.engine.Steppable;
import sim.field.geo.GeomVectorField;
import sim.io.geo.ShapeFileImporter;
import sim.util.geo.GeomPlanarGraph;
import sim.util.geo.GeomPlanarGraphEdge;
import sim.util.geo.MasonGeometry;
import sim.util.Bag;
import java.util.Random;


/**
 * The simulation core.
 * <p/>
 * The simulation can require a LOT of memory, so make sure the virtual machine
 * has enough. Do this by adding the following to the command line, or by
 * setting up your run configuration in Eclipse to include the VM argument:
 * <p/>
 * -Xmx2048M
 * <p/>
 * With smaller simulations this chunk of memory is obviously not necessary. You
 * can take it down to -Xmx800M or some such. If you get an OutOfMemory error,
 * push it up.
 */
public class RoadTraffic extends SimState
    {

    private static final long serialVersionUID = 1L;



    /**
     * Main function allows simulation to be run in stand-alone, non-GUI mode
     */
    public static void main(String[] args)
        {
        doLoop(RoadTraffic.class, args);
        System.exit(0);
        }
    public GeomVectorField roads = new GeomVectorField();
    public GeomVectorField buildings = new GeomVectorField();
    public GeomVectorField residences = new GeomVectorField();
    public GeomVectorField workplaces = new GeomVectorField();
    // traversable network
    public GeomPlanarGraph network = new GeomPlanarGraph();
    public GeomVectorField junctions = new GeomVectorField();
    // mapping between unique edge IDs and edge structures themselves
    HashMap<Integer, GeomPlanarGraphEdge> idsToEdges =
        new HashMap<Integer, GeomPlanarGraphEdge>();
    HashMap<GeomPlanarGraphEdge, Double> edgeWeight =
        new HashMap<GeomPlanarGraphEdge, Double>();
//    HashMap<GeomPlanarGraphEdge, ArrayList<Agent>> edgeTraffic =
//        new HashMap<GeomPlanarGraphEdge, ArrayList<Agent>>();
    public GeomVectorField agents = new GeomVectorField();
    ArrayList<Agent> agentList = new ArrayList<Agent>();
    // system parameter: can force agents to go to or from work at any time
    boolean goToWork = true;

    int numberAgents = 100;


    /**
     * Constructor
     */
    public RoadTraffic(long seed)
        {
        super(seed);
        }


    public boolean getGoToWork()
        {
        return goToWork;
        }
    

    public void setGoToWork(boolean val)
        {
        goToWork = val;
        }



    /**
     * Initialization
     */
    @Override
    public void start()
        {
        super.start();
        try
            {    	
            // read in the roads to create the transit network
            //System.out.println("reading roads layer...");

            // this Bag lets us only display certain fields in the Inspector, the non-masked fields
            // are not associated with the object at all
            final Bag maskedRoad = new Bag();
            maskedRoad.add("FID"); //Without this is load field values. Can we remove it?

            //URL roadsFile = GridlockData.class.getResource("roads.shp");
            //URL roadsDB = GridlockData.class.getResource("roads.dbf");
			//File localShpFile = new File("data/roads.shp");
			//File localDbfFile = new File("data/roads.dbf");            
			//File localShpFile = new File("data/road.shp");
			//File localDbfFile = new File("data/road.dbf");            
            File localShpFile = new File("data/roads_viena_d.shp");
			File localDbfFile = new File("data/roads_viena_d.dbf");  
            final URL roadsFile = localShpFile.toURI().toURL();
            final URL roadsDB = localDbfFile.toURI().toURL();
            ShapeFileImporter.read(roadsFile, roadsDB, roads, maskedRoad);


            Envelope MBR = roads.getMBR();

            // read in the tracts to create the background
            //System.out.println("reading building layer...");

            // this Bag lets us only display certain fields in the Inspector, the non-masked fields
            // are not associated with the object at all
            final Bag maskedBuildings = new Bag();
            maskedBuildings.add("NATURE");
            
            //URL areasFile = GridlockData.class.getResource("areas.shp");
            //URL areasDB = GridlockData.class.getResource("areas.dbf");
			//localShpFile = new File("data/areas.shp");
			//localDbfFile = new File("data/areas.dbf");            
			//localShpFile = new File("data/building.shp");
			//localDbfFile = new File("data/building.dbf");
            localShpFile = new File("data/buildings_viena_d.shp");
			localDbfFile = new File("data/buildings_viena_d.dbf");             
			final URL areasFile = localShpFile.toURI().toURL();
            final URL areasDB = localDbfFile.toURI().toURL();
            ShapeFileImporter.read(areasFile, areasDB, buildings, maskedBuildings);
            
            MBR.expandToInclude(buildings.getMBR());

            Bag allBuildings = buildings.getGeometries();
            // Itera sobre los edificios y agrega a "residences" y "workplaces" en funcion del atributo NATURE
            for (Object obj : allBuildings) {
                if (obj instanceof MasonGeometry) {
                    MasonGeometry building = (MasonGeometry) obj;
                    Object natureAttr = building.getAttribute("NATURE");
                    // Verifica si el atributo "NATURE" es igual a "Residential"
                    if (natureAttr != null && natureAttr.toString().contains("Residential")) {
                        // Agrega el edificio 
                        residences.addGeometry(building);
                    }
                    // Verifica si el atributo "NATURE" es igual a "residential"
                    if (natureAttr != null && natureAttr.toString().contains("residential")) {
                        // Agrega el edificio 
                        residences.addGeometry(building);
                    }
                    // Verifica si el atributo "NATURE" es igual a "Industrial"
                    if (natureAttr != null && natureAttr.toString().contains("Industrial")) {
                        // Agrega el edificio 
                    	workplaces.addGeometry(building);
                    }
                    // Verifica si el atributo "NATURE" es igual a "industrial"
                    if (natureAttr != null && natureAttr.toString().contains("industrial")) {
                        // Agrega el edificio 
                    	workplaces.addGeometry(building);
                    }
                }
            }
         
            //MBR.expandToInclude(buildings.getMBR());
            //MBR.expandToInclude(residences.getMBR()); //Cal?
            //MBR.expandToInclude(workplaces.getMBR()); //Cal?
            

            createNetwork();

            // update so that everyone knows what the standard MBR is
            roads.setMBR(MBR);
            buildings.setMBR(MBR);
            residences.setMBR(MBR);
            workplaces.setMBR(MBR);
            
            // initialize agents
            populate("data/roads_points_place.csv");
            agents.setMBR(MBR);

            // Ensure that the spatial index is updated after all the agents
            // move
            schedule.scheduleRepeating(agents.scheduleSpatialIndexUpdater(), Integer.MAX_VALUE, 1.0);

            /**
             * Steppable that flips Agent paths once everyone reaches their
             * destinations
             */
            Steppable flipper = new Steppable()
                {
                @Override
                public void step(SimState state)
                    {

                    double time = state.schedule.time();
                    long nsteps = state.schedule.getSteps();
                    RoadTraffic gstate = (RoadTraffic) state;
                   
                    int hours = (int)((time / 60) % 24);
                    int minutes = (int)(time % 60.0);      
                    System.out.printf("RoadTraffic.step(%d)[%s]Time %02d:%02d %d\n", nsteps, (gstate.getGoToWork())?"ToWork":"ToHome", hours, minutes, System.nanoTime());
                
                    if (nsteps == 1440) // 60*24*1
                        {
                        state.finish();
                        return;
                        }

                    // pass to check if anyone has not yet reached work
                    for (Agent a : gstate.agentList)
                        {
                        if (!a.reachedDestination)
                            {
                            return; // someone is still moving: let him do so
                            }
                        }
                    // send everyone back in the opposite direction now
                    boolean toWork = gstate.goToWork;
                    gstate.goToWork = !toWork;

                    // otherwise everyone has reached their latest destination:
                    // turn them back
                    for (Agent a : gstate.agentList)
                        {
                        a.flipPath();
                        }
                    }
                };
            schedule.scheduleRepeating(flipper, 1); //Aquí indicat que s'executa cada 1 steps


            } catch (FileNotFoundException ex)
            {
            System.out.println("Error: missing required data file");
            } catch (IOException ex)
            {
            Logger.getLogger(RoadTraffic.class.getName()).log(Level.SEVERE, null, ex);
            } catch (Exception ex)
            {
            Logger.getLogger(RoadTraffic.class.getName()).log(Level.SEVERE, null, ex);
            }

        }



    /**
     * Create the road network the agents will traverse
     * <p/>
     */
    private void createNetwork()
        {
        //System.out.println("creating network...");

        network.createFromGeomField(roads);

        for (Object o : network.getEdges())
            {
            GeomPlanarGraphEdge e = (GeomPlanarGraphEdge) o;
            //System.out.println(e.getIntegerAttribute("FID").intValue());
            //idsToEdges.put(e.getDoubleAttribute("ID_ID").intValue(), e);
            idsToEdges.put(e.getIntegerAttribute("FID").intValue(), e);
            edgeWeight.put(e, 1.0 + Math.random());

            e.setData(new ArrayList<Agent>());
            }

        addIntersectionNodes(network.nodeIterator(), junctions);
        }



    /**
     * Read in the population file and create an appropriate pop
     * <p/>
     * @param filename
     */
    public void populate(String filename)
        {

        try
            {
 
            for (int i = 0; i < numberAgents; i++) { 

                String workTract = "Workplace";//Eliminar?
                String homeTract = "Homeplace";
                Coordinate homeBuildingNode = null;
                Coordinate workBuildingNode = null;

                //Get a random residence
                Random random = new Random(); //Fer servir el Ramdom de SimState????
                
             // Obtén la colección de geometrías
                Bag geometrias = residences.getGeometries();                
                int randomIndex = random.nextInt(geometrias.size());
                MasonGeometry b = (MasonGeometry) geometrias.get(randomIndex);
                homeBuildingNode = b.geometry.getCentroid().getCoordinate();
                //System.out.println("Selected Residence: " + randomIndex + "/" + geometrias.size() + " " + b);
                //System.out.println("Selected Residence: " + randomIndex + "/" + geometrias.size());
                
                //Find edge closed to random residence
                GeomPlanarGraphEdge startingEdge = null; // Initialize startingEdge to null
                Node startingNode = null; // Initializa startingNode to null
                Coordinate startingCoordinate = null; // Initializa startingCoordinate to null
                startingEdge = findNearestEdge(b, network);
                startingNode = findNearestNode(b, startingEdge);
                //startingCoordinate = findNearestCoordinate(b, startingEdge);
                
                //Get a random workplace
                 
             // Obtén la colección de geometrías
                geometrias = workplaces.getGeometries();                
                randomIndex = random.nextInt(geometrias.size());
                b = (MasonGeometry) geometrias.get(randomIndex);
                workBuildingNode = b.geometry.getCentroid().getCoordinate();
                //System.out.println("Selected Workplace: " + randomIndex + " " + b);
                //System.out.println("Selected Workplace: " + randomIndex + "/" + geometrias.size());

             
                //Find edge closed to random residence
                GeomPlanarGraphEdge goalEdge = null; // Initialize startingEdge to null
                Node goalNode = null; // Initializa goalNode to null
                goalEdge = findNearestEdge(b, network);
                goalNode = findNearestNode(b, goalEdge);
                

                //Agent a = new Agent(this, homeTract, workTract, startingEdge, startingCoordinate, goalEdge, goalNode, homeBuildingNode, workBuildingNode);
                Agent a = new Agent(this, homeTract, workTract, startingEdge, startingNode, goalEdge, goalNode, homeBuildingNode, workBuildingNode);

                boolean successfulStart = a.start(this);

                if (!successfulStart)
                        {
                        continue; // DON'T ADD IT if it's bad
                        }
                    
//                    MasonGeometry newGeometry = new MasonGeometry(a.getGeometry());
                 MasonGeometry newGeometry = a.getGeometry();
                 newGeometry.isMovable = true;
                 agents.addGeometry(newGeometry);
                 agentList.add(a);
                 schedule.scheduleRepeating(a);
                 
                 }

 

            } catch (Exception e)
            {
            System.out.println("ERROR: issue with population: " + e);
            }

        }

 // Método para encontrar el edge más cercano en el planarGraph para un objeto dado
    private static GeomPlanarGraphEdge findNearestEdge(MasonGeometry geometry, GeomPlanarGraph planarGraph) {
        double minDistance = Double.MAX_VALUE;
        GeomPlanarGraphEdge nearestEdge = null;

        // Obtén la coordenada del objeto
        double x = geometry.geometry.getCoordinate().x;
        double y = geometry.geometry.getCoordinate().y;

        // Itera sobre todos los edges en la red
        for (Object obj : planarGraph.getEdges()) {
            if (obj instanceof GeomPlanarGraphEdge) {
                GeomPlanarGraphEdge edge = (GeomPlanarGraphEdge) obj;

                LineString line = edge.getLine();
                
                // Obtén las coordenadas de los nodos finales del edge
                double x1 = line.getStartPoint().getX();
                double y1 = line.getStartPoint().getY();
                double x2 = line.getEndPoint().getX();
                double y2 = line.getEndPoint().getY();

                // Calcula la distancia euclidiana entre el objeto y el edge
                double distance = Math.sqrt(Math.pow(x - x1, 2) + Math.pow(y - y1, 2))
                        + Math.sqrt(Math.pow(x - x2, 2) + Math.pow(y - y2, 2));

                // Actualiza el edge más cercano si la distancia es menor
                if (distance < minDistance) {
                    minDistance = distance;
                    nearestEdge = edge;
                }
            }
        }

        return nearestEdge;
    }
    
    // Método para encontrar el nodo extremo mas cercano de un edge
    private static Node findNearestNode(MasonGeometry geometry, GeomPlanarGraphEdge edge) {
        LineString line = edge.getLine();
 
        // Obtén la coordenada del objeto
        double x = geometry.geometry.getCoordinate().x;
        double y = geometry.geometry.getCoordinate().y;
        
        // Obtén las coordenadas de los nodos finales del edge
        double x1 = line.getStartPoint().getX();
        double y1 = line.getStartPoint().getY();
        double x2 = line.getEndPoint().getX();
        double y2 = line.getEndPoint().getY();

        // Calcula la distancia euclidiana entre el objeto y los nodos finales
        double distanceStart = Math.sqrt(Math.pow(x - x1, 2) + Math.pow(y - y1, 2));
        double distanceEnd = Math.sqrt(Math.pow(x - x2, 2) + Math.pow(y - y2, 2));
  	
    	if (distanceStart <= distanceEnd) {
    		return edge.getDirEdge(0).getFromNode();
    	}else {
    		return edge.getDirEdge(0).getToNode();
    	}
    }

 // Método para encontrar el nodo extremo mas cercano de un edge
 /*   private static Coordinate findNearestCoordinate(MasonGeometry geometry, GeomPlanarGraphEdge edge) {
        Coordinate geomCoordinate = geometry.geometry.getCentroid().getCoordinate();
        double distance = 0;
        double minDistance = Double.MAX_VALUE;
        Coordinate minLineCoordinate = null;
        LineString line = edge.getLine();

        // Get the number of points in the LineString
        int numPoints = line.getNumPoints();

        // Iterate through all points using a for loop
        for (int i = 0; i < numPoints; i++) {
            // Get the i-th coordinate
            Coordinate lineCoordinate = line.getCoordinateN(i);

            distance = geomCoordinate.distance(lineCoordinate);

            if (distance < minDistance) {
                minDistance = distance;
                minLineCoordinate = lineCoordinate;
            }

        }

        return minLineCoordinate;

}
*/

    /**
     * adds nodes corresponding to road intersections to GeomVectorField
     * <p/>
     * @param nodeIterator  Points to first node
     * @param intersections GeomVectorField containing intersection geometry
     * <p/>
     * Nodes will belong to a planar graph populated from LineString network.
     */
    private void addIntersectionNodes(Iterator<?> nodeIterator,
        GeomVectorField intersections)
        {
        GeometryFactory fact = new GeometryFactory();
        Coordinate coord = null;
        Point point = null;
        int counter = 0;

        while (nodeIterator.hasNext())
            {
            Node node = (Node) nodeIterator.next();
            coord = node.getCoordinate();
            point = fact.createPoint(coord);

            junctions.addGeometry(new MasonGeometry(point));
            counter++;
            }
        }

    }

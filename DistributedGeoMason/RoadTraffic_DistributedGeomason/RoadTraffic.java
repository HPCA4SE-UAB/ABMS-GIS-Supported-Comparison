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


import com.vividsolutions.jts.linearref.LengthIndexedLine;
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
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import sim.engine.DObject;
import sim.engine.DSimState;
import sim.engine.DSteppable;
import sim.engine.Schedule;
import sim.engine.SimState;
import sim.field.HaloGrid2D;

import sim.field.geo.GeomVectorField;
import sim.field.geo.GeomVectorContinuousStorage;
import sim.field.continuous.DContinuous2D;
import sim.field.geo.DGeomVectorField;

import sim.util.geo.PointMoveTo;

import sim.io.geo.ShapeFileImporter;
import sim.util.geo.GeomPlanarGraph;
import sim.util.geo.GeomPlanarGraphEdge;
import sim.util.geo.MasonGeometry;
import sim.util.Bag;
import sim.util.Double2D;
import sim.util.IntRect2D;
import sim.util.MPIUtil;
import java.util.Random;

import java.lang.Thread;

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
public class RoadTraffic extends DSimState
    {

    private static final long serialVersionUID = 1L;

	public static final int width = 300;
	public static final int height = 300;        
	public static final int aoi = 2;// TODO what value???
	public static final int discretization = 6;

	public Envelope MBR;
        
    public GeomVectorField roads = new GeomVectorField(RoadTraffic.width, RoadTraffic.height);
    public GeomVectorField buildings = new GeomVectorField(RoadTraffic.width, RoadTraffic.height);
    public GeomVectorField residences = new GeomVectorField(RoadTraffic.width, RoadTraffic.height);
    public GeomVectorField workplaces = new GeomVectorField(RoadTraffic.width, RoadTraffic.height);

    // traversable network
    public GeomPlanarGraph network = new GeomPlanarGraph();
    public GeomVectorField junctions = new GeomVectorField(RoadTraffic.width, RoadTraffic.height);
 
    // mapping between unique edge IDs and edge structures themselves
    HashMap<Integer, GeomPlanarGraphEdge> idsToEdges =
        new HashMap<Integer, GeomPlanarGraphEdge>();
    HashMap<Integer, Double> edgeWeight =
        new HashMap<Integer, Double>(); 
//    HashMap<GeomPlanarGraphEdge, ArrayList<Agent>> edgeTraffic =
//        new HashMap<GeomPlanarGraphEdge, ArrayList<Agent>>();
    HashMap<Coordinate, GeomPlanarGraphEdge> coordToEdges =
        new HashMap<Coordinate, GeomPlanarGraphEdge>();


    public final DGeomVectorField<Agent> agents;
    ArrayList<Agent> agentList = new ArrayList<Agent>(); //This list is needed?
    // system parameter: can force agents to go to or from work at any time
 
    int numberAgents = 100;



    /** 
     * Constructor
     */
    public RoadTraffic(long seed)
        {
		super(seed, width, height, aoi, false);
        
        // read in the roads to create the transit network
        System.out.println("PID:" + getPID() + " reading roads layer...");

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
        File localShpFile = new File("data/roads_barcelona_d.shp");
        File localDbfFile = new File("data/roads_barcelona_d.dbf");
		try{            
			final URL roadsFile = localShpFile.toURI().toURL();
        	final URL roadsDB = localDbfFile.toURI().toURL();
        	ShapeFileImporter.read(roadsFile, roadsDB, roads, maskedRoad);
        }
        catch (FileNotFoundException ex)
            {
            System.out.println("Error: FileNotFoundException");
            } 
        catch (Exception ex)
            {
            System.out.println("Error: Exception");
            } 
 

        MBR = roads.getMBR();

        // read in the tracts to create the background
        System.out.println("reading building layer...");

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
		localShpFile = new File("data/buildings_barcelona_d.shp");
        localDbfFile = new File("data/buildings_barcelona_d.dbf");
        try{            
			final URL areasFile = localShpFile.toURI().toURL();
			final URL areasDB = localDbfFile.toURI().toURL();
			ShapeFileImporter.read(areasFile, areasDB, buildings, maskedBuildings);
        }
        catch (FileNotFoundException ex)
            {
            System.out.println("Error: FileNotFoundException");
            } 
        catch (Exception ex)
            {
            System.out.println("Error: Exception");
            } 		
            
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

        		// Verifica si el atributo "NATURE" es igual a "Industrial"
        		if (natureAttr != null && natureAttr.toString().contains("industrial")) {
        		// Agrega el edificio 
        			workplaces.addGeometry(building);
        		}
                    
        	}
        }
         
        MBR.expandToInclude(buildings.getMBR());
        MBR.expandToInclude(residences.getMBR()); //Cal?
        MBR.expandToInclude(workplaces.getMBR()); //Cal?
            
        createNetwork();

        // update so that everyone knows what the standard MBR is
        roads.setMBR(MBR);
        buildings.setMBR(MBR);
        residences.setMBR(MBR);
        workplaces.setMBR(MBR);
        
        agents = new DGeomVectorField<Agent>(discretization, this, MBR);
        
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
            
            // initialize agents
            populate();
            
            setUpdateGlobalsInterval(100);

            schedule.scheduleRepeating(Schedule.EPOCH, 1, new DSteppable()
            {
            public void step(SimState state)
                {
                    double time = state.schedule.time();
                    long nsteps = state.schedule.getSteps();
                    RoadTraffic gstate = (RoadTraffic) state;
                    
                    int hours = (int)((time / 60) % 24);
                    int minutes = (int)(time % 60.0);      
                    
                    System.out.println("PID:" + getPID() + " RoadTraffic step("+ nsteps + ")... " + hours + ":" + minutes + " " + System.nanoTime());

                    // TODO: sleep per poder veure el moviment en el display, treure en la versió final
                    /* try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    } */
                    
                    if (nsteps == 1440) // 60*24*1
                    {
                        state.finish();
                        return;
                    }

                }
            }); 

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
        //System.out.println("PID:" + getPID() + "creating network...");

        network.createFromGeomField(roads);

        for (Object o : network.getEdges())
            {
            GeomPlanarGraphEdge e = (GeomPlanarGraphEdge) o;
            //System.out.println(e.getIntegerAttribute("FID").intValue());
            //idsToEdges.put(e.getDoubleAttribute("ID_ID").intValue(), e);
            idsToEdges.put(e.getIntegerAttribute("FID").intValue(), e);
            //edgeWeight.put(e, 1.0);
            edgeWeight.put(e.getIntegerAttribute("FID").intValue(), 1.0 + Math.random());
            e.setData(new ArrayList<Agent>());

            LineString line = e.getLine();
            LengthIndexedLine seg = new LengthIndexedLine(line);
            for (int j = 0; j <= seg.getEndIndex(); j++){
                coordToEdges.put(seg.extractPoint(j),e);
            }
            }

        addIntersectionNodes(network.nodeIterator(), junctions);
        }



    /**
     * Read in the population file and create an appropriate pop
     * <p/>
     * 
     */
    public void populate()
        {

        try
            {
            
            //System.out.println("PID:" + getPID() + " populate...");

            
			int i = 0;
			while (i < numberAgents/this.getPartition().getNumProcessors()) {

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
                
                Double2D initialLoc = jtsToPartitionSpace(startingNode.getCoordinate());

				if (this.agents.isLocal(initialLoc)){ // If not local not i++, so tray again: POSSIBLE HACKIP POINT IF NO RESIDENTIAL IN PARTITION

					i++;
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
                            System.out.println("Agent not started, retrying...");
                        continue; // DON'T ADD IT if it's bad
                        }
	                
	                agentList.add(a);
	                 
                 
				}
                 
			}

            //MBR!!!
			agents.getStorage().getGeomVectorField().getMBR().expandToInclude(buildings.getMBR());  //currently incorrect
			agents.getStorage().globalEnvelope = agents.getStorage().getGeomVectorField().getMBR(); //this is hacky, figure out better way


            } catch (Exception e)
            {
            System.out.println("ERROR: issue with population: " + e);
            }

        }

	public Double2D jtsToPartitionSpace(Coordinate coordJTS)
	{
		double xJTS = coordJTS.x - this.MBR.getMinX();
		double yJTS = coordJTS.y - this.MBR.getMinY();

		double wP = xJTS / this.MBR.getWidth();
		double hP = yJTS / this.MBR.getHeight();

		double partX = this.width * wP;
		double partY = this.height * hP;

		return new Double2D(partX, partY);
	}


 // Método para encontrar el edge más cercano en el planarGraph para un objeto dado
    private GeomPlanarGraphEdge findNearestEdge(MasonGeometry geometry, GeomPlanarGraph planarGraph) {
        double minDistance = Double.MAX_VALUE;
        GeomPlanarGraphEdge nearestEdge = null;
        Coordinate c = geometry.geometry.getCoordinate();
        Coordinate d = null;
        double distance = 0;

        for (HashMap.Entry<Coordinate, GeomPlanarGraphEdge> entry : coordToEdges.entrySet()) {
            d = entry.getKey();
            distance = c.distance(d);
            if (distance < minDistance) {
                minDistance = distance;
                nearestEdge = entry.getValue();
            }
        }
    return nearestEdge;
    }   

    // Método para encontrar el nodo extremo mas cercano de un edge
    // Crec que GeomPlanarGraphEdge només conté dos nodes, inicial i final, i després un LineString on tens varias coordenades que van des del l'inicial i el final
    // Però necessitem la classe Node per calcular les rutes amb AStar
    // Per tant no podem fer que la ruta comenci a la coordenada del edge que estigui més aprop de l'edici, ha de ser un dels nodes del edge 
    private Node findNearestNode(MasonGeometry geometry, GeomPlanarGraphEdge edge) {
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

    /**
     * getPartitionGlobals function 
     * 
     * We override getPartitionGlobals() from DSimState
     */
    //To manage Global Shared Data (p420 MASON manual)
    protected Serializable[] getPartitionGlobals() {   
        Serializable[] o = new Serializable[1];
        o[0] = edgeWeight;
        //System.out.println("PID:" + this.getPID() + " getPartitionGlobals " );
        
        return o;
        //return (Serializable[])edgeWeight; 
    }

    /**
     * setPartitionGlobals function 
     * 
     * We override setPartitionGlobals() from DSimState
     */
    protected void setPartitionGlobals(Serializable[] globals) { 
        edgeWeight = (HashMap<Integer, Double>)globals[0]; 
        //System.out.println("PID:" + this.getPID() + " setPartitionGlobals " );

    }
    

    /**
     * arbitrateGlobals function 
     * 
     * We override arbitrateGlobals() from DSimState
     */
    protected Serializable[] arbitrateGlobals(ArrayList<Serializable[]> allGlobals) {
        HashMap<Integer, Double> finalGlobals = (HashMap<Integer, Double>)(allGlobals.get(0)[0]);
        
        //System.out.println("PID:" + this.getPID() + " arbitrateGlobals " );

        //Select de max value of Weight
        for(int i = 1; i < allGlobals.size(); i++) {
            HashMap<Integer, Double> g = (HashMap<Integer, Double>)allGlobals.get(i)[0];

            //System.out.println("PID:" + this.getPID() + " arbitrateGlobals " + g);

            for (Integer key : g.keySet()) {
                finalGlobals.put(key, Math.max(finalGlobals.get(key), g.get(key)));
            }
        }

        Serializable[] o = new Serializable[1];
        o[0] = finalGlobals;

        //System.out.println("PID:" + this.getPID() + " arbitrateGlobals finalGlobals " + finalGlobals);

        
        
        return o;
    }

   /**
     * preSchedule function 
     * 
     * We override preSchedule() from DSimState class to froce updateGlobals execution
     */
    public void preSchedule(){
        super.preSchedule();
        updateGlobals();
    }

    // for communicating global variables (usually best) at each time step
    // takes set of variables from each partition, picks the best from them in some
    // way, then distributes the best back to each partition.
    void updateGlobals()
    {
    if (schedule.getSteps() > 0 && (schedule.getSteps() % getUpdateGlobalsInterval() == 0)) 
        {
        Serializable[] g = null;
        ArrayList<Serializable[]> gg = gatherGlobals();
            
        //gg will be null if gatherPartitionGlobals is not implemented
        if (gg != null) 
            {
            if (this.getPartition().isRootProcessor())
                {
                g = arbitrateGlobals(gg);
                }
            distributeGlobals(g);
            }       
        }
    }

  // after determining the overall global using arbitration, send that one back to each partition
    // uses setPartitionGlobals(), should be implemented in subclass (to match getPartititonGlobals())
    void distributeGlobals(Serializable[] global)
        {
        try
            {
            // broadcast
            global = MPIUtil.bcast(partition.getCommunicator(), global, 0);
            setPartitionGlobals(global);
            }
        catch (Exception e) { }
        }

    // takes the set of globals from each partition the set of variables this is is implemented in getPartitionGlobals(),
    // implemented in the specific subclass
    ArrayList<Serializable[]> gatherGlobals()
        {
        try
            {
            // call getPartitionGlobals() for each partition
            Serializable[] g = this.getPartitionGlobals();
                        
            //should be null when getPartitionGlobals() not implemented in subclass
            if (g == null) { return null; }
            else 
                {       
                return MPIUtil.gather(partition, g, 0);
                }
            }
        catch (Exception e)
            {
            System.out.println("error in gatherGlobals");
            System.out.println(e);
            System.exit(-1);
            }
        // cannot be reached
        return null;
        }


    /**
     * Main function 
     */
    public static void main(String[] args)
        {
        doLoopDistributed(RoadTraffic.class, args);
        System.exit(0);
        }




    }

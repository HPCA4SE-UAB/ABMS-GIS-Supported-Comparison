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

import com.vividsolutions.jts.geom.*;
import com.vividsolutions.jts.linearref.LengthIndexedLine;
import com.vividsolutions.jts.planargraph.Node;
import java.util.ArrayList;
import sim.engine.DSimState;
import sim.engine.SimState; //NO VEIG CLAR QUE ESTIGUI BÉ, es fa servir a step()!!!
import sim.engine.DSteppable;
import sim.util.Double2D;
import sim.util.geo.DGeomSteppable;
import sim.util.geo.GeomPlanarGraphDirectedEdge;
import sim.util.geo.GeomPlanarGraphEdge;
import sim.util.geo.MasonGeometry;
import sim.util.geo.PointMoveTo;
import java.util.Random;
import java.util.stream.*;



/**
 *  Our simple agent for the CampusWorld GeoMASON example.  The agent randomly wanders
 *   around the campus walkways.  When
 *  the agent reaches an intersection, it chooses a random direction and continues on.   
 *
 */
@SuppressWarnings("restriction")
public class Agent extends DGeomSteppable
    {

    private static final long serialVersionUID = -1113018274619047013L;
    // Residence/Work Attributes
    String homeTract = "";
    String workTract = "";
    transient Node homeNode = null;
    Coordinate startCoord = null;
    transient Node workNode = null;
    Coordinate homeBuildingCoordinate = null;
    Coordinate workBuildingCoordinate = null;
    transient GeomPlanarGraphEdge lastEdge = null;
    private double moveRate = 5.0; //Km/h
    private double moveRate_min = 5.0; //Km/h
    private double moveRate_max = 10.0; //Km/h
    transient GeomPlanarGraphEdge currentEdge = null;
    transient ArrayList<GeomPlanarGraphDirectedEdge> pathFromHomeToWork; 
    CoordinateList pathFromHomeToWorkCoordList = new CoordinateList();
    int indexOnPathCoordList = 0;
    int indexOnPath = 0;
    int pathDirection = 1;
    boolean reachedDestination = false;
    PointMoveTo pointMoveTo = new PointMoveTo();
    int startWork = 7;
    int endWork = 17;
    static final int minWorkStart = 6;
    static final int maxWorkStart = 8;
    static final int minWorkEnd = 16;
    static final int maxWorkEnd = 20;
	private final Envelope MBR; // world's original envelope
	// the JTS position of the agent
	Double2D jtsCoordinate;
    double degradation = 0.001;


    /** Constructor Function */
    //public Agent(RoadTraffic g, String home, String work,
    //    GeomPlanarGraphEdge startingEdge, Coordinate _startCoord, GeomPlanarGraphEdge goalEdge, Node goalNode, Coordinate _homeBuildingCoordinate, Coordinate _workBuildingCoordinate)
    public Agent(RoadTraffic state, String home, String work,
        GeomPlanarGraphEdge startingEdge, Node startingNode, GeomPlanarGraphEdge goalEdge, Node goalNode, Coordinate _homeBuildingCoordinate, Coordinate _workBuildingCoordinate)
        {
        MBR = state.MBR;

        // set up information about where the node is and where it's going
        homeNode = startingNode;
        workNode = goalNode;
        homeTract = home;
        workTract = work;   
        homeBuildingCoordinate = _homeBuildingCoordinate;
        workBuildingCoordinate = _workBuildingCoordinate;
        
        // set the location to be displayed
        GeometryFactory fact = new GeometryFactory();
        mg = new MasonGeometry(fact.createPoint(new Coordinate())) ;
        startCoord = homeNode.getCoordinate();

		mg.isMovable = true;
								
		jtsCoordinate = new Double2D(startCoord.x, startCoord.y);	
			
		pointMoveTo.setCoordinate(startCoord);		
		mg.getGeometry().apply(pointMoveTo);
		mg.geometry.geometryChanged();
		// agent needs to be added to storage before moving
		Double2D initialLoc = jtsToPartitionSpace(state, startCoord);
				

   		try{
			state.agents.addAgent(initialLoc, this, 1, 1, 1); //Null pointer i no sé per què???????
        } catch (Exception e)
        {
	        System.out.println("PID:" + state.getPID() + " ERROR: issue with addAgent: " + e);
        }


   		try{
        updatePosition(state, startCoord);
        } catch (Exception e)
        {
	        System.out.println("PID:" + state.getPID() + " ERROR: issue with updatePosition: " + e);
        }


 
        //Get a random startWork and endWork
        Random random = new Random();    
        startWork = random.nextInt((maxWorkStart - minWorkStart)) + minWorkStart;
        endWork = random.nextInt((maxWorkEnd - minWorkEnd)) + minWorkEnd;
        
        moveRate = random.nextDouble() * (moveRate_max - moveRate_min) + moveRate_min; //Km/h
                   
        }



    /** Initialization of an Agent: find an A* path to work!
     *
     * @param state
     * @return whether or not the agent successfully found a path to work
     */
    public boolean start(RoadTraffic state)
        {
        findNewAStarPath(state);

        //if (pathFromHomeToWork == null) System.out.println("PID:" + state.getPID() + " ID:" + this.toIDString() + " NULL pathFromHomeToWork");
        if (pathFromHomeToWork == null)
        {
            return false; // no path found
        }
 
        if (pathFromHomeToWork.isEmpty())
            {
            System.out.println("Initialization of agent failed: it is located in a part "
                + "of the network that cannot access the given goal node");
            return false;
            } else
            {
            return true;
            }
        }


    /** Plots a path between the Agent's home Node and its work Node */
    private void findNewAStarPath(RoadTraffic state)
        {
        //System.out.println("findNewAStarPath");
        // get the home and work Nodes with which this Agent is associated
        //Node currentJunction = state.network.findNode(location.geometry.getCoordinate());
        Node currentJunction = homeNode;
        Node destinationJunction = workNode;

        if (currentJunction == null)
            {
                System.out.println("currentJunction: " + currentJunction);
            return; // just a check
            }
        // find the appropriate A* path between them
        AStar pathfinder = new AStar();
        

        ArrayList<GeomPlanarGraphDirectedEdge> path =
            pathfinder.astarPath(currentJunction, destinationJunction, state.edgeWeight);
        

        // if the path works, lay it in
        if (path != null && path.size() > 0)
            {

            // save it
            pathFromHomeToWork = path;
            int k = 0;
            Coordinate lastCoord = null;
            for (int i = 0; i < pathFromHomeToWork.size(); i++){
                GeomPlanarGraphEdge edge = (GeomPlanarGraphEdge) pathFromHomeToWork.get(i).getEdge();
                LineString line = edge.getLine();
                LengthIndexedLine seg = new LengthIndexedLine(line);
                for (int j = 0; j <= seg.getEndIndex(); j++){
                    if (seg.extractPoint(j) == lastCoord) continue;
                    pathFromHomeToWorkCoordList.add(k, seg.extractPoint(j));
                    k++;
                    lastCoord = seg.extractPoint(j);
                }
            } 
            //System.out.println("PID:" + state.getPID() + "ID:" + this.toIDString() + " pathFromHomeToWorkCoordList: " + pathFromHomeToWorkCoordList);

            indexOnPathCoordList = 0;
            updatePosition(state, pathFromHomeToWorkCoordList.getCoordinate(indexOnPathCoordList));

            }
        }



//    double progress(RoadTraffic state, double val)
    int progress(RoadTraffic state)
        {
        //double edgeLength = currentEdge.getLine().getLength();
        //double traffic = state.edgeTraffic.get(currentEdge).size();
        //double factor = 1000 * edgeLength / (traffic * 5);
        //factor = Math.min(1, factor);
        //return val * linkDirection * factor;
        double dist = 0;
        int i = indexOnPathCoordList;

        if (pathDirection == 1){


            while(i < (pathFromHomeToWorkCoordList.size()-1)){
                i++;

                dist += pathFromHomeToWorkCoordList.getCoordinate(i-1).distance(pathFromHomeToWorkCoordList.getCoordinate(i));

                if (dist >= moveRate*1*1000/60) break; //dist:meters; moveRate:Km/h; 1 minute
                
            }
        }else if (pathDirection == -1){
            while(i > 0){
                i--;
                dist += pathFromHomeToWorkCoordList.getCoordinate(i+1).distance(pathFromHomeToWorkCoordList.getCoordinate(i));
                if (dist >= moveRate*1*1000/60) break; //dist:meters; moveRate:Km/h; 1 minute
                
            }
        }

        return i;
        }



    /** Called every tick by the scheduler */
    /** moves the agent along the path */
        public void step(SimState state)
        {
        double time = state.schedule.time();
        RoadTraffic gstate = (RoadTraffic) state;
        
        int hours = (int)((time / 60) % 24);
        int minutes = (int)(time % 60.0);
        double hoursminutes = (double)hours + minutes/60.0;

        if (pathFromHomeToWorkCoordList == null) return; // no path found, so do nothing
        if (pathFromHomeToWorkCoordList.size() == 0) return; // no path found, so do nothing      
         
        //System.out.println("PID:" + gstate.getPID() +  " ID:" + this.toIDString() + " step " + pathDirection + " " + hours + ":" + minutes + " ReachedDestination: " + reachedDestination + " Coordinate:" + indexOnPathCoordList + " " + pathFromHomeToWorkCoordList.getCoordinate(indexOnPathCoordList));
        //System.out.println("PID:" + gstate.getPID() +  " ID:" + this.toIDString() + " Agent step " + pathDirection + " " + hours + ":" + minutes);

        // Route is calculated at the beginning of every day
        if (hoursminutes == 0.1) findNewAStarPath(gstate);

        // check that we've been placed on an Edge
        //System.out.println("reachedDestination: " + reachedDestination);
        //boolean toWork = ((RoadTraffic) state).goToWork;
        boolean toWork = (pathDirection == 1);
        if (reachedDestination)
            {
                reachedDestination = false;
                if (toWork){
                    //System.out.println("updatePosition(workBuildingCoordinate)");
                    updatePositionDestination(gstate, workBuildingCoordinate);
                    pathDirection = -1;
                }else{
                    //System.out.println("updatePosition(homeBuildingCoordinate)");
                    updatePositionDestination(gstate, homeBuildingCoordinate);
                    pathDirection = 1;
                }
            return;
            }

        //System.out.println("PID:" + gstate.getPID() +  " ID:" + this.toIDString() + " hours: " + hours + " startWork: " + startWork +" endWork: " + endWork);
	
 

        // Control time to start to go to work and time to start to go to home
        if (toWork && (hoursminutes < startWork)) {
            //System.out.println("Do not move because (toWork && (hours < startWork))");
        	return; //Do not move
        }
        if (!toWork && (hoursminutes < endWork) && (hoursminutes > startWork)) {
        	//System.out.println("PID:" + gstate.getPID() +  " ID:" + this.toIDString() + "Do not move because (!toWork && (hours < endWork) && (hours > startWork))");
        	return; //Do not move   
        }
        if (toWork && (hoursminutes > endWork)) {
        	//System.out.println("Do not move because (toWork && (hours > endWork))");
        	return; //Do not move
        }
        
        // move along the current segment
        if (pathDirection == 1) {
            if (indexOnPathCoordList < (pathFromHomeToWorkCoordList.size()-1)) {
                //indexOnPathCoordList++;
                indexOnPathCoordList = progress(gstate);
                updatePosition(gstate, pathFromHomeToWorkCoordList.getCoordinate(indexOnPathCoordList));
            }else if (indexOnPathCoordList == (pathFromHomeToWorkCoordList.size()-1)) {
                reachedDestination = true;
            }else{
                System.out.println("ERROR: indexOnPathCoordList out of range!!");
            } 
        } 
 
        if (pathDirection == -1) {
            if (indexOnPathCoordList > 0) {
                //indexOnPathCoordList--;
                indexOnPathCoordList = progress(gstate);
                updatePosition(gstate, pathFromHomeToWorkCoordList.getCoordinate(indexOnPathCoordList));
            }else if (indexOnPathCoordList == 0) {
                reachedDestination = true;
            }else{
                System.out.println("ERROR: indexOnPathCoordList out of range!!");
            }  
        }

        }
        
        public void updatePositionDestination(RoadTraffic state, Coordinate c)
        {	       
		jtsCoordinate = new Double2D(c.x, c.y);
	      
		pointMoveTo.setCoordinate(c);
		mg.getGeometry().apply(pointMoveTo);
		mg.geometry.geometryChanged();	
		Double2D toP = jtsToPartitionSpace(state, c);

		state.agents.moveAgent(toP, this);
        }

    /** move the agent to the given coordinates */
    public void updatePosition(RoadTraffic state, Coordinate c)
        {	       
		jtsCoordinate = new Double2D(c.x, c.y);
	      
		pointMoveTo.setCoordinate(c);
		mg.getGeometry().apply(pointMoveTo);
		mg.geometry.geometryChanged();	
		Double2D toP = jtsToPartitionSpace(state, c);

		state.agents.moveAgent(toP, this);


        // update the edge weigth when agent stars new edge
        GeomPlanarGraphEdge currentEdge = state.coordToEdges.get(c);

        if (lastEdge != currentEdge){ 
            //System.out.println("PID:" + state.getPID() +  " ID:" + this.toIDString() + " updatePosition " + c + " " + currentEdge);

            if (currentEdge == null) {
                System.out.println("PID:" + state.getPID() +  " ID:" + this.toIDString() + " currentEdge is null "); //TODO: Per què passa a vegades?
                return;
            }

            state.edgeWeight.put(currentEdge.getIntegerAttribute("FID").intValue(), Math.min(2,state.edgeWeight.get(currentEdge.getIntegerAttribute("FID").intValue()) + degradation));
//            if (currentEdge.getIntegerAttribute("FID").intValue() == 106){
//                System.out.println("PID:" + state.getPID() +  " ID:" + this.toIDString() + " updating edge " + currentEdge.getIntegerAttribute("FID").intValue() + " weigth to " + state.edgeWeight.get(currentEdge.getIntegerAttribute("FID").intValue()));
//            }
    
            lastEdge = currentEdge;
        }
        //System.out.println("state.edgeWeight.get(currentEdge): " + state.edgeWeight.get(currentEdge));  



        //System.out.println("PID:" + state.getPID() +  " ID:" + this.toIDString() + " updatePosition " + pathDirection + " " + " Coordinate:" + indexOnPathCoordList + " " + c + " " + toP);
	

	}

	
	
	public Double2D jtsToPartitionSpace(DSimState cw, Coordinate coordJTS)
	{
		return jtsToPartitionSpace((RoadTraffic)cw, coordJTS);
	}
	
	/**
	 * Return a mapping from our state coords -> JTS's UTM coords
	 */

	
	
	public Double2D jtsToPartitionSpace(RoadTraffic cw, Coordinate coordJTS)
	{
		double xJTS = coordJTS.x - cw.MBR.getMinX();
		double yJTS = coordJTS.y - cw.MBR.getMinY();

		double wP = xJTS / cw.MBR.getWidth();
		double hP = yJTS / cw.MBR.getHeight();

		double partX = RoadTraffic.width * wP;
		double partY = RoadTraffic.height * hP;

		return new Double2D(partX, partY);
	}
	
	/**
	 * Return a mapping from our state coords -> JTS's UTM coords
	 */
	public Coordinate partitionSpaceToJTS(Double2D d)
	{
		double xP = d.x - RoadTraffic.width;
		double yP = d.y - RoadTraffic.height;
		
		double wJTS = xP / RoadTraffic.width;
		double hJTS = yP / RoadTraffic.height;
		
		double partX = MBR.getWidth() * wJTS;
		double partY = MBR.getHeight() * hJTS;
		
		return new Coordinate(partX, partY);
	}


	/**
	 * Called when an object has been migrated to a new partition.
	 */

    public void migrated(DSimState state)  { 
        //System.out.println("PID:" + state.getPID() + " ID:" + this.toIDString() + " migrated -----------------------------------------" );
        //System.out.println("PID:" + state.getPID() +  " ID:" + this.toIDString() + " step " + pathDirection + " ReachedDestination: " + reachedDestination + " Coordinate:" + indexOnPathCoordList + " " + pathFromHomeToWorkCoordList.getCoordinate(indexOnPathCoordList));
    }



    }

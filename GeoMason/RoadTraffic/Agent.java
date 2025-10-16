 /*Road Traffic model for GeoMason based on the Gridlock example included in the GeoMason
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
import sim.engine.SimState;
import sim.engine.Steppable;
import sim.util.geo.GeomPlanarGraphDirectedEdge;
import sim.util.geo.GeomPlanarGraphEdge;
import sim.util.geo.MasonGeometry;
import sim.util.geo.PointMoveTo;
import java.util.Random;



/**
 *  Our simple agent for the CampusWorld GeoMASON example.  The agent randomly wanders
 *   around the campus walkways.  When
 *  the agent reaches an intersection, it chooses a random direction and continues on.   
 *
 */
@SuppressWarnings("restriction")
public final class Agent implements Steppable
    {

    private static final long serialVersionUID = -1113018274619047013L;
    RoadTraffic world;
    // Residence/Work Attributes
    String homeTract = "";
    String workTract = "";
    Node homeNode = null;
    Coordinate startCoord = null;
    Node workNode = null;
    Coordinate homeBuildingCoordinate = null;
    Coordinate workBuildingCoordinate = null;
    // point that denotes agent's position
//    private Point location;
    private MasonGeometry location;
    // How much to move the agent by in each step()
//    private double moveRate = .001;
    private double moveRate = 5;
    private double moveRate_min = 5; // minimum speed in Km/h
    private double moveRate_max = 10; // maximum speed in Km/h
    // Used by agent to walk along line segment
    private LengthIndexedLine segment = null;
    double startIndex = 0.0; // start position of current line
    double endIndex = 0.0; // end position of current line
    double currentIndex = 0.0; // current location along line
    GeomPlanarGraphEdge currentEdge = null;
    int linkDirection = 1;
    boolean updatePath = false;
    double speed = 0; // useful for graph
    ArrayList<GeomPlanarGraphDirectedEdge> pathFromHomeToWork =
        new ArrayList<GeomPlanarGraphDirectedEdge>();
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
    double degradation = 0.001;

    /** This is the wrapper object in the agents layer.  We need a handle on
     * it so that we can update our location with each step().
     */
//    private MasonGeometry renderedGeometry;
//
//
//
//    public MasonGeometry getRenderedGeometry()
//    {
//        return renderedGeometry;
//    }
//
//
//
//    public void setRenderedGeometry(MasonGeometry renderedGeometry)
//    {
//        this.renderedGeometry = renderedGeometry;
//    }

    



    /** Constructor Function */
    //public Agent(RoadTraffic g, String home, String work,
    //    GeomPlanarGraphEdge startingEdge, Coordinate _startCoord, GeomPlanarGraphEdge goalEdge, Node goalNode, Coordinate _homeBuildingCoordinate, Coordinate _workBuildingCoordinate)
    public Agent(RoadTraffic g, String home, String work,
        GeomPlanarGraphEdge startingEdge, Node startingNode, GeomPlanarGraphEdge goalEdge, Node goalNode, Coordinate _homeBuildingCoordinate, Coordinate _workBuildingCoordinate)
        {
        world = g;

        // set up information about where the node is and where it's going
        //homeNode = startingEdge.getDirEdge(0).getFromNode();
        homeNode = startingNode;
        //workNode = goalEdge.getDirEdge(0).getToNode();
        workNode = goalNode;
        homeTract = home;
        workTract = work;   
        homeBuildingCoordinate = _homeBuildingCoordinate;
        workBuildingCoordinate = _workBuildingCoordinate;
        
        // set the location to be displayed
        GeometryFactory fact = new GeometryFactory();
        location = new MasonGeometry(fact.createPoint(new Coordinate(10, 10))) ;
        //Coordinate startCoord = null;
        startCoord = homeNode.getCoordinate();
        //startCoord = _startCoord;

        //LineString line = startingEdge.getLine();
        //segment = new LengthIndexedLine(line);
        //startIndex = segment.indexOf(startCoord);
        //System.out.println("startIndex: " + startIndex);

        updatePosition(startCoord);
 
        //Get a random startWork and endWork
        Random random = new Random();    
        startWork = random.nextInt((maxWorkStart - minWorkStart)) + minWorkStart;
        endWork = random.nextInt((maxWorkEnd - minWorkEnd)) + minWorkEnd;
        
        moveRate = moveRate_min + (moveRate_max - moveRate_min) * random.nextDouble();

        }



    /** Initialization of an Agent: find an A* path to work!
     *
     * @param state
     * @return whether or not the agent successfully found a path to work
     */
    public boolean start(RoadTraffic state)
        {
        findNewAStarPath(state);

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
    private void findNewAStarPath(RoadTraffic geoTest)
        {
        //System.out.println("findNewAStarPath");
        // get the home and work Nodes with which this Agent is associated
        //Node currentJunction = geoTest.network.findNode(location.geometry.getCoordinate());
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
            pathfinder.astarPath(currentJunction, destinationJunction, world.edgeWeight);



        // if the path works, lay it in
        if (path != null && path.size() > 0)
            {

            // save it
            pathFromHomeToWork = path;

            // set up how to traverse this first link
            GeomPlanarGraphEdge edge =
                (GeomPlanarGraphEdge) path.get(0).getEdge();

                setupEdge(edge);

            // update the current position for this link
            updatePosition(segment.extractPoint(currentIndex));

            }
        }



    double progress(double val)
        {
//        double edgeLength = currentEdge.getLine().getLength();
//        double traffic = world.edgeTraffic.get(currentEdge).size();
//        double factor = 1000 * edgeLength / (traffic * 5);
//        factor = Math.min(1, factor);
//        return val * linkDirection * factor;

        double dist = 0;
        double i = currentIndex;
        //System.out.println(this + " progress 0: currentIndex: " + currentIndex + " linkDirection: " + linkDirection + " pathDirection: " + pathDirection + " val: " + val + " segment.getEndIndex(): " + segment.getEndIndex() + " indexOnPath: " + indexOnPath );
        if (linkDirection == 1){


            while(i <= (segment.getEndIndex())){
                i++;

                dist += segment.extractPoint(i-1).distance(segment.extractPoint(i));

                if (dist >= val*1*1000/60) break; //dist:meters; val:Km/h; 1 minute
                
            }
        }else if (linkDirection == -1){
            while(i >= 0){
                i--;
                dist += segment.extractPoint(i+1).distance(segment.extractPoint(i));
                if (dist >= val*1*1000/60) break; //dist:meters; val:Km/h; 1 minute
                
            }
        }


        //System.out.println(this + " progress 1: i: " + i + " dist: " + dist);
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
        //System.out.printf("RoadTraffic.step[%s]Time %02d:%02d\n", (gstate.getGoToWork())?"ToWork":"ToHome", hours, minutes);
	
        // check that we've been placed on an Edge
        boolean toWork = ((RoadTraffic) state).goToWork;
        //System.out.println(this + " reachedDestination: " + reachedDestination + " hours:minutes " + hours + ":" + minutes + " startWork: " + startWork + " endWork: " + endWork + " toWork: " + toWork);

        if (segment == null)
            {
            return;
            } // check that we haven't already reached our destination
        else if (reachedDestination)
            {
                
                if (toWork){
                    //System.out.println("updatePosition(workBuildingCoordinate)");
                    updatePosition(workBuildingCoordinate);
                }else{
                    //System.out.println("updatePosition(homeBuildingCoordinate)");
                    updatePosition(homeBuildingCoordinate);
                }
            return;
            }

         // make sure that we're heading in the right direction
/*          if ((toWork && pathDirection < 0) || (!toWork && pathDirection > 0))
            {
            flipPath();
            }
*/
        // Control time to start to go to work and time to start to go to home
        if (toWork && (hours < startWork)) {
            //System.out.println("Do not move because (toWork && (hours < startWork))");
        	return; //Do not move
        }
        if (!toWork && (hours < endWork) && (hours >= startWork)) {
        	//System.out.println("Do not move because (!toWork && (hours < endWork) && (hours > startWork))");
        	return; //Do not move   
        }
        if (toWork && (hours >= endWork)) {
        	//System.out.println("Do not move because (toWork && (hours > endWork))");
        	return; //Do not move
        }
        
        // move along the current segment
        currentIndex = progress(moveRate);
        
        // check to see if the progress has taken the current index beyond its goal
        // given the direction of movement. If so, proceed to the next edge
        if (linkDirection == 1 && currentIndex >= endIndex)
            {
            Coordinate currentPos = segment.extractPoint(endIndex);
            updatePosition(currentPos);
            transitionToNextEdge(currentIndex - endIndex);
            } else if (linkDirection == -1 && currentIndex <= startIndex)
            {
            Coordinate currentPos = segment.extractPoint(startIndex);
            updatePosition(currentPos);
            transitionToNextEdge(startIndex - currentIndex);
            } else
            { // just update the position!
            Coordinate currentPos = segment.extractPoint(currentIndex);
            updatePosition(currentPos);
            //System.out.println(this + " : currentIndex: " + currentIndex);
            if (updatePath && pathDirection == 1) 
                {     
                findNewAStarPath(world); //TODO: Dona null sovint, problema amb el punt de partida
                updatePath = false;
                }
            }

        }



    /** Flip the agent's path around */
    void flipPath()
        {
        //System.out.println(this + " : flipPath: ");
        reachedDestination = false;
        pathDirection = -pathDirection;
        linkDirection = -linkDirection;
        if (pathDirection == 1) 
            {     
            updatePath = true;
            }
        }



    /**
     * Transition to the next edge in the path
     * @param residualMove the amount of distance the agent can still travel
     * this turn
     */
    void transitionToNextEdge(double residualMove)
        {

        // update the counter for where the index on the path is
        indexOnPath += pathDirection;
        //System.out.println(this + " : transitionToNextEdge: indexOnPath: " + indexOnPath + " pathDirection: " + pathDirection);
        // check to make sure the Agent has not reached the end
        // of the path already
        if ((pathDirection > 0 && indexOnPath >= pathFromHomeToWork.size())
            || (pathDirection < 0 && indexOnPath < 0))// depends on where you're going!
            {
            //System.out.println(this + " has reached its destination");
            reachedDestination = true;
            indexOnPath -= pathDirection; // make sure index is correct
            return;
            }

        // move to the next edge in the path
        GeomPlanarGraphEdge edge =
            (GeomPlanarGraphEdge) pathFromHomeToWork.get(indexOnPath).getEdge();
        setupEdge(edge);
        //speed = progress(residualMove);
        //currentIndex += speed;

        // check to see if the progress has taken the current index beyond its goal
        // given the direction of movement. If so, proceed to the next edge
        // if (linkDirection == 1 && currentIndex > endIndex)
        //     {
        //     transitionToNextEdge(currentIndex - endIndex);
        //     } else if (linkDirection == -1 && currentIndex < startIndex)
        //     {
        //     transitionToNextEdge(startIndex - currentIndex);
        //     }
        // }
        }
    ///////////// HELPER FUNCTIONS ////////////////////////////


    /** Sets the Agent up to proceed along an Edge
     * @param edge the GeomPlanarGraphEdge to traverse next
     * */
    void setupEdge(GeomPlanarGraphEdge edge)
        {

        // clean up on old edge
//        if (currentEdge != null)
//            {
//            ArrayList<Agent> traffic = world.edgeTraffic.get(currentEdge);
//            traffic.remove(this);
//            }
        currentEdge = edge;

        // update the edge weigth
        world.edgeWeight.put(currentEdge, Math.min(2,world.edgeWeight.get(currentEdge) + degradation));
        //System.out.println("world.edgeWeight.get(currentEdge): " + world.edgeWeight.get(currentEdge));  

        // update new edge traffic
//        if (world.edgeTraffic.get(currentEdge) == null)
//            {
//            world.edgeTraffic.put(currentEdge, new ArrayList<Agent>());
//            }
//        world.edgeTraffic.get(currentEdge).add(this);

        // set up the new segment and index info
        LineString line = edge.getLine();
        segment = new LengthIndexedLine(line);
        startIndex = segment.getStartIndex();
        endIndex = segment.getEndIndex();
        linkDirection = 1;

        // update the edge weigth

        // check to ensure that Agent is moving in the right direction
        double distanceToStart = line.getStartPoint().distance(location.geometry),
            distanceToEnd = line.getEndPoint().distance(location.geometry);
        //System.out.println(this + " Agent.setupEdge: distanceToStart: " + distanceToStart + " distanceToEnd: " + distanceToEnd);
        if (distanceToStart <= distanceToEnd)
            { // closer to start
            currentIndex = startIndex;
            linkDirection = 1;
            } else if (distanceToEnd < distanceToStart)
            { // closer to end
            currentIndex = endIndex;
            linkDirection = -1;
            }

        //System.out.println(this + " Agent.setupEdge: currentIndex: " + currentIndex + " linkDirection: " + linkDirection);

        }



    /** move the agent to the given coordinates */
    public void updatePosition(Coordinate c)
        {
        pointMoveTo.setCoordinate(c);
//        location.geometry.apply(pointMoveTo);

        world.agents.setGeometryLocation(location, pointMoveTo);
        }



    /** return geometry representing agent location */
    public MasonGeometry getGeometry()
        {
        return location;
        }

    }

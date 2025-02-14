package roadTraffic.agents;

import java.util.ArrayList;
import java.util.HashMap;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;

import repast.simphony.context.Context;
import repast.simphony.space.gis.Geography;
import repast.simphony.space.graph.Network;
import repast.simphony.space.graph.RepastEdge;
import repast.simphony.util.ContextUtils;

public class AStar
{


	Context context;
	Geography geography;
	
public ArrayList<RepastEdge<RoadAgent>> astarPath(RoadAgent start, RoadAgent goal, Network net, Context _context, Geography _geography)
    {

    // initial check
    if (start == null || goal == null )
        {
        System.out.println("Error: invalid node provided to AStar");
        }

    context = _context;
    geography = _geography;
    
    // set up the containers for the result
    ArrayList<RepastEdge<RoadAgent>> result =
        new ArrayList<RepastEdge<RoadAgent>>();

    // containers for the metainformation about the Nodes relative to the
    // A* search
    HashMap<RoadAgent, AStarNodeWrapper> foundNodes =
        new HashMap<RoadAgent, AStarNodeWrapper>();

    AStarNodeWrapper startNode = new AStarNodeWrapper(start);
    AStarNodeWrapper goalNode = new AStarNodeWrapper(goal);
    foundNodes.put(start, startNode);
    foundNodes.put(goal, goalNode);

    startNode.gx = 0;
    startNode.hx = heuristic(start, goal);
    startNode.fx = heuristic(start, goal);

    // A* containers: nodes to be investigated, nodes that have been investigated
    ArrayList<AStarNodeWrapper> closedSet = new ArrayList<AStarNodeWrapper>(),
        openSet = new ArrayList<AStarNodeWrapper>();
    openSet.add(startNode);


    while (openSet.size() > 0)
        { // while there are reachable nodes to investigate

        AStarNodeWrapper x = findMin(openSet); // find the shortest path so far
        if (x.node == goal)
            { // we have found the shortest possible path to the goal!
            // Reconstruct the path and send it back.
            return reconstructPath(goalNode);
            }
        openSet.remove(x); // maintain the lists
        closedSet.add(x);

        // check all the edges out from this Node
        //RepastEdge<RoadAgent> des = x.node.getOutEdges();
        Iterable<RepastEdge<RoadAgent>> des = net.getOutEdges(x.node);
        
        //for (Object o : des.getEdges().toArray())
        for (Object o : des)
        	
            {
        	RepastEdge<RoadAgent> l = (RepastEdge<RoadAgent>) o;
        	RoadAgent next = null;
            next = l.getTarget();

            // get the A* meta information about this Node
            AStarNodeWrapper nextNode;
            if (foundNodes.containsKey(next))
                {
                nextNode = foundNodes.get(next);
                } else
                {
                nextNode = new AStarNodeWrapper(next);
                foundNodes.put(next, nextNode);
                }

            if (closedSet.contains(nextNode)) // it has already been considered
                {
                continue;
                }

            // otherwise evaluate the cost of this node/edge combo
            double tentativeCost = x.gx + length(l);
            boolean better = false;

            if (!openSet.contains(nextNode))
                {
                openSet.add(nextNode);
                nextNode.hx = heuristic(next, goal);
                better = true;
                } else if (tentativeCost < nextNode.gx)
                {
                better = true;
                }

            // store A* information about this promising candidate node
            if (better)
                {
                nextNode.cameFrom = x;
                nextNode.edgeFrom = l;
                nextNode.gx = tentativeCost;
                nextNode.fx = nextNode.gx + nextNode.hx;
                }
            }
        }

    return result;
    }



/**
 * Takes the information about the given node n and returns the path that
 * found it.
 * @param n the end point of the path
 * @return an ArrayList of GeomPlanarGraphEdges that lead from the
 * given Node to the Node from which the serach began
 */
ArrayList<RepastEdge<RoadAgent>> reconstructPath(AStarNodeWrapper n)
    {
	ArrayList<RepastEdge<RoadAgent>> result =
        new ArrayList<RepastEdge<RoadAgent>>();


    AStarNodeWrapper x = n;
    while (x.cameFrom != null)
        {
        result.add(0, x.edgeFrom); // add this edge to the front of the list
        x = x.cameFrom;
        }

    return result;
    }



/**
 * Measure of the estimated distance between two Nodes. Extremely basic, just
 * Euclidean distance as implemented here.
 * @param x
 * @param y
 * @return notional "distance" between the given nodes.
 */
double heuristic(RoadAgent x, RoadAgent y)
    {
	//Context context = ContextUtils.getContext(this);
	//Geography geography = (Geography)context.getProjection("Geography");
	
	Coordinate xnode = geography.getGeometry(x).getCoordinate();
	Coordinate ynode = geography.getGeometry(y).getCoordinate();

    return Math.sqrt(Math.pow(xnode.x - ynode.x, 2)
        + Math.pow(xnode.y - ynode.y, 2));
    }



/**
 * @param e
 * @return The length of an edge
 */
double length(RepastEdge<RoadAgent> e)
    {
	//Context context = ContextUtils.getContext(this);
	//Geography geography = (Geography)context.getProjection("RoadTraffic");
	
	Coordinate xnode = geography.getGeometry(e.getSource()).getCoordinate();
	Coordinate ynode = geography.getGeometry(e.getTarget()).getCoordinate();

    return ( e.getWeight() + Math.sqrt(Math.pow(xnode.x - ynode.x, 2)
        + Math.pow(xnode.y - ynode.y, 2)) );
  
    }



/**
 *  Considers the list of Nodes open for consideration and returns the node
 *  with minimum fx value
 * @param set list of open Nodes
 * @return
 */
AStarNodeWrapper findMin(ArrayList<AStarNodeWrapper> set)
    {
    double min = 100000;
    AStarNodeWrapper minNode = null;
    for (AStarNodeWrapper n : set)
        {
        if (n.fx < min)
            {
            min = n.fx;
            minNode = n;
            }
        }
    return minNode;
    }



/**
 * A wrapper to contain the A* meta information about the Nodes
 *
 */
class AStarNodeWrapper
    {

    // the underlying Node associated with the metainformation
	RoadAgent node;
    // the Node from which this Node was most profitably linked
    AStarNodeWrapper cameFrom;
    // the edge by which this Node was discovered
    RepastEdge<RoadAgent> edgeFrom;
    double gx, hx, fx;



    public AStarNodeWrapper(RoadAgent n)
        {
        node = n;
        gx = 0;
        hx = 0;
        fx = 0;
        cameFrom = null;
        edgeFrom = null;
        }

    }
}

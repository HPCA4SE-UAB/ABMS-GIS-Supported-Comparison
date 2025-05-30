package roadTraffic.agents;

import java.util.ArrayList;

import java.util.Iterator;
import java.util.List;

import javax.measure.quantity.Time;

import static java.lang.Math.min;
import java.lang.Math;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;

import repast.simphony.space.graph.Network;
import repast.simphony.space.graph.RepastEdge;
import repast.simphony.space.graph.ShortestPath;
import repast.simphony.context.Context;
import repast.simphony.engine.environment.RunEnvironment;
import repast.simphony.engine.schedule.ISchedule;
import repast.simphony.engine.schedule.ScheduledMethod;
import repast.simphony.parameter.Parameters;
import repast.simphony.random.RandomHelper;
import repast.simphony.space.gis.Geography;
import repast.simphony.util.ContextUtils;

import net.sf.geographiclib.*;

public class PersonAgent {
	
	RoadAgent start, stop;
	ResidentialAgent home;
	IndustrialAgent work;
	Network net;
	ArrayList<RepastEdge<RoadAgent>> path = null;
	int pathi = 0;
	boolean towork = true;
	int startToWork = 7*60;
	int startToHome = 17*60;
	float distance = 0;
	double pastMinute = 0;
	Coordinate pastCoord = null;
	double speed = 0; //km/h
	double degradation = 0.001;
	int id = 0;
	
	
	public PersonAgent(RoadAgent _start, RoadAgent _stop, ResidentialAgent _home, IndustrialAgent _work, Network _net, int _id) {
		start = _start;
		stop = _stop;
		home = _home;
		work = _work;	
		net = _net;
		startToWork = RandomHelper.nextIntFromTo(6*60,8*60);
		startToHome = RandomHelper.nextIntFromTo(17*60,19*60);
		speed = RandomHelper.nextDoubleFromTo(5,10);
		id = _id;
	}

	private void getPath() {
		Iterable<RepastEdge<RoadAgent>> startii = net.getOutEdges(start);
		Iterator<RepastEdge<RoadAgent>> starti = startii.iterator();
		Iterable<RepastEdge<RoadAgent>> stopii = net.getOutEdges(stop);
		Iterator<RepastEdge<RoadAgent>> stopi = startii.iterator();
		ShortestPath<RoadAgent> spobject = new ShortestPath(net);
		List<RepastEdge<RoadAgent>> pathl = null;
		pathl = spobject.getPath(start, stop);
		path = new ArrayList(pathl);
		//Following lines are to user the A* algorithm included in the AStar.java file
//		Context context = ContextUtils.getContext(this);
//		Geography geography = (Geography)context.getProjection("RoadTraffic");
//		AStar pathfinder = new AStar();		
//		path = pathfinder.astarPath(start, stop,  net, context, geography);		
	}
	
	
	/**
	 * Initialization occurs once at tick 0.
	 */
	@ScheduledMethod(start = 0)
	public void init(){
		Context context = ContextUtils.getContext(this);
		Geography geography = (Geography)context.getProjection("RoadTraffic");
		// Geometry factory is used to create geometries
		GeometryFactory fac = new GeometryFactory();

		getPath();
		
		if (path.size() == 0) {
			System.out.println("init().No path ");
			ContextUtils.getContext(this).remove(this); //Die
			return;
		} else if (path.size() == 1) {
			System.out.println("init(). path.size() = 1!! ");
			ContextUtils.getContext(this).remove(this); //Die
			return;
		} else {
			Coordinate coord = geography.getGeometry(path.get(pathi).getSource()).getCoordinate();
			Point geom = fac.createPoint(coord);
			geography.move(this, geom);
		}
	}
	
	/**
	 * The Step method.  
	 */
	@ScheduledMethod(start = 1, interval = 1)
	public void step() {
		Context context = ContextUtils.getContext(this);
		Geography geography = (Geography)context.getProjection("RoadTraffic");
		// Geometry factory is used to create geometries
		GeometryFactory fac = new GeometryFactory();

		if (path.size() == 0) {
			System.out.println("step().No path");
			return;
		}
		
		if (path.size() == 1) {
			System.out.println("step(). path of size 1 " + path);
			return;
		}

		ISchedule schedule = RunEnvironment.getInstance().getCurrentSchedule();
		double minute, minuteTot = schedule.getTickCount();
		minute = minuteTot % (24*60); //We transform minute number to first day minutes
		//System.out.println("Hour:Minute: " + (int)(minute/60) + ":" + (int)(minute%60));
		//Tick = minute

		if (minute == 1) { //Rebuild path every morning
			getPath();
		}
		
		if (path.size() == 0) {
			System.out.println("init().No path ");
			ContextUtils.getContext(this).remove(this); //Die
			return;
		} else if (path.size() == 1) {
			System.out.println("init(). path.size() = 1!! ");
			ContextUtils.getContext(this).remove(this); //Die
			return;
		}
		
		
		Coordinate coord = null;
		
		if (towork && (minute < startToWork)) { //I am at home
			Point geom = geography.getGeometry(home).getCentroid();
			geography.move(this, geom);		
			
		} else if (towork && (minute >= startToWork) && (minute < startToHome)) { //I am moving from home to work
			pathi++; //Movement increasing pathi along path: Home to Work
			
			if (pathi == (path.size() - 1)){
				coord = geography.getGeometry(path.get(pathi).getTarget()).getCoordinate();
				towork = false;
			}else {
				//System.out.println(path.size() + ":" + pathi);
				coord = geography.getGeometry(path.get(pathi).getSource()).getCoordinate();
			}
			
			//Speed mechanism
			if (pastCoord == null) {
				//Road degradation
				path.get(pathi).setWeight(min(2,path.get(pathi).getWeight() + degradation));
				pastMinute = minuteTot;
				pastCoord = coord;
			//} else if ( Geodesic.WGS84.Inverse(pastCoord.y, pastCoord.x, coord.y, coord.x).s12 < (((minuteTot-pastMinute)/60)*speed*1000)) {			
			} else if (    Math.sqrt(Math.pow(coord.x-pastCoord.x,2)+Math.pow(coord.y-pastCoord.y,2))  < (((minuteTot-pastMinute)/60)*speed*1000)) {			
				//Road degradation				
				path.get(pathi).setWeight(min(2,path.get(pathi).getWeight() + degradation));
				pastMinute = minuteTot;
				pastCoord = coord;		
			} else { //Not move			
				towork = true;
				pathi--;
				return;
			}
			
			Point geom = fac.createPoint(coord);
			geography.move(this, geom);
			
		} else if (!towork && (minute < startToHome)) { //I am at work
			Point geom = geography.getGeometry(work).getCentroid();
			geography.move(this, geom);		

			
		} else if (!towork && (minute >= startToHome)) { //I am moving from work to home
			pathi--; //Movement decreasing pathi along path: Work to Home
			
			if (pathi == 0){
				coord = geography.getGeometry(path.get(pathi).getSource()).getCoordinate();
				towork = true;

			}else {
				coord = geography.getGeometry(path.get(pathi).getTarget()).getCoordinate();
			}
			
			//Speed mechanism
			if (pastCoord == null) {
				//Road degradation
				path.get(pathi).setWeight(min(2,path.get(pathi).getWeight() + degradation));
				pastMinute = minuteTot;
				pastCoord = coord;
			//} else if ( Geodesic.WGS84.Inverse(pastCoord.y, pastCoord.x, coord.y, coord.x).s12 < (((minuteTot-pastMinute)/60)*speed*1000)) {			
			} else if ( Math.sqrt(Math.pow(coord.x-pastCoord.x,2)+Math.pow(coord.y-pastCoord.y,2)) < (((minuteTot-pastMinute)/60)*speed*1000)) {			
				//Road degradation				
				path.get(pathi).setWeight(min(2,path.get(pathi).getWeight() + degradation));
				pastMinute = minuteTot;
				pastCoord = coord;		
			} else { //Not move			
				towork = false;
				pathi++;
				return;
			}
			
			Point geom = fac.createPoint(coord);
			geography.move(this, geom);
			
		} else if (towork && (minute > startToHome)) { //I am at home
			Point geom = geography.getGeometry(home).getCentroid();
			geography.move(this, geom);					
		} 
		
	}
	
}

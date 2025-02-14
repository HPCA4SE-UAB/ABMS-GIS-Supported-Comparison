package roadTraffic.styles;

import gov.nasa.worldwind.render.SurfacePolyline;
import gov.nasa.worldwind.render.SurfaceShape;

import java.awt.Color;

import roadTraffic.agents.RoadAgent;
import repast.simphony.visualization.gis3D.style.SurfaceShapeStyle;

/**
 * Style for RoadAgents.
 * 
 *
 */
public class RoadAgentStyle implements SurfaceShapeStyle<RoadAgent>{

	@Override
	public SurfaceShape getSurfaceShape(RoadAgent object, SurfaceShape shape) {
	  return new SurfacePolyline();
	}

	@Override
	public Color getFillColor(RoadAgent obj) {
		return null;
	}

	@Override
	public double getFillOpacity(RoadAgent obj) {
		return 0;
	}

	@Override
	public Color getLineColor(RoadAgent obj) {
		return Color.GREEN;
	}

	@Override
	public double getLineOpacity(RoadAgent obj) {
		return 1.0;
	}

	@Override
	public double getLineWidth(RoadAgent obj) {
		return 0.5;
	}
}

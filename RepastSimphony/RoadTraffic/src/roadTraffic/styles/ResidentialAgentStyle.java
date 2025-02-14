package roadTraffic.styles;


import gov.nasa.worldwind.render.SurfacePolyline;
import gov.nasa.worldwind.render.SurfaceShape;

import java.awt.Color;

import roadTraffic.agents.ResidentialAgent;
import repast.simphony.visualization.gis3D.style.SurfaceShapeStyle;

/**
 * Style for ResidentialAgents.
 * 
 *
 */
public class ResidentialAgentStyle implements SurfaceShapeStyle<ResidentialAgent>{

	@Override
	public SurfaceShape getSurfaceShape(ResidentialAgent object, SurfaceShape shape) {
	  return new SurfacePolyline();
	}

	@Override
	public Color getFillColor(ResidentialAgent obj) {
		return null;
	}

	@Override
	public double getFillOpacity(ResidentialAgent obj) {
		return 0;
	}

	@Override
	public Color getLineColor(ResidentialAgent obj) {
		return Color.BLUE;
	}

	@Override
	public double getLineOpacity(ResidentialAgent obj) {
		return 1.0;
	}

	@Override
	public double getLineWidth(ResidentialAgent obj) {
		return 1;
	}
}
package roadTraffic.styles;


import gov.nasa.worldwind.render.SurfacePolyline;
import gov.nasa.worldwind.render.SurfaceShape;

import java.awt.Color;

import roadTraffic.agents.IndustrialAgent;
import repast.simphony.visualization.gis3D.style.SurfaceShapeStyle;

/**
 * Style for IndustrialAgents.
 * 
 *
 */
public class IndustrialAgentStyle implements SurfaceShapeStyle<IndustrialAgent>{

	@Override
	public SurfaceShape getSurfaceShape(IndustrialAgent object, SurfaceShape shape) {
	  return new SurfacePolyline();
	}

	@Override
	public Color getFillColor(IndustrialAgent obj) {
		return null;
	}

	@Override
	public double getFillOpacity(IndustrialAgent obj) {
		return 0;
	}

	@Override
	public Color getLineColor(IndustrialAgent obj) {
		return Color.RED;
	}

	@Override
	public double getLineOpacity(IndustrialAgent obj) {
		return 1.0;
	}

	@Override
	public double getLineWidth(IndustrialAgent obj) {
		return 1;
	}
}
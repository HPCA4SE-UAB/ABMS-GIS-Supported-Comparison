package roadTraffic.styles;


import static java.lang.Math.min;

import java.awt.Color;

import gov.nasa.worldwind.render.SurfacePolyline;
import repast.simphony.space.graph.RepastEdge;
import repast.simphony.visualization.gis3D.style.NetworkStyleGIS;

/**
 * Simple network style class example.
 * 
 *
 */
public class NetworkStyle implements NetworkStyleGIS {

	@Override
	public SurfacePolyline getSurfaceShape(RepastEdge edge, SurfacePolyline shape) {
		return new SurfacePolyline();
	}

	@Override
	public Color getLineColor(RepastEdge edge) {
		//return Color.GREEN;
		Color c = new Color(0 + (int)min(255,255*(edge.getWeight()-1)), 255 - min(255,255*((int)edge.getWeight()-1)), 0);
		return c;
	}

	@Override
	public double getLineOpacity(RepastEdge edge) {
		return 0.5;
	}

	@Override
	public double getLineWidth(RepastEdge edge) {
		//return edge.getWeight();
		return 1;
	}
}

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

import java.awt.Color;
import javax.swing.JFrame;
import org.jfree.data.xy.XYSeries;
import sim.display.Console;
import sim.display.Controller;
import sim.display.Display2D;
import sim.display.GUIState;
import sim.engine.SimState;
import sim.engine.Steppable;
import sim.portrayal.geo.GeomPortrayal;
import sim.portrayal.geo.GeomVectorFieldPortrayal;
import sim.util.media.chart.TimeSeriesChartGenerator;



public class RoadTrafficWithUI extends GUIState
    {

    public Display2D display;
    public JFrame displayFrame;
    private GeomVectorFieldPortrayal roadsPortrayal = new GeomVectorFieldPortrayal(true);
    //private GeomVectorFieldPortrayal tractsPortrayal = new GeomVectorFieldPortrayal(true);
    private GeomVectorFieldPortrayal residencesPortrayal = new GeomVectorFieldPortrayal(true);
    private GeomVectorFieldPortrayal workplacesPortrayal = new GeomVectorFieldPortrayal(true);
    private GeomVectorFieldPortrayal agentPortrayal = new GeomVectorFieldPortrayal();
    //TimeSeriesChartGenerator trafficChart;
    /*XYSeries maxSpeed;
    XYSeries avgSpeed;
    XYSeries minSpeed;
    */



    protected RoadTrafficWithUI(SimState state)
        {
        super(state);
        }



    /**
     * Main function
     * @param args
     */
    public static void main(String[] args)
        {
        RoadTrafficWithUI simple = new RoadTrafficWithUI(new RoadTraffic(System.currentTimeMillis()));
        Console c = new Console(simple);
        c.setVisible(true);
        }



    /**
     * @return name of the simulation
     */
    public static String getName()
        {
        return "RoadTraffic";
        }



    /**
     *  This must be included to have model tab, which allows mid-simulation
     *  modification of the coefficients
     */
    public Object getSimulationInspectedObject()
        {
        return state;
        }  // non-volatile



    /**
     * Called when starting a new run of the simulation. Sets up the portrayals
     * and chart data.
     */
    public void start()
        {
        super.start();

        RoadTraffic world = (RoadTraffic) state;

        /*maxSpeed = new XYSeries("Max Speed");
        avgSpeed = new XYSeries("Average Speed");
        minSpeed = new XYSeries("Min Speed");
        trafficChart.removeAllSeries();
        trafficChart.addSeries(maxSpeed, null);
        trafficChart.addSeries(avgSpeed, null);
        trafficChart.addSeries(minSpeed, null);
        */

        state.schedule.scheduleRepeating(new Steppable()
            {

            public void step(SimState state)
                {
                RoadTraffic world = (RoadTraffic) state;
                /*double maxS = 0, minS = 10000, avgS = 0, count = 0;
                for (Agent a : world.agentList)
                    {
                    if (a.reachedDestination)
                        {
                        continue;
                        }
                    count++;
                    double speed = Math.abs(a.speed);
                    avgS += speed;
                    if (speed > maxS)
                        {
                        maxS = speed;
                        }
                    if (speed < minS)
                        {
                        minS = speed;
                        }
                    }
                */
                double time = state.schedule.time();
                
                int hours = (int)((time / 60) % 24);
                int minutes = (int)(time % 60.0);      
                //System.out.printf("RoadTrafficWithUI.step[%s]Time %02d:%02d\n", (gstate.getGoToWork())?"ToWork":"ToHome", hours, minutes);
                
                /*avgS /= count;
                maxSpeed.add(time, maxS, true);
                minSpeed.add(time, minS, true);
                avgSpeed.add(time, avgS, true);
                */
                }

            });

        roadsPortrayal.setField(world.roads);
//        roadsPortrayal.setPortrayalForAll(new RoadPortrayal());//GeomPortrayal(Color.DARK_GRAY,0.001,false));
        roadsPortrayal.setPortrayalForAll(new GeomPortrayal(Color.DARK_GRAY, 0.001, true));

//        tractsPortrayal.setField(world.buildings);
        residencesPortrayal.setField(world.residences);
        workplacesPortrayal.setField(world.workplaces);        
//        tractsPortrayal.setPortrayalForAll(new PolyPortrayal());//(Color.GREEN,true));
//        tractsPortrayal.setPortrayalForAll(new GeomPortrayal(Color.GREEN, true));
        residencesPortrayal.setPortrayalForAll(new GeomPortrayal(Color.GREEN, true));
        workplacesPortrayal.setPortrayalForAll(new GeomPortrayal(Color.BLUE, true));
        
        agentPortrayal.setField(world.agents);
        agentPortrayal.setPortrayalForAll(new GeomPortrayal(Color.RED, 2, true));

        display.reset();
        display.setBackdrop(Color.WHITE);

        display.repaint();

        }



    /**
     * Called when first beginning a WaterWorldWithUI. Sets up the display window,
     * the JFrames, and the chart structure.
     */
    public void init(Controller c)
        {
        super.init(c);

        // make the displayer
        display = new Display2D(1000, 1000, this);
        // turn off clipping
//        display.setClipping(false);

        displayFrame = display.createFrame();
        displayFrame.setTitle("RoadTraffic Display");
        c.registerFrame(displayFrame); // register the frame so it appears in
        // the "Display" list
        displayFrame.setVisible(true);

//        display.attach(tractsPortrayal, "Census Tracts");
        display.attach(residencesPortrayal, "Residences");
        display.attach(workplacesPortrayal, "Workplaces");
        display.attach(roadsPortrayal, "Roads");
        display.attach(agentPortrayal, "Agents");

        // CHART
        /*trafficChart = new TimeSeriesChartGenerator();
        trafficChart.setTitle("Traffic Statistics");
        trafficChart.setYAxisLabel("Speed");
        trafficChart.setXAxisLabel("Time");
        JFrame chartFrame = trafficChart.createFrame(this);
        chartFrame.pack();
        c.registerFrame(chartFrame);
        */
        }



    /**
     * called when quitting a simulation. Does appropriate garbage collection.
     */
    public void quit()
        {
        super.quit();

        if (displayFrame != null)
            {
            displayFrame.dispose();
            }
        displayFrame = null; // let gc
        display = null; // let gc
        }

    }

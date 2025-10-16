To compile:

1.  Assign the MASON, GeoMASON jars, and all the recommended packages to CLASSPATH. For example put all jars into a folder named `jars` where MASON was installed, and the following was executed:

export CLASSPATH=.:/home/administrador/opt/mason/mason.21.jar:/home/administrador/opt/mason/geomason.1.7.jar:/home/administrador/opt/mason/distributed-geomason.1.0.jar:/home/administrador/opt/mason/distributed-mason.1.jar
for i in $(ls -d $PWD/jars/*) # a ‘ is a backquote
        do
        export CLASSPATH=${CLASSPATH}:$i
        done

masonpath=/home/moreno/mason

2. Compile using: javac Agent.java AStar.java RoadTraffic.java
3. Execute using: /home/moreno/mason/openmpi-4.0.5/install/bin/mpirun -np 4 java --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.math=ALL-UNNAMED  --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.util.concurrent=ALL-UNNAMED --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.text=ALL-UNNAMED --add-opens=java.desktop/java.awt.geom=ALL-UNNAMED RoadTraffic
4. In the folder display
5. javac RoadTrafficProxy.java RoadTrafficProxyWithUI.java
6. java RoadTrafficProxyWithUI

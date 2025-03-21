Per compilar:

1. Assignar a CLASSPATH els jars de mason, geomason i totes els paquets que recomana instal·lar
Jo he ho he posat tot en una carpeta de noms jars on he instal·lat el mason i he executat
export CLASSPATH=.:/home/administrador/opt/mason/mason.21.jar:/home/administrador/opt/mason/geomason.1.7.jar:/home/administrador/opt/mason/distributed-geomason.1.0.jar:/home/administrador/opt/mason/distributed-mason.1.jar
for i in $(ls -d $PWD/jars/*) # a ‘ is a backquote
        do
        export CLASSPATH=${CLASSPATH}:$i
        done

masonpath=/home/moreno/mason

2. Compilar amb: javac Agent.java AStar.java RoadTraffic.java
3. Executar amb: /home/moreno/mason/openmpi-4.0.5/install/bin/mpirun -np 4 java --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.math=ALL-UNNAMED  --add-opens=java.base/java.util=ALL-UNNAMED --add-opens=java.base/java.util.concurrent=ALL-UNNAMED --add-opens=java.base/java.net=ALL-UNNAMED --add-opens=java.base/java.text=ALL-UNNAMED --add-opens=java.desktop/java.awt.geom=ALL-UNNAMED RoadTraffic
4. En la carpeta display
5. javac RoadTrafficProxy.java RoadTrafficProxyWithUI.java
6. java RoadTrafficProxyWithUI

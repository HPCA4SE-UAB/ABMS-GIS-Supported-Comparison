Per compilar:

1. Assignar a CLASSPATH els jars de mason, geomason i totes els paquets que recomana instal·lar
Jo he ho he posat tot en una carpeta de noms jars on he instal·lat el mason i he executat
export CLASSPATH=.:/home/administrador/opt/mason/mason.21.jar:/home/administrador/opt/mason/geomason.1.7.jar:/home/administrador/opt/mason/distributed-geomason.1.0.jar:/home/administrador/opt/mason/distributed-mason.1.jar
for i in $(ls -d $PWD/jars/*) # a ‘ is a backquote
        do
        export CLASSPATH=${CLASSPATH}:$i
        done

2. Compilar amb: javac Agent.java AStar.java RoadTraffic.java
3. Executar amb: ../../../../openmpi-4.0.5/install/bin/mpirun -np 4 java RoadTraffic
4. En la carpeta display
5. javac RoadTrafficProxy.java RoadTrafficProxyWithUI.java
6. java RoadTrafficProxyWithUI

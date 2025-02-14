Per compilar:

1. Assignar a CLASSPATH els jars de mason, geomason i totes els paquets que recomana instal·lar
Jo he ho he posat tot en una carpeta de noms jars on he instal·lat el mason i he executat
export CLASSPATH=.:/home/moreno/mason/mason.21.jar:/home/moreno/mason/geomason.1.7.jar
for i in $(ls -d $PWD/jars/*) # a ‘ is a backquote
        do
        export CLASSPATH=${CLASSPATH}:$i
        done

2. Compilar amb: javac -Xlint:none Agent.java AStar.java RoadTraffic.java RoadTrafficWithUI.java
3. Executar amb: java RoadTrafficWithUI

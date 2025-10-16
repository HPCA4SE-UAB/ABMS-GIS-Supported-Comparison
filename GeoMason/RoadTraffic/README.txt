To compile:

1.  Assign the MASON, GeoMASON jars, and all the recommended packages to CLASSPATH. For example put all jars into a folder named `jars` where MASON was installed, and the following was executed:

export CLASSPATH=.:/home/moreno/mason/mason.21.jar:/home/moreno/mason/geomason.1.7.jar
for i in $(ls -d $PWD/jars/*) # a ‘ is a backquote
        do
        export CLASSPATH=${CLASSPATH}:$i
        done

2. Compile using: javac -Xlint:none Agent.java AStar.java RoadTraffic.java RoadTrafficWithUI.java
3. xecute using: java RoadTrafficWithUI
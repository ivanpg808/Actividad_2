# Proyecto: Planificación multiobjetivo de rutas de drones (Actividad 2)
# Uso:  make run            -> compila, genera instancias si faltan y lanza los experimentos
#       make resolver I=instances/n10.json   -> resuelve una instancia con las tres técnicas
#       make clean

SRC := $(shell find src -name '*.java')
JFLAGS := -encoding UTF-8 -d out

all: compile

compile:
	mkdir -p out
	javac $(JFLAGS) $(SRC)

run: compile
	java -cp out Main todo

experimentos: compile
	java -cp out Main experimentos --replicas 5 --bb-tiempo 20000

generar: compile
	java -cp out Main generar instances

I ?= instances/n10.json
resolver: compile
	java -cp out Main resolver $(I) --algo todos

clean:
	rm -rf out

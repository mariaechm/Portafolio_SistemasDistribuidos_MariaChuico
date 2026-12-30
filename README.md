# E-portafolio de Sistemas Distribuidos

**Actividades Práctico-Experimentales (APE) 1 a 11**

| | |
|---|---|
| **Universidad** | Universidad Nacional de Loja (UNL) |
| **Facultad** | Facultad de la Energía, las Industrias y los Recursos Naturales no Renovables (FEIRNNR) |
| **Carrera** | Computación |
| **Asignatura** | Sistemas Distribuidos |
| **Estudiante** | María Elizabeth Chuico Medina |
| **Ciclo y paralelo** | 6.º ciclo "A" |
| **Docente** | Ing. José O. Guamán Q. |
| **Período** | Septiembre a diciembre de 2026 |

---

## Contenido

1. [Presentación](#1-presentación)
2. [Índice de prácticas](#2-índice-de-prácticas)
3. [Estructura del repositorio](#3-estructura-del-repositorio)
4. [Requisitos y guía rápida de ejecución](#4-requisitos-y-guía-rápida-de-ejecución)
5. [Unidad 1: Arquitecturas y comunicación](#5-unidad-1-arquitecturas-y-comunicación)
6. [Unidad 2: Sincronización, coordinación y tolerancia a fallos](#6-unidad-2-sincronización-coordinación-y-tolerancia-a-fallos)
7. [Tecnologías utilizadas](#7-tecnologías-utilizadas)
8. [Glosario](#8-glosario)

---

## 1. Presentación

Un **sistema distribuido** es un conjunto de procesos o computadoras independientes que cooperan mediante el intercambio de **mensajes** y que el usuario percibe como un solo sistema.

Este repositorio reúne las prácticas de la asignatura. Cada una incluye su informe en PDF y, cuando corresponde, el código fuente con las instrucciones para ejecutarlo.

**Objetivo general.** Aplicar los fundamentos de los sistemas distribuidos en prácticas que se pueden ejecutar y comprobar, desde la comunicación entre dos programas hasta el consenso entre nodos con fallas.

**Unidad 1:** cómo se organizan y se comunican los procesos.

```mermaid
flowchart LR
    A["APE 1<br/>Arquitecturas"] --> B["APE 2<br/>Cliente-Servidor<br/>con archivos"]
    B --> C["APE 3<br/>Sincronización<br/>de procesos"]
    C --> D["APE 4<br/>IPC + Sockets<br/>+ IA"]
    D --> E["APE 5<br/>MQTT +<br/>RabbitMQ"]
    E --> F["APE 6<br/>Microservicios<br/>Spring Boot"]
```

**Unidad 2:** cómo se coordinan los nodos y cómo responden ante las fallas.

```mermaid
flowchart LR
    G["APE 7<br/>Algoritmos de<br/>sincronización"]
    G --> H["APE 8<br/>Sincronización<br/>de relojes"]
    H --> I["APE 9<br/>Exclusión mutua<br/>distribuida"]
    I --> J["APE 10<br/>Elección de<br/>coordinador"]
    J --> K["APE 11<br/>Fallas<br/>bizantinas"]
```

---

## 2. Índice de prácticas

### Unidad 1

| APE | Tema | Modalidad | Informe | Código | Detalle |
|:---:|---|:---:|:---:|:---:|:---:|
| 1 | Arquitecturas de sistemas distribuidos | Grupal | [PDF](Unidad_1/APE1/APE1.pdf) | No aplica | [Ver](#ape-1-arquitecturas-de-sistemas-distribuidos) |
| 2 | Comunicación cliente-servidor mediante archivos | Individual | [PDF](Unidad_1/APE2/APE2_ChuicoMaria.pdf) | [Código](Unidad_1/APE2/codigo/) | [Ver](#ape-2-comunicación-cliente-servidor-mediante-archivos) |
| 3 | Sincronización de procesos: mutex y semáforos | Grupo 4 | [PDF](Unidad_1/APE3/APE3_Grupo4.pdf) | [Código](Unidad_1/APE3/codigo/) | [Ver](#ape-3-sincronización-de-procesos) |
| 4 | Colas IPC, sockets TCP y agente de IA | Grupo 4 | [PDF](Unidad_1/APE4/APE4_Grupo4.pdf) | [Código](Unidad_1/APE4/codigo/) | [Ver](#ape-4-colas-ipc-sockets-tcp-y-agente-de-ia) |
| 5 | Mensajería con MQTT y RabbitMQ | Grupo 4 | [PDF](Unidad_1/APE5/APE5_Grupo4.pdf) | [Código](Unidad_1/APE5/codigo/) | [Ver](#ape-5-mensajería-con-mqtt-y-rabbitmq) |
| 6 | Microservicios con RabbitMQ y Spring Boot | Grupo 4 | [PDF](Unidad_1/APE6/APE6_Grupo4.pdf) | [Código](Unidad_1/APE6/codigo/) | [Ver](#ape-6-microservicios-con-rabbitmq-y-spring-boot) |

### Unidad 2

| APE | Tema | Modalidad | Informe | Código | Detalle |
|:---:|---|:---:|:---:|:---:|:---:|
| 7 | Análisis comparativo de algoritmos de sincronización | Grupo 4 | [PDF](Unidad_2/APE7/APE7_Grupo4.pdf) | No aplica | [Ver](#ape-7-análisis-comparativo-de-algoritmos-de-sincronización) |
| 8 | Sincronización de relojes | Individual | [PDF](Unidad_2/APE8/APE8_ChuicoMaria.pdf) | [Código](Unidad_2/APE8/codigo/) | [Ver](#ape-8-sincronización-de-relojes) |
| 9 | Exclusión mutua distribuida | Individual | [PDF](Unidad_2/APE9/APE9_ChuicoMaria.pdf) | [Código](Unidad_2/APE9/codigo/) | [Ver](#ape-9-exclusión-mutua-distribuida) |
| 10 | Elección de coordinador con el algoritmo Bully | Individual | [PDF](Unidad_2/APE10/APE10_ChuicoMaria.pdf) | [Código](Unidad_2/APE10/codigo/) | [Ver](#ape-10-elección-de-coordinador-con-el-algoritmo-bully) |
| 11 | Tolerancia a fallas bizantinas | Individual, sobre el proyecto final grupal | [PDF](Unidad_2/APE11/APE11_ChuicoMaria.pdf) | [Código](Unidad_2/APE11/codigo/consenso-bft/) | [Ver](#ape-11-tolerancia-a-fallas-bizantinas) |

**Integrantes del Grupo 4:** María Chuico, Carlos Granda, Fabricio Ruiz y Juan Veintimilla.

---

## 3. Estructura del repositorio

```text
Portafolio_SistemasDistribuidos_MariaChuico/
├── README.md
├── imagenes/     una captura por práctica
├── Unidad_1/
│   ├── APE1/     informe
│   ├── APE2/     informe y código (Python)
│   ├── APE3/     informe y código (Spring Boot y React)
│   ├── APE4/     informe y código (Python)
│   ├── APE5/     informe y código (Python y Docker)
│   └── APE6/     informe y código (Spring Boot, Python y Docker)
└── Unidad_2/
    ├── APE7/     informe y referencias
    ├── APE8/     informe, código (Python) y capturas de red
    ├── APE9/     informe y código (Python)
    ├── APE10/    informe y código (Java)
    └── APE11/    informe y código (Java, sobre la plataforma de cursos)
```

Cada carpeta contiene el informe `APEn_*.pdf` y, si la práctica tiene programa, la carpeta `codigo/`.

---

## 4. Requisitos y guía rápida de ejecución

**Clonar el repositorio**

```bash
git clone https://github.com/mariaechm/Portafolio_SistemasDistribuidos_MariaChuico.git
cd Portafolio_SistemasDistribuidos_MariaChuico
```

**Programas necesarios por práctica**

| APE | Requisitos | Puertos | Terminales |
|:---:|---|---|:---:|
| 2 | Python 3 | Ninguno | 2 |
| 3 | JDK 21, Maven 3.9 y Node.js 20 o superior | 8080 y 5173 | 2 |
| 4 | Python 3.11 o superior | 7001 y 7002 | 3 |
| 5 | Python 3.10 o superior y Docker Compose | 1883, 9001, 5672 y 15672 | 3 |
| 6 | JDK 21, Maven, Python 3.10 o superior y Docker Compose | 1883, 5672, 15672 y 8080 | 4 |
| 8 | Python 3.8 o superior | 8501 a 8503, 9501, 9601 a 9603, 9701 a 9703 y 9801 a 9803 | 3 |
| 9 | Python 3 | Ninguno | 1 |
| 10 | JDK 21 | Ninguno | 1 |
| 11 | JDK 21 y Bash | 9101 a 9107 | 1 |

**Indicaciones generales**

- Todos los comandos de este documento parten de la **raíz del repositorio**.
- Los servidores se detienen con `Ctrl + C`.
- Las APE 3 y 6 usan el puerto 8080, y las APE 5 y 6 usan los mismos puertos de mensajería. Deben ejecutarse por separado.

---

## 5. Unidad 1: Arquitecturas y comunicación

### APE 1: Arquitecturas de sistemas distribuidos

**Informe:** [APE1.pdf](Unidad_1/APE1/APE1.pdf) | **Fecha:** 29 de septiembre y 2 de octubre de 2026

**Objetivo.** Comparar las arquitecturas principales de los sistemas distribuidos y reconocer en qué casos conviene cada una.

**Desarrollo.** El grupo elaboró una matriz comparativa y aplicó los conceptos a un caso de estudio: Spotify.

| Arquitectura | Idea principal | Ejemplo |
|---|---|---|
| **Cliente-servidor** | Un servidor central atiende las peticiones de muchos clientes. | Tiendas en línea |
| **Peer-to-peer (P2P)** | Los equipos comparten recursos entre sí, sin un servidor central. | BitTorrent, Bitcoin |
| **Multicapa (N-tier)** | La aplicación se divide en presentación, lógica y datos. | Banca web |
| **Microservicios** | La aplicación se divide en servicios independientes que se comunican por API. | Spotify, Uber |

```mermaid
flowchart LR
    U["Cliente<br/>(app móvil, web, Smart TV)"] -->|HTTPS| G["API Gateway"]
    G --> A["Autenticación"]
    G --> C["Catálogo"]
    G --> R["Recomendaciones"]
    G --> P["Pagos"]
    U -->|streaming| CDN["CDN<br/>(audio cifrado)"]
```

**Evidencia**

<p align="center">
  <img src="imagenes/ape01.png" alt="Diagrama de la arquitectura propuesta para el caso de Spotify" width="430"><br>
  <em>Diagrama de la arquitectura propuesta para el caso de Spotify.</em>
</p>

**Conclusión.** Ninguna arquitectura es la mejor en todos los casos. P2P sigue funcionando si cae un nodo, mientras que la arquitectura multicapa facilita los cambios sin afectar a todo el sistema.

---

### APE 2: Comunicación cliente-servidor mediante archivos

**Informe:** [APE2_ChuicoMaria.pdf](Unidad_1/APE2/APE2_ChuicoMaria.pdf) | **Código:** [codigo/](Unidad_1/APE2/codigo/) | **Fecha:** 6 al 9 de octubre de 2026

**Objetivo.** Comunicar dos programas independientes usando solo archivos de texto compartidos.

**Desarrollo.** El cliente escribe `id|mensaje` en un archivo. El servidor lo revisa cada segundo, convierte el texto a mayúsculas, lo invierte y escribe la respuesta en otro archivo.

```mermaid
sequenceDiagram
    participant C as Cliente (cliente.py)
    participant E as entrada_servidor.txt
    participant S as Servidor (servidor.py)
    participant O as salida_servidor.txt
    C->>E: escribe "d0936dea|Hola mundo"
    S->>E: revisa cada 1 s y lee lo nuevo
    S->>O: escribe "d0936dea|ODNUM ALOH"
    C->>O: busca su ID y muestra la respuesta
```

**Ejecución**

```bash
# Terminal 1: servidor
cd Unidad_1/APE2/codigo/servidor
python3 servidor.py
```

```bash
# Terminal 2: cliente
cd Unidad_1/APE2/codigo/cliente
python3 cliente.py "Hola mundo"
```

**Resultado esperado:** el cliente muestra `Respuesta recibida: 'ODNUM ALOH'`.

**Evidencia**

<p align="center">
  <img src="imagenes/ape02.png" alt="Consola del cliente: envía cuatro mensajes y recibe cada respuesta" width="505"><br>
  <em>Consola del cliente: envía cuatro mensajes y recibe cada respuesta.</em>
</p>

**Conclusión.** El cliente y el servidor están desacoplados: solo comparten las rutas y el formato del mensaje. El modelo es sencillo, pero un sistema real usaría sockets o colas de mensajes.

---

### APE 3: Sincronización de procesos

**Informe:** [APE3_Grupo4.pdf](Unidad_1/APE3/APE3_Grupo4.pdf) | **Código:** [codigo/](Unidad_1/APE3/codigo/) | [Repositorio del grupo](https://github.com/Carlosjosu/APE-3-Sistemas-distribuidos) | **Fecha:** 6 al 9 de octubre de 2026

**Objetivo.** Evitar condiciones de carrera entre hilos que comparten un recurso, mediante mutex y semáforos.

| N.º | Situación | Mecanismo | Resultado |
|:---:|---|---|---|
| 1 | Estacionamiento con 4 espacios y 10 autos | Semáforo contador | Nunca hay más de 4 autos dentro |
| 2 | Cajero con dos retiros y un depósito sobre $1000 | Mutex | El saldo final siempre es $650 |
| 3 | Productores y consumidores con un almacén de 5 piezas | Semáforos y mutex | El almacén nunca se desborda |
| 4 | Puente de un solo sentido a la vez | Mutex y contadores | Nunca cruzan autos en sentidos opuestos |
| 5 | Imprenta: diseño, revisión e impresión | Semáforos en cadena | Las etapas siguen el orden correcto |

**Ejecución**

```bash
# Terminal 1: backend (esperar "Started Practica3Application")
cd Unidad_1/APE3/codigo/backend
mvn spring-boot:run
```

```bash
# Terminal 2: interfaz web
cd Unidad_1/APE3/codigo/frontend
npm ci
npm run dev
```

**Resultado esperado:** la interfaz en <http://localhost:5173> permite ejecutar los ejercicios. También se pueden consultar directamente, por ejemplo en <http://localhost:8080/api/ejercicios/1/estacionamiento>.

**Evidencia**

<p align="center">
  <img src="imagenes/ape03.png" alt="Ejercicio 2 (cajero): con el mutex activo, el saldo fue correcto en las 50 ejecuciones" width="520"><br>
  <em>Ejercicio 2 (cajero): con el mutex activo, el saldo fue correcto en las 50 ejecuciones.</em>
</p>

**Conclusión.** El mutex deja entrar a un solo hilo a la vez. El semáforo controla cuántos hilos pasan o en qué orden lo hacen.

---

### APE 4: Colas IPC, sockets TCP y agente de IA

**Informe:** [APE4_Grupo4.pdf](Unidad_1/APE4/APE4_Grupo4.pdf) | **Código:** [codigo/](Unidad_1/APE4/codigo/) | [Repositorio del grupo](https://github.com/Michu117/Mecanismos-de-Comunicacion-InterProceso-IPC-y-Red) | **Fecha:** 13 al 16 de octubre de 2026

**Objetivo.** Repartir pedidos entre nodos combinando colas IPC, sockets TCP y un agente de IA.

**Desarrollo.** Un proceso central genera los pedidos y los pasa por colas internas. El agente de IA elige el repartidor (*worker*) según su carga y su distancia. Si la IA no responde, el sistema aplica una regla fija y continúa.

```mermaid
flowchart LR
    G["Generador<br/>de pedidos"] -->|cola IPC| A["Agente IA<br/>(Ollama)"]
    A -->|socket TCP| W1["Worker 1"]
    A -->|socket TCP| W2["Worker 2"]
    W1 --> CSV["Resultados en CSV"]
    W2 --> CSV
```

**Ejecución sin IA** (no requiere el servidor del laboratorio)

```bash
# Terminal 1: worker 1
cd Unidad_1/APE4/codigo
python3 worker/worker.py --id W1 --port 7001 --x 1 --y 1
```

```bash
# Terminal 2: worker 2
cd Unidad_1/APE4/codigo
python3 worker/worker.py --id W2 --port 7002 --x 8 --y 7
```

```bash
# Terminal 3: proceso central
cd Unidad_1/APE4/codigo
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
export WORKERS="W1=127.0.0.1:7001:1:1,W2=127.0.0.1:7002:8:7"
python3 -m central.main --modo round_robin --pedidos 4 --generadores 1 --intervalo 0.2
```

**Resultado esperado:** cada pedido termina con un mensaje como `[GATEWAY] P-0001 -> W1 completado`, y los tiempos quedan en `resultados/resultados_round_robin.csv`. El modo con IA se explica en el [README de la práctica](Unidad_1/APE4/codigo/README.md).

**Evidencia**

<p align="center">
  <img src="imagenes/ape04.png" alt="El agente de IA asigna cuatro pedidos y los workers los completan" width="760"><br>
  <em>El agente de IA asigna cuatro pedidos y los workers los completan.</em>
</p>

**Conclusión.** La IA aporta valor cuando hay muchos pedidos y condiciones variadas. En casos simples, las reglas fijas son suficientes y más rápidas.

---

### APE 5: Mensajería con MQTT y RabbitMQ

**Informe:** [APE5_Grupo4.pdf](Unidad_1/APE5/APE5_Grupo4.pdf) | **Código:** [codigo/](Unidad_1/APE5/codigo/) | **Fecha:** 20 al 23 de octubre de 2026

**Objetivo.** Construir la capa IoT de un sistema que monitorea una flota de camiones refrigerados.

**Desarrollo.** Un simulador publica por MQTT el GPS, la temperatura y el combustible de tres vehículos. Un suscriptor guarda los datos en SQLite y genera alertas si la temperatura supera 4 °C o el combustible baja del 20 %. Un puente reenvía el GPS y las alertas a RabbitMQ.

```mermaid
flowchart LR
    S["Sensores simulados<br/>VH-001, VH-002, VH-003"] -->|MQTT<br/>flota/vehiculo/sensor| M["Mosquitto<br/>(Docker)"]
    M --> SUB["Suscriptor<br/>SQLite + alertas"]
    M --> B["Puente<br/>MQTT → AMQP"]
    B --> RMQ["RabbitMQ<br/>colas durables"]
```

**Ejecución**

```bash
# Terminal 1: brokers y suscriptor
cd Unidad_1/APE5/codigo/practica5
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
docker compose up -d
python suscriptor.py
```

```bash
# Terminal 2: puente MQTT a RabbitMQ
cd Unidad_1/APE5/codigo/practica5 && source .venv/bin/activate
python mqtt_rabbitmq_bridge.py
```

```bash
# Terminal 3: simulador de sensores
cd Unidad_1/APE5/codigo/practica5 && source .venv/bin/activate
python simulador_sensores.py
```

**Resultado esperado:** el suscriptor muestra alertas como `ALERTA: VH-002 temperatura 5.8 °C (máximo 4.0 °C)`, y las colas aparecen en <http://localhost:15672> (usuario `guest`, clave `guest`). Al terminar: `docker compose down`.

**Evidencia**

<p align="center">
  <img src="imagenes/ape05.png" alt="Colas de alertas y telemetría en el panel de RabbitMQ" width="760"><br>
  <em>Colas de alertas y telemetría en el panel de RabbitMQ.</em>
</p>

**Conclusión.** MQTT es ligero y adecuado para sensores. RabbitMQ conviene para el procesamiento interno, porque guarda los mensajes hasta que alguien los consume.

---

### APE 6: Microservicios con RabbitMQ y Spring Boot

**Informe:** [APE6_Grupo4.pdf](Unidad_1/APE6/APE6_Grupo4.pdf) | **Código:** [codigo/](Unidad_1/APE6/codigo/) | [Repositorio del grupo](https://github.com/Michu117/APE-6-Sistemas-Distribuidos) | **Fecha:** 27 al 30 de octubre de 2026

**Objetivo.** Procesar los mensajes de la APE 5 con microservicios desarrollados en Spring Boot.

**Desarrollo.** El puente publica en `exchange.fleet`, que dirige cada mensaje a su cola. Los consumidores registran el GPS y reenvían las alertas a una cola de notificaciones. Una API REST expone consultas de la flota.

```mermaid
flowchart LR
    B["Puente Python"] --> X{"exchange.fleet<br/>(direct)"}
    X -->|gps.routing| Q1["Cola GPS"]
    X -->|temp.alert| Q2["Cola Temperatura"]
    X -->|fuel.routing| Q3["Cola Combustible"]
    Q1 --> SB["Microservicios<br/>Spring Boot"]
    Q2 --> SB
    Q3 --> SB
    SB --> API["API REST<br/>estado de la flota"]
```

**Ejecución**

```bash
# Terminal 1: brokers y microservicios (esperar "Started FleetMonitorApplication")
cd Unidad_1/APE6/codigo/practica5
docker compose up -d mosquitto
cd ../practica6
docker compose -f docker-compose-rabbitmq.yml up -d
cd fleet-monitor
mvn spring-boot:run
```

```bash
# Terminal 2: puente
cd Unidad_1/APE6/codigo
python3 -m venv .venv && source .venv/bin/activate
pip install -r practica5/requirements.txt
python practica6/mqtt_rabbitmq_bridge.py
```

```bash
# Terminal 3: simulador
cd Unidad_1/APE6/codigo && source .venv/bin/activate
python practica5/simulador_sensores.py
```

```bash
# Terminal 4: consulta de la API
curl http://localhost:8080/api/fleet/status
```

**Resultado esperado:** la consola de Spring Boot muestra `GPS recibido`, `ALERTA TEMPERATURA` y `ALERTA COMBUSTIBLE`. La API responde en formato JSON con datos de ejemplo. El panel de RabbitMQ usa el usuario `admin` y la clave `admin123`.

**Videos de explicación:** [María Chuico](https://youtu.be/AjIIbLktyEg) | [Carlos Granda](https://youtu.be/Sa2Ght43llI) | [Fabricio Ruiz](https://youtu.be/a_-AQZLY45g) | [Juan Veintimilla](https://youtu.be/M5HxXiuAGWU)

**Evidencia**

<p align="center">
  <img src="imagenes/ape06.png" alt="Respuestas de la API REST del monitoreo de flotas" width="700"><br>
  <em>Respuestas de la API REST del monitoreo de flotas.</em>
</p>

**Conclusión.** Al separar el sistema en servicios que se comunican por mensajes, cada parte puede crecer o cambiar sin afectar directamente a las demás.

---

## 6. Unidad 2: Sincronización, coordinación y tolerancia a fallos

### APE 7: Análisis comparativo de algoritmos de sincronización

**Informe:** [APE7_Grupo4.pdf](Unidad_2/APE7/APE7_Grupo4.pdf) | **Referencias:** [referencias/](Unidad_2/APE7/referencias/) | **Fecha:** 10 al 13 de noviembre de 2026

**Objetivo.** Comparar los principales mecanismos de sincronización y reconocer en qué entorno conviene cada uno.

**Desarrollo.** Es una práctica teórica. Define concurrencia, sección crítica, exclusión mutua, espera activa y deadlock, y compara ocho mecanismos con seis criterios.

| Tipo | Mecanismos | ¿Cómo espera un proceso? |
|---|---|---|
| **Clásicos por software** | Peterson y Dekker | Pregunta de forma continua y consume CPU |
| **Con bloqueo** | Mutex, semáforos y monitores | Se duerme y libera la CPU |
| **Con espera activa** | Spinlocks | Consume CPU, pero responde rápido si la espera es corta |
| **Distribuidos** | Lamport y Ricart-Agrawala | Espera los mensajes de los demás nodos |

**Evidencia**

<p align="center">
  <img src="imagenes/ape07.png" alt="Tabla comparativa de los algoritmos (parte 2), tomada del informe" width="620"><br>
  <em>Tabla comparativa de los algoritmos (parte 2), tomada del informe.</em>
</p>

**Conclusión.** En una computadora con varios núcleos conviene el mutex. En un sistema distribuido conviene Ricart-Agrawala, que usa 2(N − 1) mensajes por entrada frente a los 3(N − 1) de Lamport.

---

### APE 8: Sincronización de relojes

**Informe:** [APE8_ChuicoMaria.pdf](Unidad_2/APE8/APE8_ChuicoMaria.pdf) | **Código:** [codigo/](Unidad_2/APE8/codigo/) | **Capturas de red:** [capturas/](Unidad_2/APE8/capturas/) | **Video:** [ver en YouTube](https://youtu.be/57WtyCqS4dM) | **Fecha:** 17 al 20 de noviembre de 2026

**Objetivo.** Implementar cuatro algoritmos de sincronización y analizar en Wireshark cómo influye la latencia de la red.

**Desarrollo.** Tres nodos ejecutan el mismo programa: una computadora física y dos máquinas virtuales. Un panel web permite desajustar los relojes, ejecutar cada algoritmo y ver sus resultados.

| Algoritmo | Tipo | ¿Qué hace? |
|---|---|---|
| **Cristian** | Físico | Cada cliente toma la hora de un servidor y le suma la mitad del RTT |
| **Berkeley** | Físico | Un coordinador calcula el promedio y todos se ajustan a él |
| **Lamport** | Lógico | Un contador ordena los eventos según su causalidad |
| **Vectores de tiempo** | Lógico | Un contador por equipo permite detectar eventos concurrentes |

```mermaid
flowchart TD
    P1["PC1: servidor de tiempo<br/>y coordinador"]
    P2["PC2: cliente y esclavo"]
    P3["PC3: cliente y esclavo"]
    P2 <-->|Cristian y Berkeley| P1
    P3 <-->|Cristian y Berkeley| P1
    P2 <-->|Lamport y vectores| P3
```

*Lamport y los vectores también envían mensajes entre la PC1 y las otras dos.*

**Ejecución en una sola computadora**

```bash
# Terminal 1
cd Unidad_2/APE8/codigo
python3 nodo.py --id 1 --local
```

```bash
# Terminal 2
cd Unidad_2/APE8/codigo
python3 nodo.py --id 2 --local
```

```bash
# Terminal 3
cd Unidad_2/APE8/codigo
python3 nodo.py --id 3 --local
```

**Resultado esperado:** el panel en <http://localhost:8501> muestra los tres relojes y permite ejecutar los cuatro algoritmos. La ejecución con máquinas virtuales se explica en el [README de la práctica](Unidad_2/APE8/codigo/README.md).

| Resultado con máquinas virtuales | Valor |
|---|---|
| Diferencia máxima después de Berkeley | 0,281 ms |
| Mensajes de Lamport que cumplen la causalidad | 9 de 9 |
| RTT promedio de la PC3 por UDP: red normal y con retraso | 0,442 ms y 52,353 ms |

**Evidencia**

<p align="center">
  <img src="imagenes/ape08.png" alt="Relojes de Lamport: la causalidad se cumple en los 9 mensajes" width="620"><br>
  <em>Relojes de Lamport: la causalidad se cumple en los 9 mensajes.</em>
</p>

**Conclusión.** Cristian y Berkeley ajustan la hora, pero su precisión depende de la red. Lamport y los vectores ordenan los eventos, y solo los vectores permiten detectar la concurrencia.

---

### APE 9: Exclusión mutua distribuida

**Informe:** [APE9_ChuicoMaria.pdf](Unidad_2/APE9/APE9_ChuicoMaria.pdf) | **Código:** [codigo/](Unidad_2/APE9/codigo/) | **Fecha:** 24 al 27 de noviembre de 2026

**Objetivo.** Ejecutar y comparar tres algoritmos que permiten que un solo nodo a la vez use la sección crítica.

| Algoritmo | ¿Quién autoriza? | Mensajes para entrar | Punto débil |
|---|---|:---:|---|
| **Servidor centralizado** | Un coordinador | 2 (3 con el aviso de salida) | Si cae el servidor, nadie entra |
| **Ricart-Agrawala** | Todos los demás nodos | 2(N − 1) | Si un nodo no responde, los demás se bloquean |
| **Anillo de token** | El nodo que tiene el token | De 0 a N − 1 pasos | Si se pierde el token, todo se detiene |

```mermaid
flowchart LR
    N0["Nodo 0"] -->|token| N1["Nodo 1"]
    N1 -->|token| N2["Nodo 2"]
    N2 -->|token| N0
```

**Ejecución**

```bash
cd Unidad_2/APE9/codigo
python3 algoritmos_exclusion.py        # menú con los tres algoritmos
python3 experimento_inanicion.py A     # el nodo 0 entrega el token
python3 experimento_inanicion.py B     # el nodo 0 retiene el token
```

**Resultado esperado:** en el menú, los nodos entran a la sección crítica de uno en uno. En el modo B del experimento, el nodo 0 entra 12 veces y los nodos 1 y 2 ninguna, lo que demuestra la **inanición**.

**Evidencia**

<p align="center">
  <img src="imagenes/ape09.png" alt="Servidor centralizado: los nodos entran a la sección crítica de uno en uno" width="700"><br>
  <em>Servidor centralizado: los nodos entran a la sección crítica de uno en uno.</em>
</p>

**Conclusión.** El anillo de token es justo solo si todos los nodos respetan su turno.

---

### APE 10: Elección de coordinador con el algoritmo Bully

**Informe:** [APE10_ChuicoMaria.pdf](Unidad_2/APE10/APE10_ChuicoMaria.pdf) | **Código:** [codigo/](Unidad_2/APE10/codigo/) | **Fecha:** 1 al 4 de diciembre de 2026

**Objetivo.** Simular la elección de un nuevo coordinador cuando falla el actual y medir su costo en mensajes.

**Desarrollo.** Se simulan cinco procesos (P1 a P5) con P5 como coordinador. Cuando P5 falla, P2 lo detecta e inicia la elección. Gana el proceso activo con el identificador más alto.

```mermaid
sequenceDiagram
    participant P2
    participant P3
    participant P4
    participant P5 as P5 (caído)
    P2->>P3: ELECTION
    P2->>P4: ELECTION
    P2-xP5: ELECTION
    P3-->>P2: OK
    P4-->>P2: OK
    P3->>P4: ELECTION
    P3-xP5: ELECTION
    P4-xP5: ELECTION
    P4-->>P3: OK
    Note over P4: Nadie con ID mayor responde
    P4->>P2: COORDINATOR
    P4->>P3: COORDINATOR
```

*P4 también avisa a P1, que se omite en el diagrama.*

**Ejecución**

```bash
cd Unidad_2/APE10/codigo
javac *.java
java Bully        # falla de P5 y elección
java Analisis     # comparación con 5, 10, 20 y 50 procesos
```

**Resultado esperado:** `Nuevo coordinador: P4`, con 12 mensajes y 120 ms de tiempo simulado.

| Procesos | Mensajes en el peor caso | Mensajes en el mejor caso |
|:---:|:---:|:---:|
| 5 | 19 | 4 |
| 10 | 89 | 9 |
| 20 | 379 | 19 |
| 50 | 2449 | 49 |

**Evidencia**

<p align="center">
  <img src="imagenes/ape10.png" alt="Falla del coordinador P5 y elección de P4 con el algoritmo Bully" width="700"><br>
  <em>Falla del coordinador P5 y elección de P4 con el algoritmo Bully.</em>
</p>

**Conclusión.** Bully es simple y elige un solo líder, pero en el peor caso los mensajes crecen de forma cuadrática, O(n²).

---

### APE 11: Tolerancia a fallas bizantinas

**Informe:** [APE11_ChuicoMaria.pdf](Unidad_2/APE11/APE11_ChuicoMaria.pdf) | **Código:** [consenso-bft/](Unidad_2/APE11/codigo/consenso-bft/) | **Fecha:** 8 al 11 de diciembre de 2026

**Objetivo.** Comprobar hasta cuántos nodos bizantinos soporta un sistema antes de perder el consenso.

**Desarrollo.** Un nodo **bizantino** sigue respondiendo, pero envía información falsa. Sobre la plataforma de cursos del proyecto final se agregó un módulo en Java: cada nodo acompaña a un microservicio y vota si se aprueba una inscripción. El coordinador se elige con Bully.

```mermaid
flowchart TD
    C["P7: coordinador"] -->|anuncia la votación| H["Nodos honestos<br/>mismo voto a todos"]
    C -->|anuncia la votación| B["Nodos bizantinos<br/>SÍ a unos y NO a otros"]
    H --> D{"¿Algún valor alcanza<br/>2f + 1 votos?"}
    B --> D
    D -->|sí| R["Aprobada o rechazada"]
    D -->|no| S["Sin consenso"]
```

**Ejecución**

```bash
cd Unidad_2/APE11/codigo/consenso-bft
./ejecutar-local.sh 4          # inicia 4 nodos (esperar unos 10 segundos)
java -cp "bin:lib/*" Experimento http://localhost:9107 parte2    # consenso sin fallas
java -cp "bin:lib/*" Experimento http://localhost:9107 parte3    # dos nodos bizantinos
./ejecutar-local.sh detener
```

**Resultado esperado:** en `parte2`, la decisión se aprueba en las 2 rondas. En `parte3`, el sistema señala a P2 y P3 por enviar votos contradictorios. El estado de los nodos se observa en <http://localhost:9107/panel>.

| Nodos (N) | Bizantinos (f) | ¿Cumple N ≥ 3f + 1? | Consenso correcto en 20 rondas |
|:---:|:---:|:---:|:---:|
| 4 | 0 y 1 | Sí | 100 % |
| 4 | 2 | No | 45 % |
| 7 | 0, 1 y 2 | Sí | 100 % |
| 7 | 3 | No | 35 % |

Las pruebas usan validación simulada, por lo que no es necesario levantar la plataforma completa.

**Evidencia**

<p align="center">
  <img src="imagenes/ape11.png" alt="Porcentaje de rondas con consenso correcto según los nodos bizantinos" width="620"><br>
  <em>Porcentaje de rondas con consenso correcto según los nodos bizantinos.</em>
</p>

**Conclusión.** Mientras se cumplió N ≥ 3f + 1, el consenso fue correcto en todas las rondas. Al superar ese límite, la confiabilidad cayó de forma brusca.

---

## 7. Tecnologías utilizadas

| Categoría | Herramientas |
|---|---|
| Lenguajes | Python, Java (JDK 21) y JavaScript |
| Frameworks y librerías | Spring Boot, Spring AMQP, React, paho-mqtt, pika y JFreeChart |
| Comunicación | Sockets TCP, colas IPC, HTTP, MQTT (Mosquitto) y AMQP (RabbitMQ) |
| Infraestructura | Docker y Docker Compose |
| Datos | SQLite, CSV y TXT |
| Inteligencia artificial | Modelo de lenguaje local (APE 4) |
| Apoyo | Visual Studio Code, Postman, draw.io, Git y GitHub |

---

## 8. Glosario

| Término | Definición |
|---|---|
| **Nodo** | Computadora o proceso que forma parte del sistema. |
| **Broker** | Intermediario que recibe los mensajes y los entrega a su destino. |
| **Microservicio** | Programa pequeño e independiente que cumple una sola función. |
| **Mutex** | Candado que permite el paso de un solo hilo a la vez. |
| **Semáforo** | Contador de permisos que limita cuántos hilos pasan. |
| **Sección crítica** | Parte del código que usa un recurso compartido. |
| **Deadlock** | Bloqueo en el que varios procesos se esperan entre sí y ninguno avanza. |
| **Inanición** | Situación en la que un proceso espera su turno y nunca lo recibe. |
| **Coordinador** | Nodo que organiza a los demás. Si falla, se elige otro. |
| **Nodo bizantino** | Nodo que sigue activo, pero envía información falsa o contradictoria. |
| **RTT** | Tiempo que tarda un mensaje en ir y volver. |
| **Eventos concurrentes** | Eventos en los que ninguno pudo causar al otro. |
| **Quórum** | Cantidad mínima de votos necesaria para tomar una decisión. |

---

**Autora:** María Elizabeth Chuico Medina, Universidad Nacional de Loja, 2026.

# APE 8: Sincronización de relojes

Algoritmos de Cristian, Berkeley, Lamport y vectores de tiempo entre tres máquinas, con un panel web. Usa solo Python 3.8 o superior, sin instalar librerías.

## Arquitectura

```mermaid
flowchart TD
    P1["PC1: computadora física<br/>192.168.122.1<br/>servidor de tiempo y coordinador"]
    P2["PC2: máquina virtual<br/>192.168.122.11<br/>cliente y esclavo"]
    P3["PC3: máquina virtual<br/>192.168.122.12<br/>cliente y esclavo"]
    P2 <-->|Cristian y Berkeley| P1
    P3 <-->|Cristian y Berkeley| P1
    P2 <-->|Lamport y vectores| P3
```

Lamport y los vectores también envían mensajes entre la PC1 y las otras dos.

| Archivo | Función | Puerto |
|---|---|---|
| `nodo.py` | Programa principal: inicia los algoritmos y el panel | 8501 a 8503 (HTTP) |
| `cristian.py` | Algoritmo de Cristian | 9501 (UDP y TCP) |
| `berkeley.py` | Algoritmo de Berkeley | 9601 a 9603 (UDP) |
| `lamport.py` | Reglas del reloj de Lamport | 9701 a 9703 (UDP) |
| `vectores.py` | Reglas de los vectores de tiempo | 9801 a 9803 (UDP) |
| `chat.py` | Envío y recepción de mensajes para Lamport y vectores | |
| `verificar.py` | Comprueba la causalidad y busca envíos concurrentes | |
| `comun.py` | Reloj del nodo y funciones de red | |
| `panel/index.html` | Interfaz web | |
| `red.json` | IP de cada máquina | |

Los relojes se desajustan con un **desfase en segundos** que se suma a la hora del sistema. Así se simula un reloj mal puesto sin cambiar la hora de la computadora.

## Prueba en una sola computadora

```bash
python3 nodo.py --id 1 --local    # terminal 1
python3 nodo.py --id 2 --local    # terminal 2
python3 nodo.py --id 3 --local    # terminal 3
```

Abrir <http://localhost:8501>. Se detiene con `Ctrl + C`.

## Ejecución con dos máquinas virtuales

En Linux Mint o Ubuntu, un script crea las máquinas PC2 y PC3 con KVM y les copia el código. Se ejecuta desde la carpeta `APE8`:

```bash
bash maquinas_virtuales.sh crear
```

Después, iniciar un nodo en cada terminal, también desde `APE8`:

```bash
# Terminal 1: PC1
cd codigo && python3 nodo.py --id 1
```

```bash
# Terminal 2: PC2
bash maquinas_virtuales.sh entrar 2
cd codigo && python3 nodo.py --id 2
```

```bash
# Terminal 3: PC3
bash maquinas_virtuales.sh entrar 3
cd codigo && python3 nodo.py --id 3
```

Abrir <http://localhost:8501> en la PC1. Los tres relojes deben aparecer con conexión.

Al terminar, `bash maquinas_virtuales.sh apagar`. Otro día, `bash maquinas_virtuales.sh encender`. Si se cambia el código, `bash maquinas_virtuales.sh copiar`.

Con otro programa de virtualización, basta con que las tres máquinas se vean por `ping` y que `red.json` tenga sus IP y sea igual en todas.

## Capturas de red

Iniciar cada captura **antes** de ejecutar el algoritmo y detenerla con `Ctrl + C`. Los archivos se abren en Wireshark.

| Algoritmo | Máquina | Comando |
|---|---|---|
| Cristian | PC2 | `sudo tcpdump -i any -w cristian.pcap port 9501` |
| Berkeley | PC1 | `sudo tcpdump -i virbr0 -w berkeley.pcap portrange 9601-9603` |
| Lamport | PC1 | `sudo tcpdump -i virbr0 -w lamport.pcap portrange 9701-9703` |
| Vectores | PC3 | `sudo tcpdump -i any -w vectores.pcap portrange 9801-9803` |

`virbr0` es la red virtual que une las tres máquinas, por eso desde la PC1 se ve el tráfico de todas. Para traer un archivo desde la PC2: `bash maquinas_virtuales.sh traer 2 cristian.pcap`.

El contenido se lee con clic derecho, *Seguir > Flujo UDP*.

**RTT en Wireshark:** es el tiempo de la respuesta menos el tiempo de su solicitud. Debe salir un poco menor que el RTT del programa, que también incluye el tiempo de la aplicación. Por eso se captura en la PC2: en la PC1 solo se vería lo que tarda el servidor en responder.

**Simular latencia variable** hacia la PC3, desde la PC1. El primer comando muestra la interfaz de la PC3, por ejemplo `vnet1`:

```bash
sudo virsh domiflist pc3
sudo tc qdisc add dev vnet1 root netem delay 50ms 20ms    # activar
sudo tc qdisc del dev vnet1 root                          # quitar
```

El retraso afecta solo al camino de la PC1 a la PC3. Así se observa el error de Cristian cuando la ida y la vuelta no tardan lo mismo.

**Gráfico de latencia:** en Wireshark, *Estadísticas > Gráficas de E/S*.

## Resultados

El botón **Guardar resultados** de la pestaña *Registro* crea en `resultados/` un CSV por algoritmo con los datos de las tres máquinas.

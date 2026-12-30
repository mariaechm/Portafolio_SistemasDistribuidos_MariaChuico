"""Nodo de la APE 008: ejecuta los cuatro algoritmos y muestra el panel web.

En cada maquina:            python3 nodo.py --id 1        (2 y 3 en las maquinas virtuales)
Prueba en una sola PC:      python3 nodo.py --id 1 --local
Panel:                      http://localhost:8501         (puerto 8500 + numero de PC)
"""
import argparse
import csv
import json
import os
import time
import urllib.error
import urllib.request
from collections import deque
from concurrent.futures import ThreadPoolExecutor
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from berkeley import Berkeley
from comun import Reloj, hora
from cristian import Cristian
from lamport import Lamport
from vectores import Vectores
from verificar import verificar

AQUI = os.path.dirname(os.path.abspath(__file__))
PUERTO_PANEL = 8500


class Nodo:
    def __init__(self, id, red, desfase):
        self.id, self.red = id, red
        self.reloj = Reloj(desfase)
        self.registro = deque(maxlen=200)
        self.cristian = Cristian(self)
        self.berkeley = Berkeley(self)
        self.lamport = Lamport(self)
        self.vectores = Vectores(self)

    def log(self, texto):
        linea = f"{hora(self.reloj.ahora())} PC{self.id} {texto}"
        self.registro.append(linea)
        print(linea, flush=True)

    def estado(self):
        return {"id": self.id, "ahora": self.reloj.ahora(), "desfase": self.reloj.desfase,
                "cristian": self.cristian.medidas, "berkeley": self.berkeley.resultado,
                "lamport": {"reloj": self.lamport.reloj, "eventos": self.lamport.eventos},
                "vectores": {"reloj": self.vectores.reloj, "eventos": self.vectores.eventos},
                "log": list(self.registro)[-40:]}

    def accion(self, d):
        """Ejecuta en este nodo lo que se pide desde el panel."""
        tipo = d["accion"]
        if tipo == "desfase":
            self.reloj.desfase = float(d["segundos"])
            self.log(f"[RELOJ] desfase puesto a mano: {self.reloj.desfase:+.3f} s")
        elif tipo == "cristian":
            self.cristian.sincronizar(d.get("protocolo", "udp"), min(int(d.get("veces", 10)), 200))
        elif tipo == "berkeley":
            self.berkeley.coordinar()
        elif tipo in ("enviar", "local", "reiniciar"):
            chat = {"lamport": self.lamport, "vectores": self.vectores}[d["reloj"]]
            if tipo == "enviar":
                chat.enviar(int(d["destino"]), str(d.get("texto") or "hola")[:200])
            else:
                getattr(chat, tipo)()
        else:
            raise ValueError("Accion desconocida")

    # ---------- el panel reune a todos los nodos ----------
    def pedir(self, id, ruta, datos=None, espera=2):
        cuerpo = json.dumps(datos).encode() if datos is not None else None
        url = f"http://{self.red[id]}:{PUERTO_PANEL + id}{ruta}"
        try:
            with directo.open(urllib.request.Request(url, cuerpo, {"Content-Type": "application/json"}), timeout=espera) as r:
                return json.load(r)
        except urllib.error.HTTPError as e:
            return json.load(e)
        except OSError:
            return {"error": f"PC{id} no responde"}

    def estado_red(self):
        def consultar(i):
            inicio = time.perf_counter()
            e = self.pedir(i, "/estado")
            if "error" not in e:
                viaje = time.perf_counter() - inicio
                e["diferencia"] = e["ahora"] + viaje / 2 - self.reloj.ahora()
            return e
        nodos = dict(zip(self.red, paralelo(consultar, self.red)))
        ref = nodos.get(1, {}).get("diferencia", 0)
        for e in nodos.values():
            if "diferencia" in e:
                e["diferencia"] -= ref                 # diferencia aproximada con la PC1
        analisis = {t: verificar(t, [x for e in nodos.values() if t in e for x in e[t]["eventos"]])
                    for t in ("lamport", "vectores")}
        return {"panel": self.id, "red": self.red, "nodos": nodos, "analisis": analisis}

    def ordenar(self, d):
        """Envia la accion a uno o varios nodos al mismo tiempo."""
        ordenes = d["ordenes"]
        respuestas = paralelo(lambda o: self.pedir(int(o["nodo"]), "/accion", o, 120), ordenes)
        errores = [r["error"] for r in respuestas if "error" in r]
        return {"error": ". ".join(errores)} if errores else {"ok": True}

    def guardar(self):
        """Guarda los datos de todos los nodos en la carpeta resultados."""
        e = self.estado_red()
        carpeta = os.path.join(AQUI, "resultados", time.strftime("%Y%m%d_%H%M%S"))
        os.makedirs(carpeta)
        nodos = [n for n in e["nodos"].values() if "error" not in n]
        tablas = {"cristian": [f for n in nodos for f in n["cristian"]],
                  "berkeley": [f for n in nodos if n["berkeley"] for f in n["berkeley"]["filas"]]}
        for t in ("lamport", "vectores"):
            tablas[t] = sorted((x for n in nodos for x in n[t]["eventos"]), key=lambda x: (x["pc"], x["n"]))
        for nombre, filas in tablas.items():
            if filas:
                with open(os.path.join(carpeta, nombre + ".csv"), "w", newline="", encoding="utf-8") as f:
                    w = csv.DictWriter(f, list(dict.fromkeys(k for fila in filas for k in fila)))
                    w.writeheader()
                    w.writerows(filas)
        with open(os.path.join(carpeta, "todo.json"), "w", encoding="utf-8") as f:
            json.dump(e, f, ensure_ascii=False, indent=1)
        return {"ok": True, "carpeta": carpeta}


directo = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def paralelo(funcion, elementos):
    elementos = list(elementos)
    with ThreadPoolExecutor(max(1, len(elementos))) as grupo:
        return list(grupo.map(funcion, elementos))


def crear_servidor(nodo):
    class Panel(BaseHTTPRequestHandler):
        def responder(self, datos, codigo=200, tipo="application/json"):
            cuerpo = datos if isinstance(datos, bytes) else json.dumps(datos, ensure_ascii=False).encode()
            self.send_response(codigo)
            self.send_header("Content-Type", tipo + "; charset=utf-8")
            self.send_header("Content-Length", str(len(cuerpo)))
            self.end_headers()
            self.wfile.write(cuerpo)

        def do_GET(self):
            if self.path == "/estado":
                self.responder(nodo.estado())
            elif self.path == "/red":
                self.responder(nodo.estado_red())
            elif self.path == "/":
                with open(os.path.join(AQUI, "panel", "index.html"), "rb") as f:
                    self.responder(f.read(), tipo="text/html")
            else:
                self.responder({"error": "No existe"}, 404)

        def do_POST(self):
            try:
                if "json" not in self.headers.get("Content-Type", ""):
                    raise ValueError("Se esperaba JSON")
                d = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
                if self.path == "/accion":
                    nodo.accion(d)
                    self.responder({"ok": True})
                elif self.path == "/ordenar":
                    self.responder(nodo.ordenar(d))
                elif self.path == "/guardar":
                    self.responder(nodo.guardar())
                else:
                    self.responder({"error": "No existe"}, 404)
            except (ValueError, KeyError, OSError) as e:
                self.responder({"error": f"PC{nodo.id}: {e}"}, 400)

        def log_message(self, *args):
            pass                                       # no mezclar el panel con los algoritmos

    ThreadingHTTPServer.daemon_threads = True
    return ThreadingHTTPServer(("", PUERTO_PANEL + nodo.id), Panel)


if __name__ == "__main__":
    p = argparse.ArgumentParser(description="Nodo de la APE 008: sincronizacion de relojes")
    p.add_argument("--id", type=int, required=True, help="numero de esta PC (1, 2 o 3)")
    p.add_argument("--desfase", type=float, default=0.0, help="segundos de error del reloj, por ejemplo -300")
    p.add_argument("--local", action="store_true", help="todos los nodos en esta misma PC")
    a = p.parse_args()
    with open(os.path.join(AQUI, "red.json"), encoding="utf-8") as f:
        red = {int(k): ("127.0.0.1" if a.local else ip) for k, ip in json.load(f).items()}
    if a.id not in red:
        p.error(f"la PC{a.id} no esta en red.json")
    try:
        nodo = Nodo(a.id, red, a.desfase)
        servidor = crear_servidor(nodo)
    except OSError as e:
        raise SystemExit(f"No se pudo abrir un puerto ({e}). ¿Hay otro nodo {a.id} abierto?")
    nodo.log(f"nodo listo | {'servidor de tiempo y coordinador' if a.id == 1 else 'cliente y esclavo'} | "
             f"panel: http://localhost:{PUERTO_PANEL + a.id}")
    try:
        servidor.serve_forever()
    except KeyboardInterrupt:
        print("\nNodo detenido.")

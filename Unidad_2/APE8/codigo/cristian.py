"""Algoritmo de Cristian: el cliente pide la hora a un servidor (PC1).

Paquetes:  SOLICITUD {id, n}  ->  HORA {n, t2}          Puerto 9501, UDP y TCP
"""
import socket
import time

from comun import codificar, decodificar, en_segundo_plano, hora, recibir, socket_udp

PUERTO = 9501


class Cristian:
    def __init__(self, nodo):
        self.nodo = nodo
        self.medidas = []
        if nodo.id == 1:                  # la PC1 es el servidor de tiempo
            en_segundo_plano(self.servidor_udp, socket_udp(PUERTO))
            tcp = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            tcp.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            tcp.bind(("", PUERTO))
            tcp.listen()
            en_segundo_plano(self.servidor_tcp, tcp)

    # ---------- servidor ----------
    def servidor_udp(self, s):
        while True:
            pedido, origen = recibir(s)
            t2 = self.nodo.reloj.ahora()
            s.sendto(codificar({"tipo": "HORA", "n": pedido["n"], "t2": t2}), origen)
            self.nodo.log(f"[CRISTIAN] PC{pedido['id']} pide la hora (UDP) -> t2 = {hora(t2)}")

    def servidor_tcp(self, s):
        while True:
            conexion, _ = s.accept()
            en_segundo_plano(self.atender_tcp, conexion)

    def atender_tcp(self, conexion):
        with conexion, conexion.makefile("rb") as entrada:
            conexion.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            for linea in entrada:
                pedido = decodificar(linea)
                t2 = self.nodo.reloj.ahora()
                conexion.sendall(codificar({"tipo": "HORA", "n": pedido["n"], "t2": t2}) + b"\n")
                self.nodo.log(f"[CRISTIAN] PC{pedido['id']} pide la hora (TCP) -> t2 = {hora(t2)}")

    # ---------- cliente ----------
    def sincronizar(self, protocolo="udp", veces=10):
        if self.nodo.id == 1:
            raise ValueError("La PC1 es el servidor de tiempo: sincroniza la PC2 o la PC3")
        servidor = (self.nodo.red[1], PUERTO)
        self.medidas = []
        if protocolo == "tcp":
            s = socket.create_connection(servidor, timeout=3)
            s.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            entrada = s.makefile("rb")
        else:
            s = socket_udp(espera=3)
        with s:
            for n in range(1, veces + 1):
                solicitud = codificar({"tipo": "SOLICITUD", "id": self.nodo.id, "n": n})
                t1 = self.nodo.reloj.ahora()           # hora local antes de enviar
                inicio = time.perf_counter()
                try:
                    if protocolo == "tcp":
                        s.sendall(solicitud + b"\n")
                        t2 = decodificar(entrada.readline())["t2"]
                    else:
                        s.sendto(solicitud, servidor)
                        datos, _ = recibir(s)
                        while datos["n"] != n:         # descarta respuestas atrasadas
                            datos, _ = recibir(s)
                        t2 = datos["t2"]
                except socket.timeout:
                    self.nodo.log(f"[CRISTIAN] solicitud {n}: sin respuesta en 3 s")
                    continue
                rtt = time.perf_counter() - inicio     # RTT = t3 - t1
                t3 = t1 + rtt                          # hora local al recibir
                delay = rtt / 2
                nuevo_tiempo = t2 + delay
                ajuste = nuevo_tiempo - t3
                self.nodo.reloj.ajustar(ajuste)
                self.medidas.append({"pc": self.nodo.id, "n": n, "protocolo": protocolo,
                                     "t1": t1, "t2": t2, "t3": t3, "rtt_ms": rtt * 1000,
                                     "delay_ms": delay * 1000, "nuevo_tiempo": nuevo_tiempo, "ajuste_s": ajuste})
                self.nodo.log(f"[CRISTIAN] {n}: t1={hora(t1)} t2={hora(t2)} t3={hora(t3)} "
                              f"RTT={rtt * 1000:.3f} ms Delay={delay * 1000:.3f} ms ajuste={ajuste:+.6f} s")
                time.sleep(0.3)
        if not self.medidas:
            raise ConnectionError("PC1 no respondio: revise la IP, el firewall y que su nodo este activo")

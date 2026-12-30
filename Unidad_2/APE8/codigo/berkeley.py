"""Algoritmo de Berkeley: la PC1 coordina y todos adoptan el promedio.

Paquetes:  PEDIR_HORA -> MI_HORA {hora} -> AJUSTE {segundos} -> AJUSTE_OK
Puerto UDP 9600 + numero de PC
"""
import socket
import time

from comun import codificar, en_segundo_plano, hora, recibir, socket_udp

BASE = 9600


class Berkeley:
    def __init__(self, nodo):
        self.nodo = nodo
        self.resultado = None
        self.ronda = 0
        self.s = socket_udp(BASE + nodo.id)
        if nodo.id != 1:
            en_segundo_plano(self.esclavo)

    # ---------- esclavo (PC2 y PC3) ----------
    def esclavo(self):
        while True:
            m, origen = recibir(self.s)
            if m["tipo"] == "PEDIR_HORA":
                t = self.nodo.reloj.ahora()
                self.s.sendto(codificar({"tipo": "MI_HORA", "id": self.nodo.id, "ronda": m["ronda"], "hora": t}), origen)
                self.nodo.log(f"[BERKELEY] el coordinador pide mi hora -> {hora(t)}")
            elif m["tipo"] == "AJUSTE":
                self.nodo.reloj.ajustar(m["segundos"])
                self.s.sendto(codificar({"tipo": "AJUSTE_OK", "id": self.nodo.id, "ronda": m["ronda"]}), origen)
                self.nodo.log(f"[BERKELEY] ajusto mi reloj sumando {m['segundos']:+.6f} s -> {hora(self.nodo.reloj.ahora())}")

    # ---------- coordinador (PC1) ----------
    def recoger(self, tipo, faltan, espera=3.0):
        """Entrega las respuestas de esta ronda hasta tenerlas todas o agotar la espera."""
        faltan, limite = set(faltan), time.perf_counter() + espera
        while faltan:
            resto = limite - time.perf_counter()
            if resto <= 0:
                break
            self.s.settimeout(resto)
            try:
                m, _ = recibir(self.s)
            except socket.timeout:
                break
            if m["tipo"] == tipo and m["ronda"] == self.ronda and m["id"] in faltan:
                faltan.discard(m["id"])
                yield m, time.perf_counter()

    def medir(self, ids):
        """Pide la hora a cada esclavo: devuelve {id: (diferencia con PC1, RTT)}."""
        self.ronda += 1
        envio = {}
        for i in ids:
            envio[i] = time.perf_counter()
            self.s.sendto(codificar({"tipo": "PEDIR_HORA", "ronda": self.ronda}), (self.nodo.red[i], BASE + i))
        medidas = {}
        for m, llegada in self.recoger("MI_HORA", ids):
            mi_hora = self.nodo.reloj.ahora() - (time.perf_counter() - llegada)
            rtt = llegada - envio[m["id"]]
            # Se suma RTT/2 para no confundir el retraso de la red con un reloj atrasado.
            medidas[m["id"]] = (m["hora"] + rtt / 2 - mi_hora, rtt)
        return medidas

    def coordinar(self):
        if self.nodo.id != 1:
            raise ValueError("Solo la PC1 es coordinadora")
        medidas = self.medir([i for i in self.nodo.red if i != 1])
        if not medidas:
            raise ConnectionError("Ningun esclavo respondio: revise las IP y el firewall")

        diferencias = {1: 0.0, **{i: d for i, (d, _) in medidas.items()}}
        promedio = sum(diferencias.values()) / len(diferencias)
        inicio = self.nodo.reloj.ahora()
        filas = []
        for i in sorted(diferencias):
            ajuste = promedio - diferencias[i]
            filas.append({"pc": i, "hora": inicio + diferencias[i], "diferencia_s": diferencias[i],
                          "rtt_ms": medidas[i][1] * 1000 if i in medidas else 0.0, "ajuste_s": ajuste})
            if i == 1:
                self.nodo.reloj.ajustar(ajuste)
            else:
                self.s.sendto(codificar({"tipo": "AJUSTE", "ronda": self.ronda, "segundos": ajuste}),
                              (self.nodo.red[i], BASE + i))
            self.nodo.log(f"[BERKELEY] PC{i}: diferencia {diferencias[i]:+.6f} s -> ajuste {ajuste:+.6f} s")
        confirmados = [m["id"] for m, _ in self.recoger("AJUSTE_OK", medidas)]

        # Segunda medicion para comprobar que los relojes quedaron iguales.
        finales = self.medir(confirmados)
        for fila in filas:
            fila["final_ms"] = 0.0 if fila["pc"] == 1 else (
                finales[fila["pc"]][0] * 1000 if fila["pc"] in finales else None)
        self.resultado = {"promedio": inicio + promedio, "filas": filas,
                          "sin_respuesta": sorted(set(self.nodo.red) - set(diferencias))}
        self.nodo.log(f"[BERKELEY] promedio de {len(diferencias)} relojes: {hora(inicio + promedio)}")

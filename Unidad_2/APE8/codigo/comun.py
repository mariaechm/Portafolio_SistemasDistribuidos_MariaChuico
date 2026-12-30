"""Funciones que comparten los cuatro algoritmos."""
import json
import socket
import threading
import time
from datetime import datetime


class Reloj:
    """Reloj del nodo = hora del sistema + desfase (en segundos).

    El desfase simula un reloj mal puesto. Los algoritmos corrigen este reloj,
    no la hora del sistema operativo, por eso no se necesitan permisos.
    """

    def __init__(self, desfase=0.0):
        self.desfase = desfase
        self.candado = threading.Lock()

    def ahora(self):
        return time.time() + self.desfase

    def ajustar(self, segundos):
        with self.candado:
            self.desfase += segundos


def hora(t):
    return datetime.fromtimestamp(t).strftime("%H:%M:%S.%f")[:-3]


def codificar(datos):
    # JSON sin cifrar: el contenido se puede leer directamente en Wireshark.
    return json.dumps(datos, ensure_ascii=False).encode("utf-8")


def decodificar(paquete):
    return json.loads(paquete.decode("utf-8"))


def socket_udp(puerto=0, espera=None):
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.bind(("", puerto))
    s.settimeout(espera)
    return s


def recibir(s):
    """Espera el siguiente paquete UDP: devuelve (datos, origen)."""
    while True:
        try:
            paquete, origen = s.recvfrom(4096)
            return decodificar(paquete), origen
        except (ConnectionResetError, ValueError):
            continue                      # paquete danado o destino cerrado


def en_segundo_plano(funcion, *args):
    threading.Thread(target=funcion, args=args, daemon=True).start()

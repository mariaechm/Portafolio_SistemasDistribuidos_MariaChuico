"""Mensajes entre nodos y registro de eventos. Lo usan Lamport y los vectores de tiempo."""
import threading
import time

from comun import codificar, en_segundo_plano, recibir, socket_udp


class Chat:
    """Cada subclase define: nombre, base (puerto), valor_inicial, sumar_uno() y combinar()."""

    def __init__(self, nodo):
        self.nodo = nodo
        self.candado = threading.Lock()   # un evento a la vez dentro del nodo
        self.reiniciar()
        self.s = socket_udp(self.base + nodo.id)
        en_segundo_plano(self.escuchar)

    def reiniciar(self):
        with self.candado:
            self.reloj = self.valor_inicial()
            self.eventos = []
            self.enviados = 0

    def anotar(self, evento, antes, **extra):
        e = {"pc": self.nodo.id, "n": len(self.eventos) + 1, "evento": evento,
             "antes": antes, "reloj": self.reloj, "hora": time.time(), **extra}
        self.eventos.append(e)
        detalle = f" {e['msg']}" if "msg" in e else ""
        self.nodo.log(f"[{self.nombre.upper()}] {evento}{detalle}: {antes} -> {self.reloj}")
        return e

    def local(self):
        with self.candado:
            antes, self.reloj = self.reloj, self.sumar_uno(self.reloj)
            self.anotar("local", antes)

    def enviar(self, destino, texto):
        if destino == self.nodo.id or destino not in self.nodo.red:
            raise ValueError("Elija como destino otra PC de la red")
        with self.candado:
            antes, self.reloj = self.reloj, self.sumar_uno(self.reloj)     # primero incrementa
            self.enviados += 1
            msg = f"{self.nodo.id}-{self.enviados}"
            self.s.sendto(codificar({"msg": msg, "de": self.nodo.id, "reloj": self.reloj, "texto": texto}),
                          (self.nodo.red[destino], self.base + destino))
            self.anotar("envio", antes, msg=msg, a=destino, texto=texto)

    def escuchar(self):
        while True:
            m, _ = recibir(self.s)
            with self.candado:
                antes = self.reloj
                self.reloj = self.sumar_uno(self.combinar(self.reloj, m["reloj"]))
                self.anotar("recepcion", antes, msg=m["msg"], de=m["de"],
                            reloj_mensaje=m["reloj"], texto=m["texto"])

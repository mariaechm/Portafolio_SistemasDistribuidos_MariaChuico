"""Relojes logicos de Lamport: cada nodo lleva un solo contador.   Puerto UDP 9700 + PC

Enviar:   L = L + 1
Recibir:  L = max(L, L_mensaje) + 1
"""
from chat import Chat


class Lamport(Chat):
    nombre, base = "lamport", 9700

    def valor_inicial(self):
        return 0

    def sumar_uno(self, contador):
        return contador + 1

    def combinar(self, mio, recibido):
        return max(mio, recibido)


def antes_que(a, b):
    return a < b

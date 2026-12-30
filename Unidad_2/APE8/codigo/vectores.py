"""Vectores de tiempo: cada nodo lleva un contador por cada PC.   Puerto UDP 9800 + PC

Enviar:   W[yo] = W[yo] + 1
Recibir:  W[i] = max(W[i], V[i]) para todo i, y luego W[yo] = W[yo] + 1
"""
from chat import Chat


class Vectores(Chat):
    nombre, base = "vectores", 9800

    def valor_inicial(self):
        return [0] * len(self.nodo.red)

    def sumar_uno(self, vector):
        nuevo = list(vector)
        nuevo[self.nodo.id - 1] += 1
        return nuevo

    def combinar(self, mio, recibido):
        return [max(a, b) for a, b in zip(mio, recibido)]


def antes_que(v, w):
    """v ocurrio antes que w si ninguna posicion es mayor y los vectores son distintos."""
    return v != w and all(a <= b for a, b in zip(v, w))


def concurrentes(v, w):
    return v != w and not antes_que(v, w) and not antes_que(w, v)

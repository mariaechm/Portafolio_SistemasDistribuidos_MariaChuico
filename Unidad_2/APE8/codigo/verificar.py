"""Comprueba la causalidad y busca envios concurrentes con los eventos de todos los nodos."""
from itertools import combinations

import lamport
import vectores


def verificar(tipo, eventos):
    antes_que = lamport.antes_que if tipo == "lamport" else vectores.antes_que
    envios = {e["msg"]: e for e in eventos if e["evento"] == "envio"}
    mensajes = []
    for r in (e for e in eventos if e["evento"] == "recepcion"):
        e = envios.pop(r["msg"], None)
        if e:
            mensajes.append({"msg": r["msg"], "de": e["pc"], "a": r["pc"], "envio": e["reloj"],
                             "recepcion": r["reloj"], "cumple": antes_que(e["reloj"], r["reloj"])})
    todos = [e for e in eventos if e["evento"] == "envio"]
    pares = [] if tipo == "lamport" else [
        {"a": a["msg"], "va": a["reloj"], "b": b["msg"], "vb": b["reloj"]}
        for a, b in combinations(todos, 2) if vectores.concurrentes(a["reloj"], b["reloj"])]
    return {"mensajes": mensajes, "sin_recepcion": sorted(envios), "concurrentes": pares}

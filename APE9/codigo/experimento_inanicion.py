"""Experimento de inanición sobre el Anillo de Token.
Modo A (justo):   el Nodo 0 pide la SC SIEMPRE, con espera 0 fuera de la SC y
                  una SC larga (2.5 s). El token se pasa siempre al salir.
Modo B (egoísta): igual, pero el Nodo 0 NO suelta el token mientras siga
                  queriendo la SC (viola la regla del anillo).
Uso: python3 experimento_inanicion.py A|B
"""
from multiprocessing import Process, Queue
import time, random, sys

T0 = time.time()
def t(): return f"{time.time()-T0:5.1f}s"

ROUNDS = 4
GREEDY = 0

def sc(node_id, dur):
    print(f"{t()} [Anillo] NODO {node_id} ENTRANDO a la SC", flush=True)
    time.sleep(dur)
    print(f"{t()} [Anillo] NODO {node_id} SALIENDO de la SC", flush=True)

def node(node_id, queues, n, initial, mode):
    has_token = initial
    entradas = 0
    for _ in range(ROUNDS):
        if not has_token:
            try:
                msg = queues[node_id].get(timeout=10)
                has_token = (msg == "TOKEN")
            except Exception:
                print(f"{t()} !!! Nodo {node_id} lleva 10 s sin recibir el token -> INANICIÓN", flush=True)
                break
        if node_id == GREEDY:
            if mode == "B":
                # Egoísta: mientras siga queriendo la SC, NO pasa el token
                for _ in range(12):
                    sc(node_id, 1.0); entradas += 1
                print(f"{t()} >>> Nodo {node_id} nunca soltó el token ({entradas} entradas)", flush=True)
                return
            else:
                sc(node_id, 2.5); entradas += 1          # SC larga, siempre la quiere
        else:
            if random.choice([True, True, False]):
                sc(node_id, random.uniform(0.5, 1.5)); entradas += 1
        has_token = False
        nxt = (node_id + 1) % n
        queues[nxt].put("TOKEN")
        print(f"{t()} [Anillo] Nodo {node_id} pasa Token a Nodo {nxt}", flush=True)
        if node_id == GREEDY:
            time.sleep(0)                                # sin espera: pide de inmediato
        else:
            time.sleep(random.uniform(0.5, 1.5))
    print(f"{t()} >>> Nodo {node_id} terminó con {entradas} entradas a la SC", flush=True)

if __name__ == "__main__":
    mode = (sys.argv[1] if len(sys.argv) > 1 else "A").upper()
    print(f"--- Experimento de inanición, modo {mode} ---", flush=True)
    n = 3
    qs = [Queue() for _ in range(n)]
    ps = [Process(target=node, args=(i, qs, n, i == 0, mode)) for i in range(n)]
    for p in ps: p.start()
    for p in ps: p.join()

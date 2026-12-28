import multiprocessing
from multiprocessing import Process, Queue
import time
import random


def execute_critical_section(node_id, algo_name):
    print(f"[{algo_name}] NODO {node_id} ENTRANDO a la Sección Crítica...")
    time.sleep(random.uniform(0.5, 1.5))
    print(f"[{algo_name}] NODO {node_id} SALIENDO de la Sección Crítica.")


# 1. SERVIDOR CENTRALIZADO
def centralized_server(request_q, grant_queues, release_q, num_nodes):
    granted_to = None
    while True:
        if not release_q.empty():
            released_node = release_q.get()
            granted_to = None
            print(f"[Centralizado] Servidor: Nodo {released_node} liberó la SC.")
        if granted_to is None and not request_q.empty():
            req_node = request_q.get()
            granted_to = req_node
            grant_queues[req_node].put("GRANT")
            print(f"[Centralizado] Servidor: Otorgando SC a Nodo {req_node}")
        time.sleep(0.01)


def centralized_node(node_id, request_q, grant_q, release_q):
    for _ in range(2):
        time.sleep(random.uniform(1, 4))
        print(f"[Centralizado] Nodo {node_id} solicitando SC...")
        request_q.put(node_id)
        msg = grant_q.get()
        if msg == "GRANT":
            execute_critical_section(node_id, "Centralizado")
            release_q.put(node_id)


def run_centralized():
    num_nodes = 3
    request_q = Queue()
    release_q = Queue()
    grant_queues = [Queue() for _ in range(num_nodes)]
    server = Process(target=centralized_server, args=(request_q, grant_queues, release_q, num_nodes))
    server.start()

    nodes = [
        Process(target=centralized_node, args=(i, request_q, grant_queues[i], release_q))
        for i in range(num_nodes)
    ]
    for node in nodes:
        node.start()
    for node in nodes:
        node.join()

    time.sleep(1)
    server.terminate()
    server.join()


# 2. RICART Y AGRAWALA
def ricart_agrawala_node(node_id, queues, num_nodes):
    clock = 0
    replies_received = 0
    deferred = []

    for _ in range(2):
        time.sleep(random.uniform(1, 4))
        clock += 1
        my_req_time = clock
        print(f"[R&A] Nodo {node_id} solicita SC (Tiempo lógico: {my_req_time})")

        for i in range(num_nodes):
            if i != node_id:
                queues[i].put(("REQUEST", node_id, my_req_time))

        while replies_received < num_nodes - 1:
            msg_type, src_id, req_time = queues[node_id].get()
            if msg_type == "REPLY":
                replies_received += 1
            elif msg_type == "REQUEST":
                clock = max(clock, req_time) + 1
                if my_req_time < req_time or (my_req_time == req_time and node_id < src_id):
                    deferred.append(src_id)
                else:
                    queues[src_id].put(("REPLY", node_id, clock))

        execute_critical_section(node_id, "R&A")
        replies_received = 0
        for dest in deferred:
            queues[dest].put(("REPLY", node_id, clock))
        deferred.clear()

        time.sleep(2)
        while not queues[node_id].empty():
            queues[node_id].get()


# 3. ANILLO DE TOKEN
def token_ring_node(node_id, queues, num_nodes, initial_token=False, keep_token=False):
    has_token = initial_token

    for _ in range(2):
        if not has_token:
            msg = queues[node_id].get()
            if msg == "TOKEN":
                has_token = True

        want_cs = True if keep_token and node_id == 0 else random.choice([True, True, False])
        if want_cs:
            execute_critical_section(node_id, "Anillo")

        has_token = False
        next_node = (node_id + 1) % num_nodes
        queues[next_node].put("TOKEN")
        print(f"[Anillo] Nodo {node_id} pasa Token a Nodo {next_node}")
        time.sleep(random.uniform(0.5, 1.5))


def run_token_ring(keep_token=False):
    num_nodes = 3
    queues = [Queue() for _ in range(num_nodes)]
    nodes = [
        Process(target=token_ring_node, args=(i, queues, num_nodes, i == 0, keep_token))
        for i in range(num_nodes)
    ]
    for node in nodes:
        node.start()
    for node in nodes:
        node.join()


def run_ricart_agrawala():
    num_nodes = 3
    queues = [Queue() for _ in range(num_nodes)]
    nodes = [
        Process(target=ricart_agrawala_node, args=(i, queues, num_nodes))
        for i in range(num_nodes)
    ]
    for node in nodes:
        node.start()
    for node in nodes:
        node.join()


if __name__ == "__main__":
    print("--- Práctica de Exclusión Mutua Distribuida ---")
    print("1. Servidor Centralizado")
    print("2. Ricart y Agrawala")
    print("3. Anillo de Token")
    print("4. Experimento de inanición (Nodo 0 solicita siempre)")

    choice = input("Seleccione el algoritmo a ejecutar (1-4): ").strip()
    if choice == "1":
        run_centralized()
    elif choice == "2":
        run_ricart_agrawala()
    elif choice == "3":
        run_token_ring()
    elif choice == "4":
        run_token_ring(keep_token=True)
    else:
        print("Opción no válida.")

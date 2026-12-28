# consenso-bft — Práctica 11: Tolerancia a Fallas Bizantinas sobre la Plataforma de Cursos

Módulo en Java que agrega un **nodo de consenso** junto a cada microservicio del LMS:

| Nodo | Microservicio | Uso |
|---|---|---|
| P1 | ms-usuarios | N = 4 y N = 7 |
| P2 | ms-evaluaciones | N = 4 y N = 7 (1.er bizantino) |
| P3 | ms-certificados | N = 4 y N = 7 (2.º bizantino) |
| P4 | api-gateway | solo N = 7 (3.er bizantino) |
| P5 | ms-usuarios-r2 (réplica) | solo N = 7 |
| P6 | ms-certificados-r2 (réplica) | solo N = 7 |
| P7 | **ms-cursos** | N = 4 y N = 7 → tiene el ID mayor, Bully lo elige **coordinador** |

Qué hace cada nodo:

1. **Bully:** al arrancar (o al detectar que el coordinador no responde) envía `ELECTION` a los nodos con ID mayor, recibe `OK` y el ganador anuncia `COORDINATOR`.
2. **Votación "Aprobar inscripción":** el coordinador anuncia una ronda con una transacción `idEstudiante|idCurso`. Cada nodo la **valida con las APIs reales del LMS**:
   - ms-usuarios `GET /api/v1/usuarios/me`: el estudiante existe, tiene rol ESTUDIANTE y está activo.
   - ms-cursos `GET /api/v1/cursos/{id}/validar`: el curso es inscribible y tiene cupos.

   Con el resultado, el nodo envía su voto `SI`/`NO` a **todos** los demás nodos.
3. **Nodo bizantino:** envía `SI` a unos nodos y `NO` a otros, y al coordinador le reporta cualquier decisión.
4. **Decisión local:** cada nodo acepta un valor solo si tiene **2f+1 votos**, con f = (N−1)/3. Si ningún valor alcanza esa cantidad, queda `INDECISO`.
5. **Coordinador:** recibe la decisión y los votos de cada nodo. Con eso:
   - anuncia `APROBADA`, `RECHAZADA` o `SIN CONSENSO`;
   - **detecta a los bizantinos**, porque son los que enviaron votos distintos a distintos nodos;
   - registra las inconsistencias, guarda el CSV y genera las gráficas con **JFreeChart**.

La comunicación entre nodos es HTTP (solo el JDK). La única librería externa es `lib/jfreechart-1.5.5.jar`.

---

## Cómo ejecutarlo

### Opción A — Con Docker, junto con el LMS (desde la raíz del repositorio)

```bash
# 1. Levantar el LMS + los 4 nodos de consenso (N = 4)
docker compose -f docker-compose.yml -f consenso-bft/docker-compose.bft.yml up -d --build
#    (si también quieres ms-evaluaciones:  --profile evaluaciones)
#    ms-certificados se levanta aparte con su docker-compose.grupo.yml

# 2. Ver la elección Bully
docker logs bft_p7_cursos

# 3. Panel web (front-end): http://localhost:9107/panel

# 4. Para N = 7, agregar P4, P5 y P6
docker compose -f docker-compose.yml -f consenso-bft/docker-compose.bft.yml --profile n7 up -d
```

**Transacciones reales.** Sin la lista de transacciones, el sistema genera unas de prueba que la API rechaza (todos votan NO). Para usar datos reales:
1. Registra un estudiante: `POST http://localhost:3004/api/v1/auth/registro`, o desde el frontend.
2. Copia su `id`.
3. Copia los `id` de dos cursos de `GET http://localhost:8081/api/v1/cursos/activos`: uno con cupos y otro lleno o no publicado.
4. Levanta los nodos así:

```bash
TRANSACCIONES="<idEst>|<idCursoConCupo>;<idEst>|<idCursoSinCupo>" \
docker compose -f docker-compose.yml -f consenso-bft/docker-compose.bft.yml up -d
```

### Opción B — Sin Docker, en tu PC (rápido para probar y tomar capturas)

```bash
cd consenso-bft
./ejecutar-local.sh 4          # P1, P2, P3, P7 (validación simulada)
./ejecutar-local.sh agregar    # agrega P4, P5, P6 -> N = 7
./ejecutar-local.sh detener
```

Si el LMS está levantado en el mismo PC, puedes validar contra las APIs reales:
`VALIDACION=api TRANSACCIONES="..." ./ejecutar-local.sh 4`.

### Cliente de consola (Experimento)

```bash
cd consenso-bft
javac -encoding UTF-8 -cp "lib/*" -d bin src/*.java     # (ya lo hace ejecutar-local.sh)
java -cp "bin:lib/*" Experimento http://localhost:9107 parte1
java -cp "bin:lib/*" Experimento http://localhost:9107 parte2
java -cp "bin:lib/*" Experimento http://localhost:9107 parte3
java -cp "bin:lib/*" Experimento http://localhost:9107 parte4
java -cp "bin:lib/*" Experimento http://localhost:9107 apagar 7      # falla del coordinador
java -cp "bin:lib/*" Experimento http://localhost:9101 encender 7
```

---

## Pasos de la guía y capturas a tomar

### Parte 1 — Recuperación del escenario (coordinador con Bully)
1. Levanta el LMS y los nodos (Opción A u Opción B con `4`).
2. Ejecuta `Experimento http://localhost:9107 parte1`.
3. Registra el coordinador: **P7 ms-cursos**.

**Capturas:**
- `docker ps` con los contenedores del LMS y los `bft_*`.
- La salida de `parte1`: la tabla de nodos con el coordinador P7 y el registro ELECTION / OK / COORDINATOR.
- Opcional: `apagar 7`, esperar 5 s y ejecutar `parte1` desde `http://localhost:9101`. Se ve que P3 (o P6 con N = 7) detecta la falla y gana; luego `encender 7` y P7 vuelve a ser coordinador.

### Parte 2 — Consenso simple (mínimo 4 nodos, sin bizantinos)
1. Ejecuta `parte2`: 2 rondas de "Aprobar inscripción" con todos los nodos honestos.

**Capturas:**
- La salida: los votos que recibió cada nodo, su decisión y la decisión final del coordinador (APROBADA o RECHAZADA, correcta).
- El código de `NodoBFT.participarEnRonda` (votación) y de `Coordinador.ronda` (recopilación de votos).
- `docker logs bft_p1_usuarios`, donde se ven las líneas VOTO / DECISION.

### Parte 3 — Fallas bizantinas (2 nodos: P2 ms-evaluaciones y P3 ms-certificados)
1. Ejecuta `parte3`: 5 rondas.
2. Registra los votos recibidos, la decisión final y las inconsistencias.

**Capturas:**
- El código del plan bizantino (SÍ a unos, NO a otros) en `NodoBFT.participarEnRonda`.
- La salida de las rondas con las líneas `! P2 ms-evaluaciones envio SI a [...] y NO a [...]` y `Nodos honestos con decisiones distintas`.
- El panel web (`/panel`) con los nodos bizantinos en rojo y la tabla de últimas rondas.
- `consenso-bft/resultados/registro_rondas.csv` abierto en Excel: es la **hoja de registro de resultados**.

### Parte 4 — Evaluación de tolerancia (0, 1 y 2 bizantinos y N ≥ 3f+1)
1. Con N = 4, ejecuta `parte4`. Corre 0, 1 y 2 bizantinos con 20 rondas cada uno.
2. Agrega los nodos (`--profile n7` o `./ejecutar-local.sh agregar`) y vuelve a ejecutar `parte4`. Corre 0, 1, 2 y 3 bizantinos.
3. La tabla resumen y las gráficas incluyen los dos tamaños.

**Capturas:**
- La tabla resumen (`Experimento ... resumen`).
- Las gráficas JFreeChart: `resultados/grafica_consenso.png` y `resultados/grafica_inconsistencias.png`, o el panel.

Resultado esperado: N = 4 tolera 1 bizantino, pero no 2 (4 < 7). N = 7 tolera 2, pero no 3 (7 < 10). Cuando se pasa el límite aparecen rondas SIN CONSENSO y decisiones distintas entre nodos honestos. En todos los casos el coordinador identifica a los bizantinos.

---

## Despliegue en las 4 PCs (opcional, como en el proyecto final)

Cada integrante construye la imagen y levanta su nodo apuntando a las IP del grupo:

```bash
docker build -t consenso-bft ./consenso-bft
# PC D (María, ms-certificados) -> P3
docker run -d --name bft-p3 -p 9103:9103 \
  -e NODO_ID=3 -e SERVICIO=ms-certificados -e PUERTO=9103 \
  -e PEERS="1=http://192.168.16.139:9101,2=http://192.168.16.133:9102,3=http://192.168.16.136:9103,7=http://192.168.16.227:9107" \
  -e VALIDACION=api -e USUARIOS_URL=http://192.168.16.139:3004 -e CURSOS_URL=http://192.168.16.227:8081 \
  -e SERVICIO_HEALTH_URL=http://192.168.16.136:8004/health consenso-bft
```

En las demás PCs se cambia `NODO_ID`, `SERVICIO`, `PUERTO` y `SERVICIO_HEALTH_URL`: P1 va en la PC A, P7 en la PC B y P2 en la PC C.

## Endpoints de cada nodo

| Ruta | Para qué |
|---|---|
| `POST /bully/election`, `/bully/coordinator`, `GET /ping` | Algoritmo Bully |
| `POST /bft/iniciar`, `/bft/voto`, `/bft/reporte` | Rondas de votación |
| `POST /bft/ronda`, `/experimento/escenario?bizantinos=k&rondas=r` | Experimentos (los ejecuta el coordinador) |
| `GET /estado`, `/sistema/estado`, `/log`, `/resumen`, `/registro.csv` | Consulta |
| `GET /panel` | Panel web |
| `POST /admin/bizantino?activo=true`, `/admin/apagar`, `/admin/encender` | Simular fallas |

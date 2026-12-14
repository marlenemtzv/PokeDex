# PokeDex · Material 3 y Material You (Java)

**Asignatura:** Diseño y Desarrollo de Interfaces Móviles · TESOEM  
**Alumno:** _Marlene Martínez Villalba_ · **Grupo:** _7s2_

Basado en la práctica [P_Spinner_pokedex](https://github.com/mokosoft/P_Spinner_pokedex)  con tres propuestas de mejora.

## 1. Investigación
Una Pokédex es un catálogo que permite localizar un Pokémon y consultar su número, nombre, tipos, imagen y descripción. Quien la usa necesita encontrarlo rápido entre más de mil, desde un teléfono y a veces sin buena conexión.

- **Fuente de datos:** API MediaWiki de [WikiDex](https://www.wikidex.net/api.php), respuestas JSON; textos bajo CC BY-SA 3.0.
- **Material 3:** roles de color, tipografía y componentes (MaterialToolbar, MaterialCardView, Chips, BottomSheetDialog).
- **Material You:** `DynamicColors` adapta la paleta al fondo de pantalla (Android 12 o superior).
- **Problemas detectados en la base:** lista larga sin filtros, ficha pequeña y datos que se descargan de nuevo en cada uso.

**Requisitos:** listar, buscar por nombre o número, filtrar por generación y tipo, ver ficha, funcionar sin red con datos ya consultados.

## 2. Arquitectura
Capas: interfaz (Activity y adaptador), lógica (filtro) y datos (cliente HTTP y caché). La red corre en hilos de fondo.

```mermaid
flowchart LR
  U[Usuario] --> M[MainActivity]
  M --> A[PokemonSpinnerAdapter]
  M --> F[FiltroPokedex]
  M --> C[(CachePokedex)]
  M --> W[WikiDexCliente]
  W --> API[API de WikiDex]
  W --> M
```

| Clase | Responsabilidad |
|---|---|
| `MainActivity` | Pantalla, búsqueda, filtros y ficha |
| `Pokemon`, `DetallePokemon` | Modelos |
| `WikiDexCliente` | Peticiones HTTP |
| `CachePokedex` | Lista, fichas e imágenes locales |
| `FiltroPokedex` | Filtrado por generación y tipo |
| `PokedexApp` | Activa Material You |

## 3. Esquemas (wireframes)
![Wireframes](docs/wireframes.svg)

## 4. Maquetado (mockups)
![Mockups](docs/mockups.svg)

## 5. Propuestas de mejora
| # | Área | Antes | Después |
|---|---|---|---|
| 1 | Interfaz | Ventana flotante con imagen pequeña | Hoja inferior desplazable, imagen grande y Chips con color por tipo |
| 2 | Búsqueda y Spinner | Siempre la lista completa | Spinners de generación y tipo que llenan el Spinner principal; la búsqueda respeta el filtro |
| 3 | Caché y actualización | Se descarga todo en cada uso | Lista vigente 1 día, fichas 7 días, imágenes guardadas, uso sin red, fecha visible y botón Recargar |

La propuesta 2 amplía el reto 1 y la 3 corresponde al reto 3 de la práctica base.

## 6. Implementación (capturas)
Guarda tus capturas en `docs/capturas/` con estos nombres:

| Inicio | Filtros | Ficha |
|---|---|---|
| ![Inicio](docs/capturas/inicio.png) | ![Filtros](docs/capturas/filtros.png) | ![Ficha](docs/capturas/ficha.png) |

| Sin conexión | Material You (otra paleta) |
|---|---|
| ![Sin conexión](docs/capturas/offline.png) | ![Material You](docs/capturas/material_you.png) |

## 7. Cómo ejecutar
1. Abre la carpeta en una versión reciente de Android Studio (AGP 9.5, SDK 37).
2. Espera la sincronización de Gradle.
3. Ejecuta en un emulador o dispositivo con Android 12 o superior.

## 8. Pruebas
- [ ] Filtrar Generación 1 + Fuego
- [ ] Buscar "pika" y el número 25
- [ ] Abrir una ficha, activar modo avión y abrirla de nuevo
- [ ] Cambiar el fondo de pantalla y comprobar los colores

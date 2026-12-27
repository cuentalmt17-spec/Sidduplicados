<div align="center">

<img src="app/src/main/res/drawable/icon.png" alt="Sidduplicados" width="240" style="border-radius: 36px;" />

<h1>Sidduplicados</h1>

<p>Encuentra y elimina archivos duplicados en tu teléfono sin complicaciones.<br/>
Precisión real desde el 95% hasta el 100%, comparando contenido, peso, duración y calidad.</p>

<br/>

<img src="https://img.shields.io/badge/Plataforma-Android-00FF6A?style=for-the-badge&logo=android&logoColor=050806&labelColor=0C1410" alt="Android" />
<img src="https://img.shields.io/badge/Lenguaje-Kotlin-00FF6A?style=for-the-badge&logo=kotlin&logoColor=050806&labelColor=0C1410" alt="Kotlin" />
<img src="https://img.shields.io/badge/Precisión-95%25%20--%20100%25-00FF6A?style=for-the-badge&labelColor=0C1410" alt="Precisión" />

</div>

---

### Por qué existe Sidduplicados

Con el tiempo el almacenamiento se llena de videos repetidos, capturas parecidas y archivos que se guardaron dos veces en carpetas distintas. Revisar uno por uno lleva demasiado tiempo y muchas apps solo miran el nombre del archivo.

**Sidduplicados** analiza lo que realmente importa: el contenido exacto bit a bit cuando son idénticos, y la similitud visual junto con la duración y resolución cuando un mismo video o imagen existe en distinta calidad o peso.

---

### Lo que hace la aplicación

* **Detección exacta (100%)**  
  Agrupa archivos con el mismo tamaño y verifica su huella SHA-256 para asegurar que son copias idénticas antes de borrar nada.

* **Similitud visual (95% – 99%)**  
  Compara imágenes y fotogramas de video mediante hash perceptual (dHash) y tolerancia de duración, ideal para detectar el mismo contenido en diferente resolución o compresión.

* **Dos formas de limpiar**  
  * **Manual:** revisas cada grupo con su peso, carpeta, resolución y duración, eligiendo exactamente qué conservar.  
  * **Por carpetas:** ves qué carpetas acumulan más duplicados y limpias todo en un solo toque.

* **Interfaz pensada para usar de noche**  
  Estética oscura en tonos obsidiana y verde esmeralda, transiciones fluidas y una intro animada al abrir la aplicación.

---

### Cómo funciona el escaneo

1. Concedes permiso de acceso a archivos la primera vez que ejecutas el escáner.
2. Ajustas el nivel de precisión mínima entre **95%** y **100%**.
3. La app analiza los metadatos y agrupa las coincidencias mostrando cuánto espacio puedes liberar.
4. Eliminas de forma manual o por carpeta, sabiendo siempre qué archivo estás borrando.

---

### Compilación

El proyecto está preparado para compilarse automáticamente en **GitHub Actions** cada vez que se suben cambios a la rama principal. El APK resultante se guarda como artefacto en la pestaña **Actions**.

```text
Sidduplicados/
├── .github/workflows/build.yml
├── app/
│   └── src/main/
│       ├── java/com/sidd/sidduplicados/
│       └── res/drawable/icon.png
└── icon.png

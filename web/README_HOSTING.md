# 🚀 Guía de Despliegue Gratuito en la Nube — Portal Web TienditaPOS

> 🌐 **SITIO WEB DEMO EN VIVO ACTIVO (Prueba inmediata con datos móviles):**  
> - **Portal General (400 Productos Reales y Lista Virtual):** [https://languid-vicuna-l8kq1.ship.place/](https://languid-vicuna-l8kq1.ship.place/)  
> - **Ficha QR de Prueba (Pepsi 1L):** [https://languid-vicuna-l8kq1.ship.place/?tienda=tiendita&codigo=PROD_PEPSI1L](https://languid-vicuna-l8kq1.ship.place/?tienda=tiendita&codigo=PROD_PEPSI1L)  
> - **Reclamar / Extender dominio gratis:** [https://ship.page/claim?slug=languid-vicuna-l8kq1&token=spc_db9dh11kle1hbl6zj84gkc2j&via=api](https://ship.page/claim?slug=languid-vicuna-l8kq1&token=spc_db9dh11kle1hbl6zj84gkc2j&via=api)

Este directorio `/web` contiene la aplicación web para clientes de **TienditaPOS**. 
Está optimizada para:
- ✅ **Cero cuentas para el cliente**: Cualquier persona con datos móviles o Wi-Fi puede escanear un QR o entrar al link y ver precios y ofertas al instante.
- ✅ **Dos pestañas intuitivas**: *Catálogo de Productos* y *Promociones del Mes*.
- ✅ **100% Gratuito**: Se puede hospedar sin pagar un solo centavo en cualquiera de las siguientes plataformas globales con dominio SSL `https://`.

---

## 🌟 Opción 1: Despliegue en Vercel (Recomendado — 2 minutos)

1. Ve a [vercel.com](https://vercel.com) y crea una cuenta gratuita con GitHub o Google.
2. Descarga la herramienta CLI de Vercel (opcional) o sube la carpeta:
   - **Opción Web (Sin instalar nada)**:
     1. Sube este repositorio a tu cuenta de GitHub.
     2. En Vercel haz clic en **"Add New Project"** -> selecciona el repositorio.
     3. En **Root Directory**, selecciona la carpeta `web`.
     4. Haz clic en **Deploy**.
   - **Opción CLI**:
     ```bash
     cd web
     npx vercel
     ```
3. ¡Listo! Vercel te dará un dominio gratuito como:
   `https://tienditapos.vercel.app/`
   
   Y tus clientes podrán entrar directo con la tienda deseada:
   - Portal General: `https://tienditapos.vercel.app/`
   - Con código escaneado: `https://tienditapos.vercel.app/?codigo=PROD_COCA600`

---

## 🌟 Opción 2: Despliegue en Render (Render.com — 100% Gratis)

1. Entra a [render.com](https://render.com) e inicia sesión.
2. Haz clic en **New +** y selecciona **Static Site**.
3. Conecta tu repositorio de GitHub.
4. Configura:
   - **Name**: `tienditapos`
   - **Root Directory**: `web`
   - **Publish Directory**: `.`
5. Haz clic en **Create Static Site**.
6. En segundos tu página estará viva en:
   `https://tienditapos.onrender.com/`

---

## 🌟 Opción 3: Despliegue en Netlify Drop (El más rápido — 30 segundos)

1. Abre tu navegador en [app.netlify.com/drop](https://app.netlify.com/drop).
2. Arrastra y suelta la carpeta `web` dentro de la página.
3. ¡Automáticamente Netlify te genera un enlace web público gratuito con certificado SSL `https://`!

---

## 🌟 Opción 4: GitHub Pages (Gratis con tu repositorio)

1. Sube el proyecto a tu repositorio de GitHub.
2. Ve a **Settings** -> **Pages**.
3. En **Source**, elige `Deploy from a branch` -> rama `main` -> carpeta `/web` o `/docs`.
4. Guarda y tu sitio estará en:
   `https://<tu-usuario>.github.io/<nombre-repo>/`

---

## 📱 ¿Cómo probar con Códigos QR físicos?

1. En **TienditaPOS (Java)**, en la pestaña *Inventario y QR*, haz clic en:
   - `📄 Imprimir Planilla Completa (PDF)` -> Se genera un PDF en hoja Carta con los códigos QR acomodados para cortar con tijera.
   - O `🧾 Rollo Térmico Completo` o `🧾 Imprimir Ticket Térmico de Este Producto` si tienes impresora térmica.
2. Imprime la hoja y recorta las etiquetas.
3. Si la app está en tu red local (mismo Wi-Fi), al escanear el QR abrirá directamente la IP local (ej. `http://192.168.1.15:8080/producto?codigo=PROD_COCA600`).
4. Si quieres que los maestros o clientes la prueben **con sus datos móviles (4G/5G)** sin estar en tu Wi-Fi, solo pon tu dominio de Vercel/Render en el generador o acorta el link, ¡y cualquier teléfono del mundo verá la ficha y la promo!

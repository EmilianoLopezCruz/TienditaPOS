package application.modelo;

import java.util.Objects;

public class Subcategoria {
    private String idSubcategoria, idCategoria, nombreCategoria, nombre, descripcion, estado;

    public Subcategoria(String idSubcategoria, String idCategoria, String nombreCategoria,
                        String nombre, String descripcion, String estado) {
        this.idSubcategoria = idSubcategoria;
        this.idCategoria = idCategoria;
        this.nombreCategoria = nombreCategoria;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = (estado == null || estado.isEmpty()) ? "1" : estado;
    }

    public String getIdSubcategoria() { return idSubcategoria; }
    public void setIdSubcategoria(String idSubcategoria) { this.idSubcategoria = idSubcategoria; }

    public String getIdCategoria() { return idCategoria; }
    public void setIdCategoria(String idCategoria) { this.idCategoria = idCategoria; }

    public String getNombreCategoria() { return nombreCategoria; }
    public void setNombreCategoria(String nombreCategoria) { this.nombreCategoria = nombreCategoria; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    @Override
    public String toString() {
        return this.nombre;
    }

    @Override
    public int hashCode() {
        return Objects.hash(idCategoria, nombre);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Subcategoria other = (Subcategoria) obj;
        return Objects.equals(idCategoria, other.idCategoria) && Objects.equals(nombre, other.nombre);
    }
}

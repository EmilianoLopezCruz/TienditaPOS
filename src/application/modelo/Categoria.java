package application.modelo;

import java.util.Objects;

public class Categoria {
    private String idCategoria, nombre, descripcion, estado;

    public Categoria(String idCategoria, String nombre, String descripcion) {
        this(idCategoria, nombre, descripcion, "1");
    }

    public Categoria(String idCategoria, String nombre, String descripcion, String estado) {
        this.idCategoria = idCategoria;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = (estado == null || estado.isEmpty()) ? "1" : estado;
    }

    public Categoria(String nombre) {
        this.nombre = nombre;
        this.estado = "1";
    }

    public String getIdCategoria() { return idCategoria; }
    public void setIdCategoria(String idCategoria) { this.idCategoria = idCategoria; }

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
        return Objects.hash(nombre);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Categoria other = (Categoria) obj;
        return Objects.equals(nombre, other.nombre);
    }
}

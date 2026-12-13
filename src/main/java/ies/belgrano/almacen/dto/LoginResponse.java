
package ies.belgrano.almacen.dto;

public class LoginResponse {

    private Integer idUsuario;
    private String usuario;
    private String nombreCompleto;
    private String rol;

    public LoginResponse(
            Integer idUsuario,
            String usuario,
            String nombreCompleto,
            String rol) {

        this.idUsuario = idUsuario;
        this.usuario = usuario;
        this.nombreCompleto = nombreCompleto;
        this.rol = rol;
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getRol() {
        return rol;
    }
}

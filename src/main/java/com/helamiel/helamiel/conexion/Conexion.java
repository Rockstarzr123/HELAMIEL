package com.helamiel.helamiel.conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Administra la conexion JDBC del DAO heredado usando configuracion explicita.
 */
public final class Conexion {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String URL_VARIABLE = "DB_URL";
    private static final String USER_VARIABLE = "DB_USER";
    private static final String PASSWORD_VARIABLE = "DB_PASSWORD";

    private Conexion() {
    }

    /**
     * Obtiene una conexion activa con la base de datos HELAMIEL.
     *
     * @return conexion JDBC lista para usar.
     * @throws SQLException si falta configuracion, el driver no esta disponible o la conexion falla.
     */
    public static Connection getConnection() throws SQLException {
        String url = requireEnvironmentVariable(System.getenv(URL_VARIABLE), URL_VARIABLE);
        String usuario = requireEnvironmentVariable(System.getenv(USER_VARIABLE), USER_VARIABLE);
        String contrasena = requireEnvironmentVariable(System.getenv(PASSWORD_VARIABLE), PASSWORD_VARIABLE);

        try {
            Class.forName(DRIVER);
            return DriverManager.getConnection(url, usuario, contrasena);
        } catch (ClassNotFoundException exception) {
            throw new SQLException("No se encontro el driver de MySQL.", exception);
        }
    }

    static String requireEnvironmentVariable(String value, String variableName) throws SQLException {
        if (value == null || value.isBlank()) {
            throw new SQLException("Falta configurar la variable de entorno " + variableName
                    + " para usar el DAO JDBC heredado.");
        }
        return value;
    }
}

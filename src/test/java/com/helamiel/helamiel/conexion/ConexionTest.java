package com.helamiel.helamiel.conexion;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConexionTest {

    @Test
    void connectionSettingsRejectMissingOrBlankEnvironmentValues() {
        SQLException missing = assertThrows(SQLException.class,
                () -> Conexion.requireEnvironmentVariable(null, "DB_URL"));
        SQLException blank = assertThrows(SQLException.class,
                () -> Conexion.requireEnvironmentVariable("   ", "DB_USER"));

        assertTrue(missing.getMessage().contains("DB_URL"));
        assertTrue(blank.getMessage().contains("DB_USER"));
    }

    @Test
    void connectionSettingsPreserveConfiguredValues() throws SQLException {
        assertEquals("configured-value",
                Conexion.requireEnvironmentVariable("configured-value", "DB_PASSWORD"));
    }
}

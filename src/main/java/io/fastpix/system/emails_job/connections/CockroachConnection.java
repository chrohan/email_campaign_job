package io.fastpix.system.emails_job.connections;

import org.apache.commons.configuration2.Configuration;
import org.postgresql.ds.PGSimpleDataSource;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

public class CockroachConnection {
    public static final String POSTGRES_SSL_CERT_PATH = "POSTGRES_SSL_CERT_PATH";
    public static final String POSTGRES_SSL_MODE = "POSTGRES_SSL_MODE";

    // User DB Connection
    public static Connection getUserDbConnection(Configuration config) throws IOException, SQLException {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setUrl(config.getString("USER_DB_URL"));
        ds.setUser(config.getString("USER_DB_USER"));
        ds.setSslCert(config.getString(POSTGRES_SSL_CERT_PATH));
        ds.setSslMode(config.getString(POSTGRES_SSL_MODE));

        // Password is optional
        String password = config.getString("USER_DB_PASSWORD", "");
        if (!password.isBlank()) {
            ds.setPassword(password);
        }

        return ds.getConnection();
    }

    // Billing DB Connection
    public static Connection getBillingDbConnection(Configuration config) throws IOException, SQLException {
        PGSimpleDataSource ds = new PGSimpleDataSource();
        ds.setUrl(config.getString("BILLING_DB_URL"));
        ds.setUser(config.getString("BILLING_DB_USER"));
        ds.setSslCert(config.getString(POSTGRES_SSL_CERT_PATH));
        ds.setSslMode(config.getString(POSTGRES_SSL_MODE));

        // Password is optional
        String password = config.getString("BILLING_DB_PASSWORD", "");
        if (!password.isBlank()) {
            ds.setPassword(password);
        }

        return ds.getConnection();
    }
}

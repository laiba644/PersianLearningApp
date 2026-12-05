package edu.persianlearningapp.server;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Properties;

final class ServerConfig {
    final String host;
    final int registryPort;
    final int servicePort;
    final String serviceName;
    final String databaseUrl;
    final String databaseUser;
    final String databasePassword;

    private ServerConfig(String host, int registryPort, int servicePort, String serviceName,
            String databaseUrl, String databaseUser, String databasePassword) {
        this.host = host;
        this.registryPort = registryPort;
        this.servicePort = servicePort;
        this.serviceName = serviceName;
        this.databaseUrl = databaseUrl;
        this.databaseUser = databaseUser;
        this.databasePassword = databasePassword;
    }

    static ServerConfig load(String[] args) {
        boolean hasConfigFile = args.length > 0;
        Properties properties = new Properties();
        if (hasConfigFile) {
            try (InputStream input = Files.newInputStream(Paths.get(args[0]))) {
                properties.load(input);
            } catch (IOException failure) {
                throw new IllegalArgumentException("Could not read server configuration: " + args[0], failure);
            } catch (IllegalArgumentException failure) {
                throw new IllegalArgumentException("Could not parse server configuration: " + args[0], failure);
            }
        }

        String host = requireNonBlank(System.getProperty("java.rmi.server.hostname",
                properties.getProperty("rmi.host", "127.0.0.1")), "rmi.host");
        int registryPort = readPort(System.getProperty("persian.rmi.registryPort",
                properties.getProperty("rmi.registryPort", "1099")), "rmi.registryPort");
        int servicePort = readPort(System.getProperty("persian.rmi.servicePort",
                properties.getProperty("rmi.exportPort", "1100")), "rmi.exportPort");
        String serviceName = requireNonBlank(System.getProperty("persian.rmi.serviceName",
                properties.getProperty("rmi.serviceName", "PersianLearning")), "rmi.serviceName");

        String databaseUrl = null;
        String databaseUser = null;
        if (hasConfigFile) {
            databaseUrl = requireNonBlank(properties.getProperty("db.url"), "db.url");
            if (!databaseUrl.startsWith("jdbc:mysql:")) {
                throw new IllegalArgumentException("db.url must start with jdbc:mysql:.");
            }
            databaseUser = requireNonBlank(properties.getProperty("db.user"), "db.user");
        }
        return new ServerConfig(host, registryPort, servicePort, serviceName,
                databaseUrl, databaseUser, properties.getProperty("db.password", ""));
    }

    private static String requireNonBlank(String value, String key) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(key + " must not be blank.");
        }
        return value.trim();
    }

    private static int readPort(String value, String key) {
        int port;
        try {
            port = Integer.parseInt(value.trim());
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException(key + " must be a valid TCP port.", failure);
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(key + " must be between 1 and 65535.");
        }
        return port;
    }
}

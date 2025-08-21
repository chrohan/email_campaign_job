package io.fastpix.system.emails_job.connections;

import org.apache.commons.configuration2.Configuration;
import org.apache.commons.configuration2.builder.fluent.Configurations;
import org.apache.commons.configuration2.ex.ConfigurationException;

import java.io.*;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PropertiesLoader {

    public static Configuration loadConfig() {
        Configurations configs = new Configurations();
        try {
            // Load the properties file
            Properties properties = new Properties();
            try (InputStream in = PropertiesLoader.class.getClassLoader().getResourceAsStream("application.properties")) {
                if (in == null) {
                    throw new FileNotFoundException("application.properties not found in classpath");
                }
                properties.load(in);
            }

            // Resolve environment variables
            Properties resolvedProperties = new Properties();
            for (String key : properties.stringPropertyNames()) {
                resolvedProperties.setProperty(key, resolveEnvVars(properties.getProperty(key)));
            }

            // Save the resolved properties to a temporary file
            File tempFile = File.createTempFile("resolved-application", ".properties");
            try (FileOutputStream out = new FileOutputStream(tempFile)) {
                resolvedProperties.store(out, null);
            }

            // Load the resolved properties file into Configuration
            return configs.properties(tempFile);
        } catch (ConfigurationException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String resolveEnvVars(String input) {
        if (null == input) throw new IllegalArgumentException();
        Pattern p = Pattern.compile("\\$\\{(\\w+)\\}|\\$(\\w+)"); //  (\$\{(\w+)\}|\$(\w+))
        Matcher m = p.matcher(input);

        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            var envVarName = null == m.group(1) ? m.group(2) : m.group(1);
            var envVarValue = System.getenv(envVarName);
            m.appendReplacement(sb, null == envVarValue ? "" : envVarValue);
        }
        m.appendTail(sb);
        return sb.toString();
    }
}

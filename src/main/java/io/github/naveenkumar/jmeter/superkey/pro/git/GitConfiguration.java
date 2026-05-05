package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.apache.jmeter.util.JMeterUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Configuration management for Git command support.
 * Reads configuration from JMeter properties file (jmeter.properties or user.properties).
 * 
 * Supported properties:
 * - jmeter.superkey.git.enabled: Enable/disable Git commands (default: true)
 * - jmeter.superkey.git.timeout: Command timeout in seconds (default: 30)
 * - jmeter.superkey.git.author.name: Override Git author name
 * - jmeter.superkey.git.author.email: Override Git author email
 */
public class GitConfiguration {
    private static final Logger log = LoggerFactory.getLogger(GitConfiguration.class);
    
    // Property keys
    private static final String PROP_ENABLED = "jmeter.superkey.git.enabled";
    private static final String PROP_TIMEOUT = "jmeter.superkey.git.timeout";
    private static final String PROP_AUTHOR_NAME = "jmeter.superkey.git.author.name";
    private static final String PROP_AUTHOR_EMAIL = "jmeter.superkey.git.author.email";
    
    // Default values
    private static final boolean DEFAULT_ENABLED = true;
    private static final int DEFAULT_TIMEOUT = 30;
    private static final int MIN_TIMEOUT = 5;
    private static final int MAX_TIMEOUT = 300;
    
    private final boolean enabled;
    private final int timeout;
    private final String authorName;
    private final String authorEmail;
    
    /**
     * Create a new GitConfiguration instance by reading from JMeter properties.
     */
    public GitConfiguration() {
        this.enabled = readEnabledProperty();
        this.timeout = readTimeoutProperty();
        this.authorName = readAuthorNameProperty();
        this.authorEmail = readAuthorEmailProperty();
        
        log.debug("Git configuration loaded: enabled={}, timeout={}, authorName={}, authorEmail={}", 
                  enabled, timeout, authorName != null ? authorName : "not set", 
                  authorEmail != null ? authorEmail : "not set");
    }
    
    /**
     * Check if Git commands are enabled.
     * @return true if Git commands are enabled, false otherwise
     */
    public boolean isEnabled() {
        return enabled;
    }
    
    /**
     * Get the command timeout in seconds.
     * @return timeout in seconds (between 5 and 300)
     */
    public int getTimeout() {
        return timeout;
    }
    
    /**
     * Get the configured Git author name override.
     * @return author name or null if not configured
     */
    public String getAuthorName() {
        return authorName;
    }
    
    /**
     * Get the configured Git author email override.
     * @return author email or null if not configured
     */
    public String getAuthorEmail() {
        return authorEmail;
    }
    
    /**
     * Check if author name override is configured.
     * @return true if author name is configured
     */
    public boolean hasAuthorName() {
        return authorName != null && !authorName.trim().isEmpty();
    }
    
    /**
     * Check if author email override is configured.
     * @return true if author email is configured
     */
    public boolean hasAuthorEmail() {
        return authorEmail != null && !authorEmail.trim().isEmpty();
    }
    
    /**
     * Read the enabled property from JMeter properties.
     * @return true if enabled, false otherwise (default: true)
     */
    private boolean readEnabledProperty() {
        String value = JMeterUtils.getProperty(PROP_ENABLED);
        if (value == null || value.trim().isEmpty()) {
            return DEFAULT_ENABLED;
        }
        
        try {
            return Boolean.parseBoolean(value.trim());
        } catch (Exception e) {
            log.warn("Invalid value for {}: '{}'. Using default: {}", PROP_ENABLED, value, DEFAULT_ENABLED);
            return DEFAULT_ENABLED;
        }
    }
    
    /**
     * Read the timeout property from JMeter properties.
     * Validates that timeout is between MIN_TIMEOUT and MAX_TIMEOUT.
     * @return timeout in seconds (default: 30)
     */
    private int readTimeoutProperty() {
        String value = JMeterUtils.getProperty(PROP_TIMEOUT);
        if (value == null || value.trim().isEmpty()) {
            return DEFAULT_TIMEOUT;
        }
        
        try {
            int timeout = Integer.parseInt(value.trim());
            
            // Validate timeout range
            if (timeout < MIN_TIMEOUT) {
                log.warn("Timeout value {} is below minimum {}. Using minimum.", timeout, MIN_TIMEOUT);
                return MIN_TIMEOUT;
            }
            if (timeout > MAX_TIMEOUT) {
                log.warn("Timeout value {} is above maximum {}. Using maximum.", timeout, MAX_TIMEOUT);
                return MAX_TIMEOUT;
            }
            
            return timeout;
        } catch (NumberFormatException e) {
            log.warn("Invalid value for {}: '{}'. Using default: {}", PROP_TIMEOUT, value, DEFAULT_TIMEOUT);
            return DEFAULT_TIMEOUT;
        }
    }
    
    /**
     * Read the author name property from JMeter properties.
     * @return author name or null if not configured
     */
    private String readAuthorNameProperty() {
        String value = JMeterUtils.getProperty(PROP_AUTHOR_NAME);
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
    
    /**
     * Read the author email property from JMeter properties.
     * @return author email or null if not configured
     */
    private String readAuthorEmailProperty() {
        String value = JMeterUtils.getProperty(PROP_AUTHOR_EMAIL);
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
    
    @Override
    public String toString() {
        return "GitConfiguration{" +
                "enabled=" + enabled +
                ", timeout=" + timeout +
                ", authorName='" + (authorName != null ? authorName : "not set") + '\'' +
                ", authorEmail='" + (authorEmail != null ? authorEmail : "not set") + '\'' +
                '}';
    }
}

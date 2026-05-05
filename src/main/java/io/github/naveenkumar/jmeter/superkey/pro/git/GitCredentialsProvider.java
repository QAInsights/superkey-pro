package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Provides credentials for Git remote operations (push, fetch, clone).
 * 
 * This class manages credential caching and provides JGit CredentialsProvider instances
 * for authentication with remote Git repositories. It supports:
 * - Credential caching to avoid repeated prompts
 * - Username/password authentication
 * - Credential clearing for security
 * 
 * The provider uses a simple in-memory cache that persists for the lifetime of the
 * JMeter session. Credentials are cleared when:
 * - User explicitly calls clearCredentials()
 * - JMeter is restarted
 * 
 * Security considerations:
 * - Credentials are stored in memory only (not persisted to disk)
 * - Credentials are cleared on explicit request
 * - No automatic credential storage or retrieval from system keychain
 * 
 * Example usage:
 * <pre>
 * GitCredentialsProvider provider = new GitCredentialsProvider();
 * 
 * // Get provider for JGit operations
 * CredentialsProvider jgitProvider = provider.getProvider();
 * git.push().setCredentialsProvider(jgitProvider).call();
 * 
 * // Clear cached credentials
 * provider.clearCredentials();
 * </pre>
 * 
 * Requirements: 5.8, 7.5
 */
public class GitCredentialsProvider {
    private static final Logger log = LoggerFactory.getLogger(GitCredentialsProvider.class);
    
    // Cached credentials (in-memory only, not persisted)
    private String cachedUsername;
    private String cachedPassword;
    
    /**
     * Get a JGit CredentialsProvider for authentication.
     * 
     * This method returns a CredentialsProvider that can be used with JGit operations
     * requiring authentication (push, fetch, clone). The provider will:
     * 1. Use cached credentials if available
     * 2. Prompt user with GitCredentialsDialog if no credentials are cached
     * 3. Cache the credentials for future use
     * 
     * @return JGit CredentialsProvider or null if user cancels authentication
     * 
     * Requirements: 5.8, 7.5
     */
    public CredentialsProvider getProvider() {
        if (cachedUsername != null && cachedPassword != null) {
            log.debug("Using cached credentials for user: {}", cachedUsername);
            return new UsernamePasswordCredentialsProvider(cachedUsername, cachedPassword);
        }
        
        log.debug("No cached credentials - prompting user");
        
        // Prompt user for credentials on EDT
        final String[] credentials = new String[2];
        try {
            javax.swing.SwingUtilities.invokeAndWait(() -> {
                GitCredentialsDialog dialog = new GitCredentialsDialog();
                dialog.setVisible(true);
                
                if (dialog.isConfirmed()) {
                    credentials[0] = dialog.getUsername();
                    credentials[1] = dialog.getPassword();
                }
            });
        } catch (Exception e) {
            log.error("Failed to show credentials dialog", e);
            return null;
        }
        
        if (credentials[0] != null && credentials[1] != null) {
            // Cache the credentials
            setCredentials(credentials[0], credentials[1]);
            return new UsernamePasswordCredentialsProvider(credentials[0], credentials[1]);
        }
        
        log.debug("User cancelled authentication");
        return null;
    }
    
    /**
     * Set credentials for caching.
     * 
     * This method stores credentials in memory for use in subsequent Git operations.
     * Credentials are not persisted to disk and will be lost when JMeter is restarted.
     * 
     * @param username Git username or email
     * @param password Git password or personal access token
     * 
     * Requirements: 5.8, 7.5
     */
    public void setCredentials(String username, String password) {
        this.cachedUsername = username;
        this.cachedPassword = password;
        log.debug("Cached credentials for user: {}", username);
    }
    
    /**
     * Clear cached credentials.
     * 
     * This method removes credentials from memory, forcing re-authentication
     * on the next Git operation that requires credentials.
     * 
     * Use cases:
     * - User wants to switch accounts
     * - Authentication failed (wrong credentials)
     * - Security requirement to clear credentials after operation
     * 
     * Requirements: 5.8, 7.5
     */
    public void clearCredentials() {
        if (cachedUsername != null) {
            log.debug("Clearing cached credentials for user: {}", cachedUsername);
        }
        this.cachedUsername = null;
        this.cachedPassword = null;
    }
    
    /**
     * Check if credentials are cached.
     * 
     * @return true if credentials are available in cache, false otherwise
     */
    public boolean hasCredentials() {
        return cachedUsername != null && cachedPassword != null;
    }
}

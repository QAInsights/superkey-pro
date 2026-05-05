package io.github.naveenkumar.jmeter.superkey.pro.git;

/**
 * Exception thrown when Git operations fail.
 * 
 * This exception provides user-friendly error messages that can be displayed
 * directly to users in the SuperKey dialog. It wraps technical errors from
 * JGit and translates them into actionable messages.
 * 
 * Example usage:
 * <pre>
 * throw new GitException("No Git repository found in current directory or parent directories");
 * throw new GitException("Authentication failed. Check your credentials", cause);
 * </pre>
 * 
 * Requirements: 24.1, 24.2
 */
public class GitException extends Exception {
    
    /**
     * Create a new GitException with a user-friendly message.
     * 
     * @param message The error message to display to the user
     */
    public GitException(String message) {
        super(message);
    }
    
    /**
     * Create a new GitException with a user-friendly message and a cause.
     * 
     * @param message The error message to display to the user
     * @param cause The underlying exception that caused this error
     */
    public GitException(String message, Throwable cause) {
        super(message, cause);
    }
    
    /**
     * Get a user-friendly error message suitable for display in the UI.
     * 
     * This method returns the exception message, which is already formatted
     * to be user-friendly and actionable.
     * 
     * @return The user-friendly error message
     */
    public String getUserFriendlyMessage() {
        return getMessage();
    }
}

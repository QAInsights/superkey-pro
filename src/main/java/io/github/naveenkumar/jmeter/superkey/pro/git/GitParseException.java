package io.github.naveenkumar.jmeter.superkey.pro.git;

/**
 * Exception thrown when Git command parsing fails.
 * 
 * This exception is thrown by GitCommandParser when a user-entered command
 * string cannot be parsed into a valid GitCommand object. This typically
 * occurs when:
 * - The command syntax is invalid
 * - Required arguments are missing
 * - The command is not supported
 * 
 * Example usage:
 * <pre>
 * throw new GitParseException("Command not supported. Type 'git help' for available commands");
 * throw new GitParseException("Invalid commit message format. Use: git commit -m \"message\"");
 * </pre>
 * 
 * Requirements: 1.4
 */
public class GitParseException extends Exception {
    
    /**
     * Create a new GitParseException with an error message.
     * 
     * @param message The error message describing why parsing failed
     */
    public GitParseException(String message) {
        super(message);
    }
}

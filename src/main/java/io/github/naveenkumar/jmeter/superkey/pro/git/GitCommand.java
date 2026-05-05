package io.github.naveenkumar.jmeter.superkey.pro.git;

import java.util.HashMap;
import java.util.Map;

/**
 * Value object representing a parsed Git command with its type, arguments, and flags.
 * 
 * This class provides a fluent API for building Git commands:
 * <pre>
 * GitCommand cmd = new GitCommand(GitCommandType.COMMIT)
 *     .withArgument("message", "Initial commit")
 *     .withFlag("all", true);
 * </pre>
 * 
 * The command stores:
 * - Command type (e.g., COMMIT, PUSH, ADD)
 * - Arguments as key-value pairs (e.g., "message" -> "Initial commit")
 * - Flags as key-boolean pairs (e.g., "all" -> true)
 * 
 * Requirements: 1.1, 1.2
 */
public class GitCommand {
    private final GitCommandType type;
    private final Map<String, String> arguments;
    private final Map<String, Boolean> flags;
    
    /**
     * Create a new GitCommand with the specified type.
     * 
     * @param type The Git command type
     */
    public GitCommand(GitCommandType type) {
        this.type = type;
        this.arguments = new HashMap<>();
        this.flags = new HashMap<>();
    }
    
    /**
     * Add an argument to this command.
     * 
     * @param key The argument key (e.g., "message", "filepattern")
     * @param value The argument value
     * @return This GitCommand instance for method chaining
     */
    public GitCommand withArgument(String key, String value) {
        arguments.put(key, value);
        return this;
    }
    
    /**
     * Add a flag to this command.
     * 
     * @param key The flag key (e.g., "all", "force", "amend")
     * @param value The flag value (true if present, false otherwise)
     * @return This GitCommand instance for method chaining
     */
    public GitCommand withFlag(String key, boolean value) {
        flags.put(key, value);
        return this;
    }
    
    /**
     * Get the command type.
     * 
     * @return The GitCommandType
     */
    public GitCommandType getType() {
        return type;
    }
    
    /**
     * Get an argument value by key.
     * 
     * @param key The argument key
     * @return The argument value, or null if not present
     */
    public String getArgument(String key) {
        return arguments.get(key);
    }
    
    /**
     * Check if a flag is set.
     * 
     * @param key The flag key
     * @return true if the flag is set to true, false otherwise
     */
    public boolean hasFlag(String key) {
        return flags.getOrDefault(key, false);
    }
    
    /**
     * Get all arguments as a map.
     * 
     * @return A copy of the arguments map
     */
    public Map<String, String> getArguments() {
        return new HashMap<>(arguments);
    }
    
    /**
     * Get all flags as a map.
     * 
     * @return A copy of the flags map
     */
    public Map<String, Boolean> getFlags() {
        return new HashMap<>(flags);
    }
    
    @Override
    public String toString() {
        return "GitCommand{type=" + type + ", arguments=" + arguments + ", flags=" + flags + "}";
    }
}

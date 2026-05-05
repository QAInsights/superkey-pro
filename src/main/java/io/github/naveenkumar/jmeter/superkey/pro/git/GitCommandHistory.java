package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Manages Git command history for autocomplete and up arrow navigation.
 * 
 * Stores the last 20 Git commands executed by the user, with automatic
 * deduplication and persistence across sessions using Java Preferences API.
 * 
 * Features:
 * - Stores up to MAX_HISTORY_SIZE (20) commands
 * - Deduplicates commands (moves existing command to front)
 * - Persists history across JMeter sessions
 * - Thread-safe for concurrent access
 * 
 * Requirements: 27.2, 27.5
 */
public class GitCommandHistory {
    private static final Logger log = LoggerFactory.getLogger(GitCommandHistory.class);
    
    private static final int MAX_HISTORY_SIZE = 20;
    private static final String PREFS_NODE = "io.github.naveenkumar.jmeter.superkey.git";
    private static final String HISTORY_KEY_PREFIX = "history.";
    
    private final LinkedList<String> history;
    private final Preferences prefs;
    
    /**
     * Create a new GitCommandHistory and load persisted history.
     */
    public GitCommandHistory() {
        this.history = new LinkedList<>();
        this.prefs = Preferences.userRoot().node(PREFS_NODE);
        loadHistory();
    }
    
    /**
     * Add a command to the history.
     * 
     * If the command already exists in history, it is moved to the front.
     * If the history is at max size, the oldest command is removed.
     * The history is automatically saved after adding.
     * 
     * @param command The Git command string to add (e.g., "git status")
     */
    public synchronized void addCommand(String command) {
        if (command == null || command.trim().isEmpty()) {
            log.debug("Ignoring empty command");
            return;
        }
        
        String trimmedCommand = command.trim();
        
        // Remove if already exists (deduplication)
        history.remove(trimmedCommand);
        
        // Add to front
        history.addFirst(trimmedCommand);
        
        // Trim to max size
        while (history.size() > MAX_HISTORY_SIZE) {
            history.removeLast();
        }
        
        log.debug("Added command to history: {}", trimmedCommand);
        
        // Persist
        saveHistory();
    }
    
    /**
     * Get recent commands from history.
     * 
     * Returns commands in reverse chronological order (most recent first).
     * 
     * @param maxCount Maximum number of commands to return
     * @return List of recent commands (may be fewer than maxCount if history is smaller)
     */
    public synchronized List<String> getRecentCommands(int maxCount) {
        int count = Math.min(maxCount, history.size());
        return new ArrayList<>(history.subList(0, count));
    }
    
    /**
     * Get all commands from history.
     * 
     * Returns commands in reverse chronological order (most recent first).
     * 
     * @return List of all commands in history
     */
    public synchronized List<String> getAllCommands() {
        return new ArrayList<>(history);
    }
    
    /**
     * Clear all command history.
     * 
     * Removes all commands from memory and persistent storage.
     */
    public synchronized void clear() {
        history.clear();
        saveHistory();
        log.debug("Cleared command history");
    }
    
    /**
     * Load command history from Java Preferences API.
     * 
     * Reads persisted commands and populates the in-memory history.
     * If no history exists, starts with an empty history.
     */
    private void loadHistory() {
        try {
            history.clear();
            
            for (int i = 0; i < MAX_HISTORY_SIZE; i++) {
                String command = prefs.get(HISTORY_KEY_PREFIX + i, null);
                if (command != null && !command.isEmpty()) {
                    history.add(command);
                } else {
                    break; // No more history entries
                }
            }
            
            log.debug("Loaded {} commands from history", history.size());
            
        } catch (Exception e) {
            log.error("Failed to load command history", e);
            history.clear();
        }
    }
    
    /**
     * Save command history to Java Preferences API.
     * 
     * Persists the current in-memory history to storage for retrieval
     * in future sessions.
     */
    private void saveHistory() {
        try {
            // Clear all existing history keys
            for (int i = 0; i < MAX_HISTORY_SIZE; i++) {
                prefs.remove(HISTORY_KEY_PREFIX + i);
            }
            
            // Save current history
            for (int i = 0; i < history.size(); i++) {
                prefs.put(HISTORY_KEY_PREFIX + i, history.get(i));
            }
            
            prefs.flush();
            log.debug("Saved {} commands to history", history.size());
            
        } catch (Exception e) {
            log.error("Failed to save command history", e);
        }
    }
    
    /**
     * Get the size of the command history.
     * 
     * @return Number of commands currently in history
     */
    public synchronized int size() {
        return history.size();
    }
}

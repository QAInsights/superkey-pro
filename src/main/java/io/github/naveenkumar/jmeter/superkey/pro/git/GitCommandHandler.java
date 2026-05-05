package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main orchestrator for Git command execution.
 * 
 * Coordinates repository detection, command execution, and result display.
 * Executes Git commands asynchronously on background threads to maintain UI responsiveness.
 * 
 * Requirements: 28.1, 28.2, 28.3, 28.4, 28.5
 */
public class GitCommandHandler {
    private static final Logger log = LoggerFactory.getLogger(GitCommandHandler.class);
    
    private final GitRepositoryDetector repositoryDetector;
    private final GitCommandExecutor commandExecutor;
    private final GitCommandHistory commandHistory;
    private ExecutorService executorService;
    
    /**
     * Create a new GitCommandHandler with default components.
     */
    public GitCommandHandler() {
        this.repositoryDetector = new GitRepositoryDetector();
        this.commandExecutor = new GitCommandExecutor();
        this.commandHistory = new GitCommandHistory();
        this.executorService = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "Git-Command-Executor");
            thread.setDaemon(true);
            return thread;
        });
    }
    
    /**
     * Execute a Git command asynchronously.
     * 
     * The command is executed on a background thread to avoid blocking the UI.
     * Results or errors are delivered via the callback interface.
     * 
     * @param command The parsed Git command to execute
     * @param callback Callback to receive result or error
     */
    public void executeAsync(GitCommand command, GitResultCallback callback) {
        if (command == null) {
            log.error("Cannot execute null command");
            callback.onError("Invalid command");
            return;
        }
        
        if (callback == null) {
            log.error("Cannot execute command without callback");
            return;
        }
        
        log.debug("Executing Git command asynchronously: {}", command.getType());
        
        executorService.submit(() -> {
            try {
                File repoPath = null;
                
                // Commands that don't require an existing repository
                boolean needsRepository = !isRepositoryCreationCommand(command.getType());
                
                if (needsRepository) {
                    // Detect repository for commands that need one
                    repoPath = repositoryDetector.detectRepository();
                    if (repoPath == null) {
                        log.warn("No Git repository found");
                        callback.onError("No Git repository found in current directory or parent directories");
                        return;
                    }
                    log.debug("Repository detected at: {}", repoPath.getAbsolutePath());
                } else {
                    // For init/clone commands, use current working directory
                    repoPath = new File(System.getProperty("user.dir"));
                    log.debug("Using working directory for repository creation: {}", repoPath.getAbsolutePath());
                }
                
                // Execute command
                String result = commandExecutor.execute(command, repoPath);
                
                log.debug("Command executed successfully");
                callback.onSuccess(result);
                
            } catch (GitException e) {
                log.error("Git command failed: {}", e.getUserFriendlyMessage());
                callback.onError(e.getUserFriendlyMessage());
                
            } catch (Exception e) {
                log.error("Unexpected error executing Git command", e);
                callback.onError("Unexpected error: " + e.getMessage());
            }
        });
    }
    
    /**
     * Check if a command creates a new repository and doesn't need an existing one.
     * 
     * @param type The command type to check
     * @return true if the command creates a repository (init, clone, jmeter-init)
     */
    private boolean isRepositoryCreationCommand(GitCommandType type) {
        return type == GitCommandType.INIT 
            || type == GitCommandType.CLONE 
            || type == GitCommandType.JMETER_INIT;
    }
    
    /**
     * Execute a Git command asynchronously with command string for history tracking.
     * 
     * This method adds the command string to history before executing.
     * Use this method when you have the original command string from user input.
     * 
     * @param commandString The original command string (e.g., "git status")
     * @param command The parsed Git command to execute
     * @param callback Callback to receive result or error
     */
    public void executeAsync(String commandString, GitCommand command, GitResultCallback callback) {
        // Add to history before execution
        if (commandString != null && !commandString.trim().isEmpty()) {
            commandHistory.addCommand(commandString);
        }
        
        // Execute the command
        executeAsync(command, callback);
    }
    
    /**
     * Get command history for autocomplete and up arrow navigation.
     * 
     * Returns recent commands in reverse chronological order (most recent first).
     * 
     * @return List of recent Git commands
     */
    public List<String> getCommandHistory() {
        return commandHistory.getRecentCommands(20);
    }
    
    /**
     * Get a limited number of recent commands from history.
     * 
     * @param maxCount Maximum number of commands to return
     * @return List of recent Git commands
     */
    public List<String> getCommandHistory(int maxCount) {
        return commandHistory.getRecentCommands(maxCount);
    }
    
    /**
     * Shutdown the executor service.
     * 
     * Should be called when the handler is no longer needed to clean up resources.
     */
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            log.debug("Shutting down Git command executor");
            executorService.shutdown();
        }
    }
}

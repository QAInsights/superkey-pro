package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.naveenkumar.jmeter.superkey.pro.git.commands.*;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * Executes Git commands using the JGit library with delegated command handlers.
 * 
 * This class is responsible for:
 * - Repository initialization using FileRepositoryBuilder
 * - Command handler selection and delegation
 * - Resource cleanup (closing Git and Repository objects)
 * - Exception translation to user-friendly error messages
 * 
 * The executor follows a handler delegation pattern:
 * 1. Initialize JGit Repository and Git objects
 * 2. Find appropriate command handler using canHandle()
 * 3. Delegate execution to the handler
 * 4. Clean up resources in finally block (guaranteed cleanup)
 * 
 * Command handlers are organized by category:
 * - GitStatusCommands: status, log, diff, show, branch (list)
 * - GitStagingCommands: add, commit, restore, reset
 * - GitBranchingCommands: branch (create/delete/rename), checkout, switch
 * - GitRemoteCommands: push, fetch, remote
 * - GitStashCommands: stash operations
 * - GitTagCommands: tag operations
 * - GitRepositoryCommands: init, clone
 * - GitSearchCommands: show, blame, grep
 * - GitConfigCommands: config, ls-files
 * - GitJMeterCommands: JMeter-specific presets
 * 
 * Resource management:
 * - Repository and Git objects are always closed in finally block
 * - Ensures no resource leaks even if exceptions occur
 * - Follows try-with-resources pattern conceptually
 * 
 * Example usage:
 * <pre>
 * GitCommandExecutor executor = new GitCommandExecutor();
 * GitCommand command = new GitCommand(GitCommandType.STATUS);
 * File repoPath = new File("/path/to/repo");
 * 
 * try {
 *     String result = executor.execute(command, repoPath);
 *     System.out.println(result);
 * } catch (GitException e) {
 *     System.err.println("Error: " + e.getUserFriendlyMessage());
 * }
 * </pre>
 * 
 * Requirements: 25.2, 25.3, 25.4, 25.5
 */
public class GitCommandExecutor {
    private static final Logger log = LoggerFactory.getLogger(GitCommandExecutor.class);
    private final List<GitCommandExecutorBase> handlers;
    private final JMeterTestPlanReloader testPlanReloader;
    
    /**
     * Create a new GitCommandExecutor with a credentials provider.
     * 
     * Initializes all command handlers with the provided credentials provider.
     * 
     * @param credentialsProvider The credentials provider for authentication
     */
    public GitCommandExecutor(GitCredentialsProvider credentialsProvider) {
        this.handlers = Arrays.asList(
            new GitStatusCommands(credentialsProvider),
            new GitStagingCommands(credentialsProvider),
            new GitBranchingCommands(credentialsProvider),
            new GitRemoteCommands(credentialsProvider),
            new GitStashCommands(credentialsProvider),
            new GitTagCommands(credentialsProvider),
            new GitRepositoryCommands(credentialsProvider),
            new GitSearchCommands(credentialsProvider),
            new GitConfigCommands(credentialsProvider),
            new GitJMeterCommands(credentialsProvider)
        );
        this.testPlanReloader = new JMeterTestPlanReloader();
    }
    
    /**
     * Create a new GitCommandExecutor with default credentials provider.
     */
    public GitCommandExecutor() {
        this(new GitCredentialsProvider());
    }
    
    /**
     * Execute a Git command using JGit with handler delegation.
     * 
     * This method is the main entry point for command execution. It:
     * 1. Initializes the JGit repository from the provided path
     * 2. Finds the appropriate command handler using canHandle()
     * 3. Delegates execution to the handler
     * 4. Handles test plan reloading for branch-switching commands
     * 5. Ensures resources are cleaned up in finally block
     * 
     * The method guarantees resource cleanup even if exceptions occur during execution.
     * All JGit exceptions are caught and translated to GitException with user-friendly messages.
     * 
     * @param command The parsed Git command to execute
     * @param repoPath The repository root directory (containing .git folder)
     * @return Formatted result string for display to user
     * @throws GitException if command execution fails with user-friendly error message
     * 
     * Requirements: 25.2, 25.3, 25.4, 25.5
     */
    public String execute(GitCommand command, File repoPath) throws GitException {
        if (command == null) {
            throw new GitException("Command cannot be null");
        }
        
        if (repoPath == null || !repoPath.exists()) {
            throw new GitException("Repository path does not exist: " + repoPath);
        }
        
        Repository repository = null;
        Git git = null;
        
        try {
            // Initialize JGit repository
            log.debug("Initializing repository at: {}", repoPath.getAbsolutePath());
            repository = new FileRepositoryBuilder()
                .setGitDir(new File(repoPath, ".git"))
                .readEnvironment()
                .findGitDir()
                .build();
            
            git = new Git(repository);
            
            log.debug("Executing command: {}", command.getType());
            
            // Find appropriate handler
            GitCommandExecutorBase handler = handlers.stream()
                .filter(h -> h.canHandle(command))
                .findFirst()
                .orElseThrow(() -> new GitException("No handler found for command: " + command.getType()));
            
            // Execute command through handler
            String result = handler.execute(git, command, repository, repoPath);
            
            // Reload test plan if needed (for commands that modify working directory)
            if (needsTestPlanReload(command)) {
                log.info("Command {} modifies working directory - triggering test plan reload", command.getType());
                // Small delay to ensure file system has flushed changes
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                testPlanReloader.reloadTestPlan();
            }
            
            return result;
            
        } catch (GitException e) {
            // Re-throw GitException as-is (already has user-friendly message)
            log.error("Git command failed: {}", e.getUserFriendlyMessage());
            throw e;
            
        } catch (Exception e) {
            // Translate other exceptions to GitException with user-friendly message
            log.error("Git command execution failed", e);
            throw new GitException("Git operation failed: " + e.getMessage(), e);
            
        } finally {
            // Clean up resources - guaranteed to execute even if exception occurs
            if (git != null) {
                git.close();
                log.debug("Closed Git object");
            }
            if (repository != null) {
                repository.close();
                log.debug("Closed Repository object");
            }
        }
    }
    
    /**
     * Determine if a command requires test plan reloading.
     * 
     * Test plan reloading is needed for commands that modify working directory files,
     * such as switching branches, resetting, or applying stashes.
     * 
     * @param command The command to check
     * @return true if test plan reload is needed
     */
    private boolean needsTestPlanReload(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.CHECKOUT 
            || type == GitCommandType.SWITCH
            || type == GitCommandType.RESET
            || type == GitCommandType.STASH_POP
            || type == GitCommandType.STASH_APPLY
            || type == GitCommandType.RESTORE;
    }
}

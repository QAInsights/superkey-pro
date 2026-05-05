package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Base class for Git command executors.
 * 
 * Provides common functionality for all command executors:
 * - Access to credentials provider
 * - Logging infrastructure
 * - Common utility methods
 * 
 * This follows the Template Method pattern, allowing subclasses to implement
 * specific command execution logic while sharing common infrastructure.
 */
public abstract class GitCommandExecutorBase {
    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected final GitCredentialsProvider credentialsProvider;
    
    /**
     * Create a new command executor with the given credentials provider.
     * 
     * @param credentialsProvider The credentials provider for authentication
     */
    protected GitCommandExecutorBase(GitCredentialsProvider credentialsProvider) {
        this.credentialsProvider = credentialsProvider;
    }
    
    /**
     * Execute a Git command.
     * 
     * @param git The JGit Git object
     * @param command The parsed command
     * @param repository The JGit repository
     * @param repoPath The repository root directory
     * @return Formatted result string
     * @throws Exception if execution fails
     */
    public abstract String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception;
    
    /**
     * Check if this executor can handle the given command type.
     * 
     * @param command The command to check
     * @return true if this executor can handle the command
     */
    public abstract boolean canHandle(GitCommand command);
}

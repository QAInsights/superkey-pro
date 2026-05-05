package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git repository initialization and cloning commands.
 * 
 * Supported commands:
 * - init: Initialize a new Git repository
 * - clone <url>: Clone a repository from remote URL
 * - clone -b <branch> <url>: Clone specific branch
 * 
 * Requirements: 16.1-16.9
 */
public class GitRepositoryCommands extends GitCommandExecutorBase {
    
    public GitRepositoryCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.INIT ||
               type == GitCommandType.CLONE;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case INIT:
                return executeInit(repoPath);
            case CLONE:
                return executeClone(command);
            default:
                throw new GitException("Unsupported repository command: " + command.getType());
        }
    }
    
    /**
     * Execute git init command.
     * 
     * Initializes a new Git repository in the current directory.
     * 
     * Requirements: 16.1, 16.4, 16.8
     */
    private String executeInit(File repoPath) throws Exception {
        if (repoPath == null || !repoPath.exists()) {
            throw new GitException("Repository path does not exist: " + repoPath);
        }
        
        // Check if already a git repository
        File gitDir = new File(repoPath, ".git");
        boolean alreadyExists = gitDir.exists() && gitDir.isDirectory();
        
        try {
            // Initialize new repository
            Git git = Git.init()
                .setDirectory(repoPath)
                .setInitialBranch("main")  // Use 'main' as default branch
                .call();
            
            git.close();
            
            if (alreadyExists) {
                return "Reinitialized existing Git repository in " + gitDir.getAbsolutePath();
            } else {
                return "Initialized empty Git repository in " + gitDir.getAbsolutePath();
            }
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("Failed to initialize repository: " + e.getMessage());
        }
    }
    
    /**
     * Execute git clone command.
     * 
     * Clones a repository from a remote URL:
     * - git clone <url>: clone repository
     * - git clone -b <branch> <url>: clone specific branch
     * 
     * Requirements: 16.2, 16.3, 16.5, 16.6, 16.7, 16.9
     */
    private String executeClone(GitCommand command) throws Exception {
        String url = command.getArgument("url");
        String branch = command.getArgument("branch");
        
        if (url == null || url.trim().isEmpty()) {
            throw new GitException("Repository URL is required for clone command");
        }
        
        url = url.trim();
        
        try {
            // Determine clone directory name from URL
            String dirName = url.substring(url.lastIndexOf('/') + 1);
            if (dirName.endsWith(".git")) {
                dirName = dirName.substring(0, dirName.length() - 4);
            }
            
            File cloneDir = new File(System.getProperty("user.dir"), dirName);
            
            // Check if directory already exists
            if (cloneDir.exists()) {
                throw new GitException("Directory already exists: " + cloneDir.getName());
            }
            
            var cloneCmd = Git.cloneRepository()
                .setURI(url)
                .setDirectory(cloneDir);
            
            // Set credentials provider for authentication
            var provider = credentialsProvider.getProvider();
            if (provider != null) {
                cloneCmd.setCredentialsProvider(provider);
            }
            
            // Clone specific branch if specified
            if (branch != null && !branch.trim().isEmpty()) {
                cloneCmd.setBranch(branch.trim());
            }
            
            // Execute clone
            Git git = cloneCmd.call();
            git.close();
            
            return "Cloned repository to " + cloneDir.getName();
            
        } catch (org.eclipse.jgit.api.errors.InvalidRemoteException e) {
            throw new GitException("fatal: repository '" + url + "' not found");
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            String message = e.getMessage();
            if (message != null) {
                if (message.contains("not authorized") || message.contains("authentication")) {
                    throw new GitException("Authentication failed. Check your credentials");
                } else if (message.contains("not found")) {
                    throw new GitException("fatal: repository '" + url + "' not found");
                } else if (message.contains("Connection") || message.contains("UnknownHost")) {
                    throw new GitException("Network error: Could not connect to remote repository");
                }
            }
            throw new GitException("Clone failed: " + e.getMessage());
        }
    }
}

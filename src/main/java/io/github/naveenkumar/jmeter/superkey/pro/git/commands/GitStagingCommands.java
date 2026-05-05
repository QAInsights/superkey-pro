package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.ResetCommand;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git staging and committing commands.
 * 
 * Supported commands:
 * - add: Stage files for commit
 * - commit: Create a commit with staged changes
 * - restore: Discard changes or unstage files
 * - restore --staged: Unstage files
 * - reset: Unstage files or move HEAD
 * 
 * Requirements: 3.1-3.7, 4.1-4.9, 14.1-14.6, 12.1-12.11
 */
public class GitStagingCommands extends GitCommandExecutorBase {
    
    public GitStagingCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.ADD ||
               type == GitCommandType.COMMIT ||
               type == GitCommandType.RESTORE ||
               type == GitCommandType.RESTORE_STAGED ||
               type == GitCommandType.RESET;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case ADD:
                return executeAdd(git, command);
            case COMMIT:
                return executeCommit(git, command, repository);
            case RESTORE:
                return executeRestore(git, command);
            case RESTORE_STAGED:
                return executeRestoreStaged(git, command);
            case RESET:
                return executeReset(git, command, repository);
            default:
                throw new GitException("Unsupported command type: " + command.getType());
        }
    }
    
    private String executeAdd(Git git, GitCommand command) throws Exception {
        log.debug("Executing git add");
        String filepattern = command.getArgument("filepattern");
        if (filepattern == null) {
            throw new GitException("File pattern is required for add command");
        }
        
        git.add().addFilepattern(filepattern).call();
        
        if (".".equals(filepattern)) {
            return "Staged all changes";
        } else {
            return "Staged: " + filepattern;
        }
    }
    
    private String executeCommit(Git git, GitCommand command, Repository repository) throws Exception {
        log.debug("Executing git commit");
        String message = command.getArgument("message");
        
        if (message == null || message.trim().isEmpty()) {
            throw new GitException("Commit message is required. Use: git commit -m \"message\"");
        }
        
        // Check if user.name and user.email are configured
        String userName = repository.getConfig().getString("user", null, "name");
        String userEmail = repository.getConfig().getString("user", null, "email");
        
        if (userName == null || userEmail == null) {
            throw new GitException("Please configure git user.name and user.email first");
        }
        
        var commitCmd = git.commit().setMessage(message);
        
        if (command.hasFlag("all")) {
            commitCmd.setAll(true);
        }
        
        if (command.hasFlag("amend")) {
            commitCmd.setAmend(true);
        }
        
        RevCommit revCommit = commitCmd.call();
        
        return String.format("Created commit %s: %s", 
            revCommit.abbreviate(7).name(), 
            revCommit.getShortMessage());
    }
    
    private String executeRestore(Git git, GitCommand command) throws Exception {
        log.debug("Executing git restore");
        String path = command.getArgument("path");
        if (path == null) {
            throw new GitException("File path is required for restore command");
        }
        
        if (".".equals(path)) {
            git.checkout().setAllPaths(true).call();
            return "Restored all files";
        } else {
            git.checkout().addPath(path).call();
            return "Restored: " + path;
        }
    }
    
    private String executeRestoreStaged(Git git, GitCommand command) throws Exception {
        log.debug("Executing git restore --staged");
        String path = command.getArgument("path");
        if (path == null) {
            throw new GitException("File path is required for restore --staged command");
        }
        
        if (".".equals(path)) {
            git.reset().call();
            return "Unstaged all files";
        } else {
            git.reset().addPath(path).call();
            return "Unstaged: " + path;
        }
    }
    
    private String executeReset(Git git, GitCommand command, Repository repository) throws Exception {
        log.debug("Executing git reset");
        String mode = command.getArgument("mode");
        String commit = command.getArgument("commit");
        
        ResetCommand resetCmd = git.reset();
        
        if (mode != null) {
            switch (mode) {
                case "soft":
                    resetCmd.setMode(ResetCommand.ResetType.SOFT);
                    break;
                case "mixed":
                    resetCmd.setMode(ResetCommand.ResetType.MIXED);
                    break;
                case "hard":
                    resetCmd.setMode(ResetCommand.ResetType.HARD);
                    break;
                default:
                    throw new GitException("Invalid reset mode: " + mode);
            }
        }
        
        if (commit != null) {
            resetCmd.setRef(commit);
        }
        
        resetCmd.call();
        
        if (commit != null) {
            return "HEAD is now at " + commit;
        } else {
            return "Unstaged changes";
        }
    }
}

package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.PushCommand;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.PushResult;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;
import java.util.List;

/**
 * Handles Git remote operations.
 * 
 * Supported commands:
 * - push: Push commits to remote
 * - fetch: Fetch changes from remote
 * - remote: Manage remotes (list, add, remove)
 * 
 * Requirements: 5.1-5.12, 7.1-7.7, 20.1-20.7
 */
public class GitRemoteCommands extends GitCommandExecutorBase {
    
    public GitRemoteCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.PUSH ||
               type == GitCommandType.FETCH ||
               type == GitCommandType.REMOTE;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case PUSH:
                return executePush(git, command);
            case FETCH:
                return executeFetch(git, command);
            case REMOTE:
                return executeRemote(git, command, repository);
            default:
                throw new GitException("Unsupported command type: " + command.getType());
        }
    }
    
    private String executePush(Git git, GitCommand command) throws Exception {
        log.debug("Executing git push");
        
        try {
            PushCommand pushCmd = git.push();
            
            if (command.hasFlag("force-with-lease")) {
                pushCmd.setForce(true);
            }
            
            if (command.hasFlag("tags")) {
                pushCmd.setPushTags();
            }
            
            String remote = command.getArgument("remote");
            if (remote != null) {
                pushCmd.setRemote(remote);
            }
            
            String branch = command.getArgument("branch");
            if (branch != null) {
                pushCmd.setRefSpecs(new org.eclipse.jgit.transport.RefSpec(branch));
            }
            
            pushCmd.setCredentialsProvider(credentialsProvider.getProvider());
            
            Iterable<PushResult> results = pushCmd.call();
            
            StringBuilder result = new StringBuilder();
            for (PushResult pushResult : results) {
                result.append("Pushed to ").append(pushResult.getURI()).append("\n");
            }
            
            return result.length() > 0 ? result.toString() : "Push completed successfully";
        } catch (org.eclipse.jgit.api.errors.InvalidRemoteException e) {
            throw new GitException("No upstream branch configured. Use: git push -u origin <branch>");
        } catch (org.eclipse.jgit.api.errors.TransportException e) {
            if (e.getMessage().contains("not found") || e.getMessage().contains("No current branch")) {
                throw new GitException("No current branch or upstream configured");
            }
            if (e.getCause() instanceof org.eclipse.jgit.errors.NoRemoteRepositoryException) {
                throw new GitException("No upstream branch configured. Use: git push -u origin <branch>");
            }
            throw new GitException("Network error: " + e.getMessage());
        }
    }
    
    private String executeFetch(Git git, GitCommand command) throws Exception {
        log.debug("Executing git fetch");
        
        try {
            var fetchCmd = git.fetch();
            
            if (command.hasFlag("all")) {
                fetchCmd.setRemote("--all");
            }
            
            String remote = command.getArgument("remote");
            if (remote != null) {
                fetchCmd.setRemote(remote);
            }
            
            fetchCmd.setCredentialsProvider(credentialsProvider.getProvider());
            fetchCmd.call();
            
            return "Fetch completed successfully";
        } catch (org.eclipse.jgit.api.errors.InvalidRemoteException e) {
            throw new GitException("No remote repository configured");
        } catch (org.eclipse.jgit.api.errors.TransportException e) {
            if (e.getMessage().contains("not found")) {
                throw new GitException("No remote repository configured");
            }
            if (e.getCause() instanceof org.eclipse.jgit.errors.NoRemoteRepositoryException) {
                throw new GitException("No remote repository configured");
            }
            throw new GitException("Network error: " + e.getMessage());
        }
    }
    
    private String executeRemote(Git git, GitCommand command, Repository repository) throws Exception {
        log.debug("Executing git remote");
        String operation = command.getArgument("operation");
        
        if (operation == null) {
            // List remotes
            List<RemoteConfig> remotes = git.remoteList().call();
            if (remotes.isEmpty()) {
                return "No remotes configured";
            }
            
            StringBuilder result = new StringBuilder();
            boolean verbose = command.hasFlag("verbose");
            
            for (RemoteConfig remote : remotes) {
                result.append(remote.getName());
                if (verbose && !remote.getURIs().isEmpty()) {
                    result.append("\t").append(remote.getURIs().get(0)).append(" (fetch)");
                    result.append("\n");
                    result.append(remote.getName());
                    result.append("\t").append(remote.getURIs().get(0)).append(" (push)");
                }
                result.append("\n");
            }
            // Remove trailing newline
            if (result.length() > 0 && result.charAt(result.length() - 1) == '\n') {
                result.setLength(result.length() - 1);
            }
            return result.toString();
        }
        
        if ("add".equals(operation)) {
            String name = command.getArgument("name");
            String url = command.getArgument("url");
            
            try {
                // Check if remote already exists
                List<RemoteConfig> existingRemotes = git.remoteList().call();
                boolean remoteExists = existingRemotes.stream()
                    .anyMatch(remote -> remote.getName().equals(name));
                
                if (remoteExists) {
                    throw new GitException("remote " + name + " already exists");
                }
                
                git.remoteAdd()
                    .setName(name)
                    .setUri(new URIish(url))
                    .call();
                
                return "Added remote '" + name + "'";
            } catch (org.eclipse.jgit.api.errors.JGitInternalException e) {
                if (e.getMessage().contains("already exists")) {
                    throw new GitException("remote " + name + " already exists");
                }
                throw e;
            }
        }
        
        if ("remove".equals(operation)) {
            String name = command.getArgument("name");
            
            try {
                // Check if remote exists before attempting to remove
                List<RemoteConfig> existingRemotes = git.remoteList().call();
                boolean remoteExists = existingRemotes.stream()
                    .anyMatch(remote -> remote.getName().equals(name));
                
                if (!remoteExists) {
                    throw new GitException("fatal: No such remote: '" + name + "'");
                }
                
                git.remoteRemove().setRemoteName(name).call();
                return "Removed remote '" + name + "'";
            } catch (org.eclipse.jgit.api.errors.JGitInternalException e) {
                if (e.getMessage().contains("does not exist")) {
                    throw new GitException("fatal: No such remote: '" + name + "'");
                }
                throw e;
            }
        }
        
        throw new GitException("Unknown remote operation: " + operation);
    }
}

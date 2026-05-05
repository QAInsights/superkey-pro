package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git branching commands.
 * 
 * Supported commands:
 * - branch (create): Create a new branch
 * - branch -d/-D: Delete a branch
 * - branch -m: Rename a branch
 * - checkout: Switch branches or discard changes
 * - switch: Switch branches (modern alternative to checkout)
 * 
 * Requirements: 9.2-9.12, 10.1-10.10
 */
public class GitBranchingCommands extends GitCommandExecutorBase {
    
    public GitBranchingCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return (type == GitCommandType.BRANCH && command.getArgument("name") != null) ||
               type == GitCommandType.BRANCH_DELETE ||
               type == GitCommandType.BRANCH_RENAME ||
               type == GitCommandType.CHECKOUT ||
               type == GitCommandType.SWITCH;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case BRANCH:
                return executeBranchCreate(git, command);
            case BRANCH_DELETE:
                return executeBranchDelete(git, command);
            case BRANCH_RENAME:
                return executeBranchRename(git, command);
            case CHECKOUT:
                return executeCheckout(git, command);
            case SWITCH:
                return executeSwitch(git, command);
            default:
                throw new GitException("Unsupported command type: " + command.getType());
        }
    }
    
    private String executeBranchCreate(Git git, GitCommand command) throws Exception {
        log.debug("Executing git branch (create)");
        String name = command.getArgument("name");
        if (name == null) {
            throw new GitException("Branch name is required");
        }
        
        try {
            git.branchCreate().setName(name).call();
            return "Created branch '" + name + "'";
        } catch (org.eclipse.jgit.api.errors.RefAlreadyExistsException e) {
            throw new GitException("A branch named '" + name + "' already exists");
        }
    }
    
    private String executeBranchDelete(Git git, GitCommand command) throws Exception {
        log.debug("Executing git branch -d/-D");
        String name = command.getArgument("name");
        if (name == null) {
            throw new GitException("Branch name is required");
        }
        
        try {
            // Check if branch exists before attempting to delete
            boolean branchExists = git.branchList().call().stream()
                .anyMatch(ref -> ref.getName().equals("refs/heads/" + name));
            
            if (!branchExists) {
                throw new GitException("Branch '" + name + "' not found");
            }
            
            boolean force = command.hasFlag("force");
            git.branchDelete()
                .setBranchNames(name)
                .setForce(force)
                .call();
            
            return "Deleted branch '" + name + "'";
        } catch (org.eclipse.jgit.api.errors.NotMergedException e) {
            throw new GitException("The branch '" + name + "' is not fully merged. Use -D to force delete");
        } catch (org.eclipse.jgit.api.errors.CannotDeleteCurrentBranchException e) {
            throw new GitException("Cannot delete the branch '" + name + "' which you are currently on");
        } catch (org.eclipse.jgit.api.errors.RefNotFoundException e) {
            throw new GitException("Branch '" + name + "' not found");
        }
    }
    
    private String executeBranchRename(Git git, GitCommand command) throws Exception {
        log.debug("Executing git branch -m");
        String oldName = command.getArgument("oldName");
        String newName = command.getArgument("newName");
        
        if (oldName == null || newName == null) {
            throw new GitException("Both old and new branch names are required");
        }
        
        try {
            git.branchRename()
                .setOldName(oldName)
                .setNewName(newName)
                .call();
            
            return "Renamed branch '" + oldName + "' to '" + newName + "'";
        } catch (org.eclipse.jgit.api.errors.RefNotFoundException e) {
            throw new GitException("Branch '" + oldName + "' not found");
        } catch (org.eclipse.jgit.api.errors.RefAlreadyExistsException e) {
            throw new GitException("A branch named '" + newName + "' already exists");
        }
    }
    
    private String executeCheckout(Git git, GitCommand command) throws Exception {
        log.debug("Executing git checkout");
        String name = command.getArgument("name");
        boolean create = command.hasFlag("create");
        boolean discard = command.hasFlag("discard");
        
        if (name == null) {
            throw new GitException("Branch name or file path is required");
        }
        
        try {
            if (discard) {
                // Discard changes in file
                git.checkout().addPath(name).call();
                return "Discarded changes in: " + name;
            }
            
            if (create) {
                git.checkout()
                    .setCreateBranch(true)
                    .setName(name)
                    .call();
                return "Switched to a new branch '" + name + "'";
            } else {
                git.checkout()
                    .setName(name)
                    .call();
                return "Switched to branch '" + name + "'";
            }
        } catch (org.eclipse.jgit.api.errors.RefNotFoundException e) {
            throw new GitException("pathspec '" + name + "' did not match any file(s) known to git");
        } catch (org.eclipse.jgit.api.errors.RefAlreadyExistsException e) {
            throw new GitException("A branch named '" + name + "' already exists");
        } catch (org.eclipse.jgit.api.errors.CheckoutConflictException e) {
            throw new GitException("Your local changes to the following files would be overwritten by checkout. Please commit or stash them first");
        }
    }
    
    private String executeSwitch(Git git, GitCommand command) throws Exception {
        log.debug("Executing git switch");
        String name = command.getArgument("name");
        boolean create = command.hasFlag("create");
        
        if (name == null) {
            throw new GitException("Branch name is required");
        }
        
        try {
            if (create) {
                git.checkout()
                    .setCreateBranch(true)
                    .setName(name)
                    .call();
                return "Switched to a new branch '" + name + "'";
            } else {
                git.checkout()
                    .setName(name)
                    .call();
                return "Switched to branch '" + name + "'";
            }
        } catch (org.eclipse.jgit.api.errors.RefNotFoundException e) {
            throw new GitException("pathspec '" + name + "' did not match any file(s) known to git");
        } catch (org.eclipse.jgit.api.errors.RefAlreadyExistsException e) {
            throw new GitException("A branch named '" + name + "' already exists");
        } catch (org.eclipse.jgit.api.errors.CheckoutConflictException e) {
            throw new GitException("Your local changes to the following files would be overwritten by checkout. Please commit or stash them first");
        }
    }
}

package io.github.naveenkumar.jmeter.superkey.pro.git;

/**
 * Callback interface for asynchronous Git command execution results.
 * 
 * This interface is used by GitCommandHandler to notify callers when
 * a Git command completes successfully or fails with an error.
 * 
 * Requirements: 28.1
 */
public interface GitResultCallback {
    
    /**
     * Called when a Git command completes successfully.
     * 
     * @param result The formatted result string to display to the user
     */
    void onSuccess(String result);
    
    /**
     * Called when a Git command fails with an error.
     * 
     * @param errorMessage The user-friendly error message
     */
    void onError(String errorMessage);
}

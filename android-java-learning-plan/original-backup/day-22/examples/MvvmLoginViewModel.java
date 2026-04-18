package com.example.day22;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewmodel.CreationExtras;

import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * Production-quality MVVM ViewModel for a login screen.
 * Demonstrates single-source-of-truth UiState, async boundary via Executor,
 * and zero Android framework dependencies in business logic.
 */
public final class MvvmLoginViewModel extends ViewModel {

    private final LoginRepository repository;
    private final Executor ioExecutor;
    private final MutableLiveData<LoginUiState> _uiState = new MutableLiveData<>(
            new LoginUiState(false, null, null, false)
    );

    // Expose immutable LiveData to the View layer (Fragment/Activity)
    public final LiveData<LoginUiState> uiState = _uiState;

    public MvvmLoginViewModel(@NonNull LoginRepository repository, @NonNull Executor ioExecutor) {
        this.repository = Objects.requireNonNull(repository);
        this.ioExecutor = Objects.requireNonNull(ioExecutor);
    }

    /**
     * Called by the View when the user taps the login button.
     * All state mutations flow through this single entry point.
     */
    public void onLoginClicked(@NonNull String username, @NonNull String password) {
        Objects.requireNonNull(username);
        Objects.requireNonNull(password);

        // Emit loading state immediately on the main thread
        _uiState.setValue(new LoginUiState(true, null, null, false));

        ioExecutor.execute(() -> {
            try {
                LoginResult result = repository.login(username, password);
                // Post success back to the main thread
                _uiState.postValue(new LoginUiState(false, result, null, true));
            } catch (Exception e) {
                _uiState.postValue(new LoginUiState(false, null, e.getMessage(), true));
            }
        });
    }

    /**
     * Immutable snapshot of the login screen state.
     * Using a single state class prevents partial-update bugs when multiple
     * UI elements depend on each other (e.g., showing both loading and error).
     */
    public static final class LoginUiState {
        public final boolean isLoading;
        public final LoginResult result;
        public final String errorMessage;
        public final boolean hasAttemptedLogin;

        public LoginUiState(boolean isLoading,
                            LoginResult result,
                            String errorMessage,
                            boolean hasAttemptedLogin) {
            this.isLoading = isLoading;
            this.result = result;
            this.errorMessage = errorMessage;
            this.hasAttemptedLogin = hasAttemptedLogin;
        }
    }

    // Placeholder domain types
    public static final class LoginResult {
        public final String token;
        public LoginResult(String token) { this.token = token; }
    }

    public interface LoginRepository {
        LoginResult login(String username, String password) throws Exception;
    }
}

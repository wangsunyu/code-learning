package com.example.day23;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AbstractSavedStateViewModelFactory;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.SavedStateRegistryOwner;
import androidx.lifecycle.ViewModel;

import java.util.Objects;

/**
 * Custom factory that injects both a repository and SavedStateHandle.
 * Extends AbstractSavedStateViewModelFactory so the framework automatically
 * restores the handle from the owner's SavedStateRegistry.
 */
public final class UserViewModelFactory extends AbstractSavedStateViewModelFactory {

    private final UserRepository repository;

    public UserViewModelFactory(@NonNull SavedStateRegistryOwner owner,
                                @Nullable Bundle defaultArgs,
                                @NonNull UserRepository repository) {
        super(owner, defaultArgs);
        this.repository = Objects.requireNonNull(repository);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    protected <T extends ViewModel> T create(@NonNull String key,
                                             @NonNull Class<T> modelClass,
                                             @NonNull SavedStateHandle handle) {
        if (modelClass.isAssignableFrom(UserProfileViewModel.class)) {
            return (T) new UserProfileViewModel(repository, handle);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass);
    }

    public interface UserRepository {
        void loadUser(String userId);
    }

    public static final class UserProfileViewModel extends ViewModel {
        private final UserRepository repository;
        private final SavedStateHandle handle;

        public UserProfileViewModel(@NonNull UserRepository repository,
                                    @NonNull SavedStateHandle handle) {
            this.repository = repository;
            this.handle = handle;
        }
    }
}
